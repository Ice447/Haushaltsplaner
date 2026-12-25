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

enum class DashboardWidget(val title: String, val subtitle: String) {
    SUMMARY("Monatssaldo", "Saldo, Einnahmen & Ausgaben"),
    BUDGET("Monatsbudget", "Fortschritt & Restbetrag"),
    CATEGORY_CHART("Ausgaben nach Kategorie", "Diagramm & Kategorie-Limits"),
    TREND_MINI("6-Monats-Verlauf", "Einnahmen vs. Ausgaben im Trend"),
    RECENT_TRANSACTIONS("Letzte Buchungen", "Aktuelle Einträge dieses Monats")
}
