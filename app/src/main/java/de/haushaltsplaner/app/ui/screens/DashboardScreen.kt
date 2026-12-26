package de.haushaltsplaner.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.data.DashboardConfig
import de.haushaltsplaner.app.data.db.RecurringRuleWithCategory
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.DashboardWidget
import de.haushaltsplaner.app.domain.BudgetCalculator
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.FuelAnalytics
import de.haushaltsplaner.app.domain.MoneyFormatter
import de.haushaltsplaner.app.domain.MonthlySummary
import de.haushaltsplaner.app.domain.MonthlyTrendPoint
import de.haushaltsplaner.app.domain.SavingsMetrics
import de.haushaltsplaner.app.domain.UpcomingRecurringItem
import de.haushaltsplaner.app.ui.components.BudgetProgressBar
import de.haushaltsplaner.app.ui.components.CategoryDonutChart
import de.haushaltsplaner.app.ui.components.CategoryIconBadge
import de.haushaltsplaner.app.ui.components.CategoryIcons
import de.haushaltsplaner.app.ui.components.FuelOverviewCard
import de.haushaltsplaner.app.ui.components.MonthSelector
import de.haushaltsplaner.app.ui.components.MonthlyTrendBarChart
import de.haushaltsplaner.app.ui.components.TransactionRow
import de.haushaltsplaner.app.ui.components.budgetStatusColor
import de.haushaltsplaner.app.ui.theme.LocalAppSemanticColors
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    selectedMonth: YearMonth,
    summary: MonthlySummary,
    recentTransactions: List<TransactionWithCategory>,
    dashboardConfig: DashboardConfig,
    trendPoints: List<MonthlyTrendPoint>,
    fuelAnalytics: FuelAnalytics,
    vehicleName: String,
    recurringRules: List<RecurringRuleWithCategory> = emptyList(),
    compactListMode: Boolean = false,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onTransactionClick: (TransactionWithCategory) -> Unit,
    onShowAllTransactions: () -> Unit,
    onSetBudgetClick: () -> Unit,
    onCustomizeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleWidgets = dashboardConfig.visibleWidgets()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonthSelector(
                    selectedMonth = selectedMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onJumpToCurrentMonth = onJumpToCurrentMonth,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCustomizeClick) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Übersicht anpassen",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (visibleWidgets.isEmpty()) {
            item(key = "empty") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Alle Karten sind ausgeblendet.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Wähle aus, welche Informationen du auf deiner Übersicht sehen möchtest.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onCustomizeClick) {
                            Text("Übersicht anpassen")
                        }
                    }
                }
            }
        } else {
            items(visibleWidgets, key = { it.name }) { widget ->
                when (widget) {
                    DashboardWidget.SUMMARY -> HeroSummaryCard(
                        summary = summary,
                        showRecurringSplit = dashboardConfig.showRecurringSplit
                    )
                    DashboardWidget.BUDGET -> MonthlyBudgetCard(
                        summary = summary,
                        onSetBudgetClick = onSetBudgetClick
                    )
                    DashboardWidget.SAVINGS_RATE -> SavingsRateCard(
                        metrics = BudgetCalculator.computeSavingsMetrics(summary, selectedMonth)
                    )
                    DashboardWidget.CATEGORY_CHART -> CategoryBreakdownCard(
                        summary = summary,
                        showDonutChart = dashboardConfig.showDonutChart
                    )
                    DashboardWidget.TREND_MINI -> TrendMiniCard(trendPoints = trendPoints)
                    DashboardWidget.FUEL_OVERVIEW -> FuelOverviewCard(
                        analytics = fuelAnalytics,
                        vehicleName = vehicleName,
                        showConsumption = dashboardConfig.showFuelConsumption,
                        showCostPer100Km = dashboardConfig.showFuelCostPer100Km,
                        showOdometerGraph = dashboardConfig.showOdometerGraph
                    )
                    DashboardWidget.UPCOMING_RECURRING -> UpcomingRecurringCard(
                        items = BudgetCalculator.computeUpcomingRecurring(recurringRules, selectedMonth)
                    )
                    DashboardWidget.TOP_EXPENSES -> TopExpensesCard(
                        items = BudgetCalculator.computeTopExpenses(recentTransactions, limit = 4),
                        compact = compactListMode,
                        onTransactionClick = onTransactionClick
                    )
                    DashboardWidget.RECENT_TRANSACTIONS -> RecentTransactionsCard(
                        transactions = recentTransactions.take(dashboardConfig.recentCount),
                        compact = compactListMode,
                        onTransactionClick = onTransactionClick,
                        onShowAllClick = onShowAllTransactions
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    summary: MonthlySummary,
    showRecurringSplit: Boolean
) {
    val semantic = LocalAppSemanticColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Monatssaldo",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = MoneyFormatter.formatSignedCents(summary.balanceCents),
                style = MaterialTheme.typography.headlineLarge,
                color = when {
                    summary.balanceCents > 0 -> semantic.income
                    summary.balanceCents < 0 -> semantic.expense
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = semantic.income.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = semantic.income,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Einnahmen",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = MoneyFormatter.formatCents(summary.totalIncomeCents),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = semantic.income,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    color = semantic.expense.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = semantic.expense,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Ausgaben",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = MoneyFormatter.formatCents(summary.totalExpenseCents),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = semantic.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (showRecurringSplit && summary.totalExpenseCents > 0L) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Fixkosten: ${MoneyFormatter.formatCents(summary.recurringExpenseCents)} · Variabel: ${MoneyFormatter.formatCents(summary.variableExpenseCents)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MonthlyBudgetCard(
    summary: MonthlySummary,
    onSetBudgetClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            val budget = summary.overallBudgetCents
            val progress = summary.overallBudgetProgress
            if (budget != null && progress != null) {
                val pct = (progress * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monatsbudget",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$pct %",
                        style = MaterialTheme.typography.labelLarge,
                        color = budgetStatusColor(progress),
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${MoneyFormatter.formatCents(summary.totalExpenseCents)} / ${MoneyFormatter.formatCents(budget)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                BudgetProgressBar(progress = progress, height = 9.dp)
                val remaining = budget - summary.totalExpenseCents
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (remaining >= 0) {
                        "Noch ${MoneyFormatter.formatCents(remaining)} verfügbar"
                    } else {
                        "Budget um ${MoneyFormatter.formatCents(-remaining)} überschritten"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Monatsbudget",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Noch kein Limit festgelegt",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onSetBudgetClick) {
                        Text("Festlegen")
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    summary: MonthlySummary,
    showDonutChart: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Ausgaben nach Kategorie",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (summary.expenseByCategory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Noch keine Ausgaben in diesem Monat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                if (showDonutChart) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CategoryDonutChart(
                            items = summary.expenseByCategory,
                            totalExpenseCents = summary.totalExpenseCents
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    summary.expenseByCategory.take(6).forEach { entry ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(CategoryIcons.colorFromArgb(entry.category.colorArgb))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = entry.category.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(entry.share * 100f).roundToInt()} %",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = MoneyFormatter.formatCents(entry.totalCents),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (entry.budgetProgress != null && entry.budgetCents != null) {
                                Spacer(modifier = Modifier.height(5.dp))
                                BudgetProgressBar(progress = entry.budgetProgress, height = 5.dp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Limit: ${MoneyFormatter.formatCents(entry.budgetCents)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = budgetStatusColor(entry.budgetProgress)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendMiniCard(trendPoints: List<MonthlyTrendPoint>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "6-Monats-Verlauf",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            MonthlyTrendBarChart(points = trendPoints)
        }
    }
}

@Composable
private fun RecentTransactionsCard(
    transactions: List<TransactionWithCategory>,
    compact: Boolean = false,
    onTransactionClick: (TransactionWithCategory) -> Unit,
    onShowAllClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Letzte Buchungen",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onShowAllClick) {
                    Text("Alle anzeigen")
                }
            }

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tippe auf +, um deine erste Buchung einzutragen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                transactions.forEachIndexed { index, item ->
                    TransactionRow(
                        item = item,
                        showDate = true,
                        compact = compact,
                        onClick = { onTransactionClick(item) }
                    )
                    if (index < transactions.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsRateCard(metrics: SavingsMetrics) {
    val semantic = LocalAppSemanticColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Sparquote & Tagesschnitt",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Sparquote",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val rate = metrics.savingsRatePercent
                        Text(
                            text = if (rate != null) "${rate.roundToInt()} %" else "–",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                rate == null -> MaterialTheme.colorScheme.onSurface
                                rate >= 0f -> semantic.income
                                else -> semantic.expense
                            }
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Ø variabel / Tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = MoneyFormatter.formatCents(metrics.dailyAverageExpenseCents),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Monatsprognose: ${MoneyFormatter.formatCents(metrics.projectedMonthExpenseCents)} (Tag ${metrics.elapsedDays} von ${metrics.totalDaysInMonth})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UpcomingRecurringCard(items: List<UpcomingRecurringItem>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Anstehende Fixkosten",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (items.isNotEmpty()) {
                    Text(
                        text = MoneyFormatter.formatCents(items.sumOf { it.ruleWithCategory.rule.amountCents }),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (items.isEmpty()) {
                Text(
                    text = "Keine weiteren Fixkosten mehr offen in diesem Monat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.take(5).forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(category = entry.ruleWithCategory.category, sizeDp = 34)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.ruleWithCategory.rule.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Fällig am ${DateFormatter.formatDate(entry.dueDate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = MoneyFormatter.formatCents(entry.ruleWithCategory.rule.amountCents),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopExpensesCard(
    items: List<TransactionWithCategory>,
    compact: Boolean,
    onTransactionClick: (TransactionWithCategory) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
            Text(
                text = "Größte Ausgaben",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            if (items.isEmpty()) {
                Text(
                    text = "Noch keine Ausgaben in diesem Monat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            } else {
                items.forEachIndexed { index, item ->
                    TransactionRow(
                        item = item,
                        showDate = true,
                        compact = compact,
                        onClick = { onTransactionClick(item) }
                    )
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        }
    }
}
