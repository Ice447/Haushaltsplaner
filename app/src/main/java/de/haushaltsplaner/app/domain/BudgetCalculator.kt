package de.haushaltsplaner.app.domain

import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.TransactionType
import java.time.YearMonth

data class CategoryBreakdown(
    val category: CategoryEntity,
    val totalCents: Long,
    val share: Float,
    val budgetCents: Long?,
    val budgetProgress: Float?
) {
    val isOverBudget: Boolean
        get() = budgetCents != null && totalCents > budgetCents
}

data class MonthlySummary(
    val totalIncomeCents: Long,
    val totalExpenseCents: Long,
    val recurringExpenseCents: Long,
    val variableExpenseCents: Long,
    val balanceCents: Long,
    val overallBudgetCents: Long?,
    val overallBudgetProgress: Float?,
    val expenseByCategory: List<CategoryBreakdown>
) {
    val isOverBudget: Boolean
        get() = overallBudgetCents != null && totalExpenseCents > overallBudgetCents
}

data class MonthlyTrendPoint(
    val yearMonth: YearMonth,
    val incomeCents: Long,
    val expenseCents: Long
)

object BudgetCalculator {
    fun computeMonthlySummary(
        transactions: List<TransactionWithCategory>,
        overallBudgetCents: Long?
    ): MonthlySummary {
        var totalIncome = 0L
        var totalExpense = 0L
        var recurringExpense = 0L
        val expenseMap = linkedMapOf<Long, Pair<CategoryEntity, Long>>()

        for (item in transactions) {
            val tx = item.transaction
            if (tx.isSkipped) continue
            when (tx.type) {
                TransactionType.INCOME -> totalIncome += tx.amountCents
                TransactionType.EXPENSE -> {
                    totalExpense += tx.amountCents
                    if (tx.recurringRuleId != null) {
                        recurringExpense += tx.amountCents
                    }
                    val existing = expenseMap[item.category.id]
                    expenseMap[item.category.id] = item.category to ((existing?.second ?: 0L) + tx.amountCents)
                }
            }
        }

        val breakdown = computeCategoryBreakdown(
            transactions = transactions,
            type = TransactionType.EXPENSE,
            includeBudget = true
        )

        val progress = overallBudgetCents?.takeIf { it > 0L }?.let {
            totalExpense.toFloat() / it.toFloat()
        }

        return MonthlySummary(
            totalIncomeCents = totalIncome,
            totalExpenseCents = totalExpense,
            recurringExpenseCents = recurringExpense,
            variableExpenseCents = (totalExpense - recurringExpense).coerceAtLeast(0L),
            balanceCents = totalIncome - totalExpense,
            overallBudgetCents = overallBudgetCents?.takeIf { it > 0L },
            overallBudgetProgress = progress,
            expenseByCategory = breakdown
        )
    }

    fun computeCategoryBreakdown(
        transactions: List<TransactionWithCategory>,
        type: TransactionType,
        includeBudget: Boolean
    ): List<CategoryBreakdown> {
        val totals = linkedMapOf<Long, Pair<CategoryEntity, Long>>()
        var grandTotal = 0L

        for (item in transactions) {
            val tx = item.transaction
            if (tx.isSkipped || tx.type != type) continue
            grandTotal += tx.amountCents
            val existing = totals[item.category.id]
            totals[item.category.id] = item.category to ((existing?.second ?: 0L) + tx.amountCents)
        }

        return totals.values
            .sortedByDescending { it.second }
            .map { (category, amount) ->
                val share = if (grandTotal > 0L) amount.toFloat() / grandTotal.toFloat() else 0f
                val budget = if (includeBudget) category.monthlyBudgetCents?.takeIf { it > 0L } else null
                val budgetProgress = budget?.let { amount.toFloat() / it.toFloat() }
                CategoryBreakdown(
                    category = category,
                    totalCents = amount,
                    share = share,
                    budgetCents = budget,
                    budgetProgress = budgetProgress
                )
            }
    }

    fun computeMonthlyTrend(
        months: List<YearMonth>,
        transactions: List<TransactionWithCategory>
    ): List<MonthlyTrendPoint> {
        val incomeByMonth = mutableMapOf<String, Long>()
        val expenseByMonth = mutableMapOf<String, Long>()

        for (item in transactions) {
            val tx = item.transaction
            if (tx.isSkipped) continue
            when (tx.type) {
                TransactionType.INCOME -> {
                    incomeByMonth[tx.yearMonth] = (incomeByMonth[tx.yearMonth] ?: 0L) + tx.amountCents
                }
                TransactionType.EXPENSE -> {
                    expenseByMonth[tx.yearMonth] = (expenseByMonth[tx.yearMonth] ?: 0L) + tx.amountCents
                }
            }
        }

        return months.map { ym ->
            val key = DateFormatter.formatYearMonthKey(ym)
            MonthlyTrendPoint(
                yearMonth = ym,
                incomeCents = incomeByMonth[key] ?: 0L,
                expenseCents = expenseByMonth[key] ?: 0L
            )
        }
    }
}
