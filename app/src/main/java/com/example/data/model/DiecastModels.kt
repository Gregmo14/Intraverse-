package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SeriesLine(val label: String, val shortTag: String) {
    MAINLINE("Mainline", "MAIN"),
    TREASURE_HUNT("Treasure Hunt", "TH"),
    SUPER_TREASURE_HUNT("Super Treasure Hunt", "STH"),
    PREMIUM("Premium / Car Culture", "PREM"),
    RLC("Red Line Club (RLC)", "RLC"),
    SILVER_SERIES("Silver Series", "SILV"),
    VINTAGE_REDLINE("Vintage / Redline", "VINT");

    companion object {
        fun fromRaw(raw: String?): SeriesLine =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MAINLINE
    }
}

enum class PackagingType(val label: String) {
    CARDED("Carded / Sealed"),
    LOOSE("Loose");

    companion object {
        fun fromRaw(raw: String?): PackagingType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOOSE
    }
}

enum class CarCondition(val label: String) {
    MINT("Mint"),
    NEAR_MINT("Near Mint"),
    GOOD("Good"),
    PLAYED("Played / Track-Worn");

    companion object {
        fun fromRaw(raw: String?): CarCondition =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GOOD
    }
}

enum class CarDisposition(val label: String) {
    KEEP("Keep"),
    TRADE("Trade"),
    SELL("Sell"),
    UNSORTED("Unsorted");

    companion object {
        fun fromRaw(raw: String?): CarDisposition =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNSORTED
    }
}

enum class SellingStrategy(val label: String, val shortTag: String) {
    HOLD_KEEP("Hold / Keep", "HOLD"),
    INDIVIDUAL_LISTING("Individual Listing", "SINGLE"),
    BULK_LOT("Bulk Lot Bundle", "BULK LOT");

    companion object {
        fun fromRaw(raw: String?): SellingStrategy =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HOLD_KEEP

        fun recommendedFor(
            seriesLine: SeriesLine,
            unitValueCents: Long,
            disposition: CarDisposition,
        ): SellingStrategy {
            if (disposition == CarDisposition.KEEP) return HOLD_KEEP
            return if (unitValueCents >= 800L ||
                seriesLine == SeriesLine.SUPER_TREASURE_HUNT ||
                seriesLine == SeriesLine.TREASURE_HUNT ||
                seriesLine == SeriesLine.RLC ||
                seriesLine == SeriesLine.VINTAGE_REDLINE
            ) {
                INDIVIDUAL_LISTING
            } else {
                BULK_LOT
            }
        }
    }
}

enum class ValueSource(val label: String, val shortBadge: String) {
    ESTIMATED("AI Estimate", "EST"),
    VERIFIED_COMP("Verified Market Comp", "VERIFIED"),
    MANUAL("Manual Price", "MANUAL");

    companion object {
        fun fromRaw(raw: String?): ValueSource =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ESTIMATED
    }
}

enum class BinType(val label: String) {
    DISPLAY_CASE("Display Case"),
    TOTE_BOX("Storage Tote / Bin"),
    CARDED_WALL("Carded Wall / Box"),
    TRACK_BIN("Loose Track Bin"),
    TRADE_CASE("Trade / Sell Case"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): BinType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TOTE_BOX
    }
}

enum class SortOption(val label: String) {
    TOTAL_VALUE_DESC("Stack Value (High–Low)"),
    UNIT_VALUE_DESC("Unit Value (High–Low)"),
    QUANTITY_DESC("Most Duplicates"),
    NAME_ASC("Casting Name (A–Z)"),
    YEAR_DESC("Year (Newest)"),
    NEWEST("Recently Added"),
}

@Keep
@IgnoreExtraProperties
data class StorageBin(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val binType: String = BinType.TOTE_BOX.name,
    val locationNote: String? = null,
    val colorHex: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val binTypeEnum: BinType
        get() = BinType.fromRaw(binType)
}

@Keep
@IgnoreExtraProperties
data class HotWheelsCar(
    @DocumentId val id: String = "",
    val userId: String = "",
    val castingName: String = "",
    val make: String? = null,
    val series: String? = null,
    val seriesLine: String = SeriesLine.MAINLINE.name,
    val releaseYear: Long? = null,
    val color: String? = null,
    val variation: String? = null,
    val baseCode: String? = null,
    val baseVerified: Boolean = false,
    val needsVerification: Boolean = false,
    val packagingType: String = PackagingType.LOOSE.name,
    val condition: String = CarCondition.GOOD.name,
    val disposition: String = CarDisposition.UNSORTED.name,
    val sellingStrategy: String = SellingStrategy.HOLD_KEEP.name,
    val quantity: Long = 1L,
    val unitValueCents: Long = 125L,
    val costPaidCents: Long? = null,
    val soldPriceCents: Long? = null,
    val soldQuantity: Long? = null,
    val valueSource: String = ValueSource.ESTIMATED.name,
    val compSourceNote: String? = null,
    val binId: String? = null,
    val binName: String? = null,
    val aiConfidenceNote: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val seriesLineEnum: SeriesLine
        get() = SeriesLine.fromRaw(seriesLine)

    @get:Exclude
    val packagingTypeEnum: PackagingType
        get() = PackagingType.fromRaw(packagingType)

    @get:Exclude
    val conditionEnum: CarCondition
        get() = CarCondition.fromRaw(condition)

    @get:Exclude
    val dispositionEnum: CarDisposition
        get() = CarDisposition.fromRaw(disposition)

    @get:Exclude
    val sellingStrategyEnum: SellingStrategy
        get() = SellingStrategy.fromRaw(sellingStrategy)

    @get:Exclude
    val valueSourceEnum: ValueSource
        get() = ValueSource.fromRaw(valueSource)

    @get:Exclude
    val totalValueCents: Long
        get() = quantity.coerceAtLeast(0L) * unitValueCents.coerceAtLeast(0L)

    @get:Exclude
    val rareFindWorthResearch: Boolean
        get() = needsVerification ||
            seriesLineEnum == SeriesLine.TREASURE_HUNT ||
            seriesLineEnum == SeriesLine.SUPER_TREASURE_HUNT ||
            seriesLineEnum == SeriesLine.RLC ||
            seriesLineEnum == SeriesLine.VINTAGE_REDLINE ||
            unitValueCents >= 800L

    @get:Exclude
    val totalCostPaidCents: Long
        get() {
            val unitCost = costPaidCents ?: 0L
            val totalUnits = quantity.coerceAtLeast(0L) + (soldQuantity ?: 0L).coerceAtLeast(0L)
            return unitCost * totalUnits
        }

    @get:Exclude
    val totalSoldRevenueCents: Long
        get() = (soldPriceCents ?: 0L) * (soldQuantity ?: 0L).coerceAtLeast(0L)

    @get:Exclude
    val realizedProfitCents: Long?
        get() {
            val sq = soldQuantity ?: 0L
            val sp = soldPriceCents ?: return null
            if (sq <= 0L) return null
            val costPerSold = costPaidCents ?: 0L
            return (sp - costPerSold) * sq
        }
}

@Keep
@IgnoreExtraProperties
data class ScanSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val totalCounted: Long = 0L,
    val totalEstimatedValueCents: Long = 0L,
    val binName: String? = null,
    val summary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class DetectedCarDraft(
    val draftId: String,
    val selected: Boolean = true,
    val castingName: String,
    val make: String = "",
    val series: String = "",
    val seriesLine: SeriesLine = SeriesLine.MAINLINE,
    val releaseYear: Int? = null,
    val color: String = "",
    val variation: String = "",
    val baseCode: String = "",
    val baseVerified: Boolean = false,
    val needsVerification: Boolean = false,
    val packagingType: PackagingType = PackagingType.LOOSE,
    val condition: CarCondition = CarCondition.GOOD,
    val sellingStrategy: SellingStrategy = SellingStrategy.HOLD_KEEP,
    val quantity: Int = 1,
    val unitValueCents: Long = 125L,
    val costPaidCents: Long? = null,
    val valueSource: ValueSource = ValueSource.ESTIMATED,
    val compSourceNote: String = "",
    val aiConfidenceNote: String = "",
    val matchedExistingCarId: String? = null,
    val matchedExistingQuantity: Long = 0L,
    val stackIntoExisting: Boolean = true,
) {
    val totalValueCents: Long
        get() = quantity.coerceAtLeast(1).toLong() * unitValueCents.coerceAtLeast(0L)
}

data class BatchScanResult(
    val totalCarsCounted: Int,
    val sceneSummary: String,
    val drafts: List<DetectedCarDraft>,
)

data class BaseVerificationResult(
    val castingName: String,
    val make: String,
    val releaseYear: Int?,
    val seriesLine: SeriesLine,
    val baseCode: String,
    val plantLocation: String,
    val confidenceNote: String,
)

data class ValuationEstimateResult(
    val estimatedUnitValueCents: Long,
    val lowCents: Long,
    val highCents: Long,
    val seriesLine: SeriesLine,
    val rarityNotes: String,
    val compGuidance: String,
)

data class GarageStats(
    val totalCars: Long = 0L,
    val uniqueCastings: Int = 0,
    val totalValueCents: Long = 0L,
    val verifiedValueCents: Long = 0L,
    val estimatedValueCents: Long = 0L,
    val verifiedCarCount: Long = 0L,
    val duplicateCarsCount: Long = 0L,
    val looseCount: Long = 0L,
    val cardedCount: Long = 0L,
    val rareCount: Long = 0L,
    val unsortedCount: Long = 0L,
    val needsBaseVerificationCount: Long = 0L,
    val individualListingCount: Long = 0L,
    val individualListingValueCents: Long = 0L,
    val bulkLotCount: Long = 0L,
    val bulkLotValueCents: Long = 0L,
    val totalCostPaidCents: Long = 0L,
    val totalSoldRevenueCents: Long = 0L,
    val totalRealizedProfitCents: Long = 0L,
    val totalSoldUnits: Long = 0L,
    val topCar: HotWheelsCar? = null,
)

object CurrencyFormatter {
    fun formatCents(cents: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale.US)
        return formatter.format(cents / 100.0)
    }

    fun formatSignedCents(cents: Long): String {
        val absFormatted = formatCents(kotlin.math.abs(cents))
        return when {
            cents > 0L -> "+$absFormatted"
            cents < 0L -> "-$absFormatted"
            else -> absFormatted
        }
    }

    fun parseDollarsToCents(input: String): Long? {
        val cleaned = input.trim().replace("$", "").replace(",", "")
        if (cleaned.isEmpty()) return null
        val dollars = cleaned.toDoubleOrNull() ?: return null
        if (dollars < 0.0) return null
        return kotlin.math.round(dollars * 100.0).toLong()
    }
}

object DuplicateDetector {
    fun normalizeToken(value: String?): String =
        value.orEmpty()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    fun findMatch(
        castingName: String,
        color: String?,
        variation: String?,
        seriesLine: SeriesLine,
        packagingType: PackagingType,
        existingCars: List<HotWheelsCar>,
    ): HotWheelsCar? {
        val targetCasting = normalizeToken(castingName)
        if (targetCasting.isBlank()) return null
        val targetColor = normalizeToken(color)
        val targetVariation = normalizeToken(variation)

        existingCars.firstOrNull { car ->
            normalizeToken(car.castingName) == targetCasting &&
                car.seriesLineEnum == seriesLine &&
                car.packagingTypeEnum == packagingType &&
                (targetColor.isEmpty() || normalizeToken(car.color) == targetColor) &&
                (targetVariation.isEmpty() || normalizeToken(car.variation) == targetVariation)
        }?.let { return it }

        return existingCars.firstOrNull { car ->
            val existingCasting = normalizeToken(car.castingName)
            val castingMatches = existingCasting == targetCasting ||
                (existingCasting.length >= 6 && targetCasting.length >= 6 &&
                    (existingCasting.contains(targetCasting) || targetCasting.contains(existingCasting)))
            castingMatches &&
                car.seriesLineEnum == seriesLine &&
                car.packagingTypeEnum == packagingType &&
                (targetColor.isEmpty() || normalizeToken(car.color).isEmpty() || normalizeToken(car.color) == targetColor)
        }
    }

    fun computeStats(cars: List<HotWheelsCar>): GarageStats {
        if (cars.isEmpty()) return GarageStats()
        var totalCars = 0L
        var totalValue = 0L
        var verifiedValue = 0L
        var estimatedValue = 0L
        var verifiedCarCount = 0L
        var duplicateCarsCount = 0L
        var looseCount = 0L
        var cardedCount = 0L
        var rareCount = 0L
        var unsortedCount = 0L
        var needsVerificationCount = 0L
        var individualListingCount = 0L
        var individualListingValueCents = 0L
        var bulkLotCount = 0L
        var bulkLotValueCents = 0L
        var totalCostPaidCents = 0L
        var totalSoldRevenueCents = 0L
        var totalRealizedProfitCents = 0L
        var totalSoldUnits = 0L

        for (car in cars) {
            val qty = car.quantity.coerceAtLeast(1L)
            val stackVal = car.totalValueCents
            totalCars += qty
            totalValue += stackVal
            if (car.valueSourceEnum == ValueSource.VERIFIED_COMP) {
                verifiedValue += stackVal
                verifiedCarCount += qty
            } else {
                estimatedValue += stackVal
            }
            if (qty > 1L) duplicateCarsCount += (qty - 1L)
            if (car.packagingTypeEnum == PackagingType.LOOSE) looseCount += qty else cardedCount += qty
            if (car.rareFindWorthResearch) rareCount += qty
            if (car.dispositionEnum == CarDisposition.UNSORTED) unsortedCount += qty
            if (car.needsVerification && !car.baseVerified) needsVerificationCount += qty

            when (car.sellingStrategyEnum) {
                SellingStrategy.INDIVIDUAL_LISTING -> {
                    individualListingCount += qty
                    individualListingValueCents += stackVal
                }
                SellingStrategy.BULK_LOT -> {
                    bulkLotCount += qty
                    bulkLotValueCents += stackVal
                }
                SellingStrategy.HOLD_KEEP -> Unit
            }

            totalCostPaidCents += car.totalCostPaidCents
            totalSoldRevenueCents += car.totalSoldRevenueCents
            totalSoldUnits += (car.soldQuantity ?: 0L).coerceAtLeast(0L)
            car.realizedProfitCents?.let { totalRealizedProfitCents += it }
        }

        return GarageStats(
            totalCars = totalCars,
            uniqueCastings = cars.size,
            totalValueCents = totalValue,
            verifiedValueCents = verifiedValue,
            estimatedValueCents = estimatedValue,
            verifiedCarCount = verifiedCarCount,
            duplicateCarsCount = duplicateCarsCount,
            looseCount = looseCount,
            cardedCount = cardedCount,
            rareCount = rareCount,
            unsortedCount = unsortedCount,
            needsBaseVerificationCount = needsVerificationCount,
            individualListingCount = individualListingCount,
            individualListingValueCents = individualListingValueCents,
            bulkLotCount = bulkLotCount,
            bulkLotValueCents = bulkLotValueCents,
            totalCostPaidCents = totalCostPaidCents,
            totalSoldRevenueCents = totalSoldRevenueCents,
            totalRealizedProfitCents = totalRealizedProfitCents,
            totalSoldUnits = totalSoldUnits,
            topCar = cars.maxByOrNull { it.unitValueCents },
        )
    }
}
