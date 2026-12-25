package de.haushaltsplaner.app

import de.haushaltsplaner.app.domain.MoneyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun parsesGermanAndStandardInputs() {
        assertEquals(1250L, MoneyFormatter.parseEuroToCents("12,50"))
        assertEquals(1250L, MoneyFormatter.parseEuroToCents("12.50"))
        assertEquals(123456L, MoneyFormatter.parseEuroToCents("1.234,56"))
        assertEquals(123456L, MoneyFormatter.parseEuroToCents("1.234,56 €"))
        assertEquals(1200L, MoneyFormatter.parseEuroToCents("12"))
        assertEquals(999L, MoneyFormatter.parseEuroToCents(" 9,99 "))
    }

    @Test
    fun rejectsZeroNegativeAndInvalidInputs() {
        assertNull(MoneyFormatter.parseEuroToCents(""))
        assertNull(MoneyFormatter.parseEuroToCents("0"))
        assertNull(MoneyFormatter.parseEuroToCents("0,00"))
        assertNull(MoneyFormatter.parseEuroToCents("-5,00"))
        assertNull(MoneyFormatter.parseEuroToCents("abc"))
    }

    @Test
    fun formatsCsvDecimalWithComma() {
        assertEquals("123,45", MoneyFormatter.formatCsvDecimal(12345L))
        assertEquals("-49,90", MoneyFormatter.formatCsvDecimal(-4990L))
        assertEquals("0,05", MoneyFormatter.formatCsvDecimal(5L))
    }

    @Test
    fun formatsGermanCurrency() {
        val text = MoneyFormatter.formatCents(123456L)
        assertTrue(text.contains("1.234,56"))
        assertTrue(text.contains("€"))
    }
}
