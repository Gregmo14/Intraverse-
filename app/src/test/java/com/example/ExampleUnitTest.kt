package com.example

import com.example.data.model.CarDisposition
import com.example.data.model.CurrencyFormatter
import com.example.data.model.SellingStrategy
import com.example.data.model.SeriesLine
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun sellingStrategyRecommendationSeparatesRareSinglesFromBulkBundles() {
        assertEquals(
            SellingStrategy.HOLD_KEEP,
            SellingStrategy.recommendedFor(SeriesLine.SUPER_TREASURE_HUNT, 5000L, CarDisposition.KEEP),
        )
        assertEquals(
            SellingStrategy.INDIVIDUAL_LISTING,
            SellingStrategy.recommendedFor(SeriesLine.MAINLINE, 1200L, CarDisposition.SELL),
        )
        assertEquals(
            SellingStrategy.INDIVIDUAL_LISTING,
            SellingStrategy.recommendedFor(SeriesLine.TREASURE_HUNT, 400L, CarDisposition.SELL),
        )
        assertEquals(
            SellingStrategy.BULK_LOT,
            SellingStrategy.recommendedFor(SeriesLine.MAINLINE, 150L, CarDisposition.SELL),
        )
    }

    @Test
    fun currencyFormatterParsesAndFormatsUsd() {
        assertEquals(1250L, CurrencyFormatter.parseDollarsToCents("$12.50"))
        assertEquals("$12.50", CurrencyFormatter.formatCents(1250L))
        assertEquals("+$5.00", CurrencyFormatter.formatSignedCents(500L))
        assertEquals("-$2.50", CurrencyFormatter.formatSignedCents(-250L))
    }
}
