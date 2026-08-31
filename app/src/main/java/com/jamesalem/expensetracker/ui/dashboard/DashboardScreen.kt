package com.jamesalem.expensetracker.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.math.CurrencyTotals
import com.jamesalem.expensetracker.data.math.LedgerMath
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.ui.components.AmountText
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.EmptyState
import com.jamesalem.expensetracker.ui.components.SectionHeader
import com.jamesalem.expensetracker.ui.components.charts.CategoryBarChart
import com.jamesalem.expensetracker.ui.components.charts.rememberChartSlices
import com.jamesalem.expensetracker.data.viewmodel.DashboardViewModel
import com.jamesalem.expensetracker.ui.budget.BudgetDialog
import com.jamesalem.expensetracker.ui.components.cards.AnomalyAlertCard
import com.jamesalem.expensetracker.ui.components.cards.BudgetCard
import com.jamesalem.expensetracker.ui.components.cards.CashflowForecastCard
import com.jamesalem.expensetracker.ui.components.cards.HealthScoreCard
import com.jamesalem.expensetracker.ui.components.cards.SafeSpendPulseCard
import com.jamesalem.expensetracker.ui.components.pickers.MonthPicker
import com.jamesalem.expensetracker.ui.navigation.AppTabTopBar
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.Shapes
import com.jamesalem.expensetracker.ui.theme.moneySmall
import com.jamesalem.expensetracker.ui.theme.progressColor
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpenFinancialHealth: () -> Unit,
    onOpenTransactions: () -> Unit,
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by dashboardViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    var showBudgetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(dashboardViewModel.userMessage) {
        dashboardViewModel.userMessage.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            AppTabTopBar(
                title = stringResource(R.string.nav_insights),
                actions = {
                    IconButton(onClick = onOpenTransactions) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = stringResource(R.string.view_all_expenses)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            when (val state = uiState) {
                is DashboardViewModel.DashboardUiState.Loading -> {
                    Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is DashboardViewModel.DashboardUiState.Error -> {
                    Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                        Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                }
                is DashboardViewModel.DashboardUiState.Success -> {
                    val settings = state.settings
                    val month = state.selectedMonth
                    val periodKey = "${month.year}-${month.monthValue}"
                    val currentBudget = state.budgets.firstOrNull { it.periodKey == periodKey }?.amount

                    MonthPicker(
                        yearMonth = month,
                        onYearMonthChange = { 
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dashboardViewModel.updateSelectedMonth(it) 
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    BudgetCard(
                        budget = currentBudget,
                        totalSpent = state.totalSpent,
                        currencyCode = settings.defaultCurrency,
                        onEditClick = { 
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showBudgetDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showBudgetDialog) {
                        BudgetDialog(
                            currentBudget = currentBudget,
                            currencyCode = settings.defaultCurrency,
                            onDismiss = { showBudgetDialog = false },
                            onSave = { newAmount ->
                                dashboardViewModel.saveBudget(periodKey, newAmount)
                            }
                        )
                    }

                    // Anomaly Alert if detected
                    if (state.anomalies.isNotEmpty()) {
                        AnomalyAlertCard(
                            anomalies = state.anomalies,
                            currencyCode = settings.defaultCurrency,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Dynamic Safe-to-Spend Velocity & Allowance
                    SafeSpendPulseCard(
                        result = state.safeSpendResult,
                        currencyCode = settings.defaultCurrency,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Financial Health Score
                    HealthScoreCard(
                        healthResult = state.healthResult,
                        onClick = onOpenFinancialHealth,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 30-Day Predictive Cash Flow & Runway
                    CashflowForecastCard(
                        forecast = state.cashflowForecast,
                        currencyCode = settings.defaultCurrency,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FinancialSummaryGrid(
                        totalIncome = state.totalIncome,
                        expenseTotal = state.expenseTotal,
                        billsTotal = state.billsTotal,
                        totalSpent = state.totalSpent,
                        budget = currentBudget,
                        settings = settings
                    )

                    // Both read the month already on screen, so neither costs a query; the
                    // arithmetic is cheap but not free on every recomposition.
                    val currencyTotals = remember(state.expenses, settings.defaultCurrency) {
                        CurrencyTotals.of(state.expenses, settings.defaultCurrency)
                    }
                    if (currencyTotals.hasMixedCurrencies) {
                        MixedCurrencyNotice(
                            totals = currencyTotals,
                            settings = settings,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val accountBalances = remember(state.expenses, settings.defaultCurrency) {
                        LedgerMath.accountBalances(state.expenses, settings.defaultCurrency)
                    }
                    WalletBalancesCard(
                        balances = accountBalances,
                        settings = settings,
                        modifier = Modifier.fillMaxWidth()
                    )

                    CategoryBreakdownCard(
                        spentByCategory = state.spentByCategory,
                        currencyCode = settings.defaultCurrency,
                        totalSpent = state.totalSpent,
                        onSeeMoreClick = onOpenTransactions
                    )

                    SpendingChartCard(state.spentByCategory, settings.defaultCurrency)
                }
            }
        }
    }
}

@Composable
private fun FinancialSummaryGrid(
    totalIncome: Double,
    expenseTotal: Double,
    billsTotal: Double,
    totalSpent: Double,
    budget: Double?,
    settings: com.jamesalem.expensetracker.data.model.AppSettings
) {
    val currency = settings.defaultCurrency
    val remaining = (budget ?: 0.0) - totalSpent

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard(
                title = stringResource(R.string.total_income),
                value = CurrencyFormatter.format(totalIncome, currency),
                modifier = Modifier.weight(1f),
                backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                valueColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
            SummaryCard(
                title = stringResource(R.string.total_spent),
                value = CurrencyFormatter.format(totalSpent, currency),
                modifier = Modifier.weight(1f),
                backgroundColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard(
                title = stringResource(R.string.expenses_and_bills),
                value = "${CurrencyFormatter.format(expenseTotal, currency)} / ${CurrencyFormatter.format(billsTotal, currency)}",
                modifier = Modifier.weight(1f),
                backgroundColor = MaterialTheme.colorScheme.surfaceVariant
            )
            SummaryCard(
                title = stringResource(R.string.remaining),
                value = CurrencyFormatter.format(remaining, currency),
                modifier = Modifier.weight(1f),
                backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                valueColor = if (remaining >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun SpendingChartCard(
    spentByCategory: List<Pair<String, Double>>,
    currencyCode: String
) {
    // No fixed height: the bar chart sizes itself to its row count, so a short month
    // no longer leaves a block of empty card below the data.
    AppCard {
        SectionHeader(title = stringResource(R.string.monthly_distribution))

        CategoryBarChart(
            slices = rememberChartSlices(spentByCategory),
            valueFormatter = { CurrencyFormatter.format(it, currencyCode) },
            emptyTitle = stringResource(R.string.no_data_for_month),
            emptyBody = stringResource(R.string.start_logging_hint)
        )
    }
}

/**
 * Balance per account for the month on screen.
 *
 * Every transaction already carried an account and the field was editable, searchable and
 * displayed, but nothing ever added the accounts up, so tagging Cash against Bank earned
 * the user nothing back.
 */
@Composable
private fun WalletBalancesCard(
    balances: List<LedgerMath.AccountBalance>,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.wallet_balances_title),
            subtitle = stringResource(R.string.wallet_balances_subtitle)
        )

        if (balances.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.AccountBalanceWallet,
                title = stringResource(R.string.wallet_balances_empty_title),
                body = stringResource(R.string.wallet_balances_empty_body),
                compact = true
            )
        } else {
            balances.forEach { balance ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = balance.account,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.wallet_transaction_count,
                                balance.transactionCount,
                                balance.transactionCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // A balance is neither an expense nor income, so it carries a sign
                    // rather than the red/green convention.
                    AmountText(
                        amount = balance.balance,
                        currencyCode = settings.defaultCurrency,
                        showSign = true,
                        decimalPlaces = settings.decimalPlaces,
                        useGrouping = settings.useGroupingSeparator
                    )
                }
            }
        }
    }
}

/**
 * What the totals above leave out.
 *
 * Deliberately not an alert: nothing has gone wrong. The app has no way to obtain an
 * exchange rate offline, so amounts in another currency are reported on their own rather
 * than added into a figure that would not be money.
 */
@Composable
private fun MixedCurrencyNotice(
    totals: CurrencyTotals.Totals,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Dimens.iconM)
            )
            Spacer(Modifier.width(Dimens.small))
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)) {
                Text(
                    text = stringResource(R.string.mixed_currency_title),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.mixed_currency_body,
                        totals.otherCurrencyCount,
                        totals.otherCurrencyCount
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                totals.otherCurrencies.forEach { (code, net) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        AmountText(
                            amount = net,
                            currencyCode = code,
                            style = MaterialTheme.typography.moneySmall,
                            showSign = true,
                            decimalPlaces = settings.decimalPlaces,
                            useGrouping = settings.useGroupingSeparator
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = Shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun CategoryBreakdownCard(
    spentByCategory: List<Pair<String, Double>>,
    currencyCode: String,
    totalSpent: Double,
    onSeeMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleCategories = remember(spentByCategory) { spentByCategory.take(3) }
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.top_spending_categories),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (spentByCategory.size > 3) {
                    TextButton(onClick = onSeeMoreClick) {
                        Text(stringResource(R.string.details))
                    }
                }
            }
            if (spentByCategory.isEmpty()) {
                Text(
                    text = stringResource(R.string.start_logging_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                visibleCategories.forEach { (category, amount) ->
                    val progress = (amount / totalSpent.coerceAtLeast(1.0)).toFloat()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(category, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                stringResource(
                                    R.string.percent_of_total,
                                    "%.1f".format(java.util.Locale.getDefault(), progress * 100)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = progressColor(progress),
                            trackColor = MaterialTheme.colorScheme.surface,
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

