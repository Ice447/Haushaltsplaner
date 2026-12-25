package de.haushaltsplaner.app.domain

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object MoneyFormatter {
    private val germanCurrency: NumberFormat = NumberFormat.getCurrencyInstance(Locale.GERMANY)

    fun formatCents(cents: Long, showPlusSign: Boolean = false): String {
        val formatted = germanCurrency.format(cents / 100.0)
        return if (showPlusSign && cents > 0) "+$formatted" else formatted
    }

    fun formatSignedCents(cents: Long): String {
        return when {
            cents > 0 -> "+${germanCurrency.format(cents / 100.0)}"
            else -> germanCurrency.format(cents / 100.0)
        }
    }

    fun formatInputCents(cents: Long): String {
        val whole = abs(cents) / 100
        val frac = abs(cents) % 100
        return if (frac == 0L) "$whole" else "$whole,${frac.toString().padStart(2, '0')}"
    }

    /**
     * Parses German and standard euro inputs such as:
     * "12,50", "12.50", "1.234,56", "12", " 49,90 € " -> positive cents or null if invalid/<= 0.
     */
    fun parseEuroToCents(raw: String): Long? {
        val cleaned = raw
            .replace("€", "")
            .replace(" ", "")
            .replace("\u00A0", "")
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
        val cents = (value * 100.0).roundToLong()
        return if (cents > 0L) cents else null
    }

    fun formatCsvDecimal(cents: Long): String {
        val sign = if (cents < 0) "-" else ""
        val absCents = abs(cents)
        val whole = absCents / 100
        val frac = absCents % 100
        return "$sign$whole,${frac.toString().padStart(2, '0')}"
    }
}
