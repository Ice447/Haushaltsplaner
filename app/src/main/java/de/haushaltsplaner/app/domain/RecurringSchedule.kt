package de.haushaltsplaner.app.domain

import de.haushaltsplaner.app.data.db.RecurringRuleEntity
import de.haushaltsplaner.app.data.model.RecurrenceFrequency
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.min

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
                val clampedDay = min(rule.dayOfMonth.coerceAtLeast(1), yearMonth.lengthOfMonth())
                val date = yearMonth.atDay(clampedDay)
                if (isWithinBounds(date, startDate, endDate)) listOf(date) else emptyList()
            }

            RecurrenceFrequency.QUARTERLY -> {
                val startYm = YearMonth.from(startDate)
                val monthsBetween = ChronoUnit.MONTHS.between(startYm, yearMonth)
                if (monthsBetween >= 0 && monthsBetween % 3L == 0L) {
                    val clampedDay = min(rule.dayOfMonth.coerceAtLeast(1), yearMonth.lengthOfMonth())
                    val date = yearMonth.atDay(clampedDay)
                    if (isWithinBounds(date, startDate, endDate)) listOf(date) else emptyList()
                } else {
                    emptyList()
                }
            }

            RecurrenceFrequency.YEARLY -> {
                if (yearMonth.year >= startDate.year && yearMonth.month == startDate.month) {
                    val clampedDay = min(rule.dayOfMonth.coerceAtLeast(1), yearMonth.lengthOfMonth())
                    val date = yearMonth.atDay(clampedDay)
                    if (isWithinBounds(date, startDate, endDate)) listOf(date) else emptyList()
                } else {
                    emptyList()
                }
            }

            RecurrenceFrequency.WEEKLY -> {
                val results = mutableListOf<LocalDate>()
                val weeksToFirst = if (startDate.isBefore(monthStart)) {
                    val daysDiff = ChronoUnit.DAYS.between(startDate, monthStart)
                    (daysDiff + 6) / 7
                } else {
                    0L
                }
                var current = startDate.plusWeeks(weeksToFirst)
                while (!current.isAfter(monthEnd)) {
                    if (isWithinBounds(current, startDate, endDate)) {
                        results.add(current)
                    }
                    current = current.plusWeeks(1)
                }
                results
            }
        }
    }

    fun monthlyEquivalentCents(rule: RecurringRuleEntity): Long {
        if (!rule.isActive) return 0L
        return when (rule.frequency) {
            RecurrenceFrequency.MONTHLY -> rule.amountCents
            RecurrenceFrequency.WEEKLY -> (rule.amountCents * 52L) / 12L
            RecurrenceFrequency.QUARTERLY -> rule.amountCents / 3L
            RecurrenceFrequency.YEARLY -> rule.amountCents / 12L
        }
    }

    private fun isWithinBounds(date: LocalDate, startDate: LocalDate, endDate: LocalDate?): Boolean {
        if (date.isBefore(startDate)) return false
        if (endDate != null && date.isAfter(endDate)) return false
        return true
    }
}
