package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.backup.BackupPayload
import de.haushaltsplaner.app.data.backup.BackupSerializer
import de.haushaltsplaner.app.data.backup.CategoryBackup
import de.haushaltsplaner.app.data.backup.SettingsBackup
import de.haushaltsplaner.app.data.backup.TransactionBackup
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.TransactionType
import org.junit.Assert.assertEquals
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
            recurringRules = emptyList(),
            transactions = listOf(
                TransactionBackup(10L, "Edeka", 4590L, "EXPENSE", 1L, 20000L, "2026-12", "Wocheneinkauf")
            ),
            settings = SettingsBackup(monthlyOverallBudgetCents = 150000L)
        )

        val encoded = BackupSerializer.encode(original)
        val decoded = BackupSerializer.decode(encoded)
        assertEquals(original, decoded)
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
