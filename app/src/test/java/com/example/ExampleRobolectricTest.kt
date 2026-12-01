package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CarDisposition
import com.example.data.model.CurrencyFormatter
import com.example.data.model.DuplicateDetector
import com.example.data.model.HotWheelsCar
import com.example.data.model.PackagingType
import com.example.data.model.SellingStrategy
import com.example.data.model.SeriesLine
import com.example.data.model.ValueSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Diecast Vault`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Diecast Vault", appName)
    }

    @Test
    fun `duplicate detector matches existing loose casting by name color and packaging`() {
        val existing = listOf(
            HotWheelsCar(
                id = "car_1",
                userId = "u1",
                castingName = "'71 Datsun 510",
                color = "Spectraflame Blue",
                seriesLine = SeriesLine.MAINLINE.name,
                packagingType = PackagingType.LOOSE.name,
                quantity = 3L,
                unitValueCents = 450L,
            )
        )

        val match = DuplicateDetector.findMatch(
            castingName = "71 Datsun 510",
            color = "spectraflame blue",
            variation = null,
            seriesLine = SeriesLine.MAINLINE,
            packagingType = PackagingType.LOOSE,
            existingCars = existing,
        )
        assertNotNull(match)
        assertEquals("car_1", match?.id)

        val cardedNoMatch = DuplicateDetector.findMatch(
            castingName = "71 Datsun 510",
            color = "spectraflame blue",
            variation = null,
            seriesLine = SeriesLine.MAINLINE,
            packagingType = PackagingType.CARDED,
            existingCars = existing,
        )
        assertNull(cardedNoMatch)
    }

    @Test
    fun `garage stats splits verified comps vs estimates, duplicates, selling strategy, and net profit`() {
        val cars = listOf(
            HotWheelsCar(
                id = "c1",
                castingName = "Nissan Skyline GT-R (BNR34)",
                seriesLine = SeriesLine.SUPER_TREASURE_HUNT.name,
                packagingType = PackagingType.LOOSE.name,
                disposition = CarDisposition.SELL.name,
                sellingStrategy = SellingStrategy.INDIVIDUAL_LISTING.name,
                quantity = 2L,
                unitValueCents = 6500L,
                costPaidCents = 125L,
                soldPriceCents = 6000L,
                soldQuantity = 1L,
                valueSource = ValueSource.VERIFIED_COMP.name,
            ),
            HotWheelsCar(
                id = "c2",
                castingName = "Twin Mill",
                seriesLine = SeriesLine.MAINLINE.name,
                packagingType = PackagingType.LOOSE.name,
                disposition = CarDisposition.SELL.name,
                sellingStrategy = SellingStrategy.BULK_LOT.name,
                quantity = 4L,
                unitValueCents = 125L,
                valueSource = ValueSource.ESTIMATED.name,
            ),
            HotWheelsCar(
                id = "c3",
                castingName = "Porsche 911 GT3 RS",
                seriesLine = SeriesLine.PREMIUM.name,
                packagingType = PackagingType.CARDED.name,
                disposition = CarDisposition.KEEP.name,
                sellingStrategy = SellingStrategy.HOLD_KEEP.name,
                quantity = 1L,
                unitValueCents = 1000L,
                needsVerification = true,
                baseVerified = false,
                valueSource = ValueSource.ESTIMATED.name,
            ),
        )

        val stats = DuplicateDetector.computeStats(cars)
        assertEquals(7L, stats.totalCars)
        assertEquals(3, stats.uniqueCastings)
        assertEquals(4L, stats.duplicateCarsCount) // (2-1) + (4-1)
        assertEquals(6L, stats.looseCount)
        assertEquals(1L, stats.cardedCount)
        assertEquals(13000L, stats.verifiedValueCents)
        assertEquals(1500L, stats.estimatedValueCents)
        assertEquals(14500L, stats.totalValueCents)
        assertEquals(2L, stats.individualListingCount)
        assertEquals(4L, stats.bulkLotCount)
        assertEquals(5875L, stats.totalRealizedProfitCents)
        assertEquals(1L, stats.needsBaseVerificationCount)
    }
}
