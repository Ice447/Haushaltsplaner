package de.haushaltsplaner.app.data.model

enum class TransactionType(val label: String) {
    EXPENSE("Ausgabe"),
    INCOME("Einnahme")
}

enum class RecurrenceFrequency(val label: String, val shortLabel: String) {
    MONTHLY("Monatlich", "mtl."),
    WEEKLY("Wöchentlich", "wöch."),
    QUARTERLY("Vierteljährlich", "vj."),
    SEMI_ANNUAL("Halbjährlich", "halbj."),
    YEARLY("Jährlich", "jährl."),
    CUSTOM("Benutzerdefiniert", "ind.")
}

enum class CustomIntervalUnit(val singularLabel: String, val pluralLabel: String) {
    DAYS("Tag", "Tage"),
    WEEKS("Woche", "Wochen"),
    MONTHS("Monat", "Monate"),
    YEARS("Jahr", "Jahre")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Hell"),
    DARK("Dunkel")
}

enum class AppColorPalette(val label: String, val previewArgb: Long) {
    GOOGLE_BLUE("Google Blau", 0xFF1A73E8),
    EMERALD("Smaragd", 0xFF1B6B5A),
    KEEP_AMBER("Bernstein", 0xFFB06000),
    LAVENDER("Lavendel", 0xFF6750A4),
    TERRACOTTA("Koralle", 0xFF9C4146),
    OCEAN("Ozean", 0xFF006874)
}

enum class AnimationSpeed(val label: String, val durationMs: Int) {
    OFF("Aus", 0),
    FAST("Schnell", 110),
    NORMAL("Normal", 200)
}

enum class FuelType(val label: String, val unit: String) {
    SUPER_E10("Super E10", "L"),
    SUPER_E5("Super E5", "L"),
    SUPER_PLUS("Super Plus", "L"),
    DIESEL("Diesel", "L"),
    ELECTRIC("Strom", "kWh"),
    LPG("Autogas (LPG)", "L"),
    CNG("Erdgas (CNG)", "kg"),
    OTHER("Sonstiger", "L")
}

enum class AppCurrency(val symbol: String, val code: String, val label: String) {
    EUR("€", "EUR", "Euro (€)"),
    CHF("CHF", "CHF", "Franken (CHF)"),
    USD("$", "USD", "US-Dollar ($)"),
    GBP("£", "GBP", "Pfund (£)")
}

enum class StartTab(val route: String, val label: String) {
    DASHBOARD("dashboard", "Übersicht"),
    TRANSACTIONS("transactions", "Buchungen"),
    RECURRING("recurring", "Fixkosten")
}

enum class DashboardWidget(val title: String, val subtitle: String) {
    SUMMARY("Monatssaldo", "Saldo, Einnahmen & Ausgaben"),
    BUDGET("Monatsbudget", "Fortschritt & Restbetrag"),
    SAVINGS_RATE("Sparquote & Tagesschnitt", "Sparquote, Ø Ausgaben/Tag & Prognose"),
    CATEGORY_CHART("Ausgaben nach Kategorie", "Diagramm & Kategorie-Limits"),
    TREND_MINI("6-Monats-Verlauf", "Einnahmen vs. Ausgaben im Trend"),
    FUEL_OVERVIEW("Tanken & Verbrauch", "Ø Verbrauch/100 km, Kosten/100 km & Kilometer-Graph"),
    UPCOMING_RECURRING("Anstehende Fixkosten", "Noch fällige Dauerposten in diesem Monat"),
    TOP_EXPENSES("Größte Ausgaben", "Die größten Einzelausgaben dieses Monats"),
    RECENT_TRANSACTIONS("Letzte Buchungen", "Aktuelle Einträge dieses Monats")
}
