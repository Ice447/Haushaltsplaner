package de.haushaltsplaner.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import de.haushaltsplaner.app.data.BudgetRepository
import de.haushaltsplaner.app.data.DashboardConfig
import de.haushaltsplaner.app.data.UserPreferences
import de.haushaltsplaner.app.data.UserPreferencesStore
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.RecurringRuleEntity
import de.haushaltsplaner.app.data.db.RecurringRuleWithCategory
import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.FuelType
import de.haushaltsplaner.app.data.model.ThemeMode
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.BudgetCalculator
import de.haushaltsplaner.app.domain.CategoryBreakdown
import de.haushaltsplaner.app.domain.FuelAnalytics
import de.haushaltsplaner.app.domain.FuelCalculator
import de.haushaltsplaner.app.domain.MonthlySummary
import de.haushaltsplaner.app.domain.MonthlyTrendPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    val repository: BudgetRepository,
    val preferencesStore: UserPreferencesStore
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = preferencesStore.preferences

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    val categories: StateFlow<List<CategoryEntity>> = repository.observeAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recurringRules: StateFlow<List<RecurringRuleWithCategory>> =
        repository.observeAllRecurringRules()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val overallBudgetCents: StateFlow<Long?> = repository.observeSettings()
        .map { it?.monthlyOverallBudgetCents }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val monthTransactions: StateFlow<List<TransactionWithCategory>> = _selectedMonth
        .flatMapLatest { month ->
            repository.observeMonthTransactions(month)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monthlySummary: StateFlow<MonthlySummary> = combine(
        monthTransactions,
        overallBudgetCents
    ) { txs, budget ->
        BudgetCalculator.computeMonthlySummary(txs, budget)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BudgetCalculator.computeMonthlySummary(emptyList(), null)
    )

    val trendPoints: StateFlow<List<MonthlyTrendPoint>> = _selectedMonth
        .flatMapLatest { selected ->
            val months = (5 downTo 0).map { selected.minusMonths(it.toLong()) }
            repository.observeMonthsTransactions(months).map { txs ->
                BudgetCalculator.computeMonthlyTrend(months, txs)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val yearExpenseBreakdown: StateFlow<List<CategoryBreakdown>> = _selectedMonth
        .flatMapLatest { selected ->
            repository.observeYearTransactions(selected.year).map { txs ->
                BudgetCalculator.computeCategoryBreakdown(
                    transactions = txs,
                    type = TransactionType.EXPENSE,
                    includeBudget = false
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val yearIncomeBreakdown: StateFlow<List<CategoryBreakdown>> = _selectedMonth
        .flatMapLatest { selected ->
            repository.observeYearTransactions(selected.year).map { txs ->
                BudgetCalculator.computeCategoryBreakdown(
                    transactions = txs,
                    type = TransactionType.INCOME,
                    includeBudget = false
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fuelAnalytics: StateFlow<FuelAnalytics> = repository.observeFuelTransactions()
        .map { items -> FuelCalculator.compute(items.map { it.transaction }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FuelAnalytics())

    val latestOdometerKm: StateFlow<Int?> = fuelAnalytics
        .map { it.latestOdometerKm }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            repository.seedDefaultCategoriesIfNeeded()
            repository.ensureDefaultFuelCategoryIfNeeded(
                alreadySeeded = preferencesStore.isFuelCategorySeeded(),
                markSeeded = preferencesStore::markFuelCategorySeeded
            )
            repository.ensureRecurringForMonth(_selectedMonth.value)
        }
    }

    fun selectMonth(month: YearMonth) {
        _selectedMonth.value = month
        viewModelScope.launch {
            repository.ensureRecurringForMonth(month)
        }
    }

    fun previousMonth() = selectMonth(_selectedMonth.value.minusMonths(1))

    fun nextMonth() = selectMonth(_selectedMonth.value.plusMonths(1))

    fun jumpToCurrentMonth() = selectMonth(YearMonth.now())

    fun saveTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.saveTransaction(transaction)
        }
    }

    fun deleteTransaction(
        transaction: TransactionEntity,
        onDeleted: (TransactionEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.removeTransaction(transaction)
            onDeleted(transaction)
        }
    }

    fun restoreTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.restoreTransaction(transaction)
        }
    }

    fun saveRecurringRule(rule: RecurringRuleEntity) {
        viewModelScope.launch {
            repository.saveRecurringRule(rule, _selectedMonth.value)
        }
    }

    fun toggleRecurringRule(id: Long, active: Boolean) {
        viewModelScope.launch {
            repository.setRecurringRuleActive(id, active, _selectedMonth.value)
        }
    }

    fun deleteRecurringRule(id: Long) {
        viewModelScope.launch {
            repository.deleteRecurringRule(id)
        }
    }

    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.saveCategory(category)
        }
    }

    fun setCategoryArchived(id: Long, archived: Boolean) {
        viewModelScope.launch {
            repository.setCategoryArchived(id, archived)
        }
    }

    fun setCategoryFuelFlag(id: Long, isFuel: Boolean) {
        viewModelScope.launch {
            repository.setCategoryFuelFlag(id, isFuel)
        }
    }

    fun setFuelTrackingEnabled(enabled: Boolean) {
        preferencesStore.setFuelTrackingEnabled(enabled)
    }

    fun setDefaultFuelType(fuelType: FuelType) {
        preferencesStore.setDefaultFuelType(fuelType)
    }

    fun setVehicleName(name: String) {
        preferencesStore.setVehicleName(name)
    }

    fun setOverallMonthlyBudget(budgetCents: Long?) {
        viewModelScope.launch {
            repository.setOverallMonthlyBudget(budgetCents)
        }
    }

    fun refreshCurrentMonthRecurring() {
        viewModelScope.launch {
            repository.ensureRecurringForMonth(_selectedMonth.value)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        preferencesStore.setThemeMode(mode)
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        preferencesStore.update(transform)
    }

    fun updateDashboardConfig(transform: (DashboardConfig) -> DashboardConfig) {
        preferencesStore.updateDashboardConfig(transform)
    }

    fun resetDashboardConfig() {
        preferencesStore.resetDashboardConfig()
    }

    class Factory(
        private val repository: BudgetRepository,
        private val preferencesStore: UserPreferencesStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, preferencesStore) as T
        }
    }
}
