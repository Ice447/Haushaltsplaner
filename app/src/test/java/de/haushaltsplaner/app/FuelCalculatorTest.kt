package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.model.FuelType
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.FuelCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class FuelCalculatorTest {

    private fun fuelTx(
        id: Long,
        day: Int,
        amountCents: Long,
        qtyHundredths: Long?,
        odometerKm: Int?,
        isFullTank: Boolean = true,
        isSkipped: Boolean = false,
        fuelType: FuelType = FuelType.SUPER_E10
    ) = TransactionEntity(
        id = id,
        title = "Tanken",
        amountCents = amountCents,
        type = TransactionType.EXPENSE,
        categoryId = 1L,
        dateEpochDay = LocalDate.of(2026, 12, day).toEpochDay(),
        yearMonth = "2026-12",
        isSkipped = isSkipped,
        fuelType = fuelType,
        fuelQuantityHundredths = qtyHundredths,
        odometerKm = odometerKm,
        isFullTank = isFullTank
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
            listOf(fuelTx(1, 1, 7500, 4200, 100000))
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
            fuelTx(2, 15, 7000, 4000, 100500), // 40 L over 500 km = 8.0 L/100km, 70 EUR / 500 km = 14.00 EUR/100km
            fuelTx(1, 1, 8000, 4500, 100000)   // baseline full tank
        )
        val result = FuelCalculator.compute(txs)
        assertEquals(2, result.entryCount)
        assertEquals(100500, result.latestOdometerKm)
        assertEquals(500, result.totalTrackedKm)
        assertEquals(1, result.intervalPoints.size)
        assertEquals(8.0, result.averageConsumptionPer100Km!!, 0.001)
        assertEquals(1400L, result.averageCostPer100KmCents)
    }

    @Test
    fun combinesPartialRefuelWithNextFullTank() {
        val txs = listOf(
            fuelTx(1, 1, 8000, 4500, 100000, isFullTank = true),
            fuelTx(2, 8, 3500, 2000, 100300, isFullTank = false),
            fuelTx(3, 15, 5250, 3000, 100800, isFullTank = true),
            fuelTx(4, 20, 9999, 5000, 102000, isFullTank = true, isSkipped = true)
        )
        val result = FuelCalculator.compute(txs)
        assertEquals(3, result.entryCount)
        assertEquals(100800, result.latestOdometerKm)
        // Total between full tanks: 50 L, 87.50 EUR over 800 km
        assertEquals(6.25, result.averageConsumptionPer100Km!!, 0.001)
        assertEquals(1094L, result.averageCostPer100KmCents)
    }

    @Test
    fun parsesGermanAndStandardDecimalQuantities() {
        assertEquals(4250L, FuelCalculator.parseDecimalToHundredths("42,5"))
        assertEquals(4255L, FuelCalculator.parseDecimalToHundredths("42.55"))
        assertEquals(3800L, FuelCalculator.parseDecimalToHundredths("38 L"))
        assertNull(FuelCalculator.parseDecimalToHundredths("0"))
        assertNull(FuelCalculator.parseDecimalToHundredths("abc"))
    }
}
