package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.BudgetCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BudgetCalculatorTest {

    private val rentCat = CategoryEntity(
        id = 1L, name = "Wohnen", type = TransactionType.EXPENSE,
        iconKey = "home", colorArgb = 0xFF3B82F6, monthlyBudgetCents = 80000L
    )
    private val foodCat = CategoryEntity(
        id = 2L, name = "Lebensmittel", type = TransactionType.EXPENSE,
        iconKey = "shopping_cart", colorArgb = 0xFF10B981, monthlyBudgetCents = 10000L
    )
    private val salaryCat = CategoryEntity(
        id = 3L, name = "Gehalt", type = TransactionType.INCOME,
        iconKey = "work", colorArgb = 0xFF059669
    )

    @Test
    fun computesTotalsSplitAndBudgetFlags() {
        val day = LocalDate.of(2026, 12, 1).toEpochDay()
        val items = listOf(
            TransactionWithCategory(
                TransactionEntity(1L, "Gehalt", 250000L, TransactionType.INCOME, 3L, day, "2026-12"),
                salaryCat
            ),
            TransactionWithCategory(
                TransactionEntity(2L, "Miete", 80000L, TransactionType.EXPENSE, 1L, day, "2026-12", recurringRuleId = 10L),
                rentCat
            ),
            TransactionWithCategory(
                TransactionEntity(3L, "Rewe", 15000L, TransactionType.EXPENSE, 2L, day, "2026-12"),
                foodCat
            ),
            TransactionWithCategory(
                TransactionEntity(4L, "Übersprungen", 5000L, TransactionType.EXPENSE, 2L, day, "2026-12", isSkipped = true),
                foodCat
            )
        )

        val summary = BudgetCalculator.computeMonthlySummary(items, overallBudgetCents = 90000L)
        assertEquals(250000L, summary.totalIncomeCents)
        assertEquals(95000L, summary.totalExpenseCents)
        assertEquals(80000L, summary.recurringExpenseCents)
        assertEquals(15000L, summary.variableExpenseCents)
        assertEquals(155000L, summary.balanceCents)
        assertTrue(summary.isOverBudget)

        val rentBreakdown = summary.expenseByCategory.first { it.category.id == 1L }
        val foodBreakdown = summary.expenseByCategory.first { it.category.id == 2L }
        assertFalse(rentBreakdown.isOverBudget)
        assertTrue(foodBreakdown.isOverBudget)
    }
}
