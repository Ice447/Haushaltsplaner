package de.haushaltsplaner.app.domain

import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.RecurringRuleWithCategory
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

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

data class SavingsMetrics(
    val savingsRatePercent: Float?,
    val dailyAverageExpenseCents: Long,
    val projectedMonthExpenseCents: Long,
    val elapsedDays: Int,
    val totalDaysInMonth: Int
)

data class UpcomingRecurringItem(
    val ruleWithCategory: RecurringRuleWithCategory,
    val dueDate: LocalDate
)

/**
 * Pure aggregation functions for monthly summaries, category shares, trends, savings rate, and upcoming fixed costs.
 */
object BudgetCalculator {
    fun computeMonthlySummary(
        transactions: List<TransactionWithCategory>,
        overallBudgetCents: Long?
    ): MonthlySummary {
        var totalIncome = 0L
        var totalExpense = 0L
        var recurringExpense = 0L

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

    /**
     * Computes savings rate, average daily variable spending, and a simple month-end expense projection.
     */
    fun computeSavingsMetrics(
        summary: MonthlySummary,
        selectedMonth: YearMonth,
        today: LocalDate = LocalDate.now()
    ): SavingsMetrics {
        val totalDays = selectedMonth.lengthOfMonth()
        val currentMonth = YearMonth.from(today)
        val elapsedDays = when {
            selectedMonth.isBefore(currentMonth) -> totalDays
            selectedMonth == currentMonth -> today.dayOfMonth.coerceIn(1, totalDays)
            else -> 1
        }
        val savingsRate = if (summary.totalIncomeCents > 0L) {
            ((summary.totalIncomeCents - summary.totalExpenseCents).toFloat() /
                summary.totalIncomeCents.toFloat()) * 100f
        } else {
            null
        }
        val dailyAvg = if (selectedMonth.isAfter(currentMonth)) {
            0L
        } else {
            (summary.variableExpenseCents.toDouble() / elapsedDays.toDouble()).roundToLong()
        }
        val projectedExpense = if (selectedMonth == currentMonth) {
            summary.recurringExpenseCents + dailyAvg * totalDays
        } else {
            summary.totalExpenseCents
        }
        return SavingsMetrics(
            savingsRatePercent = savingsRate,
            dailyAverageExpenseCents = dailyAvg,
            projectedMonthExpenseCents = projectedExpense,
            elapsedDays = elapsedDays,
            totalDaysInMonth = totalDays
        )
    }

    /**
     * Returns active recurring expenses still due after today in the selected month (or all in future months).
     */
    fun computeUpcomingRecurring(
        rules: List<RecurringRuleWithCategory>,
        selectedMonth: YearMonth,
        today: LocalDate = LocalDate.now()
    ): List<UpcomingRecurringItem> {
        val currentMonth = YearMonth.from(today)
        if (selectedMonth.isBefore(currentMonth)) return emptyList()
        return rules
            .filter { it.rule.isActive && it.rule.type == TransactionType.EXPENSE }
            .flatMap { rwc ->
                RecurringSchedule.dueDatesForMonth(rwc.rule, selectedMonth)
                    .filter { due -> selectedMonth.isAfter(currentMonth) || due.isAfter(today) }
                    .map { due -> UpcomingRecurringItem(rwc, due) }
            }
            .sortedBy { it.dueDate }
    }

    fun computeTopExpenses(
        transactions: List<TransactionWithCategory>,
        limit: Int = 4
    ): List<TransactionWithCategory> {
        return transactions
            .filter { !it.transaction.isSkipped && it.transaction.type == TransactionType.EXPENSE }
            .sortedByDescending { it.transaction.amountCents }
            .take(limit)
    }
}
