package de.haushaltsplaner.app.data

import android.content.Context
import de.haushaltsplaner.app.data.model.AppColorPalette
import de.haushaltsplaner.app.data.model.DashboardWidget
import de.haushaltsplaner.app.data.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DashboardConfig(
    val widgetOrder: List<DashboardWidget> = DashboardWidget.entries,
    val hiddenWidgets: Set<DashboardWidget> = setOf(DashboardWidget.TREND_MINI),
    val showRecurringSplit: Boolean = true,
    val showDonutChart: Boolean = true,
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
            "recent=$recentCount"
        ).joinToString(";")
    }

    companion object {
        val VALID_RECENT_COUNTS = listOf(3, 5, 10)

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
            } ?: setOf(DashboardWidget.TREND_MINI)

            val showSplit = pairs["split"]?.toBooleanStrictOrNull() ?: true
            val showDonut = pairs["donut"]?.toBooleanStrictOrNull() ?: true
            val rawRecent = pairs["recent"]?.toIntOrNull() ?: 5
            val recent = if (rawRecent in VALID_RECENT_COUNTS) rawRecent else 5

            return DashboardConfig(
                widgetOrder = fullOrder,
                hiddenWidgets = parsedHidden,
                showRecurringSplit = showSplit,
                showDonutChart = showDonut,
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
        val rawDashboard = prefs.getString(KEY_DASHBOARD_CONFIG, null)
        val dashboardConfig = DashboardConfig.decode(rawDashboard)
        return UserPreferences(
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            colorPalette = colorPalette,
            amoledDark = amoledDark,
            dashboardConfig = dashboardConfig
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _preferences.value = _preferences.value.copy(themeMode = mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        _preferences.value = _preferences.value.copy(dynamicColor = enabled)
    }

    fun setColorPalette(palette: AppColorPalette) {
        prefs.edit().putString(KEY_COLOR_PALETTE, palette.name).apply()
        _preferences.value = _preferences.value.copy(colorPalette = palette)
    }

    fun setAmoledDark(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AMOLED_DARK, enabled).apply()
        _preferences.value = _preferences.value.copy(amoledDark = enabled)
    }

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
        prefs.edit()
            .putString(KEY_THEME_MODE, preferences.themeMode.name)
            .putBoolean(KEY_DYNAMIC_COLOR, preferences.dynamicColor)
            .putString(KEY_COLOR_PALETTE, preferences.colorPalette.name)
            .putBoolean(KEY_AMOLED_DARK, preferences.amoledDark)
            .putString(KEY_DASHBOARD_CONFIG, preferences.dashboardConfig.encode())
            .apply()
        _preferences.value = preferences
    }

    companion object {
        private const val PREFS_NAME = "haushaltsplaner_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_COLOR_PALETTE = "color_palette"
        private const val KEY_AMOLED_DARK = "amoled_dark"
        private const val KEY_DASHBOARD_CONFIG = "dashboard_config"
    }
}
