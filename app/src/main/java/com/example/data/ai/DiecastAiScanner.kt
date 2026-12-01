package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import com.example.data.model.BaseVerificationResult
import com.example.data.model.BatchScanResult
import com.example.data.model.CarCondition
import com.example.data.model.DetectedCarDraft
import com.example.data.model.DuplicateDetector
import com.example.data.model.HotWheelsCar
import com.example.data.model.PackagingType
import com.example.data.model.SeriesLine
import com.example.data.model.ValuationEstimateResult
import com.example.data.model.ValueSource
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToLong

private const val TAG = "DiecastAiScanner"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val TIMEOUT_MS = 60_000L

class DiecastAiScanner {

    private val batchCarSchema = Schema.obj(
        properties = mapOf(
            "castingName" to Schema.string("Exact Hot Wheels casting/model name, e.g. '71 Datsun 510 or Nissan Skyline GT-R (BNR34)"),
            "make" to Schema.string("Vehicle make such as Nissan, Porsche, Ford, Chevrolet, Lamborghini, or Hot Wheels Original"),
            "series" to Schema.string("Likely Hot Wheels series or sub-line, e.g. HW J-Imports, Nightburnerz, Boulevard, Mainline"),
            "seriesLine" to Schema.enumeration(
                values = SeriesLine.entries.map { it.name },
                description = "Collector tier: MAINLINE, TREASURE_HUNT, SUPER_TREASURE_HUNT, PREMIUM, RLC, SILVER_SERIES, or VINTAGE_REDLINE"
            ),
            "releaseYear" to Schema.integer("Estimated release year between 1968 and 2026 if identifiable, else 0"),
            "color" to Schema.string("Primary body color and notable livery, e.g. Spectraflame Blue or Matte Black"),
            "variation" to Schema.string("Wheel type, tampo, multipack exclusive, zamac, or variation details"),
            "packagingType" to Schema.enumeration(
                values = PackagingType.entries.map { it.name },
                description = "CARDED if in blister/card, LOOSE if out of package"
            ),
            "condition" to Schema.enumeration(
                values = CarCondition.entries.map { it.name },
                description = "Estimated physical condition: MINT, NEAR_MINT, GOOD, or PLAYED"
            ),
            "quantity" to Schema.integer("Count of identical cars matching this exact casting and color in the photo (>=1)"),
            "estimatedUnitValueUsd" to Schema.double("Typical conservative loose/carded collector market value per car in USD (e.g. 1.50 for common loose mainline, 12.00 for sought-after JDM/Premium, 45.00+ for STH)"),
            "needsVerification" to Schema.boolean("True if angle, glare, or similarity makes casting/year uncertain and an underside chassis photo is recommended"),
            "confidenceNote" to Schema.string("Short observation note: key visual markers spotted or why underside verification helps"),
        ),
        optionalProperties = listOf("make", "series", "releaseYear", "color", "variation", "confidenceNote"),
    )

    private val batchScanSchema = Schema.obj(
        properties = mapOf(
            "totalCarsCounted" to Schema.integer("Total number of diecast cars visible in the image (sum of all quantities)"),
            "sceneSummary" to Schema.string("One-sentence summary of the photo, e.g. 'Loose lot of 24 mixed 1990s-2020s mainlines and JDM castings'"),
            "cars" to Schema.array(
                items = batchCarSchema,
                description = "Every distinct car or duplicate group spotted in the photo"
            ),
        ),
    )

    private val baseVerificationSchema = Schema.obj(
        properties = mapOf(
            "castingName" to Schema.string("Casting name stamped on or deduced from the baseplate"),
            "make" to Schema.string("Automaker or Hot Wheels Original"),
            "releaseYear" to Schema.integer("Exact copyright or production year deduced from baseplate & Mattel base code (e.g. T14 -> 2024), or 0 if illegible"),
            "seriesLine" to Schema.enumeration(
                values = SeriesLine.entries.map { it.name },
                description = "Tier deduced from metal/plastic base, Real Riders rubber tires, or Treasure Hunt markings"
            ),
            "baseCode" to Schema.string("3-character Mattel base code stamp (e.g. T14, S32, L09) or 'Unreadable'"),
            "plantLocation" to Schema.string("Manufacturing plant stamped on chassis, e.g. Malaysia, Thailand, Indonesia, China"),
            "confidenceNote" to Schema.string("What was read on the chassis and how it confirms casting/year"),
        ),
        optionalProperties = listOf("make", "releaseYear", "plantLocation"),
    )

    private val valuationSchema = Schema.obj(
        properties = mapOf(
            "estimatedUnitValueUsd" to Schema.double("Conservative typical market comp USD value for this exact condition/packaging"),
            "lowUsd" to Schema.double("Low end of recent market range in USD"),
            "highUsd" to Schema.double("High end of recent market range in USD"),
            "seriesLine" to Schema.enumeration(
                values = SeriesLine.entries.map { it.name },
                description = "Recommended tier classification"
            ),
            "rarityNotes" to Schema.string("Specific TH/STH/wheel/tampo cues collectors check for this casting"),
            "compGuidance" to Schema.string("Short explanation of what drives the price range so user can verify sold comps"),
        ),
    )

    private val batchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = batchScanSchema
            },
        )
    }

    private val baseVerifyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = baseVerificationSchema
            },
        )
    }

    private val valuationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = valuationSchema
            },
        )
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri, maxDimPx: Int = 1600): Bitmap =
        withContext(Dispatchers.IO) {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth.coerceAtLeast(1)
            val origH = boundsOpts.outHeight.coerceAtLeast(1)
            var sampleSize = 1
            while (max(origW / sampleSize, origH / sampleSize) > maxDimPx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalStateException("Could not decode the selected image.")

            val maxSide = max(decoded.width, decoded.height)
            if (maxSide <= maxDimPx) return@withContext decoded

            val scale = maxDimPx.toFloat() / maxSide.toFloat()
            val matrix = Matrix().apply { postScale(scale, scale) }
            val resized = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (resized != decoded) decoded.recycle()
            resized
        }

    suspend fun analyzeBatchPhoto(
        bitmap: Bitmap,
        defaultPackaging: PackagingType?,
        existingCars: List<HotWheelsCar>,
    ): BatchScanResult {
        val packagingHint = when (defaultPackaging) {
            PackagingType.LOOSE -> "The user primarily collects LOOSE out-of-package Hot Wheels."
            PackagingType.CARDED -> "The user primarily collects CARDED/sealed Hot Wheels."
            null -> "Determine for each car whether it is LOOSE or CARDED."
        }
        val promptText = """
            You are an expert Hot Wheels & 1:64 diecast collector cataloger.
            Carefully count EVERY Hot Wheels / diecast car visible in this batch photo (there may be anywhere from 1 to 50+ cars laid out or displayed).
            For each distinct car or identical duplicate group:
            - Identify the castingName, make, series, releaseYear (if determinable), color, and variation (wheels/tampo/multipack/zamac).
            - Classify seriesLine accurately (MAINLINE, TREASURE_HUNT, SUPER_TREASURE_HUNT, PREMIUM, RLC, SILVER_SERIES, VINTAGE_REDLINE).
            - $packagingHint
            - Give a conservative estimatedUnitValueUsd reflecting realistic loose vs carded collector market values (do not inflate common loose mainlines above $1-$2 unless rare/JDM/vintage/STH/RLC).
            - Set needsVerification=true when top-down glare, partial overlap, or similar recolors make the exact casting or year uncertain so the user knows to take an underside baseplate photo.
            - Sum quantities accurately in totalCarsCounted.
        """.trimIndent()

        val response = withTimeout(TIMEOUT_MS) {
            batchModel.generateContent(
                content {
                    image(bitmap)
                    text(promptText)
                }
            )
        }
        val rawJson = response.text ?: throw IllegalStateException("Gemini returned an empty scan result.")
        Log.d(TAG, "Batch photo JSON length=${rawJson.length}")
        return parseBatchResult(rawJson, existingCars)
    }

    suspend fun parseBatchTextAndEstimate(
        rawNotes: String,
        defaultPackaging: PackagingType,
        existingCars: List<HotWheelsCar>,
    ): BatchScanResult {
        val promptText = """
            Parse these Hot Wheels collector inventory notes into structured catalog entries with accurate counts and conservative collector market estimates (${defaultPackaging.label} by default unless specified otherwise):
            "$rawNotes"
            Group identical items, identify Treasure Hunts / Super Treasure Hunts / Premiums / RLCs when mentioned, and set realistic conservative unit prices in USD.
        """.trimIndent()

        val response = withTimeout(TIMEOUT_MS) {
            batchModel.generateContent(promptText)
        }
        val rawJson = response.text ?: throw IllegalStateException("Gemini returned an empty batch result.")
        return parseBatchResult(rawJson, existingCars)
    }

    suspend fun verifyUndersidePhoto(
        bitmap: Bitmap,
        currentCastingName: String,
    ): BaseVerificationResult {
        val promptText = """
            You are inspecting the UNDERSIDE / CHASSIS BASEPLATE of a Hot Wheels diecast car (currently labeled "$currentCastingName").
            Read all stamped text on the bottom plate carefully:
            1. The casting/model name stamped on the base.
            2. The copyright year and especially the 3-character ink/stamped Mattel Base Code (a letter + 2 digits like T14, S32, L09, where the letter maps to production year and digits to week: A=2008, B=2009, ..., L=2018, M=2019, N=2020, P=2021, R=2022, S=2023, T=2024, U=2025, V=2026).
            3. Manufacturing country (Malaysia, Thailand, Indonesia, China, etc.).
            4. Check if it has a metal base + Real Riders (Premium/RLC/STH) or plastic base, or Treasure Hunt flame symbol behind the car on the base.
        """.trimIndent()

        val response = withTimeout(TIMEOUT_MS) {
            baseVerifyModel.generateContent(
                content {
                    image(bitmap)
                    text(promptText)
                }
            )
        }
        val rawJson = response.text ?: throw IllegalStateException("Gemini returned an empty baseplate result.")
        val json = JSONObject(rawJson)
        val yearRaw = json.optInt("releaseYear", 0)
        return BaseVerificationResult(
            castingName = json.optString("castingName").ifBlank { currentCastingName },
            make = json.optString("make").trim(),
            releaseYear = yearRaw.takeIf { it in 1968..2030 },
            seriesLine = SeriesLine.fromRaw(json.optString("seriesLine")),
            baseCode = json.optString("baseCode").ifBlank { "Unreadable" },
            plantLocation = json.optString("plantLocation").trim(),
            confidenceNote = json.optString("confidenceNote").ifBlank { "Underside baseplate checked." },
        )
    }

    suspend fun appraiseCar(car: HotWheelsCar): ValuationEstimateResult {
        val promptText = """
            Estimate the conservative collector market value range in USD for this Hot Wheels car:
            - Casting: ${car.castingName}
            - Make: ${car.make.orEmpty()}
            - Series: ${car.series.orEmpty()} (${car.seriesLineEnum.label})
            - Year: ${car.releaseYear ?: "Unknown"}
            - Color / Variation: ${car.color.orEmpty()} ${car.variation.orEmpty()}
            - Base Code: ${car.baseCode.orEmpty()} (Verified: ${car.baseVerified})
            - Packaging & Condition: ${car.packagingTypeEnum.label}, ${car.conditionEnum.label}
            Be realistic and conservative (do not inflate common loose mainlines). Explain what separates a common mainline from a TH/STH/RLC comp so the collector can check eBay sold comps to confirm.
        """.trimIndent()

        val response = withTimeout(TIMEOUT_MS) {
            valuationModel.generateContent(promptText)
        }
        val rawJson = response.text ?: throw IllegalStateException("Gemini returned an empty valuation.")
        val json = JSONObject(rawJson)
        val estUsd = json.optDouble("estimatedUnitValueUsd", 1.50).coerceAtLeast(0.0)
        val lowUsd = json.optDouble("lowUsd", estUsd).coerceAtLeast(0.0)
        val highUsd = json.optDouble("highUsd", estUsd).coerceAtLeast(lowUsd)
        return ValuationEstimateResult(
            estimatedUnitValueCents = (estUsd * 100.0).roundToLong(),
            lowCents = (lowUsd * 100.0).roundToLong(),
            highCents = (highUsd * 100.0).roundToLong(),
            seriesLine = SeriesLine.fromRaw(json.optString("seriesLine")),
            rarityNotes = json.optString("rarityNotes").ifBlank { "Check baseplate & wheels for Treasure Hunt cues." },
            compGuidance = json.optString("compGuidance").ifBlank { "Compare recent sold listings for exact color and condition." },
        )
    }

    private fun parseBatchResult(
        rawJson: String,
        existingCars: List<HotWheelsCar>,
    ): BatchScanResult {
        val json = JSONObject(rawJson)
        val carsArray = json.optJSONArray("cars")
        val drafts = mutableListOf<DetectedCarDraft>()
        if (carsArray != null) {
            for (i in 0 until carsArray.length()) {
                val item = carsArray.optJSONObject(i) ?: continue
                val castingName = item.optString("castingName").trim()
                if (castingName.isEmpty()) continue
                val seriesLine = SeriesLine.fromRaw(item.optString("seriesLine"))
                val packaging = PackagingType.fromRaw(item.optString("packagingType"))
                val condition = CarCondition.fromRaw(item.optString("condition"))
                val color = item.optString("color").trim()
                val variation = item.optString("variation").trim()
                val yearRaw = item.optInt("releaseYear", 0)
                val qty = item.optInt("quantity", 1).coerceIn(1, 500)
                val usd = item.optDouble("estimatedUnitValueUsd", 1.5).coerceAtLeast(0.0)
                val cents = (usd * 100.0).roundToLong()

                val match = DuplicateDetector.findMatch(
                    castingName = castingName,
                    color = color,
                    variation = variation,
                    seriesLine = seriesLine,
                    packagingType = packaging,
                    existingCars = existingCars,
                )

                val strategy = com.example.data.model.SellingStrategy.recommendedFor(
                    seriesLine = seriesLine,
                    unitValueCents = cents,
                    disposition = com.example.data.model.CarDisposition.UNSORTED,
                )

                drafts.add(
                    DetectedCarDraft(
                        draftId = UUID.randomUUID().toString(),
                        selected = true,
                        castingName = castingName,
                        make = item.optString("make").trim(),
                        series = item.optString("series").trim(),
                        seriesLine = seriesLine,
                        releaseYear = yearRaw.takeIf { it in 1968..2030 },
                        color = color,
                        variation = variation,
                        baseCode = "",
                        baseVerified = false,
                        needsVerification = item.optBoolean("needsVerification", false),
                        packagingType = packaging,
                        condition = condition,
                        sellingStrategy = strategy,
                        quantity = qty,
                        unitValueCents = cents,
                        valueSource = ValueSource.ESTIMATED,
                        aiConfidenceNote = item.optString("confidenceNote").trim(),
                        matchedExistingCarId = match?.id,
                        matchedExistingQuantity = match?.quantity ?: 0L,
                        stackIntoExisting = match != null,
                    )
                )
            }
        }
        val computedSum = drafts.sumOf { it.quantity }
        val totalCounted = json.optInt("totalCarsCounted", computedSum).coerceAtLeast(computedSum)
        val summary = json.optString("sceneSummary").ifBlank {
            "Counted $totalCounted car${if (totalCounted == 1) "" else "s"} across ${drafts.size} entries"
        }
        return BatchScanResult(
            totalCarsCounted = totalCounted,
            sceneSummary = summary,
            drafts = drafts,
        )
    }
}
