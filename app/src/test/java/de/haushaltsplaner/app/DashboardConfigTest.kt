package de.haushaltsplaner.app

import de.haushaltsplaner.app.data.DashboardConfig
import de.haushaltsplaner.app.data.model.DashboardWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardConfigTest {

    @Test
    fun defaultConfigHasExpectedValues() {
        val config = DashboardConfig()
        assertEquals(DashboardWidget.entries, config.widgetOrder)
        assertTrue(DashboardWidget.TREND_MINI in config.hiddenWidgets)
        assertTrue(DashboardWidget.UPCOMING_RECURRING in config.hiddenWidgets)
        assertTrue(DashboardWidget.TOP_EXPENSES in config.hiddenWidgets)
        assertTrue(config.showRecurringSplit)
        assertTrue(config.showDonutChart)
        assertTrue(config.showFuelConsumption)
        assertTrue(config.showFuelCostPer100Km)
        assertTrue(config.showOdometerGraph)
        assertEquals(5, config.recentCount)
        assertFalse(DashboardWidget.TREND_MINI in config.visibleWidgets())
        assertTrue(DashboardWidget.FUEL_OVERVIEW in config.visibleWidgets())
        assertTrue(DashboardWidget.SAVINGS_RATE in config.visibleWidgets())
    }

    @Test
    fun encodeDecodeRoundTripPreservesCustomization() {
        val original = DashboardConfig(
            widgetOrder = listOf(
                DashboardWidget.RECENT_TRANSACTIONS,
                DashboardWidget.SUMMARY,
                DashboardWidget.TREND_MINI,
                DashboardWidget.FUEL_OVERVIEW,
                DashboardWidget.SAVINGS_RATE,
                DashboardWidget.UPCOMING_RECURRING,
                DashboardWidget.TOP_EXPENSES,
                DashboardWidget.BUDGET,
                DashboardWidget.CATEGORY_CHART
            ),
            hiddenWidgets = setOf(DashboardWidget.BUDGET),
            showRecurringSplit = false,
            showDonutChart = false,
            showFuelConsumption = false,
            showFuelCostPer100Km = true,
            showOdometerGraph = false,
            recentCount = 10
        )

        val decoded = DashboardConfig.decode(original.encode())
        assertEquals(original, decoded)
    }

    @Test
    fun decodeRecoversFromUnknownAndMissingEntries() {
        val decoded = DashboardConfig.decode("order=UNKNOWN,SUMMARY;hidden=BOGUS;split=false;recent=99")
        assertEquals(DashboardWidget.SUMMARY, decoded.widgetOrder.first())
        assertEquals(DashboardWidget.entries.size, decoded.widgetOrder.size)
        assertTrue(decoded.hiddenWidgets.isEmpty())
        assertFalse(decoded.showRecurringSplit)
        assertTrue(decoded.showDonutChart)
        assertEquals(5, decoded.recentCount)
    }

    @Test
    fun moveAndToggleRespectBounds() {
        val config = DashboardConfig()
        assertEquals(config, config.moveWidget(DashboardWidget.SUMMARY, -1))
        val moved = config.moveWidget(DashboardWidget.SUMMARY, 1)
        assertEquals(DashboardWidget.BUDGET, moved.widgetOrder[0])
        assertEquals(DashboardWidget.SUMMARY, moved.widgetOrder[1])

        val toggled = moved.toggleWidget(DashboardWidget.TREND_MINI)
        assertTrue(DashboardWidget.TREND_MINI in toggled.visibleWidgets())
        val toggledBack = toggled.toggleWidget(DashboardWidget.TREND_MINI)
        assertFalse(DashboardWidget.TREND_MINI in toggledBack.visibleWidgets())
    }
}
