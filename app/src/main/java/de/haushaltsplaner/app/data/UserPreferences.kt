package de.haushaltsplaner.app.data

import android.content.Context
import de.haushaltsplaner.app.data.model.AnimationSpeed
import de.haushaltsplaner.app.data.model.AppColorPalette
import de.haushaltsplaner.app.data.model.AppCurrency
import de.haushaltsplaner.app.data.model.DashboardWidget
import de.haushaltsplaner.app.data.model.FuelType
import de.haushaltsplaner.app.data.model.StartTab
import de.haushaltsplaner.app.data.model.ThemeMode
import de.haushaltsplaner.app.data.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DashboardConfig(
    val widgetOrder: List<DashboardWidget> = DashboardWidget.entries,
    val hiddenWidgets: Set<DashboardWidget> = DEFAULT_HIDDEN_WIDGETS,
    val showRecurringSplit: Boolean = true,
    val showDonutChart: Boolean = true,
    val showFuelConsumption: Boolean = true,
    val showFuelCostPer100Km: Boolean = true,
    val showOdometerGraph: Boolean = true,
    val recentCount: Int = 5
) {
    fun visibleWidgets(): List<DashboardWidget> =
        widgetOrder.filter { it !in hiddenWidgets }

    fun moveWidget(widget: DashboardWidget, delta: Int): DashboardConfig {
        val currentIndex = widgetOrder.indexOf(widget)
        if (currentIndex == -1) return this
        val targetIndex = (currentIndex + delta).coerceIn(0, widgetOrder.lastIndex)
        if (targetIndex == currentIndex) return this
        val mutable = widgetOrder.toMutableList()
        val item = mutable.removeAt(currentIndex)
        mutable.add(targetIndex, item)
        return copy(widgetOrder = mutable)
    }

    fun toggleWidget(widget: DashboardWidget): DashboardConfig {
        val updated = if (widget in hiddenWidgets) {
            hiddenWidgets - widget
        } else {
            hiddenWidgets + widget
        }
        return copy(hiddenWidgets = updated)
    }

    fun encode(): String {
        val orderPart = widgetOrder.joinToString(",") { it.name }
        val hiddenPart = hiddenWidgets.joinToString(",") { it.name }
        return listOf(
            "order=$orderPart",
            "hidden=$hiddenPart",
            "split=$showRecurringSplit",
            "donut=$showDonutChart",
            "fuelCons=$showFuelConsumption",
            "fuelCost=$showFuelCostPer100Km",
            "fuelOdo=$showOdometerGraph",
            "recent=$recentCount"
        ).joinToString(";")
    }

    companion object {
        val VALID_RECENT_COUNTS = listOf(3, 5, 10)
        val DEFAULT_HIDDEN_WIDGETS: Set<DashboardWidget> = setOf(
            DashboardWidget.TREND_MINI,
            DashboardWidget.UPCOMING_RECURRING,
            DashboardWidget.TOP_EXPENSES
        )

        fun decode(raw: String?): DashboardConfig {
            if (raw.isNullOrBlank()) return DashboardConfig()
            val pairs = raw.split(";")
                .mapNotNull { entry ->
                    val idx = entry.indexOf('=')
                    if (idx <= 0) null else entry.substring(0, idx) to entry.substring(idx + 1)
                }
                .toMap()

            val parsedOrder = pairs["order"]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.mapNotNull { name -> DashboardWidget.entries.firstOrNull { it.name == name } }
                ?.distinct()
                .orEmpty()

            val fullOrder = buildList {
                addAll(parsedOrder)
                DashboardWidget.entries.forEach { widget ->
                    if (widget !in this) add(widget)
                }
            }

            val parsedHidden = pairs["hidden"]?.let { rawHidden ->
                if (rawHidden.isBlank()) {
                    emptySet()
                } else {
                    rawHidden.split(",")
                        .filter { it.isNotBlank() }
                        .mapNotNull { name -> DashboardWidget.entries.firstOrNull { it.name == name } }
                        .toSet()
                }
            } ?: DEFAULT_HIDDEN_WIDGETS

            val showSplit = pairs["split"]?.toBooleanStrictOrNull() ?: true
            val showDonut = pairs["donut"]?.toBooleanStrictOrNull() ?: true
            val showFuelCons = pairs["fuelCons"]?.toBooleanStrictOrNull() ?: true
            val showFuelCost = pairs["fuelCost"]?.toBooleanStrictOrNull() ?: true
            val showFuelOdo = pairs["fuelOdo"]?.toBooleanStrictOrNull() ?: true
            val rawRecent = pairs["recent"]?.toIntOrNull() ?: 5
            val recent = if (rawRecent in VALID_RECENT_COUNTS) rawRecent else 5

            return DashboardConfig(
                widgetOrder = fullOrder,
                hiddenWidgets = parsedHidden,
                showRecurringSplit = showSplit,
                showDonutChart = showDonut,
                showFuelConsumption = showFuelCons,
                showFuelCostPer100Km = showFuelCost,
                showOdometerGraph = showFuelOdo,
                recentCount = recent
            )
        }
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val colorPalette: AppColorPalette = AppColorPalette.GOOGLE_BLUE,
    val amoledDark: Boolean = false,
    val animationSpeed: AnimationSpeed = AnimationSpeed.FAST,
    val swipeUpToAddEnabled: Boolean = true,
    val autoFocusAmountEnabled: Boolean = true,
    val defaultTransactionType: TransactionType = TransactionType.EXPENSE,
    val hapticFeedbackEnabled: Boolean = true,
    val currency: AppCurrency = AppCurrency.EUR,
    val compactListMode: Boolean = false,
    val showDailyTotals: Boolean = true,
    val confirmBeforeDelete: Boolean = false,
    val startTab: StartTab = StartTab.DASHBOARD,
    val fuelTrackingEnabled: Boolean = true,
    val defaultFuelType: FuelType = FuelType.SUPER_E10,
    val vehicleName: String = "",
    val dashboardConfig: DashboardConfig = DashboardConfig()
)

class UserPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(readFromPrefs())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    private fun readFromPrefs(): UserPreferences {
        val rawTheme = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        val dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, true)
        val rawPalette = prefs.getString(KEY_COLOR_PALETTE, AppColorPalette.GOOGLE_BLUE.name)
        val colorPalette = AppColorPalette.entries.firstOrNull { it.name == rawPalette }
            ?: AppColorPalette.GOOGLE_BLUE
        val amoledDark = prefs.getBoolean(KEY_AMOLED_DARK, false)
        val rawAnim = prefs.getString(KEY_ANIMATION_SPEED, AnimationSpeed.FAST.name)
        val animationSpeed = AnimationSpeed.entries.firstOrNull { it.name == rawAnim }
            ?: AnimationSpeed.FAST
        val swipeUpToAdd = prefs.getBoolean(KEY_SWIPE_UP_ADD, true)
        val autoFocusAmount = prefs.getBoolean(KEY_AUTO_FOCUS_AMOUNT, true)
        val rawDefaultType = prefs.getString(KEY_DEFAULT_TX_TYPE, TransactionType.EXPENSE.name)
        val defaultTxType = TransactionType.entries.firstOrNull { it.name == rawDefaultType }
            ?: TransactionType.EXPENSE
        val hapticFeedback = prefs.getBoolean(KEY_HAPTIC_FEEDBACK, true)
        val rawCurrency = prefs.getString(KEY_CURRENCY, AppCurrency.EUR.name)
        val currency = AppCurrency.entries.firstOrNull { it.name == rawCurrency } ?: AppCurrency.EUR
        val compactListMode = prefs.getBoolean(KEY_COMPACT_LIST, false)
        val showDailyTotals = prefs.getBoolean(KEY_SHOW_DAILY_TOTALS, true)
        val confirmBeforeDelete = prefs.getBoolean(KEY_CONFIRM_DELETE, false)
        val rawStartTab = prefs.getString(KEY_START_TAB, StartTab.DASHBOARD.name)
        val startTab = StartTab.entries.firstOrNull { it.name == rawStartTab } ?: StartTab.DASHBOARD
        val fuelEnabled = prefs.getBoolean(KEY_FUEL_ENABLED, true)
        val rawFuelType = prefs.getString(KEY_DEFAULT_FUEL_TYPE, FuelType.SUPER_E10.name)
        val defaultFuelType = FuelType.entries.firstOrNull { it.name == rawFuelType }
            ?: FuelType.SUPER_E10
        val vehicleName = prefs.getString(KEY_VEHICLE_NAME, "") ?: ""
        val rawDashboard = prefs.getString(KEY_DASHBOARD_CONFIG, null)
        val dashboardConfig = DashboardConfig.decode(rawDashboard)
        return UserPreferences(
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            colorPalette = colorPalette,
            amoledDark = amoledDark,
            animationSpeed = animationSpeed,
            swipeUpToAddEnabled = swipeUpToAdd,
            autoFocusAmountEnabled = autoFocusAmount,
            defaultTransactionType = defaultTxType,
            hapticFeedbackEnabled = hapticFeedback,
            currency = currency,
            compactListMode = compactListMode,
            showDailyTotals = showDailyTotals,
            confirmBeforeDelete = confirmBeforeDelete,
            startTab = startTab,
            fuelTrackingEnabled = fuelEnabled,
            defaultFuelType = defaultFuelType,
            vehicleName = vehicleName,
            dashboardConfig = dashboardConfig
        )
    }

    fun isFuelCategorySeeded(): Boolean = prefs.getBoolean(KEY_FUEL_CATEGORY_SEEDED, false)

    fun markFuelCategorySeeded() {
        prefs.edit().putBoolean(KEY_FUEL_CATEGORY_SEEDED, true).apply()
    }

    fun update(transform: (UserPreferences) -> UserPreferences) {
        val updated = transform(_preferences.value)
        writeAll(updated)
        _preferences.value = updated
    }

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    fun setDynamicColor(enabled: Boolean) = update { it.copy(dynamicColor = enabled) }
    fun setColorPalette(palette: AppColorPalette) = update { it.copy(colorPalette = palette) }
    fun setAmoledDark(enabled: Boolean) = update { it.copy(amoledDark = enabled) }
    fun setFuelTrackingEnabled(enabled: Boolean) = update { it.copy(fuelTrackingEnabled = enabled) }
    fun setDefaultFuelType(fuelType: FuelType) = update { it.copy(defaultFuelType = fuelType) }
    fun setVehicleName(name: String) = update { it.copy(vehicleName = name.trim()) }

    fun updateDashboardConfig(transform: (DashboardConfig) -> DashboardConfig) {
        val updated = transform(_preferences.value.dashboardConfig)
        prefs.edit().putString(KEY_DASHBOARD_CONFIG, updated.encode()).apply()
        _preferences.value = _preferences.value.copy(dashboardConfig = updated)
    }

    fun resetDashboardConfig() {
        val defaults = DashboardConfig()
        prefs.edit().putString(KEY_DASHBOARD_CONFIG, defaults.encode()).apply()
        _preferences.value = _preferences.value.copy(dashboardConfig = defaults)
    }

    fun replaceAll(preferences: UserPreferences) {
        writeAll(preferences)
        _preferences.value = preferences
    }

    private fun writeAll(p: UserPreferences) {
        prefs.edit()
            .putString(KEY_THEME_MODE, p.themeMode.name)
            .putBoolean(KEY_DYNAMIC_COLOR, p.dynamicColor)
            .putString(KEY_COLOR_PALETTE, p.colorPalette.name)
            .putBoolean(KEY_AMOLED_DARK, p.amoledDark)
            .putString(KEY_ANIMATION_SPEED, p.animationSpeed.name)
            .putBoolean(KEY_SWIPE_UP_ADD, p.swipeUpToAddEnabled)
            .putBoolean(KEY_AUTO_FOCUS_AMOUNT, p.autoFocusAmountEnabled)
            .putString(KEY_DEFAULT_TX_TYPE, p.defaultTransactionType.name)
            .putBoolean(KEY_HAPTIC_FEEDBACK, p.hapticFeedbackEnabled)
            .putString(KEY_CURRENCY, p.currency.name)
            .putBoolean(KEY_COMPACT_LIST, p.compactListMode)
            .putBoolean(KEY_SHOW_DAILY_TOTALS, p.showDailyTotals)
            .putBoolean(KEY_CONFIRM_DELETE, p.confirmBeforeDelete)
            .putString(KEY_START_TAB, p.startTab.name)
            .putBoolean(KEY_FUEL_ENABLED, p.fuelTrackingEnabled)
            .putString(KEY_DEFAULT_FUEL_TYPE, p.defaultFuelType.name)
            .putString(KEY_VEHICLE_NAME, p.vehicleName)
            .putString(KEY_DASHBOARD_CONFIG, p.dashboardConfig.encode())
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "haushaltsplaner_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_COLOR_PALETTE = "color_palette"
        private const val KEY_AMOLED_DARK = "amoled_dark"
        private const val KEY_ANIMATION_SPEED = "animation_speed"
        private const val KEY_SWIPE_UP_ADD = "swipe_up_add"
        private const val KEY_AUTO_FOCUS_AMOUNT = "auto_focus_amount"
        private const val KEY_DEFAULT_TX_TYPE = "default_tx_type"
        private const val KEY_HAPTIC_FEEDBACK = "haptic_feedback"
        private const val KEY_CURRENCY = "currency"
        private const val KEY_COMPACT_LIST = "compact_list"
        private const val KEY_SHOW_DAILY_TOTALS = "show_daily_totals"
        private const val KEY_CONFIRM_DELETE = "confirm_delete"
        private const val KEY_START_TAB = "start_tab"
        private const val KEY_FUEL_ENABLED = "fuel_enabled"
        private const val KEY_DEFAULT_FUEL_TYPE = "default_fuel_type"
        private const val KEY_VEHICLE_NAME = "vehicle_name"
        private const val KEY_FUEL_CATEGORY_SEEDED = "fuel_category_seeded"
        private const val KEY_DASHBOARD_CONFIG = "dashboard_config"
    }
}
