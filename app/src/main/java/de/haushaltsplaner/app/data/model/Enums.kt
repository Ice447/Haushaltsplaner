package de.haushaltsplaner.app.data.model

enum class TransactionType(val label: String) {
    EXPENSE("Ausgabe"),
    INCOME("Einnahme")
}

enum class RecurrenceFrequency(val label: String, val shortLabel: String) {
    MONTHLY("Monatlich", "mtl."),
    WEEKLY("Wöchentlich", "wöch."),
    QUARTERLY("Vierteljährlich", "vj."),
    YEARLY("Jährlich", "jährl.")
}
