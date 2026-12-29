package de.haushaltsplaner.app.domain

import de.haushaltsplaner.app.data.db.RecurringRuleEntity
import de.haushaltsplaner.app.data.model.CustomIntervalUnit
import de.haushaltsplaner.app.data.model.RecurrenceFrequency
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.min

/**
 * Calculates concrete occurrence dates, monthly cost equivalents, and German labels for recurring rules.
 */
object RecurringSchedule {
    fun dueDatesForMonth(rule: RecurringRuleEntity, yearMonth: YearMonth): List<LocalDate> {
        if (!rule.isActive) return emptyList()

        val startDate = LocalDate.ofEpochDay(rule.startDateEpochDay)
        val endDate = rule.endDateEpochDay?.let { LocalDate.ofEpochDay(it) }
        val monthStart = yearMonth.atDay(1)
        val monthEnd = yearMonth.atEndOfMonth()

        if (monthEnd.isBefore(startDate)) return emptyList()
        if (endDate != null && monthStart.isAfter(endDate)) return emptyList()

        return when (rule.frequency) {
            RecurrenceFrequency.MONTHLY -> {
                singleMonthDayDate(rule.dayOfMonth, yearMonth, startDate, endDate)
            }

            RecurrenceFrequency.QUARTERLY -> {
                val startYm = YearMonth.from(startDate)
                val monthsBetween = ChronoUnit.MONTHS.between(startYm, yearMonth)
                if (monthsBetween >= 0 && monthsBetween % 3L == 0L) {
                    singleMonthDayDate(rule.dayOfMonth, yearMonth, startDate, endDate)
                } else {
                    emptyList()
                }
            }

            RecurrenceFrequency.SEMI_ANNUAL -> {
                val startYm = YearMonth.from(startDate)
                val monthsBetween = ChronoUnit.MONTHS.between(startYm, yearMonth)
                if (monthsBetween >= 0 && monthsBetween % 6L == 0L) {
                    singleMonthDayDate(rule.dayOfMonth, yearMonth, startDate, endDate)
                } else {
                    emptyList()
                }
            }

            RecurrenceFrequency.YEARLY -> {
                if (yearMonth.year >= startDate.year && yearMonth.month == startDate.month) {
                    singleMonthDayDate(rule.dayOfMonth, yearMonth, startDate, endDate)
                } else {
                    emptyList()
                }
            }

            RecurrenceFrequency.WEEKLY -> {
                stepDayDates(startDate, endDate, monthStart, monthEnd, stepDays = 7L)
            }

            RecurrenceFrequency.CUSTOM -> {
                val step = rule.customIntervalCount.coerceAtLeast(1).toLong()
                when (rule.customIntervalUnit) {
                    CustomIntervalUnit.DAYS -> {
                        stepDayDates(startDate, endDate, monthStart, monthEnd, stepDays = step)
                    }

                    CustomIntervalUnit.WEEKS -> {
                        stepDayDates(startDate, endDate, monthStart, monthEnd, stepDays = step * 7L)
                    }

                    CustomIntervalUnit.MONTHS -> {
                        val startYm = YearMonth.from(startDate)
                        val monthsBetween = ChronoUnit.MONTHS.between(startYm, yearMonth)
                        if (monthsBetween >= 0 && monthsBetween % step == 0L) {
                            singleMonthDayDate(rule.dayOfMonth, yearMonth, startDate, endDate)
                        } else {
                            emptyList()
                        }
                    }

                    CustomIntervalUnit.YEARS -> {
                        val yearsBetween = (yearMonth.year - startDate.year).toLong()
                        if (yearsBetween >= 0 && yearsBetween % step == 0L && yearMonth.month == startDate.month) {
                            singleMonthDayDate(rule.dayOfMonth, yearMonth, startDate, endDate)
                        } else {
                            emptyList()
                        }
                    }
                }
            }
        }
    }

    fun monthlyEquivalentCents(rule: RecurringRuleEntity): Long {
        if (!rule.isActive) return 0L
        return when (rule.frequency) {
            RecurrenceFrequency.MONTHLY -> rule.amountCents
            RecurrenceFrequency.WEEKLY -> (rule.amountCents * 52L) / 12L
            RecurrenceFrequency.QUARTERLY -> rule.amountCents / 3L
            RecurrenceFrequency.SEMI_ANNUAL -> rule.amountCents / 6L
            RecurrenceFrequency.YEARLY -> rule.amountCents / 12L
            RecurrenceFrequency.CUSTOM -> {
                val step = rule.customIntervalCount.coerceAtLeast(1).toLong()
                when (rule.customIntervalUnit) {
                    CustomIntervalUnit.DAYS -> (rule.amountCents * 365L) / (12L * step)
                    CustomIntervalUnit.WEEKS -> (rule.amountCents * 52L) / (12L * step)
                    CustomIntervalUnit.MONTHS -> rule.amountCents / step
                    CustomIntervalUnit.YEARS -> rule.amountCents / (12L * step)
                }
            }
        }
    }

    fun usesDayOfMonth(frequency: RecurrenceFrequency, customUnit: CustomIntervalUnit): Boolean {
        return when (frequency) {
            RecurrenceFrequency.WEEKLY -> false
            RecurrenceFrequency.CUSTOM ->
                customUnit == CustomIntervalUnit.MONTHS || customUnit == CustomIntervalUnit.YEARS
            else -> true
        }
    }

    fun formatFrequencyLabel(rule: RecurringRuleEntity): String {
        return when (rule.frequency) {
            RecurrenceFrequency.WEEKLY -> rule.frequency.label
            RecurrenceFrequency.CUSTOM -> {
                val count = rule.customIntervalCount.coerceAtLeast(1)
                val base = if (count == 1) {
                    "Every ${rule.customIntervalUnit.singularLabel}"
                } else {
                    "Every $count ${rule.customIntervalUnit.pluralLabel}"
                }
                if (usesDayOfMonth(rule.frequency, rule.customIntervalUnit)) {
                    "$base · day ${rule.dayOfMonth}"
                } else {
                    base
                }
            }
            else -> "${rule.frequency.label} · day ${rule.dayOfMonth}"
        }
    }

    private fun singleMonthDayDate(
        dayOfMonth: Int,
        yearMonth: YearMonth,
        startDate: LocalDate,
        endDate: LocalDate?
    ): List<LocalDate> {
        val clampedDay = min(dayOfMonth.coerceAtLeast(1), yearMonth.lengthOfMonth())
        val date = yearMonth.atDay(clampedDay)
        return if (isWithinBounds(date, startDate, endDate)) listOf(date) else emptyList()
    }

    private fun stepDayDates(
        startDate: LocalDate,
        endDate: LocalDate?,
        monthStart: LocalDate,
        monthEnd: LocalDate,
        stepDays: Long
    ): List<LocalDate> {
        val results = mutableListOf<LocalDate>()
        val stepsToFirst = if (startDate.isBefore(monthStart)) {
            val daysDiff = ChronoUnit.DAYS.between(startDate, monthStart)
            (daysDiff + stepDays - 1L) / stepDays
        } else {
            0L
        }
        var current = startDate.plusDays(stepsToFirst * stepDays)
        while (!current.isAfter(monthEnd)) {
            if (isWithinBounds(current, startDate, endDate)) {
                results.add(current)
            }
            current = current.plusDays(stepDays)
        }
        return results
    }

    private fun isWithinBounds(date: LocalDate, startDate: LocalDate, endDate: LocalDate?): Boolean {
        if (date.isBefore(startDate)) return false
        if (endDate != null && date.isAfter(endDate)) return false
        return true
    }
}
