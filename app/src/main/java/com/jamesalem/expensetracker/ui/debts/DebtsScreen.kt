// ui/debts/DebtsScreen.kt
package com.jamesalem.expensetracker.ui.debts

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.math.LedgerMath
import com.jamesalem.expensetracker.data.model.Debt
import com.jamesalem.expensetracker.data.model.DebtDirection
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.data.viewmodel.DebtViewModel
import com.jamesalem.expensetracker.ui.components.AppDateFormatter
import com.jamesalem.expensetracker.ui.components.AmountText
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.AppCardTone
import com.jamesalem.expensetracker.ui.components.EmptyState
import com.jamesalem.expensetracker.ui.components.SectionHeader
import com.jamesalem.expensetracker.ui.components.StatTile
import com.jamesalem.expensetracker.ui.navigation.AppScreenTopBar
import com.jamesalem.expensetracker.ui.theme.ChipShape
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.Shapes
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.moneyLarge
import com.jamesalem.expensetracker.ui.theme.numeric
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Clearance under the last card so the floating action button never covers it. */
private val FabClearance: Dp = 88.dp

/**
 * Money lent to and borrowed from people.
 *
 * Informal lending is invisible to an expense ledger — handing a friend cash looks exactly
 * like spending it — so the two directions are shown as separate sections rather than as
 * one signed list. A single column of positive and negative numbers is quicker to build
 * and slower to read, and reading is the whole point of the screen.
 */
@Composable
fun DebtsScreen(
    onBack: () -> Unit,
    viewModel: DebtViewModel = hiltViewModel()
) {
    val debts by viewModel.debts.collectAsState()
    val summary by viewModel.summary.collectAsState()
    val currencyCode by viewModel.currencyCode.collectAsState()

    // Fixed for the life of the composition: recomputing "today" on every recomposition
    // would let an overdue flag change under the user mid-scroll.
    val today = remember { LocalDate.now() }

    var showAddDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Debt?>(null) }
    var settling by remember { mutableStateOf<Debt?>(null) }
    var deleting by remember { mutableStateOf<Debt?>(null) }

    val owedToMe = remember(debts) { debts.filter { it.direction == DebtDirection.OWED_TO_ME } }
    val iOwe = remember(debts) { debts.filter { it.direction == DebtDirection.I_OWE } }

    Scaffold(
        topBar = {
            AppScreenTopBar(
                title = stringResource(R.string.debts_title),
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = Shapes.large
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.debts_add)
                )
            }
        }
    ) { padding ->
        if (debts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Outlined.People,
                    title = stringResource(R.string.debts_empty_title),
                    body = stringResource(R.string.debts_empty_body),
                    actionLabel = stringResource(R.string.debts_empty_action),
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = Dimens.screenPadding,
                    end = Dimens.screenPadding,
                    top = Dimens.screenPadding,
                    bottom = FabClearance
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.medium)
            ) {
                item { DebtTotals(summary = summary, currencyCode = currencyCode) }

                item { NetPositionCard(summary = summary, currencyCode = currencyCode) }

                debtSection(
                    titleRes = R.string.debts_section_owed_to_me,
                    debts = owedToMe,
                    currencyCode = currencyCode,
                    today = today,
                    onEdit = { editing = it },
                    onSettle = { settling = it },
                    onDelete = { deleting = it }
                )

                debtSection(
                    titleRes = R.string.debts_section_i_owe,
                    debts = iOwe,
                    currencyCode = currencyCode,
                    today = today,
                    onEdit = { editing = it },
                    onSettle = { settling = it },
                    onDelete = { deleting = it }
                )
            }
        }
    }

    if (showAddDialog) {
        DebtEditorDialog(
            currencyCode = currencyCode,
            onDismiss = { showAddDialog = false },
            onConfirm = { counterparty, direction, principal, dueDate, note ->
                viewModel.addDebt(
                    counterparty = counterparty,
                    direction = direction,
                    principal = principal,
                    dueDate = dueDate,
                    note = note
                )
                showAddDialog = false
            }
        )
    }

    editing?.let { debt ->
        DebtEditorDialog(
            currencyCode = currencyCode,
            existing = debt,
            onDismiss = { editing = null },
            onConfirm = { counterparty, direction, principal, dueDate, note ->
                viewModel.updateDebt(
                    debtId = debt.id,
                    counterparty = counterparty,
                    direction = direction,
                    principal = principal,
                    dueDate = dueDate,
                    note = note
                )
                editing = null
            }
        )
    }

    settling?.let { debt ->
        SettleDebtDialog(
            debt = debt,
            currencyCode = currencyCode,
            onDismiss = { settling = null },
            onConfirm = { amount, recordTransaction ->
                viewModel.settle(
                    debtId = debt.id,
                    amount = amount,
                    currencyCode = currencyCode,
                    recordTransaction = recordTransaction
                )
                settling = null
            }
        )
    }

    deleting?.let { debt ->
        DeleteDebtDialog(
            counterparty = debt.counterparty,
            onDismiss = { deleting = null },
            onConfirm = {
                viewModel.deleteDebt(debt.id)
                deleting = null
            }
        )
    }
}

private fun LazyListScope.debtSection(
    @StringRes titleRes: Int,
    debts: List<Debt>,
    currencyCode: String,
    today: LocalDate,
    onEdit: (Debt) -> Unit,
    onSettle: (Debt) -> Unit,
    onDelete: (Debt) -> Unit
) {
    if (debts.isEmpty()) return

    item { SectionHeader(title = stringResource(titleRes)) }

    items(debts, key = { it.id }) { debt ->
        DebtCard(
            debt = debt,
            currencyCode = currencyCode,
            today = today,
            onEdit = { onEdit(debt) },
            onSettle = { onSettle(debt) },
            onDelete = { onDelete(debt) }
        )
    }
}

@Composable
private fun DebtTotals(
    summary: LedgerMath.DebtSummary,
    currencyCode: String
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.small)) {
        StatTile(
            label = stringResource(R.string.debts_summary_owed_to_me),
            value = CurrencyFormatter.format(summary.owedToMe, currencyCode),
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.ArrowDownward,
            valueColor = MaterialTheme.extendedColors.incomeColor
        )
        StatTile(
            label = stringResource(R.string.debts_summary_i_owe),
            value = CurrencyFormatter.format(summary.iOwe, currencyCode),
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.ArrowUpward,
            valueColor = MaterialTheme.extendedColors.expenseColor
        )
    }
}

/**
 * The one figure that answers "am I ahead or behind on this", which neither column can
 * give on its own.
 */
@Composable
private fun NetPositionCard(
    summary: LedgerMath.DebtSummary,
    currencyCode: String
) {
    val net = summary.net
    val tint = when {
        net > 0.0 -> MaterialTheme.extendedColors.incomeColor
        net < 0.0 -> MaterialTheme.extendedColors.expenseColor
        else -> MaterialTheme.colorScheme.onSurface
    }

    AppCard(tone = AppCardTone.Plain) {
        Text(
            text = stringResource(R.string.debts_net_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        AmountText(
            amount = abs(net),
            currencyCode = currencyCode,
            style = MaterialTheme.typography.moneyLarge,
            color = tint
        )

        Text(
            text = when {
                net > 0.0 -> stringResource(R.string.debts_net_positive)
                net < 0.0 -> stringResource(R.string.debts_net_negative)
                else -> stringResource(R.string.debts_net_even)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.debts_summary_count, summary.outstandingCount),
                style = MaterialTheme.typography.numeric,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (summary.overdueCount > 0) {
                Spacer(Modifier.width(Dimens.small))
                Text(
                    text = stringResource(R.string.debts_net_overdue, summary.overdueCount),
                    style = MaterialTheme.typography.numeric,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun DebtCard(
    debt: Debt,
    currencyCode: String,
    today: LocalDate,
    onEdit: () -> Unit,
    onSettle: () -> Unit,
    onDelete: () -> Unit
) {
    val dueDate = remember(debt.dueDateString) {
        debt.dueDateString?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val isOverdue = dueDate != null && dueDate.isBefore(today)
    val repaidFraction = if (debt.principal > 0.0) {
        (debt.settledAmount / debt.principal).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val repaidPercent = (repaidFraction * 100).toInt()
    val repaidDescription = stringResource(R.string.debts_repaid_description, repaidPercent)

    val amountColor = if (debt.direction == DebtDirection.OWED_TO_ME) {
        MaterialTheme.extendedColors.incomeColor
    } else {
        MaterialTheme.extendedColors.expenseColor
    }

    AppCard(tone = AppCardTone.Plain) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = debt.counterparty,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (isOverdue) {
                DebtStatusChip(
                    icon = Icons.Filled.Warning,
                    label = stringResource(R.string.debts_badge_overdue),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        Row(verticalAlignment = Alignment.Bottom) {
            AmountText(
                amount = debt.outstanding,
                currencyCode = currencyCode,
                style = MaterialTheme.typography.moneyLarge,
                color = amountColor
            )
            Spacer(Modifier.width(Dimens.extraSmall))
            Text(
                text = stringResource(
                    R.string.debts_of_principal,
                    CurrencyFormatter.format(debt.principal, currencyCode)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Dimens.extraSmall)
            )
        }

        LinearProgressIndicator(
            progress = { repaidFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.barTrackHeight)
                .clip(ChipShape)
                // Nothing else on the card states the repaid share, so the bar says it.
                .semantics { contentDescription = repaidDescription },
            color = amountColor,
            trackColor = MaterialTheme.extendedColors.chartTrack,
            strokeCap = StrokeCap.Round
        )

        DueDateRow(dueDate = dueDate, today = today)

        debt.note?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onSettle) {
                Text(stringResource(R.string.debts_settle_action))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.debts_edit_action),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.debts_delete_action),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun DueDateRow(
    dueDate: LocalDate?,
    today: LocalDate
) {
    val days = dueDate?.let { ChronoUnit.DAYS.between(today, it) }
    val label = dueDate?.let { AppDateFormatter.format(it) }.orEmpty()

    val text = when {
        days == null -> stringResource(R.string.debts_no_due_date)
        days < 0L -> stringResource(R.string.debts_due_overdue, label, -days)
        days == 0L -> stringResource(R.string.debts_due_today)
        else -> stringResource(R.string.debts_due, label)
    }
    val tint = if (days != null && days < 0L) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(Dimens.iconS)
        )
        Spacer(Modifier.width(Dimens.xSmallPlus))
        Text(
            text = text,
            style = MaterialTheme.typography.numeric,
            color = tint
        )
    }
}

@Composable
private fun DebtStatusChip(
    icon: ImageVector,
    label: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .clip(ChipShape)
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = Dimens.small, vertical = Dimens.extraSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(Dimens.iconS)
        )
        Spacer(Modifier.width(Dimens.extraSmall))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}
