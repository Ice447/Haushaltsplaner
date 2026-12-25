package de.haushaltsplaner.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import de.haushaltsplaner.app.data.backup.BackupManager
import de.haushaltsplaner.app.data.db.RecurringRuleEntity
import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.ui.components.DashboardCustomizeSheet
import de.haushaltsplaner.app.ui.components.RecurringEditorSheet
import de.haushaltsplaner.app.ui.components.TransactionEditorSheet
import de.haushaltsplaner.app.ui.screens.BackupExportScreen
import de.haushaltsplaner.app.ui.screens.CategoriesScreen
import de.haushaltsplaner.app.ui.screens.DashboardScreen
import de.haushaltsplaner.app.ui.screens.MoreScreen
import de.haushaltsplaner.app.ui.screens.RecurringScreen
import de.haushaltsplaner.app.ui.screens.StatisticsScreen
import de.haushaltsplaner.app.ui.screens.TransactionsScreen
import kotlinx.coroutines.launch

sealed class AppRoute(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Dashboard : AppRoute("dashboard", "Übersicht", Icons.Rounded.Dashboard)
    data object Transactions : AppRoute("transactions", "Buchungen", Icons.AutoMirrored.Rounded.ListAlt)
    data object Recurring : AppRoute("recurring", "Fixkosten", Icons.Rounded.Repeat)
    data object More : AppRoute("more", "Mehr", Icons.Rounded.Menu)
    data object Categories : AppRoute("categories", "Kategorien")
    data object Statistics : AppRoute("statistics", "Statistiken")
    data object Backup : AppRoute("backup", "Backup & Export")
}

private val bottomTabs = listOf(
    AppRoute.Dashboard,
    AppRoute.Transactions,
    AppRoute.Recurring,
    AppRoute.More
)

@Composable
fun HaushaltsplanerNavHost(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backupManager = remember(viewModel.repository, viewModel.preferencesStore) {
        BackupManager(viewModel.repository, viewModel.preferencesStore)
    }

    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()

    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val summary by viewModel.monthlySummary.collectAsStateWithLifecycle()
    val monthTransactions by viewModel.monthTransactions.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val recurringRules by viewModel.recurringRules.collectAsStateWithLifecycle()
    val overallBudgetCents by viewModel.overallBudgetCents.collectAsStateWithLifecycle()
    val trendPoints by viewModel.trendPoints.collectAsStateWithLifecycle()
    val yearExpenseBreakdown by viewModel.yearExpenseBreakdown.collectAsStateWithLifecycle()

    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var isTransactionSheetOpen by remember { mutableStateOf(false) }

    var editingRecurring by remember { mutableStateOf<RecurringRuleEntity?>(null) }
    var isRecurringSheetOpen by remember { mutableStateOf(false) }

    var isDashboardCustomizeOpen by remember { mutableStateOf(false) }

    val deleteWithUndo: (TransactionEntity) -> Unit = { tx ->
        viewModel.deleteTransaction(tx) { deleted ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val message = if (deleted.recurringRuleId != null) {
                    "Fixkosten-Buchung für diesen Monat übersprungen"
                } else {
                    "Buchung gelöscht"
                }
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = "Rückgängig",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.restoreTransaction(deleted)
                }
            }
        }
    }

    if (isTransactionSheetOpen) {
        TransactionEditorSheet(
            existing = editingTransaction,
            defaultMonth = selectedMonth,
            categories = categories,
            onDismiss = { isTransactionSheetOpen = false },
            onSave = { tx ->
                viewModel.saveTransaction(tx)
                isTransactionSheetOpen = false
            },
            onDelete = { tx ->
                isTransactionSheetOpen = false
                deleteWithUndo(tx)
            }
        )
    }

    if (isRecurringSheetOpen) {
        RecurringEditorSheet(
            existing = editingRecurring,
            categories = categories,
            onDismiss = { isRecurringSheetOpen = false },
            onSave = { rule ->
                viewModel.saveRecurringRule(rule)
                isRecurringSheetOpen = false
            },
            onDelete = { id ->
                viewModel.deleteRecurringRule(id)
                isRecurringSheetOpen = false
            }
        )
    }

    if (isDashboardCustomizeOpen) {
        DashboardCustomizeSheet(
            config = userPreferences.dashboardConfig,
            onUpdateConfig = viewModel::updateDashboardConfig,
            onReset = viewModel::resetDashboardConfig,
            onDismiss = { isDashboardCustomizeOpen = false }
        )
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateTab(tab.route) },
                            icon = { Icon(tab.icon!!, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            when (currentRoute) {
                AppRoute.Dashboard.route, AppRoute.Transactions.route -> {
                    FloatingActionButton(
                        onClick = {
                            editingTransaction = null
                            isTransactionSheetOpen = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Neue Buchung")
                    }
                }
                AppRoute.Recurring.route -> {
                    FloatingActionButton(
                        onClick = {
                            editingRecurring = null
                            isRecurringSheetOpen = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Neuer Dauerposten")
                    }
                }
            }
        }
    ) { innerPadding ->
        val hostModifier = if (showBottomBar) Modifier.padding(innerPadding) else Modifier
        NavHost(
            navController = navController,
            startDestination = AppRoute.Dashboard.route,
            modifier = hostModifier
        ) {
            composable(AppRoute.Dashboard.route) {
                DashboardScreen(
                    selectedMonth = selectedMonth,
                    summary = summary,
                    recentTransactions = monthTransactions,
                    dashboardConfig = userPreferences.dashboardConfig,
                    trendPoints = trendPoints,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onJumpToCurrentMonth = viewModel::jumpToCurrentMonth,
                    onTransactionClick = { item ->
                        editingTransaction = item.transaction
                        isTransactionSheetOpen = true
                    },
                    onShowAllTransactions = { navigateTab(AppRoute.Transactions.route) },
                    onSetBudgetClick = { navigateTab(AppRoute.More.route) },
                    onCustomizeClick = { isDashboardCustomizeOpen = true }
                )
            }
            composable(AppRoute.Transactions.route) {
                TransactionsScreen(
                    selectedMonth = selectedMonth,
                    transactions = monthTransactions,
                    categories = categories,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onJumpToCurrentMonth = viewModel::jumpToCurrentMonth,
                    onTransactionClick = { item ->
                        editingTransaction = item.transaction
                        isTransactionSheetOpen = true
                    },
                    onDeleteTransaction = { item -> deleteWithUndo(item.transaction) }
                )
            }
            composable(AppRoute.Recurring.route) {
                RecurringScreen(
                    rules = recurringRules,
                    onRuleClick = { item ->
                        editingRecurring = item.rule
                        isRecurringSheetOpen = true
                    },
                    onToggleActive = viewModel::toggleRecurringRule
                )
            }
            composable(AppRoute.More.route) {
                MoreScreen(
                    overallBudgetCents = overallBudgetCents,
                    themeMode = userPreferences.themeMode,
                    dashboardConfig = userPreferences.dashboardConfig,
                    onSetThemeMode = viewModel::setThemeMode,
                    onOpenDashboardCustomize = { isDashboardCustomizeOpen = true },
                    onSetOverallBudget = viewModel::setOverallMonthlyBudget,
                    onOpenCategories = { navController.navigate(AppRoute.Categories.route) },
                    onOpenStatistics = { navController.navigate(AppRoute.Statistics.route) },
                    onOpenBackup = { navController.navigate(AppRoute.Backup.route) }
                )
            }
            composable(AppRoute.Categories.route) {
                CategoriesScreen(
                    categories = categories,
                    onBack = { navController.popBackStack() },
                    onSaveCategory = viewModel::saveCategory,
                    onSetArchived = viewModel::setCategoryArchived
                )
            }
            composable(AppRoute.Statistics.route) {
                StatisticsScreen(
                    selectedMonth = selectedMonth,
                    monthlySummary = summary,
                    trendPoints = trendPoints,
                    yearExpenseBreakdown = yearExpenseBreakdown,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.Backup.route) {
                BackupExportScreen(
                    selectedMonth = selectedMonth,
                    backupManager = backupManager,
                    onDataRestored = viewModel::refreshCurrentMonthRecurring,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
