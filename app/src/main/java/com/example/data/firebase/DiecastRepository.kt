package com.example.data.firebase

import com.example.data.model.BinType
import com.example.data.model.CarCondition
import com.example.data.model.CarDisposition
import com.example.data.model.DetectedCarDraft
import com.example.data.model.HotWheelsCar
import com.example.data.model.PackagingType
import com.example.data.model.ScanSession
import com.example.data.model.SellingStrategy
import com.example.data.model.SeriesLine
import com.example.data.model.StorageBin
import com.example.data.model.ValueSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DiecastRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeBins(userId: String): Flow<List<StorageBin>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/bins"
        emitAll(
            userDoc(userId).collection("bins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StorageBin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logIfActiveUser(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCars(userId: String): Flow<List<HotWheelsCar>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/cars"
        emitAll(
            userDoc(userId).collection("cars")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HotWheelsCar::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActiveUser(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeScanSessions(userId: String): Flow<List<ScanSession>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/scanSessions"
        emitAll(
            userDoc(userId).collection("scanSessions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ScanSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActiveUser(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun logIfActiveUser(
        error: Throwable,
        userId: String,
        op: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun createBin(
        name: String,
        binType: BinType,
        locationNote: String?,
        colorHex: String?,
    ): Result<StorageBin> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bins"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Bin name cannot be empty." }
            val ref = userDoc(uid).collection("bins").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "binType" to binType.name,
                "locationNote" to locationNote?.trim()?.take(200)?.ifBlank { null },
                "colorHex" to colorHex?.trim()?.take(16)?.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(
                StorageBin(
                    id = ref.id,
                    userId = uid,
                    name = cleanName,
                    binType = binType.name,
                    locationNote = locationNote?.trim()?.ifBlank { null },
                    colorHex = colorHex,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBin(
        binId: String,
        name: String,
        binType: BinType,
        locationNote: String?,
        colorHex: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bins/$binId"
        return try {
            val uid = requireUserId()
            require(binId.isNotBlank()) { "Bin ID must not be blank." }
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Bin name cannot be empty." }
            val ref = userDoc(uid).collection("bins").document(binId)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "binType" to binType.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val loc = locationNote?.trim()?.take(200)
            if (!loc.isNullOrEmpty()) updates["locationNote"] = loc else updates["locationNote"] = FieldValue.delete()
            val hex = colorHex?.trim()?.take(16)
            if (!hex.isNullOrEmpty()) updates["colorHex"] = hex
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBin(binId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bins/$binId"
        return try {
            val uid = requireUserId()
            require(binId.isNotBlank()) { "Bin ID must not be blank." }
            val ref = userDoc(uid).collection("bins").document(binId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createStarterBins(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val defaults = listOf(
                Triple("Loose Collector Tote", BinType.TOTE_BOX, "#FF5A1F"),
                Triple("Wall Display Case", BinType.DISPLAY_CASE, "#00A8FF"),
                Triple("Carded Box", BinType.CARDED_WALL, "#F5B700"),
                Triple("Trade & Sell Case", BinType.TRADE_CASE, "#14B8A6"),
            )
            val batch = db.batch()
            for ((name, type, hex) in defaults) {
                val ref = userDoc(uid).collection("bins").document()
                val payload = mapOf(
                    "userId" to uid,
                    "name" to name,
                    "binType" to type.name,
                    "colorHex" to hex,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(ref, payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/bins")
            Result.failure(e)
        }
    }

    suspend fun createCar(
        castingName: String,
        make: String?,
        series: String?,
        seriesLine: SeriesLine,
        releaseYear: Int?,
        color: String?,
        variation: String?,
        baseCode: String?,
        baseVerified: Boolean,
        needsVerification: Boolean,
        packagingType: PackagingType,
        condition: CarCondition,
        disposition: CarDisposition,
        sellingStrategy: SellingStrategy,
        quantity: Int,
        unitValueCents: Long,
        costPaidCents: Long?,
        soldPriceCents: Long?,
        soldQuantity: Int?,
        valueSource: ValueSource,
        compSourceNote: String?,
        binId: String?,
        binName: String?,
        aiConfidenceNote: String?,
        notes: String?,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cars"
        return try {
            val uid = requireUserId()
            val cleanCasting = castingName.trim().take(120)
            require(cleanCasting.isNotEmpty()) { "Casting name cannot be empty." }
            val ref = userDoc(uid).collection("cars").document()
            docPath = ref.path
            val payload = buildCarCreatePayload(
                uid = uid,
                castingName = cleanCasting,
                make = make,
                series = series,
                seriesLine = seriesLine,
                releaseYear = releaseYear,
                color = color,
                variation = variation,
                baseCode = baseCode,
                baseVerified = baseVerified,
                needsVerification = needsVerification,
                packagingType = packagingType,
                condition = condition,
                disposition = disposition,
                sellingStrategy = sellingStrategy,
                quantity = quantity,
                unitValueCents = unitValueCents,
                costPaidCents = costPaidCents,
                soldPriceCents = soldPriceCents,
                soldQuantity = soldQuantity,
                valueSource = valueSource,
                compSourceNote = compSourceNote,
                binId = binId,
                binName = binName,
                aiConfidenceNote = aiConfidenceNote,
                notes = notes,
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCar(
        carId: String,
        castingName: String,
        make: String?,
        series: String?,
        seriesLine: SeriesLine,
        releaseYear: Int?,
        color: String?,
        variation: String?,
        baseCode: String?,
        baseVerified: Boolean,
        needsVerification: Boolean,
        packagingType: PackagingType,
        condition: CarCondition,
        disposition: CarDisposition,
        sellingStrategy: SellingStrategy,
        quantity: Int,
        unitValueCents: Long,
        costPaidCents: Long?,
        soldPriceCents: Long?,
        soldQuantity: Int?,
        valueSource: ValueSource,
        compSourceNote: String?,
        binId: String?,
        binName: String?,
        notes: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cars/$carId"
        return try {
            val uid = requireUserId()
            require(carId.isNotBlank()) { "Car ID must not be blank." }
            val cleanCasting = castingName.trim().take(120)
            require(cleanCasting.isNotEmpty()) { "Casting name cannot be empty." }
            val ref = userDoc(uid).collection("cars").document(carId)
            docPath = ref.path

            val updates = mutableMapOf<String, Any>(
                "castingName" to cleanCasting,
                "seriesLine" to seriesLine.name,
                "baseVerified" to baseVerified,
                "needsVerification" to needsVerification,
                "packagingType" to packagingType.name,
                "condition" to condition.name,
                "disposition" to disposition.name,
                "sellingStrategy" to sellingStrategy.name,
                "quantity" to quantity.coerceIn(1, 10000).toLong(),
                "unitValueCents" to unitValueCents.coerceIn(0L, 100_000_000L),
                "valueSource" to valueSource.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            fun putOrDeleteString(key: String, raw: String?, maxLen: Int) {
                val clean = raw?.trim()?.take(maxLen)
                updates[key] = if (!clean.isNullOrEmpty()) clean else FieldValue.delete()
            }
            putOrDeleteString("make", make, 60)
            putOrDeleteString("series", series, 100)
            putOrDeleteString("color", color, 60)
            putOrDeleteString("variation", variation, 100)
            putOrDeleteString("baseCode", baseCode, 60)
            putOrDeleteString("compSourceNote", compSourceNote, 160)
            putOrDeleteString("binId", binId, 128)
            putOrDeleteString("binName", binName, 80)
            putOrDeleteString("notes", notes, 1000)

            val validYear = releaseYear?.takeIf { it in 1968..2030 }?.toLong()
            updates["releaseYear"] = validYear ?: FieldValue.delete()
            updates["costPaidCents"] = costPaidCents?.coerceIn(0L, 100_000_000L) ?: FieldValue.delete()
            updates["soldPriceCents"] = soldPriceCents?.coerceIn(0L, 100_000_000L) ?: FieldValue.delete()
            updates["soldQuantity"] = soldQuantity?.coerceIn(0, 10000)?.toLong() ?: FieldValue.delete()

            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adjustCarQuantity(carId: String, newQuantity: Long): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cars/$carId"
        return try {
            val uid = requireUserId()
            require(carId.isNotBlank()) { "Car ID must not be blank." }
            val clamped = newQuantity.coerceIn(1L, 10000L)
            val ref = userDoc(uid).collection("cars").document(carId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "quantity" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSortDisposition(
        carId: String,
        disposition: CarDisposition,
        sellingStrategy: SellingStrategy,
        binId: String?,
        binName: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cars/$carId"
        return try {
            val uid = requireUserId()
            require(carId.isNotBlank()) { "Car ID must not be blank." }
            val ref = userDoc(uid).collection("cars").document(carId)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "disposition" to disposition.name,
                "sellingStrategy" to sellingStrategy.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!binId.isNullOrBlank()) {
                updates["binId"] = binId.take(128)
                if (!binName.isNullOrBlank()) {
                    updates["binName"] = binName.take(80)
                } else {
                    updates["binName"] = FieldValue.delete()
                }
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun applyBaseVerification(
        carId: String,
        castingName: String,
        make: String?,
        releaseYear: Int?,
        seriesLine: SeriesLine,
        baseCode: String,
        note: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cars/$carId"
        return try {
            val uid = requireUserId()
            require(carId.isNotBlank()) { "Car ID must not be blank." }
            val ref = userDoc(uid).collection("cars").document(carId)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "castingName" to castingName.trim().take(120).ifEmpty { "Unknown Casting" },
                "seriesLine" to seriesLine.name,
                "baseCode" to baseCode.trim().take(60),
                "baseVerified" to true,
                "needsVerification" to false,
                "aiConfidenceNote" to note.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanMake = make?.trim()?.take(60)
            if (!cleanMake.isNullOrEmpty()) updates["make"] = cleanMake
            val validYear = releaseYear?.takeIf { it in 1968..2030 }?.toLong()
            if (validYear != null) updates["releaseYear"] = validYear
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCar(carId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cars/$carId"
        return try {
            val uid = requireUserId()
            require(carId.isNotBlank()) { "Car ID must not be blank." }
            val ref = userDoc(uid).collection("cars").document(carId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveBatchImport(
        drafts: List<DetectedCarDraft>,
        targetBin: StorageBin?,
        disposition: CarDisposition,
        sessionTitle: String,
        sceneSummary: String,
    ): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cars"
        return try {
            val uid = requireUserId()
            val selectedDrafts = drafts.filter { it.selected && it.castingName.isNotBlank() }
            require(selectedDrafts.isNotEmpty()) { "Select at least one car to save." }

            val incrementByExistingId = mutableMapOf<String, Long>()
            val newDrafts = mutableListOf<DetectedCarDraft>()
            for (draft in selectedDrafts) {
                val matchId = draft.matchedExistingCarId
                if (draft.stackIntoExisting && !matchId.isNullOrBlank()) {
                    incrementByExistingId[matchId] = (incrementByExistingId[matchId] ?: 0L) + draft.quantity.coerceAtLeast(1)
                } else {
                    newDrafts.add(draft)
                }
            }

            val batch = db.batch()
            var opsInBatch = 0

            for ((existingId, addQty) in incrementByExistingId) {
                val ref = userDoc(uid).collection("cars").document(existingId)
                batch.update(
                    ref,
                    mapOf(
                        "quantity" to FieldValue.increment(addQty),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                opsInBatch++
            }

            for (draft in newDrafts) {
                val ref = userDoc(uid).collection("cars").document()
                val strategy = if (disposition == CarDisposition.SELL) {
                    SellingStrategy.recommendedFor(draft.seriesLine, draft.unitValueCents, disposition)
                } else {
                    draft.sellingStrategy
                }
                val payload = buildCarCreatePayload(
                    uid = uid,
                    castingName = draft.castingName.trim().take(120),
                    make = draft.make,
                    series = draft.series,
                    seriesLine = draft.seriesLine,
                    releaseYear = draft.releaseYear,
                    color = draft.color,
                    variation = draft.variation,
                    baseCode = draft.baseCode,
                    baseVerified = draft.baseVerified,
                    needsVerification = draft.needsVerification,
                    packagingType = draft.packagingType,
                    condition = draft.condition,
                    disposition = disposition,
                    sellingStrategy = strategy,
                    quantity = draft.quantity,
                    unitValueCents = draft.unitValueCents,
                    costPaidCents = draft.costPaidCents,
                    soldPriceCents = null,
                    soldQuantity = null,
                    valueSource = draft.valueSource,
                    compSourceNote = draft.compSourceNote,
                    binId = targetBin?.id,
                    binName = targetBin?.name,
                    aiConfidenceNote = draft.aiConfidenceNote,
                    notes = null,
                )
                batch.set(ref, payload)
                opsInBatch++
            }

            val totalCounted = selectedDrafts.sumOf { it.quantity.coerceAtLeast(1) }.toLong()
            val totalValueCents = selectedDrafts.sumOf { it.totalValueCents }
            val sessionRef = userDoc(uid).collection("scanSessions").document()
            val sessionPayload = mapOf(
                "userId" to uid,
                "title" to sessionTitle.trim().take(120).ifEmpty { "Batch Scan" },
                "totalCounted" to totalCounted.coerceIn(0L, 10000L),
                "totalEstimatedValueCents" to totalValueCents.coerceIn(0L, 1_000_000_000L),
                "binName" to targetBin?.name?.take(80),
                "summary" to sceneSummary.trim().take(500).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            batch.set(sessionRef, sessionPayload)

            if (opsInBatch > 0) {
                batch.commit().await()
            }
            Result.success(totalCounted.toInt())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun buildCarCreatePayload(
        uid: String,
        castingName: String,
        make: String?,
        series: String?,
        seriesLine: SeriesLine,
        releaseYear: Int?,
        color: String?,
        variation: String?,
        baseCode: String?,
        baseVerified: Boolean,
        needsVerification: Boolean,
        packagingType: PackagingType,
        condition: CarCondition,
        disposition: CarDisposition,
        sellingStrategy: SellingStrategy,
        quantity: Int,
        unitValueCents: Long,
        costPaidCents: Long?,
        soldPriceCents: Long?,
        soldQuantity: Int?,
        valueSource: ValueSource,
        compSourceNote: String?,
        binId: String?,
        binName: String?,
        aiConfidenceNote: String?,
        notes: String?,
    ): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "castingName" to castingName.trim().take(120),
            "make" to make?.trim()?.take(60)?.ifBlank { null },
            "series" to series?.trim()?.take(100)?.ifBlank { null },
            "seriesLine" to seriesLine.name,
            "releaseYear" to releaseYear?.takeIf { it in 1968..2030 }?.toLong(),
            "color" to color?.trim()?.take(60)?.ifBlank { null },
            "variation" to variation?.trim()?.take(100)?.ifBlank { null },
            "baseCode" to baseCode?.trim()?.take(60)?.ifBlank { null },
            "baseVerified" to baseVerified,
            "needsVerification" to needsVerification,
            "packagingType" to packagingType.name,
            "condition" to condition.name,
            "disposition" to disposition.name,
            "sellingStrategy" to sellingStrategy.name,
            "quantity" to quantity.coerceIn(1, 10000).toLong(),
            "unitValueCents" to unitValueCents.coerceIn(0L, 100_000_000L),
            "costPaidCents" to costPaidCents?.coerceIn(0L, 100_000_000L),
            "soldPriceCents" to soldPriceCents?.coerceIn(0L, 100_000_000L),
            "soldQuantity" to soldQuantity?.coerceIn(0, 10000)?.toLong(),
            "valueSource" to valueSource.name,
            "compSourceNote" to compSourceNote?.trim()?.take(160)?.ifBlank { null },
            "binId" to binId?.trim()?.take(128)?.ifBlank { null },
            "binName" to binName?.trim()?.take(80)?.ifBlank { null },
            "aiConfidenceNote" to aiConfidenceNote?.trim()?.take(300)?.ifBlank { null },
            "notes" to notes?.trim()?.take(1000)?.ifBlank { null },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
    }
}
