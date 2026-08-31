package com.jamesalem.expensetracker.data.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jamesalem.expensetracker.data.dao.SubscriptionDao
import com.jamesalem.expensetracker.data.math.AnomalyDetector
import com.jamesalem.expensetracker.data.math.CashflowForecaster
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine
import com.jamesalem.expensetracker.data.math.SafeSpendEngine
import com.jamesalem.expensetracker.data.math.SubscriptionMath
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.model.Budget
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.repository.BudgetRepository
import com.jamesalem.expensetracker.data.repository.ExpenseRepository
import com.jamesalem.expensetracker.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val expenseRepo: ExpenseRepository,
    private val budgetRepo: BudgetRepository,
    private val settingsRepo: SettingsRepository,
    private val subscriptionDao: SubscriptionDao
) : ViewModel() {

    sealed class DashboardUiState {
        data object Loading : DashboardUiState()
        data class Success(
            val expenses: List<Expense>,
            val budgets: List<Budget>,
            val settings: AppSettings,
            val selectedMonth: YearMonth,
            val totalIncome: Double,
            val expenseTotal: Double,
            val billsTotal: Double,
            val totalSpent: Double,
            val spentByCategory: List<Pair<String, Double>>,
            val safeSpendResult: SafeSpendEngine.SafeSpendResult,
            val cashflowForecast: CashflowForecaster.CashflowForecastResult,
            val anomalies: List<AnomalyDetector.AnomalyResult>,
            val healthResult: FinancialHealthEngine.HealthResult
        ) : DashboardUiState()
        data class Error(val message: String) : DashboardUiState()
    }

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    init {
        loadDashboardData()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadDashboardData() {
        viewModelScope.launch {
            _selectedMonth.flatMapLatest { month ->
                val start = month.atDay(1)
                val end = month.atEndOfMonth()
                
                combine(
                    expenseRepo.observeExpensesBetweenDates(start, end),
                    expenseRepo.observeAllExpenses(),
                    budgetRepo.observeAllBudgets(),
                    settingsRepo.appSettings,
                    subscriptionDao.observeActiveSubscriptions()
                ) { monthExpenses, allExpenses, budgets, settings, subscriptions ->
                    val totalIncome = monthExpenses
                        .filter { it.type == Expense.ExpenseType.INCOME }
                        .sumOf { it.amount }

                    val expenseTotal = monthExpenses
                        .filter { it.type == Expense.ExpenseType.EXPENSE }
                        .sumOf { it.amount }

                    // Subscriptions are stored at the amount they are billed, so a yearly
                    // plan has to be spread across twelve months before it can sit beside
                    // a single month of spending.
                    val billsTotal = SubscriptionMath.monthlyEquivalentTotal(subscriptions)

                    // "Pay & record" inserts a real Expense row, so that money is already
                    // inside expenseTotal. Adding the whole bill on top would count it
                    // twice; only the still-unlogged part of the commitment is outstanding.
                    // A month that has already ended gets nothing added at all: what was
                    // recorded is what happened, and subscriptions carry no start date to
                    // say whether they were even active back then.
                    val recordedBills = SubscriptionMath.recordedPaymentTotal(monthExpenses, subscriptions)
                    val pendingBillsTotal = if (month >= YearMonth.now()) {
                        (billsTotal - recordedBills).coerceAtLeast(0.0)
                    } else {
                        0.0
                    }
                    val totalSpent = expenseTotal + pendingBillsTotal

                    val spentByCategory = monthExpenses
                        .filter { it.type == Expense.ExpenseType.EXPENSE }
                        .groupBy { it.category }
                        .mapValues { it.value.sumOf(Expense::amount) }
                        .toList()
                        .sortedByDescending { it.second }

                    val periodKey = "${month.year}-${month.monthValue}"
                    val currentBudget = budgets.firstOrNull { it.periodKey == periodKey }?.amount
                        ?: settings.budgetAmount

                    // 1. Daily spend history for variance estimation
                    val dailySpendMap = monthExpenses
                        .filter { it.type == Expense.ExpenseType.EXPENSE }
                        .groupBy { it.date }
                        .mapValues { entry -> entry.value.sumOf { it.amount } }

                    val dailySpendHistory = (1..month.lengthOfMonth()).map { day ->
                        val date = month.atDay(day)
                        dailySpendMap[date] ?: 0.0
                    }

                    // 2. SafeSpendEngine
                    val safeSpendResult = SafeSpendEngine.calculateSafeSpend(
                        totalBudget = currentBudget,
                        currentSpent = expenseTotal,
                        pendingFixedBills = pendingBillsTotal,
                        dailySpendHistory = dailySpendHistory,
                        currentDate = if (month == YearMonth.now()) LocalDate.now() else start
                    )

                    // 3. Cashflow Forecasting (All-time daily net flows)
                    val allDailyNetFlows = allExpenses
                        .groupBy { it.date }
                        .toSortedMap()
                        .map { entry ->
                            val inc = entry.value.filter { it.type == Expense.ExpenseType.INCOME }.sumOf { it.amount }
                            val exp = entry.value.filter { it.type == Expense.ExpenseType.EXPENSE }.sumOf { it.amount }
                            inc - exp
                        }

                    val totalLiquid = (allExpenses.filter { it.type == Expense.ExpenseType.INCOME }.sumOf { it.amount } -
                            allExpenses.filter { it.type == Expense.ExpenseType.EXPENSE }.sumOf { it.amount }).coerceAtLeast(0.0)

                    val cashflowForecast = CashflowForecaster.forecastCashflow(
                        currentBalance = totalLiquid,
                        historicalDailyNetFlows = allDailyNetFlows,
                        startDate = LocalDate.now(),
                        forecastHorizonDays = 30
                    )

                    // 4. Anomaly Detection
                    val anomalies = AnomalyDetector.detectExpenseAnomalies(monthExpenses)

                    // 5. Financial Health Scoring.
                    // Deliberately built from completed months rather than the month on
                    // screen: reading a month in progress made the score read excellent
                    // on payday and poor by month end, for no change in behaviour.
                    val healthResult = FinancialHealthEngine.evaluate(
                        buildHealthInput(
                            allExpenses = allExpenses,
                            monthlyBudget = currentBudget,
                            monthlyFixedCommitments = billsTotal,
                            declaredSavings = settings.declaredSavings
                        )
                    )

                    DashboardUiState.Success(
                        expenses = monthExpenses,
                        budgets = budgets,
                        settings = settings,
                        selectedMonth = month,
                        totalIncome = totalIncome,
                        expenseTotal = expenseTotal,
                        billsTotal = billsTotal,
                        totalSpent = totalSpent,
                        spentByCategory = spentByCategory,
                        safeSpendResult = safeSpendResult,
                        cashflowForecast = cashflowForecast,
                        anomalies = anomalies,
                        healthResult = healthResult
                    )
                }
            }
            .catch { e ->
                _uiState.value = DashboardUiState.Error("Error loading dashboard data: ${e.message}")
            }
            .collect { state ->
                _uiState.value = state
            }
        }
    }

    fun updateSelectedMonth(month: YearMonth) {
        _selectedMonth.value = month
    }

    fun saveBudget(periodKey: String, amount: Double) {
        viewModelScope.launch {
            try {
                budgetRepo.upsertBudget(Budget(periodKey = periodKey, amount = amount))
                _userMessage.emit("Budget saved successfully!")
            } catch (e: Exception) {
                _userMessage.emit("Failed to save budget: ${e.message}")
            }
        }
    }

    /**
     * Reduces the whole ledger to the handful of typical-month figures the health engine
     * scores. Medians rather than means, so a single unusual month — a holiday, an annual
     * bill, a bonus — shifts the score far less than it shifts the month it landed in.
     */
    private fun buildHealthInput(
        allExpenses: List<Expense>,
        monthlyBudget: Double,
        monthlyFixedCommitments: Double,
        declaredSavings: Double?
    ): FinancialHealthEngine.HealthInput {
        val thisMonth = YearMonth.now()
        val byMonth = allExpenses.groupBy { YearMonth.from(it.date) }
        // The month in progress is excluded: it is only ever a partial observation.
        val completed = byMonth.filterKeys { it < thisMonth }

        fun medianOf(type: Expense.ExpenseType): Double {
            val totals = completed.values
                .map { month -> month.filter { it.type == type }.sumOf { it.amount } }
                .sorted()
            if (totals.isEmpty()) return 0.0
            val mid = totals.size / 2
            return if (totals.size % 2 == 1) totals[mid] else (totals[mid - 1] + totals[mid]) / 2.0
        }

        val largestCategory = completed.values.flatten()
            .filter { it.type == Expense.ExpenseType.EXPENSE }
            .groupBy { it.category }
            .mapValues { (_, items) -> items.sumOf { it.amount } }
            .maxByOrNull { it.value }
            ?.let { (name, total) ->
                FinancialHealthEngine.CategorySpend(
                    name = name,
                    monthlyAmount = total / completed.size.coerceAtLeast(1)
                )
            }

        return FinancialHealthEngine.HealthInput(
            completedMonths = completed.size,
            transactionCount = allExpenses.size,
            typicalMonthlyIncome = medianOf(Expense.ExpenseType.INCOME),
            typicalMonthlyExpense = medianOf(Expense.ExpenseType.EXPENSE) + monthlyFixedCommitments,
            // A budget of zero means unset, which the engine must not read as a real limit.
            monthlyBudget = monthlyBudget.takeIf { it > 0.0 },
            monthlyFixedCommitments = monthlyFixedCommitments,
            declaredSavings = declaredSavings,
            largestCategory = largestCategory
        )
    }

}
