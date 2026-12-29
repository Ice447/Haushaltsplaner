package de.haushaltsplaner.app.data.model

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income")
}

enum class RecurrenceFrequency(val label: String, val shortLabel: String) {
    MONTHLY("Monthly", "mo."),
    WEEKLY("Weekly", "wk."),
    QUARTERLY("Quarterly", "qtr."),
    SEMI_ANNUAL("Semi-annual", "semi-ann."),
    YEARLY("Yearly", "yr."),
    CUSTOM("Custom", "cust.")
}

enum class CustomIntervalUnit(val singularLabel: String, val pluralLabel: String) {
    DAYS("day", "days"),
    WEEKS("week", "weeks"),
    MONTHS("month", "months"),
    YEARS("year", "years")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppColorPalette(val label: String, val previewArgb: Long) {
    GOOGLE_BLUE("Google Blue", 0xFF1A73E8),
    EMERALD("Emerald", 0xFF1B6B5A),
    KEEP_AMBER("Amber", 0xFFB06000),
    LAVENDER("Lavender", 0xFF6750A4),
    TERRACOTTA("Coral", 0xFF9C4146),
    OCEAN("Ocean", 0xFF006874)
}

enum class AnimationSpeed(val label: String, val durationMs: Int) {
    OFF("Off", 0),
    FAST("Fast", 110),
    NORMAL("Normal", 200)
}

enum class FuelType(val label: String, val unit: String) {
    SUPER_E10("Super E10", "L"),
    SUPER_E5("Super E5", "L"),
    SUPER_PLUS("Super Plus", "L"),
    DIESEL("Diesel", "L"),
    ELECTRIC("Electric", "kWh"),
    LPG("LPG", "L"),
    CNG("CNG", "kg"),
    OTHER("Other", "L")
}

enum class AppCurrency(val symbol: String, val code: String, val label: String) {
    EUR("€", "EUR", "Euro (€)"),
    CHF("CHF", "CHF", "Swiss Franc (CHF)"),
    USD("$", "USD", "US Dollar ($)"),
    GBP("£", "GBP", "British Pound (£)")
}

enum class StartTab(val route: String, val label: String) {
    DASHBOARD("dashboard", "Overview"),
    TRANSACTIONS("transactions", "Transactions"),
    RECURRING("recurring", "Recurring")
}

enum class DashboardWidget(val title: String, val subtitle: String) {
    SUMMARY("Monthly Balance", "Balance, income & expenses"),
    BUDGET("Monthly Budget", "Progress & remaining amount"),
    SAVINGS_RATE("Savings Rate & Daily Average", "Savings rate, avg. spend/day & forecast"),
    CATEGORY_CHART("Spending by Category", "Chart & category limits"),
    TREND_MINI("6-Month Trend", "Income vs. expenses over time"),
    FUEL_OVERVIEW("Fuel & Consumption", "Avg. consumption/100 km, cost/100 km & trip chart"),
    UPCOMING_RECURRING("Upcoming Recurring", "Due recurring items this month"),
    TOP_EXPENSES("Top Expenses", "Largest single expenses this month"),
    RECENT_TRANSACTIONS("Recent Transactions", "Latest entries this month")
}
