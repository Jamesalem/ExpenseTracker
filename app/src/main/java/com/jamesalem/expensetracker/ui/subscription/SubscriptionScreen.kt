package com.jamesalem.expensetracker.ui.subscription

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.model.BillingCycle
import com.jamesalem.expensetracker.data.model.RecurringDirection
import com.jamesalem.expensetracker.data.model.Subscription
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.data.viewmodel.SettingsViewModel
import com.jamesalem.expensetracker.data.viewmodel.SubscriptionViewModel
import com.jamesalem.expensetracker.ui.components.AmountText
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.EmptyState
import com.jamesalem.expensetracker.ui.components.SectionHeader
import com.jamesalem.expensetracker.ui.components.StatTile
import com.jamesalem.expensetracker.ui.components.appCardInsetColor
import com.jamesalem.expensetracker.ui.navigation.AppScreenTopBar
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.Shapes
import com.jamesalem.expensetracker.ui.theme.extendedColors

/** Category a recurring income entry is filed under, matching the seeded income list. */
private const val INCOME_CATEGORY = "Salary & Wages"
private const val EXPENSE_CATEGORY = "Subscriptions"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    onBack: () -> Unit,
    subscriptionViewModel: SubscriptionViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val subscriptions by subscriptionViewModel.subscriptions.collectAsState()
    val monthlyBills by subscriptionViewModel.monthlyBillsTotal.collectAsState()
    val monthlyIncome by subscriptionViewModel.monthlyIncomeTotal.collectAsState()
    val settings by settingsViewModel.appSettings.collectAsState(initial = AppSettings())
    val haptic = LocalHapticFeedback.current

    var showAddCard by remember { mutableStateOf(false) }
    var subTitle by remember { mutableStateOf("") }
    var subAmountText by remember { mutableStateOf("") }
    var subBillingCycle by remember { mutableStateOf(BillingCycle.MONTHLY) }
    var subDirection by remember { mutableStateOf(RecurringDirection.EXPENSE) }

    Scaffold(
        topBar = {
            AppScreenTopBar(
                title = stringResource(R.string.subscriptions_title),
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showAddCard = !showAddCard
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = Shapes.large
            ) {
                Icon(
                    imageVector = if (showAddCard) Icons.Default.Close else Icons.Default.Add,
                    contentDescription = stringResource(R.string.toggle_add_subscription)
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            item {
                RecurringTotalsCard(
                    monthlyIncome = monthlyIncome,
                    monthlyBills = monthlyBills,
                    settings = settings
                )
            }

            item {
                AnimatedVisibility(
                    visible = showAddCard,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    NewRecurringEntryCard(
                        title = subTitle,
                        onTitleChange = { subTitle = it },
                        amount = subAmountText,
                        onAmountChange = { subAmountText = it },
                        cycle = subBillingCycle,
                        onCycleChange = { subBillingCycle = it },
                        direction = subDirection,
                        onDirectionChange = { subDirection = it },
                        onSave = {
                            val amt = subAmountText.toDoubleOrNull() ?: 0.0
                            if (subTitle.isNotBlank() && amt > 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                subscriptionViewModel.addSubscription(
                                    title = subTitle,
                                    amount = amt,
                                    category = if (subDirection == RecurringDirection.INCOME) {
                                        INCOME_CATEGORY
                                    } else {
                                        EXPENSE_CATEGORY
                                    },
                                    billingCycle = subBillingCycle.name,
                                    nextDueDateString = "",
                                    note = null,
                                    direction = subDirection
                                )
                                subTitle = ""
                                subAmountText = ""
                                showAddCard = false
                            }
                        }
                    )
                }
            }

            if (subscriptions.isEmpty() && !showAddCard) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.Autorenew,
                        title = stringResource(R.string.recurring_empty_title),
                        body = stringResource(R.string.recurring_empty_body),
                        modifier = Modifier.fillParentMaxHeight(0.6f)
                    )
                }
            } else if (subscriptions.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.recurring_list_header, subscriptions.size),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(16.dp)
                    )
                }

                items(subscriptions, key = { it.id }) { sub ->
                    SubscriptionRowItem(
                        subscription = sub,
                        settings = settings,
                        onDelete = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            subscriptionViewModel.deleteSubscription(sub.id)
                        },
                        onPay = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            subscriptionViewModel.payAndRecordExpense(sub, settings.defaultCurrency)
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun cycleLabel(cycle: BillingCycle): String = when (cycle) {
    BillingCycle.WEEKLY -> stringResource(R.string.recurring_cycle_weekly)
    BillingCycle.MONTHLY -> stringResource(R.string.recurring_cycle_monthly)
    BillingCycle.QUARTERLY -> stringResource(R.string.recurring_cycle_quarterly)
    BillingCycle.YEARLY -> stringResource(R.string.recurring_cycle_yearly)
}

@Composable
fun NewRecurringEntryCard(
    title: String,
    onTitleChange: (String) -> Unit,
    amount: String,
    onAmountChange: (String) -> Unit,
    cycle: BillingCycle,
    onCycleChange: (BillingCycle) -> Unit,
    direction: RecurringDirection,
    onDirectionChange: (RecurringDirection) -> Unit,
    onSave: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = Shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(Dimens.medium), verticalArrangement = Arrangement.spacedBy(Dimens.small)) {
            Text(
                stringResource(R.string.recurring_add_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)) {
                Text(stringResource(R.string.recurring_type_label), style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.small)) {
                    FilterChip(
                        selected = direction == RecurringDirection.EXPENSE,
                        onClick = { onDirectionChange(RecurringDirection.EXPENSE) },
                        label = { Text(stringResource(R.string.recurring_type_expense)) }
                    )
                    FilterChip(
                        selected = direction == RecurringDirection.INCOME,
                        onClick = { onDirectionChange(RecurringDirection.INCOME) },
                        label = { Text(stringResource(R.string.recurring_type_income)) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text(stringResource(R.string.recurring_name_label)) },
                placeholder = {
                    Text(
                        if (direction == RecurringDirection.INCOME) {
                            stringResource(R.string.recurring_name_hint_income)
                        } else {
                            stringResource(R.string.recurring_name_hint_expense)
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = Shapes.medium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )

            OutlinedTextField(
                value = amount,
                onValueChange = onAmountChange,
                label = { Text(stringResource(R.string.amount)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = Shapes.medium
            )

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)) {
                Text(stringResource(R.string.billing_cycle), style = MaterialTheme.typography.labelSmall)
                // Four cadences do not fit across a narrow phone, and dropping two of them
                // is how weekly and quarterly stayed unreachable while the enum supported
                // them all along.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.small)
                ) {
                    BillingCycle.entries.forEach { option ->
                        FilterChip(
                            selected = cycle == option,
                            onClick = { onCycleChange(option) },
                            label = { Text(cycleLabel(option)) }
                        )
                    }
                }
            }

            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = Shapes.medium
            ) {
                Icon(Icons.Default.Check, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.recurring_save), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Recurring income and recurring bills, totalled apart.
 *
 * Reporting one figure for both would net a salary against the bills it pays and call the
 * remainder a commitment, which is neither number the user came here for.
 */
@Composable
fun RecurringTotalsCard(
    monthlyIncome: Double,
    monthlyBills: Double,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val extended = MaterialTheme.extendedColors
    val insetColor = appCardInsetColor()

    AppCard(modifier = modifier.padding(Dimens.medium)) {
        SectionHeader(
            title = stringResource(R.string.recurring_totals_title),
            subtitle = stringResource(R.string.recurring_totals_subtitle)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.smallPlus)) {
            StatTile(
                label = stringResource(R.string.recurring_monthly_income),
                value = CurrencyFormatter.format(
                    amount = monthlyIncome,
                    currencyCode = settings.defaultCurrency,
                    decimalPlaces = settings.decimalPlaces,
                    useGrouping = settings.useGroupingSeparator
                ),
                valueColor = extended.incomeColor,
                containerColor = insetColor,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = stringResource(R.string.recurring_monthly_bills),
                value = CurrencyFormatter.format(
                    amount = monthlyBills,
                    currencyCode = settings.defaultCurrency,
                    decimalPlaces = settings.decimalPlaces,
                    useGrouping = settings.useGroupingSeparator
                ),
                valueColor = extended.expenseColor,
                containerColor = insetColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SubscriptionRowItem(
    subscription: Subscription,
    settings: AppSettings,
    onDelete: () -> Unit,
    onPay: () -> Unit
) {
    val isIncome = subscription.direction == RecurringDirection.INCOME

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    subscription.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.width(8.dp))
                RowBadge(
                    text = cycleLabel(BillingCycle.fromStored(subscription.billingCycle)),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (isIncome) {
                    Spacer(Modifier.width(4.dp))
                    RowBadge(
                        text = stringResource(R.string.recurring_badge_income),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(4.dp))
                Text(
                    if (subscription.nextDueDateString.isNotBlank()) {
                        stringResource(R.string.next_due_short, subscription.nextDueDateString)
                    } else {
                        stringResource(R.string.recurring_active)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            AmountText(
                amount = subscription.amount,
                currencyCode = settings.defaultCurrency,
                isExpense = !isIncome,
                showSign = true,
                decimalPlaces = settings.decimalPlaces,
                useGrouping = settings.useGroupingSeparator
            )
            Row {
                IconButton(onClick = onPay, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = if (isIncome) {
                            stringResource(R.string.recurring_record_income)
                        } else {
                            stringResource(R.string.recurring_record_payment)
                        },
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RowBadge(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold
        )
    }
}
