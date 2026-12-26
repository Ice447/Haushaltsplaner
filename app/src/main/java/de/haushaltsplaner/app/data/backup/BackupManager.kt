package de.haushaltsplaner.app.data.backup

import de.haushaltsplaner.app.data.BudgetRepository
import de.haushaltsplaner.app.data.DashboardConfig
import de.haushaltsplaner.app.data.UserPreferences
import de.haushaltsplaner.app.data.UserPreferencesStore
import de.haushaltsplaner.app.data.db.AppSettingsEntity
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.RecurringRuleEntity
import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.AnimationSpeed
import de.haushaltsplaner.app.data.model.AppColorPalette
import de.haushaltsplaner.app.data.model.AppCurrency
import de.haushaltsplaner.app.data.model.CustomIntervalUnit
import de.haushaltsplaner.app.data.model.FuelType
import de.haushaltsplaner.app.data.model.RecurrenceFrequency
import de.haushaltsplaner.app.data.model.StartTab
import de.haushaltsplaner.app.data.model.ThemeMode
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.MoneyFormatter
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.time.LocalDate
import java.time.YearMonth

data class ExportedBackup(
    val json: String,
    val contentHash: String,
    val transactionCount: Int,
    val recurringRuleCount: Int
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: String = LocalDate.now().toString(),
    val categories: List<CategoryBackup>,
    val recurringRules: List<RecurringRuleBackup>,
    val transactions: List<TransactionBackup>,
    val settings: SettingsBackup = SettingsBackup()
)

@Serializable
data class CategoryBackup(
    val id: Long,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorArgb: Long,
    val monthlyBudgetCents: Long? = null,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val isFuelCategory: Boolean = false
)

@Serializable
data class RecurringRuleBackup(
    val id: Long,
    val title: String,
    val amountCents: Long,
    val type: String,
    val categoryId: Long,
    val frequency: String,
    val dayOfMonth: Int,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long? = null,
    val isActive: Boolean = true,
    val note: String = "",
    val customIntervalCount: Int = 1,
    val customIntervalUnit: String = CustomIntervalUnit.MONTHS.name
)

@Serializable
data class TransactionBackup(
    val id: Long,
    val title: String,
    val amountCents: Long,
    val type: String,
    val categoryId: Long,
    val dateEpochDay: Long,
    val yearMonth: String,
    val note: String = "",
    val recurringRuleId: Long? = null,
    val occurrenceKey: String? = null,
    val isSkipped: Boolean = false,
    val isManuallyEdited: Boolean = false,
    val fuelType: String? = null,
    val fuelQuantityHundredths: Long? = null,
    val odometerKm: Int? = null,
    val isFullTank: Boolean = true,
    val tripDistanceTenthsKm: Int? = null,
    val missedPreviousRefuel: Boolean = false
)

@Serializable
data class SettingsBackup(
    val monthlyOverallBudgetCents: Long? = null,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val dynamicColor: Boolean = true,
    val colorPalette: String = AppColorPalette.GOOGLE_BLUE.name,
    val amoledDark: Boolean = false,
    val animationSpeed: String = AnimationSpeed.FAST.name,
    val swipeUpToAddEnabled: Boolean = true,
    val autoFocusAmountEnabled: Boolean = true,
    val defaultTransactionType: String = TransactionType.EXPENSE.name,
    val hapticFeedbackEnabled: Boolean = true,
    val currency: String = AppCurrency.EUR.name,
    val compactListMode: Boolean = false,
    val showDailyTotals: Boolean = true,
    val confirmBeforeDelete: Boolean = false,
    val startTab: String = StartTab.DASHBOARD.name,
    val fuelTrackingEnabled: Boolean = true,
    val defaultFuelType: String = FuelType.SUPER_E10.name,
    val vehicleName: String = "",
    val dashboardConfigEncoded: String? = null
)

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: BackupPayload): String = json.encodeToString(payload)

    fun contentFingerprint(payload: BackupPayload): String {
        val normalized = json.encodeToString(payload.copy(exportedAt = ""))
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun decode(rawJson: String): BackupPayload {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        require(payload.schemaVersion in 1..1) {
            "Nicht unterstützte Backup-Version: ${payload.schemaVersion}"
        }
        require(payload.categories.isNotEmpty()) {
            "Backup enthält keine Kategorien."
        }
        return payload
    }

    fun toCsv(transactions: List<TransactionWithCategory>): String {
        val sb = StringBuilder()
        // UTF-8 BOM for Excel compatibility
        sb.append('\uFEFF')
        sb.append("Datum;Typ;Kategorie;Beschreibung;Betrag (EUR);Wiederkehrend;Notiz\r\n")

        for (item in transactions.sortedBy { it.transaction.dateEpochDay }) {
            val tx = item.transaction
            val date = DateFormatter.formatDate(tx.dateEpochDay)
            val typeLabel = tx.type.label
            val category = escapeCsv(item.category.name)
            val title = escapeCsv(tx.title.ifBlank { item.category.name })
            val signedCents = if (tx.type == TransactionType.EXPENSE) -tx.amountCents else tx.amountCents
            val amount = MoneyFormatter.formatCsvDecimal(signedCents)
            val recurring = if (tx.recurringRuleId != null) "Ja" else "Nein"
            val note = escapeCsv(tx.note)

            sb.append("$date;$typeLabel;$category;$title;$amount;$recurring;$note\r\n")
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val sanitized = value.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        return if (sanitized.contains(';') || sanitized.contains('"')) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }
}

class BackupManager(
    private val repository: BudgetRepository,
    private val preferencesStore: UserPreferencesStore? = null
) {
    suspend fun exportJson(): String = exportJsonWithMeta().json

    suspend fun exportJsonWithMeta(): ExportedBackup {
        val categories = repository.getAllCategories().map {
            CategoryBackup(
                id = it.id,
                name = it.name,
                type = it.type.name,
                iconKey = it.iconKey,
                colorArgb = it.colorArgb,
                monthlyBudgetCents = it.monthlyBudgetCents,
                isArchived = it.isArchived,
                sortOrder = it.sortOrder,
                isFuelCategory = it.isFuelCategory
            )
        }
        val rules = repository.getAllRecurringRules().map {
            RecurringRuleBackup(
                id = it.id,
                title = it.title,
                amountCents = it.amountCents,
                type = it.type.name,
                categoryId = it.categoryId,
                frequency = it.frequency.name,
                dayOfMonth = it.dayOfMonth,
                startDateEpochDay = it.startDateEpochDay,
                endDateEpochDay = it.endDateEpochDay,
                isActive = it.isActive,
                note = it.note,
                customIntervalCount = it.customIntervalCount,
                customIntervalUnit = it.customIntervalUnit.name
            )
        }
        val transactions = repository.getAllTransactions().map {
            TransactionBackup(
                id = it.id,
                title = it.title,
                amountCents = it.amountCents,
                type = it.type.name,
                categoryId = it.categoryId,
                dateEpochDay = it.dateEpochDay,
                yearMonth = it.yearMonth,
                note = it.note,
                recurringRuleId = it.recurringRuleId,
                occurrenceKey = it.occurrenceKey,
                isSkipped = it.isSkipped,
                isManuallyEdited = it.isManuallyEdited,
                fuelType = it.fuelType?.name,
                fuelQuantityHundredths = it.fuelQuantityHundredths,
                odometerKm = it.odometerKm,
                isFullTank = it.isFullTank,
                tripDistanceTenthsKm = it.tripDistanceTenthsKm,
                missedPreviousRefuel = it.missedPreviousRefuel
            )
        }
        val prefs = preferencesStore?.preferences?.value
        val settings = SettingsBackup(
            monthlyOverallBudgetCents = repository.getSettings()?.monthlyOverallBudgetCents,
            themeMode = prefs?.themeMode?.name ?: ThemeMode.SYSTEM.name,
            dynamicColor = prefs?.dynamicColor ?: true,
            colorPalette = prefs?.colorPalette?.name ?: AppColorPalette.GOOGLE_BLUE.name,
            amoledDark = prefs?.amoledDark ?: false,
            animationSpeed = prefs?.animationSpeed?.name ?: AnimationSpeed.FAST.name,
            swipeUpToAddEnabled = prefs?.swipeUpToAddEnabled ?: true,
            autoFocusAmountEnabled = prefs?.autoFocusAmountEnabled ?: true,
            defaultTransactionType = prefs?.defaultTransactionType?.name ?: TransactionType.EXPENSE.name,
            hapticFeedbackEnabled = prefs?.hapticFeedbackEnabled ?: true,
            currency = prefs?.currency?.name ?: AppCurrency.EUR.name,
            compactListMode = prefs?.compactListMode ?: false,
            showDailyTotals = prefs?.showDailyTotals ?: true,
            confirmBeforeDelete = prefs?.confirmBeforeDelete ?: false,
            startTab = prefs?.startTab?.name ?: StartTab.DASHBOARD.name,
            fuelTrackingEnabled = prefs?.fuelTrackingEnabled ?: true,
            defaultFuelType = prefs?.defaultFuelType?.name ?: FuelType.SUPER_E10.name,
            vehicleName = prefs?.vehicleName ?: "",
            dashboardConfigEncoded = prefs?.dashboardConfig?.encode()
        )

        val payload = BackupPayload(
            schemaVersion = 1,
            exportedAt = LocalDate.now().toString(),
            categories = categories,
            recurringRules = rules,
            transactions = transactions,
            settings = settings
        )
        return ExportedBackup(
            json = BackupSerializer.encode(payload),
            contentHash = BackupSerializer.contentFingerprint(payload),
            transactionCount = transactions.size,
            recurringRuleCount = rules.size
        )
    }

    suspend fun importJson(rawJson: String) {
        val payload = BackupSerializer.decode(rawJson)
        val categories = payload.categories.map {
            CategoryEntity(
                id = it.id,
                name = it.name,
                type = TransactionType.valueOf(it.type),
                iconKey = it.iconKey,
                colorArgb = it.colorArgb,
                monthlyBudgetCents = it.monthlyBudgetCents,
                isArchived = it.isArchived,
                sortOrder = it.sortOrder,
                isFuelCategory = it.isFuelCategory
            )
        }
        val rules = payload.recurringRules.map {
            RecurringRuleEntity(
                id = it.id,
                title = it.title,
                amountCents = it.amountCents,
                type = TransactionType.valueOf(it.type),
                categoryId = it.categoryId,
                frequency = RecurrenceFrequency.valueOf(it.frequency),
                dayOfMonth = it.dayOfMonth,
                startDateEpochDay = it.startDateEpochDay,
                endDateEpochDay = it.endDateEpochDay,
                isActive = it.isActive,
                note = it.note,
                customIntervalCount = it.customIntervalCount.coerceAtLeast(1),
                customIntervalUnit = CustomIntervalUnit.entries
                    .firstOrNull { u -> u.name == it.customIntervalUnit }
                    ?: CustomIntervalUnit.MONTHS
            )
        }
        val transactions = payload.transactions.map {
            TransactionEntity(
                id = it.id,
                title = it.title,
                amountCents = it.amountCents,
                type = TransactionType.valueOf(it.type),
                categoryId = it.categoryId,
                dateEpochDay = it.dateEpochDay,
                yearMonth = it.yearMonth,
                note = it.note,
                recurringRuleId = it.recurringRuleId,
                occurrenceKey = it.occurrenceKey,
                isSkipped = it.isSkipped,
                isManuallyEdited = it.isManuallyEdited,
                fuelType = it.fuelType?.let { ft -> FuelType.entries.firstOrNull { e -> e.name == ft } },
                fuelQuantityHundredths = it.fuelQuantityHundredths,
                odometerKm = it.odometerKm,
                isFullTank = it.isFullTank,
                tripDistanceTenthsKm = it.tripDistanceTenthsKm,
                missedPreviousRefuel = it.missedPreviousRefuel
            )
        }
        val settings = AppSettingsEntity(
            id = 1,
            monthlyOverallBudgetCents = payload.settings.monthlyOverallBudgetCents
        )

        repository.replaceAllData(
            categories = categories,
            rules = rules,
            transactions = transactions,
            settings = settings
        )

        preferencesStore?.let { store ->
            val s = payload.settings
            val mode = ThemeMode.entries.firstOrNull { it.name == s.themeMode } ?: ThemeMode.SYSTEM
            val palette = AppColorPalette.entries.firstOrNull { it.name == s.colorPalette }
                ?: AppColorPalette.GOOGLE_BLUE
            val anim = AnimationSpeed.entries.firstOrNull { it.name == s.animationSpeed }
                ?: AnimationSpeed.FAST
            val defaultTxType = TransactionType.entries.firstOrNull { it.name == s.defaultTransactionType }
                ?: TransactionType.EXPENSE
            val currency = AppCurrency.entries.firstOrNull { it.name == s.currency } ?: AppCurrency.EUR
            val startTab = StartTab.entries.firstOrNull { it.name == s.startTab } ?: StartTab.DASHBOARD
            val defaultFuel = FuelType.entries.firstOrNull { it.name == s.defaultFuelType }
                ?: FuelType.SUPER_E10
            val config = DashboardConfig.decode(s.dashboardConfigEncoded)
            store.replaceAll(
                UserPreferences(
                    themeMode = mode,
                    dynamicColor = s.dynamicColor,
                    colorPalette = palette,
                    amoledDark = s.amoledDark,
                    animationSpeed = anim,
                    swipeUpToAddEnabled = s.swipeUpToAddEnabled,
                    autoFocusAmountEnabled = s.autoFocusAmountEnabled,
                    defaultTransactionType = defaultTxType,
                    hapticFeedbackEnabled = s.hapticFeedbackEnabled,
                    currency = currency,
                    compactListMode = s.compactListMode,
                    showDailyTotals = s.showDailyTotals,
                    confirmBeforeDelete = s.confirmBeforeDelete,
                    startTab = startTab,
                    fuelTrackingEnabled = s.fuelTrackingEnabled,
                    defaultFuelType = defaultFuel,
                    vehicleName = s.vehicleName,
                    dashboardConfig = config
                )
            )
        }
    }

    suspend fun exportMonthCsv(yearMonth: YearMonth): String {
        val txs = repository.getMonthTransactions(yearMonth)
        return BackupSerializer.toCsv(txs)
    }

    suspend fun exportYearCsv(year: Int): String {
        val txs = repository.getYearTransactions(year)
        return BackupSerializer.toCsv(txs)
    }
}
