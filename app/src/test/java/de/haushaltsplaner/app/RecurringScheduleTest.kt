package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.db.RecurringRuleEntity
import de.haushaltsplaner.app.data.model.CustomIntervalUnit
import de.haushaltsplaner.app.data.model.RecurrenceFrequency
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.RecurringSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class RecurringScheduleTest {

    private fun rule(
        frequency: RecurrenceFrequency,
        dayOfMonth: Int = 1,
        start: LocalDate = LocalDate.of(2026, 1, 1),
        end: LocalDate? = null,
        isActive: Boolean = true,
        amountCents: Long = 10000L,
        customCount: Int = 1,
        customUnit: CustomIntervalUnit = CustomIntervalUnit.MONTHS
    ) = RecurringRuleEntity(
        id = 1L,
        title = "Test",
        amountCents = amountCents,
        type = TransactionType.EXPENSE,
        categoryId = 1L,
        frequency = frequency,
        dayOfMonth = dayOfMonth,
        startDateEpochDay = start.toEpochDay(),
        endDateEpochDay = end?.toEpochDay(),
        isActive = isActive,
        customIntervalCount = customCount,
        customIntervalUnit = customUnit
    )

    @Test
    fun monthlyNormalDay() {
        val dates = RecurringSchedule.dueDatesForMonth(
            rule(RecurrenceFrequency.MONTHLY, dayOfMonth = 15),
            YearMonth.of(2026, 5)
        )
        assertEquals(listOf(LocalDate.of(2026, 5, 15)), dates)
    }

    @Test
    fun monthly31stClampsToFebruaryAndApril() {
        val r = rule(RecurrenceFrequency.MONTHLY, dayOfMonth = 31)
        assertEquals(
            listOf(LocalDate.of(2026, 2, 28)),
            RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 2))
        )
        assertEquals(
            listOf(LocalDate.of(2024, 2, 29)),
            RecurringSchedule.dueDatesForMonth(
                rule(RecurrenceFrequency.MONTHLY, dayOfMonth = 31, start = LocalDate.of(2024, 1, 31)),
                YearMonth.of(2024, 2)
            )
        )
        assertEquals(
            listOf(LocalDate.of(2026, 4, 30)),
            RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 4))
        )
    }

    @Test
    fun quarterlyAlignsWithStartMonth() {
        val r = rule(RecurrenceFrequency.QUARTERLY, dayOfMonth = 10, start = LocalDate.of(2026, 1, 10))
        assertEquals(listOf(LocalDate.of(2026, 1, 10)), RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 1)))
        assertTrue(RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 2)).isEmpty())
        assertTrue(RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 3)).isEmpty())
        assertEquals(listOf(LocalDate.of(2026, 4, 10)), RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 4)))
        assertEquals(listOf(LocalDate.of(2026, 7, 10)), RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 7)))
    }

    @Test
    fun semiAnnualAlignsAndClamps() {
        val r = rule(
            frequency = RecurrenceFrequency.SEMI_ANNUAL,
            dayOfMonth = 31,
            start = LocalDate.of(2026, 1, 31),
            amountCents = 60000L
        )
        assertEquals(listOf(LocalDate.of(2026, 1, 31)), RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 1)))
        assertTrue(RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 4)).isEmpty())
        assertEquals(listOf(LocalDate.of(2026, 7, 31)), RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 7)))
        assertEquals(listOf(LocalDate.of(2027, 1, 31)), RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2027, 1)))
        assertEquals(10000L, RecurringSchedule.monthlyEquivalentCents(r))
        assertEquals("Semi-annual · day 31", RecurringSchedule.formatFrequencyLabel(r))
    }

    @Test
    fun yearlyLeapDayClampsInNonLeapYear() {
        val r = rule(RecurrenceFrequency.YEARLY, dayOfMonth = 29, start = LocalDate.of(2024, 2, 29))
        assertEquals(
            listOf(LocalDate.of(2026, 2, 28)),
            RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 2))
        )
        assertTrue(RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 3)).isEmpty())
    }

    @Test
    fun weeklyProducesAllOccurrencesInMonth() {
        val r = rule(RecurrenceFrequency.WEEKLY, start = LocalDate.of(2026, 12, 1))
        val dates = RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 12))
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 8),
                LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 12, 22),
                LocalDate.of(2026, 12, 29)
            ),
            dates
        )
    }

    @Test
    fun customIntervalSupportsDaysWeeksMonthsYears() {
        val every14Days = rule(
            frequency = RecurrenceFrequency.CUSTOM,
            start = LocalDate.of(2026, 12, 1),
            customCount = 14,
            customUnit = CustomIntervalUnit.DAYS
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 12, 29)
            ),
            RecurringSchedule.dueDatesForMonth(every14Days, YearMonth.of(2026, 12))
        )
        assertEquals(
            listOf(LocalDate.of(2027, 1, 12), LocalDate.of(2027, 1, 26)),
            RecurringSchedule.dueDatesForMonth(every14Days, YearMonth.of(2027, 1))
        )
        assertEquals("Every 14 days", RecurringSchedule.formatFrequencyLabel(every14Days))

        val every2Weeks = rule(
            frequency = RecurrenceFrequency.CUSTOM,
            start = LocalDate.of(2026, 12, 3),
            customCount = 2,
            customUnit = CustomIntervalUnit.WEEKS
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 17),
                LocalDate.of(2026, 12, 31)
            ),
            RecurringSchedule.dueDatesForMonth(every2Weeks, YearMonth.of(2026, 12))
        )
        assertEquals("Every 2 weeks", RecurringSchedule.formatFrequencyLabel(every2Weeks))

        val every2Months = rule(
            frequency = RecurrenceFrequency.CUSTOM,
            dayOfMonth = 31,
            start = LocalDate.of(2026, 1, 31),
            amountCents = 20000L,
            customCount = 2,
            customUnit = CustomIntervalUnit.MONTHS
        )
        assertEquals(listOf(LocalDate.of(2026, 1, 31)), RecurringSchedule.dueDatesForMonth(every2Months, YearMonth.of(2026, 1)))
        assertTrue(RecurringSchedule.dueDatesForMonth(every2Months, YearMonth.of(2026, 2)).isEmpty())
        assertEquals(listOf(LocalDate.of(2026, 3, 31)), RecurringSchedule.dueDatesForMonth(every2Months, YearMonth.of(2026, 3)))
        assertEquals(10000L, RecurringSchedule.monthlyEquivalentCents(every2Months))
        assertEquals("Every 2 months · day 31", RecurringSchedule.formatFrequencyLabel(every2Months))

        val every2Years = rule(
            frequency = RecurrenceFrequency.CUSTOM,
            dayOfMonth = 29,
            start = LocalDate.of(2024, 2, 29),
            amountCents = 24000L,
            customCount = 2,
            customUnit = CustomIntervalUnit.YEARS
        )
        assertTrue(RecurringSchedule.dueDatesForMonth(every2Years, YearMonth.of(2025, 2)).isEmpty())
        assertEquals(listOf(LocalDate.of(2026, 2, 28)), RecurringSchedule.dueDatesForMonth(every2Years, YearMonth.of(2026, 2)))
        assertEquals(1000L, RecurringSchedule.monthlyEquivalentCents(every2Years))
        assertEquals("Every 2 years · day 29", RecurringSchedule.formatFrequencyLabel(every2Years))
    }

    @Test
    fun respectsStartEndAndActiveFlags() {
        val r = rule(
            RecurrenceFrequency.MONTHLY,
            dayOfMonth = 5,
            start = LocalDate.of(2026, 3, 1),
            end = LocalDate.of(2026, 5, 31)
        )
        assertTrue(RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 2)).isEmpty())
        assertEquals(listOf(LocalDate.of(2026, 3, 5)), RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 3)))
        assertTrue(RecurringSchedule.dueDatesForMonth(r, YearMonth.of(2026, 6)).isEmpty())
        assertTrue(RecurringSchedule.dueDatesForMonth(r.copy(isActive = false), YearMonth.of(2026, 4)).isEmpty())
    }
}
