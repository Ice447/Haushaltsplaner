package de.haushaltsplaner.app.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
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
import de.haushaltsplaner.app.ui.components.OverallBudgetDialog
import de.haushaltsplaner.app.ui.components.RecurringEditorSheet
import de.haushaltsplaner.app.ui.components.TransactionEditorSheet
import de.haushaltsplaner.app.ui.screens.AppSettingsScreen
import de.haushaltsplaner.app.ui.screens.BackupExportScreen
import de.haushaltsplaner.app.ui.screens.CategoriesScreen
import de.haushaltsplaner.app.ui.screens.DashboardScreen
import de.haushaltsplaner.app.ui.screens.FuelSettingsScreen
import de.haushaltsplaner.app.ui.screens.MoreScreen
import de.haushaltsplaner.app.ui.screens.RecurringScreen
import de.haushaltsplaner.app.ui.screens.StatisticsScreen
import de.haushaltsplaner.app.ui.screens.ThemeSettingsScreen
import de.haushaltsplaner.app.ui.screens.TransactionsScreen
import kotlinx.coroutines.launch

sealed class AppRoute(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Dashboard : AppRoute("dashboard", "Übersicht", Icons.Rounded.Dashboard)
    data object Transactions : AppRoute("transactions", "Buchungen", Icons.AutoMirrored.Rounded.ListAlt)
    data object Recurring : AppRoute("recurring", "Fixkosten", Icons.Rounded.Repeat)
    data object More : AppRoute("more", "Mehr", Icons.Rounded.Menu)
    data object Categories : AppRoute("categories", "Kategorien")
    data object FuelSettings : AppRoute("fuel_settings", "Tanken & Fahrzeug")
    data object ThemeSettings : AppRoute("theme_settings", "Design & Themes")
    data object AppSettings : AppRoute("app_settings", "App-Einstellungen")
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
    val fuelAnalytics by viewModel.fuelAnalytics.collectAsStateWithLifecycle()

    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var isTransactionSheetOpen by remember { mutableStateOf(false) }

    var editingRecurring by remember { mutableStateOf<RecurringRuleEntity?>(null) }
    var isRecurringSheetOpen by remember { mutableStateOf(false) }

    var isDashboardCustomizeOpen by remember { mutableStateOf(false) }
    var isBudgetDialogOpen by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeUpThresholdPx = remember(density) { with(density) { 36.dp.toPx() } }
    val animMs = userPreferences.animationSpeed.durationMs
    val initialStartRoute = remember { userPreferences.startTab.route }

    val deleteWithUndo: (TransactionEntity) -> Unit = { tx ->
        if (userPreferences.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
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
            autoFocusAmount = userPreferences.autoFocusAmountEnabled,
            defaultTransactionType = userPreferences.defaultTransactionType,
            fuelTrackingEnabled = userPreferences.fuelTrackingEnabled,
            defaultFuelType = userPreferences.defaultFuelType,
            currencySymbol = userPreferences.currency.symbol,
            onDismiss = { isTransactionSheetOpen = false },
            onSave = { tx ->
                if (userPreferences.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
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
            currencySymbol = userPreferences.currency.symbol,
            onDismiss = { isRecurringSheetOpen = false },
            onSave = { rule ->
                if (userPreferences.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                viewModel.saveRecurringRule(rule)
                isRecurringSheetOpen = false
            },
            onDelete = { id ->
                if (userPreferences.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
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

    if (isBudgetDialogOpen) {
        OverallBudgetDialog(
            currentBudgetCents = overallBudgetCents,
            currencySymbol = userPreferences.currency.symbol,
            onDismiss = { isBudgetDialogOpen = false },
            onSave = {
                viewModel.setOverallMonthlyBudget(it)
                isBudgetDialogOpen = false
            }
        )
    }

    val openNewTransaction: () -> Unit = {
        editingTransaction = null
        isTransactionSheetOpen = true
    }

    val swipeUpModifier = if (userPreferences.swipeUpToAddEnabled) {
        Modifier.pointerInput(swipeUpThresholdPx, userPreferences.hapticFeedbackEnabled) {
            var dragY = 0f
            var triggered = false
            detectVerticalDragGestures(
                onDragStart = {
                    dragY = 0f
                    triggered = false
                },
                onVerticalDrag = { _, dragAmount ->
                    dragY += dragAmount
                    if (!triggered && dragY < -swipeUpThresholdPx) {
                        triggered = true
                        if (userPreferences.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        openNewTransaction()
                    }
                }
            )
        }
    } else {
        Modifier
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

    val subEnterTransition: EnterTransition = if (animMs == 0) {
        EnterTransition.None
    } else {
        fadeIn(tween(animMs)) + slideInHorizontally(tween(animMs)) { it / 14 }
    }
    val subExitTransition: ExitTransition = if (animMs == 0) {
        ExitTransition.None
    } else {
        fadeOut(tween((animMs * 0.8f).toInt().coerceAtLeast(1)))
    }
    val subPopEnterTransition: EnterTransition = if (animMs == 0) {
        EnterTransition.None
    } else {
        fadeIn(tween(animMs))
    }
    val subPopExitTransition: ExitTransition = if (animMs == 0) {
        ExitTransition.None
    } else {
        fadeOut(tween((animMs * 0.8f).toInt().coerceAtLeast(1))) +
            slideOutHorizontally(tween(animMs)) { it / 14 }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .then(swipeUpModifier),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (userPreferences.swipeUpToAddEnabled) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .width(28.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
                        )
                    }
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 0.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon!!, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            when (currentRoute) {
                AppRoute.Dashboard.route, AppRoute.Transactions.route -> {
                    Box(modifier = swipeUpModifier) {
                        FloatingActionButton(
                            onClick = openNewTransaction,
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Neue Buchung")
                        }
                    }
                }
                AppRoute.Recurring.route -> {
                    FloatingActionButton(
                        onClick = {
                            editingRecurring = null
                            isRecurringSheetOpen = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
            startDestination = initialStartRoute,
            modifier = hostModifier,
            enterTransition = {
                if (animMs == 0) EnterTransition.None else fadeIn(tween(animMs))
            },
            exitTransition = {
                if (animMs == 0) ExitTransition.None else fadeOut(tween((animMs * 0.8f).toInt().coerceAtLeast(1)))
            },
            popEnterTransition = {
                if (animMs == 0) EnterTransition.None else fadeIn(tween(animMs))
            },
            popExitTransition = {
                if (animMs == 0) ExitTransition.None else fadeOut(tween((animMs * 0.8f).toInt().coerceAtLeast(1)))
            }
        ) {
            composable(AppRoute.Dashboard.route) {
                DashboardScreen(
                    selectedMonth = selectedMonth,
                    summary = summary,
                    recentTransactions = monthTransactions,
                    dashboardConfig = userPreferences.dashboardConfig,
                    trendPoints = trendPoints,
                    fuelAnalytics = fuelAnalytics,
                    vehicleName = userPreferences.vehicleName,
                    recurringRules = recurringRules,
                    compactListMode = userPreferences.compactListMode,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onJumpToCurrentMonth = viewModel::jumpToCurrentMonth,
                    onTransactionClick = { item ->
                        editingTransaction = item.transaction
                        isTransactionSheetOpen = true
                    },
                    onOpenTransactions = { navigateTab(AppRoute.Transactions.route) },
                    onOpenBudgetDialog = { isBudgetDialogOpen = true },
                    onOpenCategories = { navController.navigate(AppRoute.Categories.route) },
                    onOpenStatistics = { navController.navigate(AppRoute.Statistics.route) },
                    onOpenFuelSettings = { navController.navigate(AppRoute.FuelSettings.route) },
                    onOpenRecurring = { navigateTab(AppRoute.Recurring.route) },
                    onCustomizeClick = { isDashboardCustomizeOpen = true }
                )
            }
            composable(AppRoute.Transactions.route) {
                TransactionsScreen(
                    selectedMonth = selectedMonth,
                    transactions = monthTransactions,
                    categories = categories,
                    compactListMode = userPreferences.compactListMode,
                    showDailyTotals = userPreferences.showDailyTotals,
                    confirmBeforeDelete = userPreferences.confirmBeforeDelete,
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
                    preferences = userPreferences,
                    onOpenThemeSettings = { navController.navigate(AppRoute.ThemeSettings.route) },
                    onOpenDashboardCustomize = { isDashboardCustomizeOpen = true },
                    onSetOverallBudget = viewModel::setOverallMonthlyBudget,
                    onOpenCategories = { navController.navigate(AppRoute.Categories.route) },
                    onOpenFuelSettings = { navController.navigate(AppRoute.FuelSettings.route) },
                    onOpenStatistics = { navController.navigate(AppRoute.Statistics.route) },
                    onOpenAppSettings = { navController.navigate(AppRoute.AppSettings.route) },
                    onOpenBackup = { navController.navigate(AppRoute.Backup.route) }
                )
            }
            composable(
                route = AppRoute.ThemeSettings.route,
                enterTransition = { subEnterTransition },
                exitTransition = { subExitTransition },
                popEnterTransition = { subPopEnterTransition },
                popExitTransition = { subPopExitTransition }
            ) {
                ThemeSettingsScreen(
                    preferences = userPreferences,
                    onUpdatePreferences = viewModel::updatePreferences,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = AppRoute.AppSettings.route,
                enterTransition = { subEnterTransition },
                exitTransition = { subExitTransition },
                popEnterTransition = { subPopEnterTransition },
                popExitTransition = { subPopExitTransition }
            ) {
                AppSettingsScreen(
                    preferences = userPreferences,
                    onUpdatePreferences = viewModel::updatePreferences,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = AppRoute.FuelSettings.route,
                enterTransition = { subEnterTransition },
                exitTransition = { subExitTransition },
                popEnterTransition = { subPopEnterTransition },
                popExitTransition = { subPopExitTransition }
            ) {
                FuelSettingsScreen(
                    preferences = userPreferences,
                    categories = categories,
                    fuelAnalytics = fuelAnalytics,
                    onSetFuelTrackingEnabled = viewModel::setFuelTrackingEnabled,
                    onSetDefaultFuelType = viewModel::setDefaultFuelType,
                    onSetVehicleName = viewModel::setVehicleName,
                    onUpdateDashboardConfig = viewModel::updateDashboardConfig,
                    onSetCategoryFuelFlag = viewModel::setCategoryFuelFlag,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = AppRoute.Categories.route,
                enterTransition = { subEnterTransition },
                exitTransition = { subExitTransition },
                popEnterTransition = { subPopEnterTransition },
                popExitTransition = { subPopExitTransition }
            ) {
                CategoriesScreen(
                    categories = categories,
                    currencySymbol = userPreferences.currency.symbol,
                    onBack = { navController.popBackStack() },
                    onSaveCategory = viewModel::saveCategory,
                    onSetArchived = viewModel::setCategoryArchived
                )
            }
            composable(
                route = AppRoute.Statistics.route,
                enterTransition = { subEnterTransition },
                exitTransition = { subExitTransition },
                popEnterTransition = { subPopEnterTransition },
                popExitTransition = { subPopExitTransition }
            ) {
                StatisticsScreen(
                    selectedMonth = selectedMonth,
                    monthlySummary = summary,
                    trendPoints = trendPoints,
                    yearExpenseBreakdown = yearExpenseBreakdown,
                    fuelAnalytics = fuelAnalytics,
                    vehicleName = userPreferences.vehicleName,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = AppRoute.Backup.route,
                enterTransition = { subEnterTransition },
                exitTransition = { subExitTransition },
                popEnterTransition = { subPopEnterTransition },
                popExitTransition = { subPopExitTransition }
            ) {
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
