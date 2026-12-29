package de.haushaltsplaner.app.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatter {
    private val displayLocale = Locale.ENGLISH
    private val fullDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", displayLocale)
    private val shortDayFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", displayLocale)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", displayLocale)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", displayLocale)
    private val yearMonthKeyFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.ROOT)

    fun formatYearMonthKey(yearMonth: YearMonth): String = yearMonth.format(yearMonthKeyFormatter)

    fun formatMonthLabel(yearMonth: YearMonth): String {
        return yearMonth.format(monthYearFormatter)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(displayLocale) else it.toString() }
    }

    fun formatShortMonth(yearMonth: YearMonth): String {
        return yearMonth.format(shortMonthFormatter)
            .trimEnd('.')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(displayLocale) else it.toString() }
    }

    fun formatDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun formatDate(epochDay: Long): String = formatDate(LocalDate.ofEpochDay(epochDay))

    fun formatDaySectionHeader(epochDay: Long, today: LocalDate = LocalDate.now()): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            today.plusDays(1) -> "Tomorrow"
            else -> {
                val base = date.format(shortDayFormatter)
                if (date.year != today.year) "$base, ${date.year}" else base
            }
        }
    }
}
