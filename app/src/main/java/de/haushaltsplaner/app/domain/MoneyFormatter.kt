package de.haushaltsplaner.app.domain

import de.haushaltsplaner.app.data.model.AppCurrency
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Formats and parses monetary values stored as integer cents to avoid floating-point rounding drift.
 */
object MoneyFormatter {
    @Volatile
    var activeCurrency: AppCurrency = AppCurrency.EUR

    private val germanSymbols = DecimalFormatSymbols(Locale.GERMANY)

    // DecimalFormat is not thread-safe; reuse one instance per thread instead of allocating per call.
    private val decimalFormatter: ThreadLocal<DecimalFormat> = ThreadLocal.withInitial {
        DecimalFormat("#,##0.00", germanSymbols)
    }

    private fun formatRaw(cents: Long): String {
        val formatter = decimalFormatter.get() ?: DecimalFormat("#,##0.00", germanSymbols)
        val formattedNumber = formatter.format(cents / 100.0)
        return "$formattedNumber\u00A0${activeCurrency.symbol}"
    }

    fun formatCents(cents: Long, showPlusSign: Boolean = false): String {
        val formatted = formatRaw(cents)
        return if (showPlusSign && cents > 0) "+$formatted" else formatted
    }

    fun formatSignedCents(cents: Long): String {
        return when {
            cents > 0 -> "+${formatRaw(cents)}"
            else -> formatRaw(cents)
        }
    }

    fun formatInputCents(cents: Long): String {
        val whole = abs(cents) / 100
        val frac = abs(cents) % 100
        return if (frac == 0L) "$whole" else "$whole,${frac.toString().padStart(2, '0')}"
    }

    /**
     * Parses German and standard currency inputs such as:
     * "12,50", "12.50", "1.234,56", "12", " 49,90 € " -> positive cents or null if invalid/<= 0.
     */
    fun parseEuroToCents(raw: String): Long? {
        val cleaned = raw
            .replace("€", "")
            .replace("CHF", "", ignoreCase = true)
            .replace("$", "")
            .replace("£", "")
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
