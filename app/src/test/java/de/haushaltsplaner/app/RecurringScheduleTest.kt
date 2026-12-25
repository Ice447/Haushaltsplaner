package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.db.RecurringRuleEntity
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
        isActive: Boolean = true
    ) = RecurringRuleEntity(
        id = 1L,
        title = "Test",
        amountCents = 10000L,
        type = TransactionType.EXPENSE,
        categoryId = 1L,
        frequency = frequency,
        dayOfMonth = dayOfMonth,
        startDateEpochDay = start.toEpochDay(),
        endDateEpochDay = end?.toEpochDay(),
        isActive = isActive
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
