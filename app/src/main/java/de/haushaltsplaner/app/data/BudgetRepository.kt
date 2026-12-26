package de.haushaltsplaner.app.data

import androidx.room.withTransaction
import de.haushaltsplaner.app.data.db.AppDatabase
import de.haushaltsplaner.app.data.db.AppSettingsEntity
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.RecurringRuleEntity
import de.haushaltsplaner.app.data.db.RecurringRuleWithCategory
import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.RecurringSchedule
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

class BudgetRepository(private val database: AppDatabase) {
    private val categoryDao = database.categoryDao()
    private val recurringRuleDao = database.recurringRuleDao()
    private val transactionDao = database.transactionDao()
    private val settingsDao = database.settingsDao()

    fun observeAllCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    fun observeAllRecurringRules(): Flow<List<RecurringRuleWithCategory>> =
        recurringRuleDao.observeAllWithCategory()

    fun observeSettings(): Flow<AppSettingsEntity?> = settingsDao.observe()

    fun observeMonthTransactions(yearMonth: YearMonth): Flow<List<TransactionWithCategory>> =
        transactionDao.observeMonthWithCategory(DateFormatter.formatYearMonthKey(yearMonth))

    fun observeMonthsTransactions(months: List<YearMonth>): Flow<List<TransactionWithCategory>> =
        transactionDao.observeMonthsWithCategory(months.map(DateFormatter::formatYearMonthKey))

    fun observeYearTransactions(year: Int): Flow<List<TransactionWithCategory>> =
        transactionDao.observeYearWithCategory("$year-%")

    fun observeFuelTransactions(): Flow<List<TransactionWithCategory>> =
        transactionDao.observeFuelTransactions()

    suspend fun getMonthTransactions(yearMonth: YearMonth): List<TransactionWithCategory> =
        transactionDao.getMonthWithCategory(DateFormatter.formatYearMonthKey(yearMonth))

    suspend fun getYearTransactions(year: Int): List<TransactionWithCategory> =
        transactionDao.getYearWithCategory("$year-%")

    suspend fun getAllCategories(): List<CategoryEntity> = categoryDao.getAll()
    suspend fun getAllRecurringRules(): List<RecurringRuleEntity> = recurringRuleDao.getAll()
    suspend fun getAllTransactions(): List<TransactionEntity> = transactionDao.getAll()
    suspend fun getSettings(): AppSettingsEntity? = settingsDao.get()

    suspend fun seedDefaultCategoriesIfNeeded() {
        if (categoryDao.count() > 0) return
        val defaults = listOf(
            CategoryEntity(name = "Wohnen", type = TransactionType.EXPENSE, iconKey = "home", colorArgb = 0xFF3B82F6, sortOrder = 0),
            CategoryEntity(name = "Lebensmittel", type = TransactionType.EXPENSE, iconKey = "shopping_cart", colorArgb = 0xFF10B981, sortOrder = 1),
            CategoryEntity(name = "Mobilität", type = TransactionType.EXPENSE, iconKey = "directions_car", colorArgb = 0xFFF59E0B, sortOrder = 2),
            CategoryEntity(name = "Tanken", type = TransactionType.EXPENSE, iconKey = "local_gas_station", colorArgb = 0xFFF97316, sortOrder = 3, isFuelCategory = true),
            CategoryEntity(name = "Gastronomie", type = TransactionType.EXPENSE, iconKey = "restaurant", colorArgb = 0xFFEF4444, sortOrder = 4),
            CategoryEntity(name = "Abos & Verträge", type = TransactionType.EXPENSE, iconKey = "subscriptions", colorArgb = 0xFF8B5CF6, sortOrder = 5),
            CategoryEntity(name = "Gesundheit", type = TransactionType.EXPENSE, iconKey = "favorite", colorArgb = 0xFFEC4899, sortOrder = 6),
            CategoryEntity(name = "Shopping", type = TransactionType.EXPENSE, iconKey = "shopping_bag", colorArgb = 0xFFF97316, sortOrder = 7),
            CategoryEntity(name = "Freizeit", type = TransactionType.EXPENSE, iconKey = "sports_esports", colorArgb = 0xFF06B6D4, sortOrder = 8),
            CategoryEntity(name = "Sonstiges", type = TransactionType.EXPENSE, iconKey = "category", colorArgb = 0xFF64748B, sortOrder = 9),
            CategoryEntity(name = "Gehalt", type = TransactionType.INCOME, iconKey = "work", colorArgb = 0xFF059669, sortOrder = 0),
            CategoryEntity(name = "Nebenjob", type = TransactionType.INCOME, iconKey = "payments", colorArgb = 0xFF0EA5E9, sortOrder = 1),
            CategoryEntity(name = "Sonstiges", type = TransactionType.INCOME, iconKey = "savings", colorArgb = 0xFF6366F1, sortOrder = 2)
        )
        categoryDao.insertAll(defaults)
    }

    suspend fun ensureDefaultFuelCategoryIfNeeded(alreadySeeded: Boolean, markSeeded: () -> Unit) {
        if (alreadySeeded) return
        if (categoryDao.countFuelCategories() == 0) {
            categoryDao.insert(
                CategoryEntity(
                    name = "Tanken",
                    type = TransactionType.EXPENSE,
                    iconKey = "local_gas_station",
                    colorArgb = 0xFFF97316,
                    sortOrder = 3,
                    isFuelCategory = true
                )
            )
        }
        markSeeded()
    }

    suspend fun ensureRecurringForMonth(yearMonth: YearMonth) {
        val activeRules = recurringRuleDao.getActive()
        if (activeRules.isEmpty()) return
        for (rule in activeRules) {
            generateMissingForRule(rule, yearMonth)
        }
    }

    private suspend fun generateMissingForRule(rule: RecurringRuleEntity, yearMonth: YearMonth) {
        if (!rule.isActive) return
        val dueDates = RecurringSchedule.dueDatesForMonth(rule, yearMonth)
        if (dueDates.isEmpty()) return

        val ymKey = DateFormatter.formatYearMonthKey(yearMonth)
        val existingKeys = transactionDao.getOccurrenceKeysForMonth(ymKey).toSet()

        // Protect a manually edited single-month occurrence even if the rule's dayOfMonth changed.
        if (dueDates.size == 1 && ymKey in transactionDao.getManuallyEditedYearMonthsForRule(rule.id)) {
            return
        }

        val toInsert = mutableListOf<TransactionEntity>()
        for (date in dueDates) {
            val occKey = "${rule.id}:$date"
            if (occKey !in existingKeys) {
                toInsert.add(
                    TransactionEntity(
                        title = rule.title,
                        amountCents = rule.amountCents,
                        type = rule.type,
                        categoryId = rule.categoryId,
                        dateEpochDay = date.toEpochDay(),
                        yearMonth = ymKey,
                        note = rule.note,
                        recurringRuleId = rule.id,
                        occurrenceKey = occKey,
                        isSkipped = false,
                        isManuallyEdited = false
                    )
                )
            }
        }

        if (toInsert.isNotEmpty()) {
            transactionDao.insertAllIgnore(toInsert)
        }
    }

    suspend fun saveTransaction(transaction: TransactionEntity): Long {
        return if (transaction.id == 0L) {
            transactionDao.insert(transaction)
        } else {
            transactionDao.update(transaction)
            transaction.id
        }
    }

    /**
     * Deletes a regular transaction permanently, or marks a recurring occurrence as skipped
     * so it is not re-created automatically when reopening the month.
     */
    suspend fun removeTransaction(transaction: TransactionEntity) {
        if (transaction.recurringRuleId != null && transaction.occurrenceKey != null) {
            transactionDao.setSkipped(transaction.id, skipped = true)
        } else {
            transactionDao.deleteById(transaction.id)
        }
    }

    suspend fun restoreTransaction(transaction: TransactionEntity) {
        if (transaction.recurringRuleId != null && transaction.occurrenceKey != null) {
            transactionDao.setSkipped(transaction.id, skipped = false)
        } else {
            transactionDao.insert(transaction.copy(id = 0))
        }
    }

    suspend fun saveRecurringRule(rule: RecurringRuleEntity, currentMonth: YearMonth): Long {
        return database.withTransaction {
            val isUpdate = rule.id != 0L
            val savedId = if (isUpdate) {
                recurringRuleDao.update(rule)
                rule.id
            } else {
                recurringRuleDao.insert(rule)
            }
            val savedRule = rule.copy(id = savedId)

            if (isUpdate) {
                val existingMonths = transactionDao.getDistinctYearMonthsForRule(savedId)
                    .mapNotNull { runCatching { YearMonth.parse(it) }.getOrNull() }
                if (savedRule.isActive) {
                    // Replace only untouched generated occurrences; manual edits and skipped months stay intact.
                    transactionDao.deleteUntouchedOccurrencesForRule(savedId)
                    (existingMonths + currentMonth).toSet().forEach { month ->
                        generateMissingForRule(savedRule, month)
                    }
                } else {
                    transactionDao.deleteUntouchedOccurrencesForRuleFromMonth(
                        ruleId = savedId,
                        fromYearMonth = DateFormatter.formatYearMonthKey(currentMonth)
                    )
                }
            } else if (savedRule.isActive) {
                generateMissingForRule(savedRule, currentMonth)
            }
            savedId
        }
    }

    suspend fun setRecurringRuleActive(id: Long, active: Boolean, currentMonth: YearMonth) {
        database.withTransaction {
            recurringRuleDao.setActive(id, active)
            if (!active) {
                transactionDao.deleteUntouchedOccurrencesForRuleFromMonth(
                    ruleId = id,
                    fromYearMonth = DateFormatter.formatYearMonthKey(currentMonth)
                )
            } else {
                recurringRuleDao.getById(id)?.let { rule ->
                    generateMissingForRule(rule, currentMonth)
                }
            }
        }
    }

    suspend fun deleteRecurringRule(id: Long) {
        recurringRuleDao.deleteById(id)
    }

    suspend fun saveCategory(category: CategoryEntity): Long {
        return if (category.id == 0L) {
            categoryDao.insert(category)
        } else {
            categoryDao.update(category)
            category.id
        }
    }

    suspend fun setCategoryArchived(id: Long, archived: Boolean) {
        categoryDao.setArchived(id, archived)
    }

    suspend fun setCategoryFuelFlag(id: Long, isFuel: Boolean) {
        categoryDao.setFuelCategory(id, isFuel)
    }

    suspend fun setOverallMonthlyBudget(budgetCents: Long?) {
        settingsDao.upsert(AppSettingsEntity(id = 1, monthlyOverallBudgetCents = budgetCents?.takeIf { it > 0L }))
    }

    suspend fun replaceAllData(
        categories: List<CategoryEntity>,
        rules: List<RecurringRuleEntity>,
        transactions: List<TransactionEntity>,
        settings: AppSettingsEntity
    ) {
        database.withTransaction {
            transactionDao.deleteAll()
            recurringRuleDao.deleteAll()
            categoryDao.deleteAll()
            settingsDao.deleteAll()

            categoryDao.insertAll(categories)
            recurringRuleDao.insertAll(rules)
            transactionDao.insertAllReplace(transactions)
            settingsDao.upsert(settings)
        }
    }
}
