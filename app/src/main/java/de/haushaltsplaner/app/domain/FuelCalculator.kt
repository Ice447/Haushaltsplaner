package de.haushaltsplaner.app.domain

import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.model.FuelType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

data class OdometerPoint(
    val dateEpochDay: Long,
    val odometerKm: Int,
    val fuelType: FuelType?
)

data class FuelIntervalPoint(
    val dateEpochDay: Long,
    val odometerKm: Int,
    val distanceKm: Int,
    val consumptionPer100Km: Double,
    val costPer100KmCents: Long,
    val pricePerUnitCents: Long?,
    val unit: String
)

data class FuelAnalytics(
    val entryCount: Int = 0,
    val latestOdometerKm: Int? = null,
    val totalTrackedKm: Int = 0,
    val totalFuelQuantity: Double = 0.0,
    val totalFuelCostCents: Long = 0L,
    val averageConsumptionPer100Km: Double? = null,
    val averageCostPer100KmCents: Long? = null,
    val averagePricePerUnitCents: Long? = null,
    val primaryUnit: String = "L",
    val odometerPoints: List<OdometerPoint> = emptyList(),
    val intervalPoints: List<FuelIntervalPoint> = emptyList()
)

object FuelCalculator {
    private val germanIntFormat: NumberFormat = NumberFormat.getIntegerInstance(Locale.GERMANY)

    fun parseDecimalToHundredths(raw: String): Long? {
        val cleaned = raw
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace("L", "", ignoreCase = true)
            .replace("kWh", "", ignoreCase = true)
            .replace("kg", "", ignoreCase = true)
            .trim()
        if (cleaned.isEmpty()) return null
        val normalized = when {
            cleaned.contains(',') && cleaned.contains('.') -> {
                val lastComma = cleaned.lastIndexOf(',')
                val lastDot = cleaned.lastIndexOf('.')
                if (lastComma > lastDot) {
                    cleaned.replace(".", "").replace(',', '.')
                } else {
                    cleaned.replace(",", "")
                }
            }
            cleaned.contains(',') -> cleaned.replace(',', '.')
            else -> cleaned
        }
        val value = normalized.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value <= 0.0) return null
        val hundredths = (value * 100.0).roundToLong()
        return if (hundredths > 0L) hundredths else null
    }

    fun formatQuantityHundredths(hundredths: Long, unit: String): String {
        val whole = hundredths / 100
        val frac = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
        val number = if (frac.isEmpty()) "$whole" else "$whole,$frac"
        return "$number $unit"
    }

    fun formatInputHundredths(hundredths: Long): String {
        val whole = hundredths / 100
        val frac = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
        return if (frac.isEmpty()) "$whole" else "$whole,$frac"
    }

    fun formatConsumption(value: Double, unit: String = "L"): String {
        val rounded = String.format(Locale.GERMANY, "%.2f", value)
        return "$rounded $unit/100 km"
    }

    fun formatKm(km: Int): String = "${germanIntFormat.format(km)} km"

    fun compute(transactions: List<TransactionEntity>): FuelAnalytics {
        val fuelEntries = transactions
            .filter { tx ->
                !tx.isSkipped && (
                    tx.fuelQuantityHundredths != null ||
                        tx.odometerKm != null ||
                        tx.fuelType != null
                    )
            }
            .sortedWith(compareBy<TransactionEntity>({ it.dateEpochDay }, { it.odometerKm ?: Int.MAX_VALUE }, { it.id }))

        if (fuelEntries.isEmpty()) return FuelAnalytics()

        val totalQty = fuelEntries.sumOf { (it.fuelQuantityHundredths ?: 0L) / 100.0 }
        val totalCost = fuelEntries.sumOf { it.amountCents }
        val avgPricePerUnit = if (totalQty > 0.0) {
            (totalCost.toDouble() / totalQty).roundToLong()
        } else {
            null
        }

        val primaryUnit = fuelEntries
            .mapNotNull { it.fuelType?.unit }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: "L"

        val odometerEntries = fuelEntries
            .filter { it.odometerKm != null }
            .sortedWith(compareBy<TransactionEntity>({ it.odometerKm!! }, { it.dateEpochDay }, { it.id }))

        val odometerPoints = fuelEntries
            .filter { it.odometerKm != null }
            .sortedWith(compareBy<TransactionEntity>({ it.dateEpochDay }, { it.odometerKm!! }, { it.id }))
            .map { OdometerPoint(it.dateEpochDay, it.odometerKm!!, it.fuelType) }

        val latestOdometer = odometerEntries.lastOrNull()?.odometerKm
        val totalTrackedKm = if (odometerEntries.size >= 2) {
            (odometerEntries.last().odometerKm!! - odometerEntries.first().odometerKm!!).coerceAtLeast(0)
        } else {
            0
        }

        // Compute interval consumption & cost/100km between full tanks
        val intervalPoints = mutableListOf<FuelIntervalPoint>()
        var totalIntervalKm = 0L
        var totalIntervalQty = 0.0
        var totalIntervalCost = 0L

        if (odometerEntries.size >= 2) {
            val firstFullIndex = odometerEntries.indexOfFirst { it.isFullTank }
            val startIdx = if (firstFullIndex >= 0) firstFullIndex else 0
            var baselineOdometer = odometerEntries[startIdx].odometerKm!!
            var accQty = 0.0
            var accCost = 0L

            for (i in (startIdx + 1) until odometerEntries.size) {
                val entry = odometerEntries[i]
                val entryQty = (entry.fuelQuantityHundredths ?: 0L) / 100.0
                accQty += entryQty
                accCost += entry.amountCents

                if (entry.isFullTank) {
                    val dist = entry.odometerKm!! - baselineOdometer
                    if (dist > 0 && accQty > 0.0) {
                        val consumption = (accQty / dist.toDouble()) * 100.0
                        val costPer100 = ((accCost.toDouble() / dist.toDouble()) * 100.0).roundToLong()
                        val unitPrice = if (entryQty > 0.0) {
                            (entry.amountCents.toDouble() / entryQty).roundToLong()
                        } else null

                        intervalPoints.add(
                            FuelIntervalPoint(
                                dateEpochDay = entry.dateEpochDay,
                                odometerKm = entry.odometerKm,
                                distanceKm = dist,
                                consumptionPer100Km = consumption,
                                costPer100KmCents = costPer100,
                                pricePerUnitCents = unitPrice,
                                unit = entry.fuelType?.unit ?: primaryUnit
                            )
                        )
                        totalIntervalKm += dist
                        totalIntervalQty += accQty
                        totalIntervalCost += accCost
                    }
                    baselineOdometer = entry.odometerKm
                    accQty = 0.0
                    accCost = 0L
                }
            }
        }

        val avgConsumption = if (totalIntervalKm > 0L) {
            (totalIntervalQty / totalIntervalKm.toDouble()) * 100.0
        } else null

        val avgCostPer100 = if (totalIntervalKm > 0L) {
            ((totalIntervalCost.toDouble() / totalIntervalKm.toDouble()) * 100.0).roundToLong()
        } else null

        return FuelAnalytics(
            entryCount = fuelEntries.size,
            latestOdometerKm = latestOdometer,
            totalTrackedKm = totalTrackedKm,
            totalFuelQuantity = totalQty,
            totalFuelCostCents = totalCost,
            averageConsumptionPer100Km = avgConsumption,
            averageCostPer100KmCents = avgCostPer100,
            averagePricePerUnitCents = avgPricePerUnit,
            primaryUnit = primaryUnit,
            odometerPoints = odometerPoints,
            intervalPoints = intervalPoints
        )
    }
}
