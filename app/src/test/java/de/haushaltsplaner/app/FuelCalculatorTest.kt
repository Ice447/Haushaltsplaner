package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.model.FuelType
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.FuelCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FuelCalculatorTest {

    private fun fuelTx(
        id: Long,
        date: LocalDate,
        amountCents: Long,
        qtyHundredths: Long?,
        odometerKm: Int?,
        isFullTank: Boolean = true,
        isSkipped: Boolean = false,
        fuelType: FuelType = FuelType.SUPER_E10,
        tripTenthsKm: Int? = null,
        missedPrevious: Boolean = false
    ) = TransactionEntity(
        id = id,
        title = "Tanken",
        amountCents = amountCents,
        type = TransactionType.EXPENSE,
        categoryId = 13L,
        dateEpochDay = date.toEpochDay(),
        yearMonth = "%04d-%02d".format(date.year, date.monthValue),
        isSkipped = isSkipped,
        fuelType = fuelType,
        fuelQuantityHundredths = qtyHundredths,
        odometerKm = odometerKm,
        isFullTank = isFullTank,
        tripDistanceTenthsKm = tripTenthsKm,
        missedPreviousRefuel = missedPrevious
    )

    private fun fuelTxDec(
        id: Long,
        day: Int,
        amountCents: Long,
        qtyHundredths: Long?,
        odometerKm: Int?,
        isFullTank: Boolean = true,
        isSkipped: Boolean = false,
        fuelType: FuelType = FuelType.SUPER_E10,
        tripTenthsKm: Int? = null,
        missedPrevious: Boolean = false
    ) = fuelTx(
        id = id,
        date = LocalDate.of(2026, 12, day),
        amountCents = amountCents,
        qtyHundredths = qtyHundredths,
        odometerKm = odometerKm,
        isFullTank = isFullTank,
        isSkipped = isSkipped,
        fuelType = fuelType,
        tripTenthsKm = tripTenthsKm,
        missedPrevious = missedPrevious
    )

    @Test
    fun emptyListReturnsEmptyAnalytics() {
        val result = FuelCalculator.compute(emptyList())
        assertEquals(0, result.entryCount)
        assertNull(result.latestOdometerKm)
        assertNull(result.averageConsumptionPer100Km)
        assertNull(result.averageCostPer100KmCents)
    }

    @Test
    fun singleEntryRecordsOdometerWithoutAverages() {
        val result = FuelCalculator.compute(
            listOf(fuelTxDec(1, 1, 7500, 4200, 100000))
        )
        assertEquals(1, result.entryCount)
        assertEquals(100000, result.latestOdometerKm)
        assertEquals(0, result.totalTrackedKm)
        assertNull(result.averageConsumptionPer100Km)
        assertNull(result.averageCostPer100KmCents)
    }

    @Test
    fun computesExactConsumptionAndCostPer100Km() {
        val txs = listOf(
            fuelTxDec(2, 15, 7000, 4000, 100500), // 40 L over 500 km = 8.0 L/100km, 14.00 EUR/100km
            fuelTxDec(1, 1, 8000, 4500, 100000)   // baseline full tank
        )
        val result = FuelCalculator.compute(txs)
        assertEquals(2, result.entryCount)
        assertEquals(100500, result.latestOdometerKm)
        assertEquals(500, result.totalTrackedKm)
        assertEquals(1, result.intervalPoints.size)
        assertEquals(8.0, result.averageConsumptionPer100Km!!, 0.001)
        assertEquals(1400L, result.averageCostPer100KmCents)
        assertFalse(result.isEstimatedFromPartialRefuels)
        assertEquals(0, result.detectedGapCount)
    }

    @Test
    fun combinesPartialRefuelWithNextFullTank() {
        val txs = listOf(
            fuelTxDec(1, 1, 8000, 4500, 100000, isFullTank = true),
            fuelTxDec(2, 8, 3500, 2000, 100300, isFullTank = false),
            fuelTxDec(3, 15, 5250, 3000, 100800, isFullTank = true),
            fuelTxDec(4, 20, 9999, 5000, 102000, isFullTank = true, isSkipped = true)
        )
        val result = FuelCalculator.compute(txs)
        assertEquals(3, result.entryCount)
        assertEquals(100800, result.latestOdometerKm)
        assertEquals(6.25, result.averageConsumptionPer100Km!!, 0.001)
        assertEquals(1094L, result.averageCostPer100KmCents)
    }

    @Test
    fun computesExactAverageAcrossGapsUsingTripDistance() {
        // Real Tanken.ods entries with odometer gaps
        val txs = listOf(
            fuelTx(1, LocalDate.of(2025, 11, 15), 7551, 4607, 91661, tripTenthsKm = 4638),
            fuelTx(2, LocalDate.of(2025, 12, 18), 5704, 3659, 92492, tripTenthsKm = 3969, missedPrevious = true),
            fuelTx(3, LocalDate.of(2026, 1, 22), 6848, 4128, 93370, tripTenthsKm = 4416, missedPrevious = true),
            fuelTx(4, LocalDate.of(2026, 2, 14), 6378, 3776, 93732, tripTenthsKm = 3620),
            fuelTx(5, LocalDate.of(2026, 2, 24), 6641, 3932, 94181, tripTenthsKm = 4487),
            fuelTx(6, LocalDate.of(2026, 4, 5), 7697, 3516, 96432, tripTenthsKm = 4482, missedPrevious = true),
            fuelTx(7, LocalDate.of(2026, 4, 13), 9071, 4427, 96997, tripTenthsKm = 5652),
            fuelTx(8, LocalDate.of(2026, 6, 16), 7568, 4207, 98614, tripTenthsKm = 4461, missedPrevious = true),
            fuelTx(9, LocalDate.of(2026, 10, 1), 8713, 4273, 102547, tripTenthsKm = 4509, missedPrevious = true),
            fuelTx(10, LocalDate.of(2026, 10, 19), 9488, 4586, 103085, fuelType = FuelType.SUPER_E5, tripTenthsKm = 5382),
            fuelTx(11, LocalDate.of(2026, 11, 4), 5768, 2900, 103363, fuelType = FuelType.SUPER_E5, tripTenthsKm = 2776),
            fuelTx(12, LocalDate.of(2026, 11, 18), 6815, 3726, 103788, fuelType = FuelType.SUPER_E5, tripTenthsKm = 4249),
            fuelTx(13, LocalDate.of(2026, 12, 2), 8513, 4706, 104309, fuelType = FuelType.SUPER_E5, tripTenthsKm = 5214),
            fuelTx(14, LocalDate.of(2026, 12, 21), 8500, 4673, 104886, tripTenthsKm = 5773)
        )
        val result = FuelCalculator.compute(txs)
        assertEquals(14, result.intervalPoints.size)
        // Weighted total: 571.16 L / 6362.8 km * 100 = 8.9766 L/100km
        // Cost: 1052.55 EUR / 6362.8 km * 100 = 16.5422 EUR/100km
        assertEquals(8.98, result.averageConsumptionPer100Km!!, 0.01)
        assertEquals(1654L, result.averageCostPer100KmCents)
        assertFalse(result.isEstimatedFromPartialRefuels)
    }

    @Test
    fun automaticallyDetectsHugeGapAndSingleMissedRefuelWithoutFlag() {
        val txs = listOf(
            fuelTx(1, LocalDate.of(2026, 1, 1), 8000, 4500, 100000),
            fuelTx(2, LocalDate.of(2026, 1, 15), 8000, 4500, 100500),  // 9.0 L/100km
            fuelTx(3, LocalDate.of(2026, 2, 1), 8000, 4500, 101000),   // 9.0 L/100km
            fuelTx(4, LocalDate.of(2026, 3, 1), 8000, 4500, 102000),   // 4.5 L/100km (1 missed fill-up -> outlier!)
            fuelTx(5, LocalDate.of(2026, 6, 1), 8000, 4500, 106000),   // 1.12 L/100km (huge gap -> implausible!)
            fuelTx(6, LocalDate.of(2026, 6, 15), 8000, 4500, 106500)   // 9.0 L/100km
        )
        val result = FuelCalculator.compute(txs)
        assertEquals(3, result.intervalPoints.size)
        assertEquals(2, result.detectedGapCount)
        assertEquals(9.0, result.averageConsumptionPer100Km!!, 0.001)
        assertEquals(1600L, result.averageCostPer100KmCents)
    }

    @Test
    fun explicitMissedPreviousDiscardsPendingPartialChain() {
        val txs = listOf(
            fuelTxDec(1, 1, 8000, 4500, 100000, isFullTank = true),
            fuelTxDec(2, 5, 3000, 1700, 100200, isFullTank = false),
            fuelTxDec(3, 10, 7500, 4200, 101200, isFullTank = true, missedPrevious = true),
            fuelTxDec(4, 20, 7200, 4000, 101700, isFullTank = true) // 8.0 L/100km
        )
        val result = FuelCalculator.compute(txs)
        assertEquals(1, result.intervalPoints.size)
        assertEquals(1, result.detectedGapCount)
        assertEquals(8.0, result.averageConsumptionPer100Km!!, 0.001)
    }

    @Test
    fun estimatesFromPartialRefuelsOnlyAndIgnoresGaps() {
        val txs = listOf(
            fuelTx(1, LocalDate.of(2026, 1, 1), 5400, 3000, 100000, isFullTank = false),
            fuelTx(2, LocalDate.of(2026, 1, 10), 5400, 3000, 100375, isFullTank = false), // 30 L / 375 km = 8.0 L/100km
            fuelTx(3, LocalDate.of(2026, 3, 1), 5400, 3000, 103000, isFullTank = false),  // gap!
            fuelTx(4, LocalDate.of(2026, 3, 10), 5400, 3000, 103375, isFullTank = false)  // 30 L / 375 km = 8.0 L/100km
        )
        val result = FuelCalculator.compute(txs)
        assertTrue(result.isEstimatedFromPartialRefuels)
        assertEquals(2, result.intervalPoints.size)
        assertEquals(1, result.detectedGapCount)
        assertEquals(8.0, result.averageConsumptionPer100Km!!, 0.001)
        assertEquals(1440L, result.averageCostPer100KmCents)
    }

    @Test
    fun parsesGermanAndStandardDecimalQuantitiesAndTrips() {
        assertEquals(4250L, FuelCalculator.parseDecimalToHundredths("42,5"))
        assertEquals(4255L, FuelCalculator.parseDecimalToHundredths("42.55"))
        assertEquals(3800L, FuelCalculator.parseDecimalToHundredths("38 L"))
        assertNull(FuelCalculator.parseDecimalToHundredths("0"))
        assertNull(FuelCalculator.parseDecimalToHundredths("abc"))

        assertEquals(4482, FuelCalculator.parseTripKmToTenths("448,2"))
        assertEquals(3620, FuelCalculator.parseTripKmToTenths("362 km"))
        assertEquals("448,2 km", FuelCalculator.formatTripKmTenths(4482))
        assertEquals("362 km", FuelCalculator.formatTripKmTenths(3620))
        assertNull(FuelCalculator.parseTripKmToTenths("0"))
    }
}
