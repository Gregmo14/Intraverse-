package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.DiecastAiScanner
import com.example.data.firebase.DiecastRepository
import com.example.data.model.BaseVerificationResult
import com.example.data.model.BatchScanResult
import com.example.data.model.BinType
import com.example.data.model.CarCondition
import com.example.data.model.CarDisposition
import com.example.data.model.DetectedCarDraft
import com.example.data.model.DuplicateDetector
import com.example.data.model.GarageStats
import com.example.data.model.HotWheelsCar
import com.example.data.model.PackagingType
import com.example.data.model.ScanSession
import com.example.data.model.SellingStrategy
import com.example.data.model.SeriesLine
import com.example.data.model.StorageBin
import com.example.data.model.UiState
import com.example.data.model.ValuationEstimateResult
import com.example.data.model.ValueSource
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BatchScanUiState {
    data object Idle : BatchScanUiState
    data class Scanning(val message: String, val photoUri: Uri? = null) : BatchScanUiState
    data class Review(
        val totalCarsCounted: Int,
        val sceneSummary: String,
        val drafts: List<DetectedCarDraft>,
        val photoUri: Uri? = null,
    ) : BatchScanUiState
    data class Error(val message: String) : BatchScanUiState
}

sealed interface BaseVerifyUiState {
    data object Idle : BaseVerifyUiState
    data object Verifying : BaseVerifyUiState
    data class Success(val carId: String, val result: BaseVerificationResult) : BaseVerifyUiState
    data class Error(val message: String) : BaseVerifyUiState
}

sealed interface AppraisalUiState {
    data object Idle : AppraisalUiState
    data object Loading : AppraisalUiState
    data class Success(val carId: String, val result: ValuationEstimateResult) : AppraisalUiState
    data class Error(val message: String) : AppraisalUiState
}

class DiecastViewModel(
    private val appContext: Application,
    private val repository: DiecastRepository,
    private val aiScanner: DiecastAiScanner,
    private val currentUserId: String,
) : ViewModel() {

    val binsState: StateFlow<UiState<List<StorageBin>>> = repository.observeBins(currentUserId)
        .map<List<StorageBin>, UiState<List<StorageBin>>> { UiState.Success(it) }
        .catch { error -> emit(UiState.Error(unwrapFirestoreError(error, "Failed to load bins"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val carsState: StateFlow<UiState<List<HotWheelsCar>>> = repository.observeCars(currentUserId)
        .map<List<HotWheelsCar>, UiState<List<HotWheelsCar>>> { UiState.Success(it) }
        .catch { error -> emit(UiState.Error(unwrapFirestoreError(error, "Failed to load collection"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val scanSessionsState: StateFlow<UiState<List<ScanSession>>> = repository.observeScanSessions(currentUserId)
        .map<List<ScanSession>, UiState<List<ScanSession>>> { UiState.Success(it) }
        .catch { error -> emit(UiState.Error(unwrapFirestoreError(error, "Failed to load scan history"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val garageStats: StateFlow<GarageStats> = carsState
        .map { state ->
            val list = (state as? UiState.Success)?.data.orEmpty()
            DuplicateDetector.computeStats(list)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GarageStats())

    private val _batchScanState = MutableStateFlow<BatchScanUiState>(BatchScanUiState.Idle)
    val batchScanState: StateFlow<BatchScanUiState> = _batchScanState.asStateFlow()

    private val _baseVerifyState = MutableStateFlow<BaseVerifyUiState>(BaseVerifyUiState.Idle)
    val baseVerifyState: StateFlow<BaseVerifyUiState> = _baseVerifyState.asStateFlow()

    private val _appraisalState = MutableStateFlow<AppraisalUiState>(AppraisalUiState.Idle)
    val appraisalState: StateFlow<AppraisalUiState> = _appraisalState.asStateFlow()

    private val _isSavingBatch = MutableStateFlow(false)
    val isSavingBatch: StateFlow<Boolean> = _isSavingBatch.asStateFlow()

    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val statusMessages: SharedFlow<String> = _statusMessages.asSharedFlow()

    private fun unwrapFirestoreError(error: Throwable, fallback: String): String {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, fallback, root)
        return root.message ?: fallback
    }

    private fun currentCars(): List<HotWheelsCar> =
        (carsState.value as? UiState.Success)?.data.orEmpty()

    fun scanBatchPhoto(uri: Uri, defaultPackaging: PackagingType?) {
        viewModelScope.launch {
            _batchScanState.value = BatchScanUiState.Scanning("Counting & identifying cars in photo…", uri)
            try {
                val bitmap = aiScanner.loadScaledBitmap(appContext, uri)
                val result: BatchScanResult = aiScanner.analyzeBatchPhoto(
                    bitmap = bitmap,
                    defaultPackaging = defaultPackaging,
                    existingCars = currentCars(),
                )
                if (result.drafts.isEmpty()) {
                    _batchScanState.value = BatchScanUiState.Error("No Hot Wheels cars detected in that photo. Try brighter lighting or a closer angle.")
                } else {
                    _batchScanState.value = BatchScanUiState.Review(
                        totalCarsCounted = result.totalCarsCounted,
                        sceneSummary = result.sceneSummary,
                        drafts = result.drafts,
                        photoUri = uri,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch photo scan failed", e)
                _batchScanState.value = BatchScanUiState.Error(e.localizedMessage ?: "Photo scan failed.")
            }
        }
    }

    fun scanBatchText(rawNotes: String, defaultPackaging: PackagingType) {
        if (rawNotes.isBlank()) return
        viewModelScope.launch {
            _batchScanState.value = BatchScanUiState.Scanning("Parsing batch list & estimating values…", null)
            try {
                val result = aiScanner.parseBatchTextAndEstimate(
                    rawNotes = rawNotes,
                    defaultPackaging = defaultPackaging,
                    existingCars = currentCars(),
                )
                if (result.drafts.isEmpty()) {
                    _batchScanState.value = BatchScanUiState.Error("Could not extract any cars from those notes.")
                } else {
                    _batchScanState.value = BatchScanUiState.Review(
                        totalCarsCounted = result.totalCarsCounted,
                        sceneSummary = result.sceneSummary,
                        drafts = result.drafts,
                        photoUri = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch text scan failed", e)
                _batchScanState.value = BatchScanUiState.Error(e.localizedMessage ?: "Batch parsing failed.")
            }
        }
    }

    fun clearBatchReview() {
        _batchScanState.value = BatchScanUiState.Idle
    }

    fun updateDraft(draftId: String, transform: (DetectedCarDraft) -> DetectedCarDraft) {
        val current = _batchScanState.value as? BatchScanUiState.Review ?: return
        val updatedList = current.drafts.map { if (it.draftId == draftId) transform(it) else it }
        _batchScanState.value = current.copy(
            drafts = updatedList,
            totalCarsCounted = updatedList.filter { it.selected }.sumOf { it.quantity },
        )
    }

    fun commitBatchToGarage(
        targetBin: StorageBin?,
        disposition: CarDisposition,
        sessionTitle: String,
    ) {
        val current = _batchScanState.value as? BatchScanUiState.Review ?: return
        viewModelScope.launch {
            _isSavingBatch.value = true
            val result = repository.saveBatchImport(
                drafts = current.drafts,
                targetBin = targetBin,
                disposition = disposition,
                sessionTitle = sessionTitle,
                sceneSummary = current.sceneSummary,
            )
            _isSavingBatch.value = false
            result.onSuccess { count ->
                _batchScanState.value = BatchScanUiState.Idle
                _statusMessages.tryEmit("Added $count car${if (count == 1) "" else "s"} to your garage.")
            }.onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Failed to save batch.")
            }
        }
    }

    fun verifyCarUnderside(car: HotWheelsCar, photoUri: Uri) {
        viewModelScope.launch {
            _baseVerifyState.value = BaseVerifyUiState.Verifying
            try {
                val bitmap = aiScanner.loadScaledBitmap(appContext, photoUri)
                val verification = aiScanner.verifyUndersidePhoto(bitmap, car.castingName)
                val saveRes = repository.applyBaseVerification(
                    carId = car.id,
                    castingName = verification.castingName,
                    make = verification.make,
                    releaseYear = verification.releaseYear,
                    seriesLine = verification.seriesLine,
                    baseCode = listOfNotNull(
                        verification.baseCode.takeIf { it.isNotBlank() && it != "Unreadable" },
                        verification.plantLocation.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").ifBlank { "Verified" },
                    note = verification.confidenceNote,
                )
                saveRes.onSuccess {
                    _baseVerifyState.value = BaseVerifyUiState.Success(car.id, verification)
                    _statusMessages.tryEmit("Baseplate verified: ${verification.castingName}")
                }.onFailure { err ->
                    _baseVerifyState.value = BaseVerifyUiState.Error(err.localizedMessage ?: "Failed to save base verification.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Underside verification failed", e)
                _baseVerifyState.value = BaseVerifyUiState.Error(e.localizedMessage ?: "Underside scan failed.")
            }
        }
    }

    fun clearBaseVerifyState() {
        _baseVerifyState.value = BaseVerifyUiState.Idle
    }

    fun appraiseCar(car: HotWheelsCar) {
        viewModelScope.launch {
            _appraisalState.value = AppraisalUiState.Loading
            try {
                val estimate = aiScanner.appraiseCar(car)
                _appraisalState.value = AppraisalUiState.Success(car.id, estimate)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Appraisal failed", e)
                _appraisalState.value = AppraisalUiState.Error(e.localizedMessage ?: "Appraisal failed.")
            }
        }
    }

    fun clearAppraisalState() {
        _appraisalState.value = AppraisalUiState.Idle
    }

    fun createCar(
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
        bin: StorageBin?,
        notes: String?,
    ) {
        viewModelScope.launch {
            val res = repository.createCar(
                castingName = castingName,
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
                binId = bin?.id,
                binName = bin?.name,
                aiConfidenceNote = null,
                notes = notes,
            )
            res.onSuccess {
                _statusMessages.tryEmit("Added $castingName to your garage.")
            }.onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Could not save car.")
            }
        }
    }

    fun updateCar(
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
        bin: StorageBin?,
        notes: String?,
    ) {
        viewModelScope.launch {
            val res = repository.updateCar(
                carId = carId,
                castingName = castingName,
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
                binId = bin?.id,
                binName = bin?.name,
                notes = notes,
            )
            res.onSuccess {
                _statusMessages.tryEmit("Updated $castingName.")
            }.onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Failed to update car.")
            }
        }
    }

    fun adjustQuantity(car: HotWheelsCar, delta: Long) {
        val nextQty = (car.quantity + delta).coerceAtLeast(1L)
        if (nextQty == car.quantity) return
        viewModelScope.launch {
            repository.adjustCarQuantity(car.id, nextQty).onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Failed to update count.")
            }
        }
    }

    fun updateSortTriage(
        carId: String,
        disposition: CarDisposition,
        sellingStrategy: SellingStrategy,
        bin: StorageBin?,
    ) {
        viewModelScope.launch {
            repository.updateSortDisposition(carId, disposition, sellingStrategy, bin?.id, bin?.name)
                .onFailure { err ->
                    _statusMessages.tryEmit(err.localizedMessage ?: "Failed to save triage.")
                }
        }
    }

    fun deleteCar(carId: String) {
        viewModelScope.launch {
            repository.deleteCar(carId)
                .onSuccess { _statusMessages.tryEmit("Removed car from garage.") }
                .onFailure { err -> _statusMessages.tryEmit(err.localizedMessage ?: "Failed to delete car.") }
        }
    }

    fun createBin(name: String, binType: BinType, locationNote: String?, colorHex: String?) {
        viewModelScope.launch {
            repository.createBin(name, binType, locationNote, colorHex)
                .onSuccess { _statusMessages.tryEmit("Created bin \"${it.name}\".") }
                .onFailure { err -> _statusMessages.tryEmit(err.localizedMessage ?: "Failed to create bin.") }
        }
    }

    fun createStarterBins() {
        viewModelScope.launch {
            repository.createStarterBins()
                .onSuccess { _statusMessages.tryEmit("Starter storage bins created.") }
                .onFailure { err -> _statusMessages.tryEmit(err.localizedMessage ?: "Failed to create starter bins.") }
        }
    }

    fun deleteBin(binId: String) {
        viewModelScope.launch {
            repository.deleteBin(binId)
                .onSuccess { _statusMessages.tryEmit("Bin removed.") }
                .onFailure { err -> _statusMessages.tryEmit(err.localizedMessage ?: "Failed to remove bin.") }
        }
    }

    private companion object {
        const val TAG = "DiecastViewModel"
    }
}
