package de.haushaltsplaner.app.domain

import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.model.FuelType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class TripDistancePoint(
    val dateEpochDay: Long,
    val tripKm: Double,
    val quantityLiters: Double?,
    val consumptionPer100Km: Double?,
    val fuelType: FuelType?
)

data class FuelIntervalPoint(
    val dateEpochDay: Long,
    val distanceKm: Double,
    val consumptionPer100Km: Double,
    val costPer100KmCents: Long,
    val pricePerUnitCents: Long?,
    val unit: String
)

data class FuelAnalytics(
    val entryCount: Int = 0,
    val totalTrackedKm: Int = 0,
    val averageTripKm: Int? = null,
    val totalFuelQuantity: Double = 0.0,
    val totalFuelCostCents: Long = 0L,
    val averageConsumptionPer100Km: Double? = null,
    val averageCostPer100KmCents: Long? = null,
    val averagePricePerUnitCents: Long? = null,
    val primaryUnit: String = "L",
    val tripPoints: List<TripDistancePoint> = emptyList(),
    val intervalPoints: List<FuelIntervalPoint> = emptyList(),
    val isEstimatedFromPartialRefuels: Boolean = false
)

/**
 * Computes trip-based fuel analytics from integer-scaled quantities (hundredths) and trip distances (tenths of km).
 * Each full tank produces an exact interval directly, so unlogged fill-ups in between do not skew averages.
 */
object FuelCalculator {
    // NumberFormat is not thread-safe; keep one instance per thread.
    private val germanIntFormat: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
        NumberFormat.getIntegerInstance(Locale.GERMANY)
    }

    private fun formatInt(value: Int): String =
        (germanIntFormat.get() ?: NumberFormat.getIntegerInstance(Locale.GERMANY)).format(value)

    fun parseDecimalToHundredths(raw: String): Long? {
        val cleaned = raw
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace("L", "", ignoreCase = true)
            .replace("kWh", "", ignoreCase = true)
            .replace("kg", "", ignoreCase = true)
            .trim()
        if (cleaned.isEmpty()) return null
        val normalized = normalizeDecimalString(cleaned)
        val value = normalized.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value <= 0.0) return null
        val hundredths = (value * 100.0).roundToLong()
        return if (hundredths > 0L) hundredths else null
    }

    fun parseTripKmToTenths(raw: String): Int? {
        val cleaned = raw
            .replace(" ", "")
            .replace("\u00A0", "")
            .replace("km", "", ignoreCase = true)
            .trim()
        if (cleaned.isEmpty()) return null
        val normalized = normalizeDecimalString(cleaned)
        val value = normalized.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value <= 0.0 || value > 99_999.0) return null
        val tenths = (value * 10.0).roundToInt()
        return if (tenths > 0) tenths else null
    }

    private fun normalizeDecimalString(cleaned: String): String = when {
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

    fun formatTripKmTenths(tenths: Int): String {
        val whole = tenths / 10
        val frac = tenths % 10
        return if (frac == 0) "${formatInt(whole)} km"
        else "${formatInt(whole)},$frac km"
    }

    fun formatTripInputTenths(tenths: Int): String {
        val whole = tenths / 10
        val frac = tenths % 10
        return if (frac == 0) "$whole" else "$whole,$frac"
    }

    fun formatConsumption(value: Double, unit: String = "L"): String {
        val rounded = String.format(Locale.GERMANY, "%.2f", value)
        return "$rounded $unit/100 km"
    }

    fun formatKm(km: Int): String = "${formatInt(km)} km"

    fun compute(transactions: List<TransactionEntity>): FuelAnalytics {
        val fuelEntries = transactions
            .filter { tx ->
                !tx.isSkipped && (
                    tx.fuelQuantityHundredths != null ||
                        tx.tripDistanceTenthsKm != null ||
                        tx.fuelType != null
                    )
            }
            .sortedWith(compareBy<TransactionEntity>({ it.dateEpochDay }, { it.id }))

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

        val tripPoints = fuelEntries
            .filter { it.tripDistanceTenthsKm != null && it.tripDistanceTenthsKm > 0 }
            .map { entry ->
                val tripKm = entry.tripDistanceTenthsKm!! / 10.0
                val qty = entry.fuelQuantityHundredths?.let { it / 100.0 }?.takeIf { it > 0.0 }
                val cons = if (qty != null && tripKm > 0.0) (qty / tripKm) * 100.0 else null
                TripDistancePoint(
                    dateEpochDay = entry.dateEpochDay,
                    tripKm = tripKm,
                    quantityLiters = qty,
                    consumptionPer100Km = cons,
                    fuelType = entry.fuelType
                )
            }

        val totalTripKmExact = tripPoints.sumOf { it.tripKm }
        val totalTrackedKm = totalTripKmExact.roundToInt()
        val averageTripKm = if (tripPoints.isNotEmpty()) {
            (totalTripKmExact / tripPoints.size.toDouble()).roundToInt()
        } else {
            null
        }

        // Exact full-tank pass (combines preceding partial refuels cleanly)
        val intervalPoints = mutableListOf<FuelIntervalPoint>()
        var totalIntervalKm = 0.0
        var totalIntervalQty = 0.0
        var totalIntervalCost = 0L

        var pendingPartialQty = 0.0
        var pendingPartialCost = 0L
        var pendingPartialTripKm = 0.0
        var pendingChainValid = true

        for (entry in fuelEntries) {
            val qty = entry.fuelQuantityHundredths?.let { it / 100.0 }?.takeIf { it > 0.0 }
            val tripKm = entry.tripDistanceTenthsKm?.let { it / 10.0 }?.takeIf { it > 0.0 }
            val unitPrice = if (qty != null) (entry.amountCents.toDouble() / qty).roundToLong() else null

            if (!entry.isFullTank) {
                if (qty != null && tripKm != null) {
                    pendingPartialQty += qty
                    pendingPartialCost += entry.amountCents
                    pendingPartialTripKm += tripKm
                } else {
                    pendingChainValid = false
                }
                continue
            }

            // Full tank
            if (qty != null && tripKm != null && pendingChainValid) {
                val combinedQty = pendingPartialQty + qty
                val combinedCost = pendingPartialCost + entry.amountCents
                val combinedDist = pendingPartialTripKm + tripKm
                val consumption = (combinedQty / combinedDist) * 100.0
                val costPer100 = ((combinedCost.toDouble() / combinedDist) * 100.0).roundToLong()

                intervalPoints.add(
                    FuelIntervalPoint(
                        dateEpochDay = entry.dateEpochDay,
                        distanceKm = combinedDist,
                        consumptionPer100Km = consumption,
                        costPer100KmCents = costPer100,
                        pricePerUnitCents = unitPrice,
                        unit = entry.fuelType?.unit ?: primaryUnit
                    )
                )
                totalIntervalKm += combinedDist
                totalIntervalQty += combinedQty
                totalIntervalCost += combinedCost
            }

            pendingPartialQty = 0.0
            pendingPartialCost = 0L
            pendingPartialTripKm = 0.0
            pendingChainValid = true
        }

        // Partial-only fallback if no full-tank intervals exist yet
        var isEstimatedFromPartials = false
        if (intervalPoints.isEmpty()) {
            val validPartials = fuelEntries.filter {
                !it.isFullTank &&
                    it.fuelQuantityHundredths != null && it.fuelQuantityHundredths > 0L &&
                    it.tripDistanceTenthsKm != null && it.tripDistanceTenthsKm > 0
            }
            if (validPartials.isNotEmpty()) {
                isEstimatedFromPartials = true
                for (entry in validPartials) {
                    val qty = entry.fuelQuantityHundredths!! / 100.0
                    val dist = entry.tripDistanceTenthsKm!! / 10.0
                    intervalPoints.add(
                        FuelIntervalPoint(
                            dateEpochDay = entry.dateEpochDay,
                            distanceKm = dist,
                            consumptionPer100Km = (qty / dist) * 100.0,
                            costPer100KmCents = ((entry.amountCents.toDouble() / dist) * 100.0).roundToLong(),
                            pricePerUnitCents = (entry.amountCents.toDouble() / qty).roundToLong(),
                            unit = entry.fuelType?.unit ?: primaryUnit
                        )
                    )
                    totalIntervalKm += dist
                    totalIntervalQty += qty
                    totalIntervalCost += entry.amountCents
                }
            }
        }

        val avgConsumption = if (totalIntervalKm > 0.0) {
            (totalIntervalQty / totalIntervalKm) * 100.0
        } else null

        val avgCostPer100 = if (totalIntervalKm > 0.0) {
            ((totalIntervalCost.toDouble() / totalIntervalKm) * 100.0).roundToLong()
        } else null

        return FuelAnalytics(
            entryCount = fuelEntries.size,
            totalTrackedKm = totalTrackedKm,
            averageTripKm = averageTripKm,
            totalFuelQuantity = totalQty,
            totalFuelCostCents = totalCost,
            averageConsumptionPer100Km = avgConsumption,
            averageCostPer100KmCents = avgCostPer100,
            averagePricePerUnitCents = avgPricePerUnit,
            primaryUnit = primaryUnit,
            tripPoints = tripPoints,
            intervalPoints = intervalPoints,
            isEstimatedFromPartialRefuels = isEstimatedFromPartials
        )
    }
}
