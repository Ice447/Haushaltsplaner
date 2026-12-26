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
        tripTenthsKm: Int?,
        isFullTank: Boolean = true,
        isSkipped: Boolean = false,
        fuelType: FuelType = FuelType.SUPER_E10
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
        isFullTank = isFullTank,
        tripDistanceTenthsKm = tripTenthsKm
    )

    @Test
    fun emptyListReturnsEmptyAnalytics() {
        val result = FuelCalculator.compute(emptyList())
        assertEquals(0, result.entryCount)
        assertEquals(0, result.totalTrackedKm)
        assertNull(result.averageTripKm)
        assertNull(result.averageConsumptionPer100Km)
        assertNull(result.averageCostPer100KmCents)
    }

    @Test
    fun singleFullTankWithTripKmComputesExactValuesImmediately() {
        val result = FuelCalculator.compute(
            listOf(fuelTx(1, LocalDate.of(2026, 12, 1), 7000, 4000, 5000)) // 40 L / 500 km = 8.0 L/100km, 14.00 €/100km
        )
        assertEquals(1, result.entryCount)
        assertEquals(500, result.totalTrackedKm)
        assertEquals(500, result.averageTripKm)
        assertEquals(1, result.intervalPoints.size)
        assertEquals(8.0, result.averageConsumptionPer100Km!!, 0.001)
        assertEquals(1400L, result.averageCostPer100KmCents)
        assertFalse(result.isEstimatedFromPartialRefuels)
    }

    @Test
    fun combinesPartialRefuelWithNextFullTank() {
        val txs = listOf(
            fuelTx(1, LocalDate.of(2026, 12, 1), 3500, 2000, 3000, isFullTank = false),
            fuelTx(2, LocalDate.of(2026, 12, 10), 5250, 3000, 5000, isFullTank = true),
            fuelTx(3, LocalDate.of(2026, 12, 20), 9999, 5000, 4000, isFullTank = true, isSkipped = true)
        )
        val result = FuelCalculator.compute(txs)
        assertEquals(2, result.entryCount)
        assertEquals(800, result.totalTrackedKm)
        assertEquals(1, result.intervalPoints.size)
        // Combined: 50 L, 87.50 EUR over 800 km
        assertEquals(6.25, result.averageConsumptionPer100Km!!, 0.001)
        assertEquals(1094L, result.averageCostPer100KmCents)
        assertFalse(result.isEstimatedFromPartialRefuels)
    }

    @Test
    fun computesExactAverageAcrossAllRealEntriesWithoutAnyGapFlags() {
        val txs = listOf(
            fuelTx(1, LocalDate.of(2025, 11, 15), 7551, 4607, 4638),
            fuelTx(2, LocalDate.of(2025, 12, 18), 5704, 3659, 3969),
            fuelTx(3, LocalDate.of(2026, 1, 22), 6848, 4128, 4416),
            fuelTx(4, LocalDate.of(2026, 2, 14), 6378, 3776, 3620),
            fuelTx(5, LocalDate.of(2026, 2, 24), 6641, 3932, 4487),
            fuelTx(6, LocalDate.of(2026, 4, 5), 7697, 3516, 4482),
            fuelTx(7, LocalDate.of(2026, 4, 13), 9071, 4427, 5652),
            fuelTx(8, LocalDate.of(2026, 6, 16), 7568, 4207, 4461),
            fuelTx(9, LocalDate.of(2026, 10, 1), 8713, 4273, 4509),
            fuelTx(10, LocalDate.of(2026, 10, 19), 9488, 4586, 5382, fuelType = FuelType.SUPER_E5),
            fuelTx(11, LocalDate.of(2026, 11, 4), 5768, 2900, 2776, fuelType = FuelType.SUPER_E5),
            fuelTx(12, LocalDate.of(2026, 11, 18), 6815, 3726, 4249, fuelType = FuelType.SUPER_E5),
            fuelTx(13, LocalDate.of(2026, 12, 2), 8513, 4706, 5214, fuelType = FuelType.SUPER_E5),
            fuelTx(14, LocalDate.of(2026, 12, 21), 8500, 4673, 5773)
        )
        val result = FuelCalculator.compute(txs)
        assertEquals(14, result.tripPoints.size)
        assertEquals(14, result.intervalPoints.size)
        assertEquals(6363, result.totalTrackedKm)
        assertEquals(454, result.averageTripKm)
        assertEquals(8.98, result.averageConsumptionPer100Km!!, 0.01)
        assertEquals(1654L, result.averageCostPer100KmCents)
        assertFalse(result.isEstimatedFromPartialRefuels)
    }

    @Test
    fun estimatesFromPartialRefuelsOnly() {
        val txs = listOf(
            fuelTx(1, LocalDate.of(2026, 1, 1), 5400, 3000, 3750, isFullTank = false),
            fuelTx(2, LocalDate.of(2026, 1, 15), 5400, 3000, 3750, isFullTank = false)
        )
        val result = FuelCalculator.compute(txs)
        assertTrue(result.isEstimatedFromPartialRefuels)
        assertEquals(2, result.intervalPoints.size)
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
