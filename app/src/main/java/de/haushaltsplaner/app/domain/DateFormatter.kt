package de.haushaltsplaner.app.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatter {
    private val germanLocale = Locale.GERMANY
    private val fullDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", germanLocale)
    private val shortDayFormatter = DateTimeFormatter.ofPattern("EEE, dd.MM.", germanLocale)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", germanLocale)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", germanLocale)
    private val yearMonthKeyFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.ROOT)

    fun formatYearMonthKey(yearMonth: YearMonth): String = yearMonth.format(yearMonthKeyFormatter)

    fun formatMonthLabel(yearMonth: YearMonth): String {
        return yearMonth.format(monthYearFormatter)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(germanLocale) else it.toString() }
    }

    fun formatShortMonth(yearMonth: YearMonth): String {
        return yearMonth.format(shortMonthFormatter)
            .trimEnd('.')
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(germanLocale) else it.toString() }
    }

    fun formatDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun formatDate(epochDay: Long): String = formatDate(LocalDate.ofEpochDay(epochDay))

    fun formatDaySectionHeader(epochDay: Long, today: LocalDate = LocalDate.now()): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return when (date) {
            today -> "Heute"
            today.minusDays(1) -> "Gestern"
            today.plusDays(1) -> "Morgen"
            else -> {
                val base = date.format(shortDayFormatter)
                if (date.year != today.year) "$base${date.year}" else base
            }
        }
    }
}
