package de.haushaltsplaner.app.domain

import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.model.FuelType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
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
    val intervalPoints: List<FuelIntervalPoint> = emptyList(),
    val detectedGapCount: Int = 0,
    val isEstimatedFromPartialRefuels: Boolean = false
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
        return if (frac == 0) "${germanIntFormat.format(whole)} km"
        else "${germanIntFormat.format(whole)},$frac km"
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

    fun formatKm(km: Int): String = "${germanIntFormat.format(km)} km"

    fun plausibleConsumptionRange(fuelType: FuelType?): ClosedFloatingPointRange<Double> =
        when (fuelType) {
            FuelType.ELECTRIC -> 7.0..45.0
            FuelType.CNG -> 2.0..15.0
            FuelType.LPG -> 4.0..30.0
            else -> 2.5..30.0
        }

    private data class IntervalCandidate(
        val dateEpochDay: Long,
        val odometerKm: Int,
        val distanceKm: Double,
        val totalQty: Double,
        val totalCostCents: Long,
        val consumptionPer100Km: Double,
        val pricePerUnitCents: Long?,
        val unit: String,
        val fromTrip: Boolean
    ) {
        fun toPoint(): FuelIntervalPoint = FuelIntervalPoint(
            dateEpochDay = dateEpochDay,
            odometerKm = odometerKm,
            distanceKm = distanceKm.roundToInt(),
            consumptionPer100Km = consumptionPer100Km,
            costPer100KmCents = ((totalCostCents.toDouble() / distanceKm) * 100.0).roundToLong(),
            pricePerUnitCents = pricePerUnitCents,
            unit = unit
        )
    }

    fun compute(transactions: List<TransactionEntity>): FuelAnalytics {
        val fuelEntries = transactions
            .filter { tx ->
                !tx.isSkipped && (
                    tx.fuelQuantityHundredths != null ||
                        tx.odometerKm != null ||
                        tx.fuelType != null ||
                        tx.tripDistanceTenthsKm != null
                    )
            }
            .sortedWith(
                compareBy<TransactionEntity>(
                    { it.dateEpochDay },
                    { it.odometerKm ?: Int.MAX_VALUE },
                    { it.id }
                )
            )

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

        val odometerPoints = odometerEntries
            .sortedWith(compareBy<TransactionEntity>({ it.dateEpochDay }, { it.odometerKm!! }, { it.id }))
            .map { OdometerPoint(it.dateEpochDay, it.odometerKm!!, it.fuelType) }

        val latestOdometer = odometerEntries.lastOrNull()?.odometerKm
        val totalTrackedKm = if (odometerEntries.size >= 2) {
            (odometerEntries.last().odometerKm!! - odometerEntries.first().odometerKm!!).coerceAtLeast(0)
        } else {
            0
        }

        // Layer 1: Exact full-tank & trip-distance pass
        var detectedGaps = 0
        val candidates = mutableListOf<IntervalCandidate>()

        var baselineOdometer: Int? = null
        var pendingPartialQty = 0.0
        var pendingPartialCost = 0L
        var pendingPartialTripKm = 0.0
        var pendingPartialsAllHaveTrip = true
        var pendingPartialsComplete = true
        var hasPartialPending = false

        for (entry in fuelEntries) {
            val entryQty = entry.fuelQuantityHundredths?.let { it / 100.0 }
            val entryTripKm = entry.tripDistanceTenthsKm?.let { it / 10.0 }
            val entryUnitPrice = if (entryQty != null && entryQty > 0.0) {
                (entry.amountCents.toDouble() / entryQty).roundToLong()
            } else null

            if (entry.missedPreviousRefuel) {
                if (baselineOdometer != null || hasPartialPending) {
                    detectedGaps++
                }
                baselineOdometer = null
                pendingPartialQty = 0.0
                pendingPartialCost = 0L
                pendingPartialTripKm = 0.0
                pendingPartialsAllHaveTrip = true
                pendingPartialsComplete = true
                hasPartialPending = false
            }

            if (!entry.isFullTank) {
                if (baselineOdometer != null || entryTripKm != null || hasPartialPending) {
                    hasPartialPending = true
                    if (entryQty != null && entryQty > 0.0) {
                        pendingPartialQty += entryQty
                        pendingPartialCost += entry.amountCents
                    } else {
                        pendingPartialsComplete = false
                    }
                    if (entryTripKm != null && entryTripKm > 0.0) {
                        pendingPartialTripKm += entryTripKm
                    } else {
                        pendingPartialsAllHaveTrip = false
                    }
                }
                continue
            }

            // entry.isFullTank == true
            val canUseTrip = entryTripKm != null && entryTripKm > 0.0 &&
                (!hasPartialPending || pendingPartialsAllHaveTrip)
            val fromTrip = canUseTrip
            val distKm: Double? = when {
                canUseTrip -> entryTripKm!! + pendingPartialTripKm
                baselineOdometer != null && entry.odometerKm != null &&
                    entry.odometerKm > baselineOdometer && pendingPartialsComplete ->
                    (entry.odometerKm - baselineOdometer).toDouble()
                else -> null
            }

            if (distKm != null && distKm > 0.0 && entryQty != null && entryQty > 0.0 && pendingPartialsComplete) {
                val combinedQty = pendingPartialQty + entryQty
                val combinedCost = pendingPartialCost + entry.amountCents
                val consumption = (combinedQty / distKm) * 100.0
                val plausible = plausibleConsumptionRange(entry.fuelType)
                if (!fromTrip && consumption !in plausible) {
                    detectedGaps++
                } else {
                    candidates.add(
                        IntervalCandidate(
                            dateEpochDay = entry.dateEpochDay,
                            odometerKm = entry.odometerKm ?: 0,
                            distanceKm = distKm,
                            totalQty = combinedQty,
                            totalCostCents = combinedCost,
                            consumptionPer100Km = consumption,
                            pricePerUnitCents = entryUnitPrice,
                            unit = entry.fuelType?.unit ?: primaryUnit,
                            fromTrip = fromTrip
                        )
                    )
                }
            }

            // Reset partial chain and start new baseline from this full tank
            pendingPartialQty = 0.0
            pendingPartialCost = 0L
            pendingPartialTripKm = 0.0
            pendingPartialsAllHaveTrip = true
            pendingPartialsComplete = true
            hasPartialPending = false
            baselineOdometer = entry.odometerKm
        }

        // Layer 2: Automatic single-missed-fill-up outlier filter for odometer-only intervals
        val validCandidates = if (candidates.size >= 3) {
            val sortedConsumptions = candidates.map { it.consumptionPer100Km }.sorted()
            val median = if (sortedConsumptions.size % 2 == 1) {
                sortedConsumptions[sortedConsumptions.size / 2]
            } else {
                (sortedConsumptions[sortedConsumptions.size / 2 - 1] +
                    sortedConsumptions[sortedConsumptions.size / 2]) / 2.0
            }
            candidates.filter { cand ->
                val isOutlier = !cand.fromTrip && cand.consumptionPer100Km < median * 0.55
                if (isOutlier) detectedGaps++
                !isOutlier
            }
        } else {
            candidates
        }

        var isEstimatedFromPartials = false
        val finalCandidates: List<IntervalCandidate> = if (validCandidates.isNotEmpty()) {
            validCandidates
        } else {
            // Layer 3: Fallback estimation for partial-refuels-only datasets
            val partialEstimate = computePartialFallback(fuelEntries, primaryUnit)
            if (partialEstimate.candidates.isNotEmpty()) {
                isEstimatedFromPartials = true
                detectedGaps += partialEstimate.detectedGaps
                partialEstimate.candidates
            } else {
                emptyList()
            }
        }

        val intervalPoints = finalCandidates.map { it.toPoint() }
        val totalIntervalKm = finalCandidates.sumOf { it.distanceKm }
        val totalIntervalQty = finalCandidates.sumOf { it.totalQty }
        val totalIntervalCost = finalCandidates.sumOf { it.totalCostCents }

        val avgConsumption = if (totalIntervalKm > 0.0) {
            (totalIntervalQty / totalIntervalKm) * 100.0
        } else null

        val avgCostPer100 = if (totalIntervalKm > 0.0) {
            ((totalIntervalCost.toDouble() / totalIntervalKm) * 100.0).roundToLong()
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
            intervalPoints = intervalPoints,
            detectedGapCount = detectedGaps,
            isEstimatedFromPartialRefuels = isEstimatedFromPartials
        )
    }

    private data class PartialFallbackResult(
        val candidates: List<IntervalCandidate>,
        val detectedGaps: Int
    )

    private fun computePartialFallback(
        fuelEntries: List<TransactionEntity>,
        primaryUnit: String
    ): PartialFallbackResult {
        // First try explicit trip distances on partial refuels
        val tripPartials = fuelEntries.filter {
            !it.isSkipped && it.tripDistanceTenthsKm != null && it.tripDistanceTenthsKm > 0 &&
                it.fuelQuantityHundredths != null && it.fuelQuantityHundredths > 0L
        }
        if (tripPartials.isNotEmpty()) {
            val cands = tripPartials.map { entry ->
                val qty = entry.fuelQuantityHundredths!! / 100.0
                val dist = entry.tripDistanceTenthsKm!! / 10.0
                IntervalCandidate(
                    dateEpochDay = entry.dateEpochDay,
                    odometerKm = entry.odometerKm ?: 0,
                    distanceKm = dist,
                    totalQty = qty,
                    totalCostCents = entry.amountCents,
                    consumptionPer100Km = (qty / dist) * 100.0,
                    pricePerUnitCents = (entry.amountCents.toDouble() / qty).roundToLong(),
                    unit = entry.fuelType?.unit ?: primaryUnit,
                    fromTrip = true
                )
            }
            return PartialFallbackResult(cands, 0)
        }

        // Otherwise group contiguous odometer-based partial refuels
        val odoPartials = fuelEntries.filter {
            !it.isSkipped && it.odometerKm != null &&
                it.fuelQuantityHundredths != null && it.fuelQuantityHundredths > 0L
        }
        if (odoPartials.size < 2) return PartialFallbackResult(emptyList(), 0)

        var gaps = 0
        val runs = mutableListOf<MutableList<TransactionEntity>>()
        var currentRun = mutableListOf(odoPartials.first())

        for (i in 1 until odoPartials.size) {
            val prev = currentRun.last()
            val curr = odoPartials[i]
            val legDist = (curr.odometerKm!! - prev.odometerKm!!).toDouble()
            val prevQty = prev.fuelQuantityHundredths!! / 100.0
            val minPlausible = plausibleConsumptionRange(curr.fuelType).start
            val legEst = if (legDist > 0.0) (prevQty / legDist) * 100.0 else 0.0

            val isBreak = curr.missedPreviousRefuel || legDist <= 0.0 || legEst < minPlausible
            if (isBreak) {
                if (curr.missedPreviousRefuel || (legDist > 0.0 && legEst < minPlausible)) {
                    gaps++
                }
                runs.add(currentRun)
                currentRun = mutableListOf(curr)
            } else {
                currentRun.add(curr)
            }
        }
        runs.add(currentRun)

        val candidates = mutableListOf<IntervalCandidate>()
        for (run in runs) {
            if (run.size < 2) continue
            for (i in 1 until run.size) {
                val prev = run[i - 1]
                val curr = run[i]
                val dist = (curr.odometerKm!! - prev.odometerKm!!).toDouble()
                val qty = prev.fuelQuantityHundredths!! / 100.0
                if (dist <= 0.0 || qty <= 0.0) continue
                val cons = (qty / dist) * 100.0
                if (cons in plausibleConsumptionRange(prev.fuelType)) {
                    candidates.add(
                        IntervalCandidate(
                            dateEpochDay = curr.dateEpochDay,
                            odometerKm = curr.odometerKm,
                            distanceKm = dist,
                            totalQty = qty,
                            totalCostCents = prev.amountCents,
                            consumptionPer100Km = cons,
                            pricePerUnitCents = (prev.amountCents.toDouble() / qty).roundToLong(),
                            unit = prev.fuelType?.unit ?: primaryUnit,
                            fromTrip = false
                        )
                    )
                }
            }
        }
        return PartialFallbackResult(candidates, gaps)
    }
}
