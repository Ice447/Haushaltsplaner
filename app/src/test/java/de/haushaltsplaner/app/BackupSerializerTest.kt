package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.backup.BackupPayload
import de.haushaltsplaner.app.data.backup.BackupSerializer
import de.haushaltsplaner.app.data.backup.CategoryBackup
import de.haushaltsplaner.app.data.backup.RecurringRuleBackup
import de.haushaltsplaner.app.data.backup.SettingsBackup
import de.haushaltsplaner.app.data.backup.TransactionBackup
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupSerializerTest {

    @Test
    fun jsonRoundTripPreservesData() {
        val original = BackupPayload(
            schemaVersion = 1,
            exportedAt = "2026-12-25",
            categories = listOf(
                CategoryBackup(1L, "Lebensmittel", "EXPENSE", "shopping_cart", 0xFF10B981, 40000L)
            ),
            recurringRules = listOf(
                RecurringRuleBackup(
                    id = 5L,
                    title = "Versicherung",
                    amountCents = 12000L,
                    type = "EXPENSE",
                    categoryId = 1L,
                    frequency = "CUSTOM",
                    dayOfMonth = 15,
                    startDateEpochDay = 20000L,
                    customIntervalCount = 6,
                    customIntervalUnit = "MONTHS"
                )
            ),
            transactions = listOf(
                TransactionBackup(
                    id = 10L,
                    title = "Edeka",
                    amountCents = 4590L,
                    type = "EXPENSE",
                    categoryId = 1L,
                    dateEpochDay = 20000L,
                    yearMonth = "2026-12",
                    note = "Wocheneinkauf",
                    isManuallyEdited = true
                )
            ),
            settings = SettingsBackup(monthlyOverallBudgetCents = 150000L)
        )

        val encoded = BackupSerializer.encode(original)
        val decoded = BackupSerializer.decode(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun decodesLegacyV1BackupWithoutNewFields() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "exportedAt": "2026-12-25",
              "categories": [
                {"id": 1, "name": "Wohnen", "type": "EXPENSE", "iconKey": "home", "colorArgb": 4282090230}
              ],
              "recurringRules": [
                {"id": 2, "title": "Miete", "amountCents": 80000, "type": "EXPENSE", "categoryId": 1, "frequency": "MONTHLY", "dayOfMonth": 1, "startDateEpochDay": 20000}
              ],
              "transactions": [
                {"id": 3, "title": "Miete", "amountCents": 80000, "type": "EXPENSE", "categoryId": 1, "dateEpochDay": 20000, "yearMonth": "2026-12"}
              ]
            }
        """.trimIndent()

        val decoded = BackupSerializer.decode(legacyJson)
        assertEquals(1, decoded.recurringRules.first().customIntervalCount)
        assertEquals("MONTHS", decoded.recurringRules.first().customIntervalUnit)
        assertFalse(decoded.transactions.first().isManuallyEdited)
    }

    @Test
    fun csvIncludesBomSemicolonAndEscapesQuotes() {
        val cat = CategoryEntity(1L, "Essen; Trinken", TransactionType.EXPENSE, "restaurant", 0xFFEF4444)
        val tx = TransactionEntity(
            id = 1L,
            title = "Café \"Zentral\"",
            amountCents = 1250L,
            type = TransactionType.EXPENSE,
            categoryId = 1L,
            dateEpochDay = LocalDate.of(2026, 12, 25).toEpochDay(),
            yearMonth = "2026-12",
            note = "mit Freunden"
        )
        val csv = BackupSerializer.toCsv(listOf(TransactionWithCategory(tx, cat)))
        assertTrue(csv.startsWith("\uFEFFDatum;Typ;Kategorie;Beschreibung;Betrag (EUR);Wiederkehrend;Notiz"))
        assertTrue(csv.contains("\"Essen; Trinken\""))
        assertTrue(csv.contains("\"Café \"\"Zentral\"\"\""))
        assertTrue(csv.contains("-12,50"))
    }
}
