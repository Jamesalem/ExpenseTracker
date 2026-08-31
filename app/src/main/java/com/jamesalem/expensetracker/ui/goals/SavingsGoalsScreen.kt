// ui/goals/SavingsGoalsScreen.kt
package com.jamesalem.expensetracker.ui.goals

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Savings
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
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.data.viewmodel.SavingsGoalViewModel
import com.jamesalem.expensetracker.ui.components.AppDateFormatter
import com.jamesalem.expensetracker.ui.components.AmountText
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.AppCardTone
import com.jamesalem.expensetracker.ui.components.EmptyState
import com.jamesalem.expensetracker.ui.components.SectionHeader
import com.jamesalem.expensetracker.ui.components.StatTile
import com.jamesalem.expensetracker.ui.components.appCardInsetColor
import com.jamesalem.expensetracker.ui.navigation.AppScreenTopBar
import com.jamesalem.expensetracker.ui.theme.ChipShape
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.Shapes
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.moneyLarge
import com.jamesalem.expensetracker.ui.theme.numeric
import java.time.LocalDate

/** Clearance under the last card so the floating action button never covers it. */
private val FabClearance: Dp = 88.dp

/**
 * Named savings targets and what each one needs from the user this month.
 *
 * The figure the screen is built around is [LedgerMath.GoalProgress.requiredMonthly]. A
 * bar only says how far along someone is; the monthly amount says what to do about it,
 * which is the difference between a goal being tracked and a goal being reached. It gets
 * a panel of its own for that reason, rather than another line in the body text.
 */
@Composable
fun SavingsGoalsScreen(
    onBack: () -> Unit,
    viewModel: SavingsGoalViewModel = hiltViewModel()
) {
    val goals by viewModel.goals.collectAsState()
    val currencyCode by viewModel.currencyCode.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LedgerMath.GoalProgress?>(null) }
    var contributingTo by remember { mutableStateOf<LedgerMath.GoalProgress?>(null) }
    var archiving by remember { mutableStateOf<LedgerMath.GoalProgress?>(null) }
    var deleting by remember { mutableStateOf<LedgerMath.GoalProgress?>(null) }

    Scaffold(
        topBar = {
            AppScreenTopBar(
                title = stringResource(R.string.goals_title),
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
                    contentDescription = stringResource(R.string.goals_add)
                )
            }
        }
    ) { padding ->
        if (goals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Outlined.Savings,
                    title = stringResource(R.string.goals_empty_title),
                    body = stringResource(R.string.goals_empty_body),
                    actionLabel = stringResource(R.string.goals_empty_action),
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
                item { GoalTotals(goals = goals, currencyCode = currencyCode) }

                item { SectionHeader(title = stringResource(R.string.goals_section_active)) }

                items(goals, key = { it.goal.id }) { progress ->
                    GoalCard(
                        progress = progress,
                        currencyCode = currencyCode,
                        onEdit = { editing = progress },
                        onContribute = { contributingTo = progress },
                        onArchive = { archiving = progress },
                        onDelete = { deleting = progress }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        GoalEditorDialog(
            currencyCode = currencyCode,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, targetAmount, targetDate, note ->
                viewModel.addGoal(
                    name = name,
                    targetAmount = targetAmount,
                    targetDate = targetDate,
                    note = note
                )
                showAddDialog = false
            }
        )
    }

    editing?.let { progress ->
        GoalEditorDialog(
            currencyCode = currencyCode,
            existing = progress.goal,
            onDismiss = { editing = null },
            onConfirm = { name, targetAmount, targetDate, note ->
                viewModel.updateGoal(
                    goalId = progress.goal.id,
                    name = name,
                    targetAmount = targetAmount,
                    targetDate = targetDate,
                    note = note
                )
                editing = null
            }
        )
    }

    contributingTo?.let { progress ->
        ContributeToGoalDialog(
            goalName = progress.goal.name,
            remaining = progress.remaining,
            currencyCode = currencyCode,
            onDismiss = { contributingTo = null },
            onConfirm = { amount ->
                viewModel.contribute(progress.goal.id, amount)
                contributingTo = null
            }
        )
    }

    archiving?.let { progress ->
        ArchiveGoalDialog(
            goalName = progress.goal.name,
            onDismiss = { archiving = null },
            onConfirm = {
                viewModel.archiveGoal(progress.goal.id)
                archiving = null
            }
        )
    }

    deleting?.let { progress ->
        DeleteGoalDialog(
            goalName = progress.goal.name,
            onDismiss = { deleting = null },
            onConfirm = {
                viewModel.deleteGoal(progress.goal.id)
                deleting = null
            }
        )
    }
}

@Composable
private fun GoalTotals(
    goals: List<LedgerMath.GoalProgress>,
    currencyCode: String
) {
    val saved = remember(goals) { goals.sumOf { it.goal.savedAmount } }
    val remaining = remember(goals) { goals.sumOf { it.remaining } }

    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.small)) {
        StatTile(
            label = stringResource(R.string.goals_total_saved),
            value = CurrencyFormatter.format(saved, currencyCode),
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.Savings,
            caption = stringResource(R.string.goals_total_active, goals.size)
        )
        StatTile(
            label = stringResource(R.string.goals_total_remaining),
            value = CurrencyFormatter.format(remaining, currencyCode),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun GoalCard(
    progress: LedgerMath.GoalProgress,
    currencyCode: String,
    onEdit: () -> Unit,
    onContribute: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val goal = progress.goal
    val deadline = remember(goal.targetDateString) {
        goal.targetDateString?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val deadlineLabel = deadline?.let { AppDateFormatter.format(it) }.orEmpty()
    val percent = (progress.fraction * 100).toInt()
    val progressDescription = stringResource(R.string.goals_progress_description, percent)

    val barColor = when {
        progress.isAchieved -> MaterialTheme.extendedColors.incomeColor
        progress.isOverdue -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    AppCard(tone = AppCardTone.Plain) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = goal.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            when {
                progress.isAchieved -> GoalStatusChip(
                    icon = Icons.Filled.CheckCircle,
                    label = stringResource(R.string.goals_badge_achieved),
                    tint = MaterialTheme.extendedColors.incomeColor
                )

                progress.isOverdue -> GoalStatusChip(
                    icon = Icons.Filled.Warning,
                    label = stringResource(R.string.goals_badge_overdue),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        Row(verticalAlignment = Alignment.Bottom) {
            AmountText(
                amount = goal.savedAmount,
                currencyCode = currencyCode,
                style = MaterialTheme.typography.moneyLarge
            )
            Spacer(Modifier.width(Dimens.extraSmall))
            Text(
                text = stringResource(
                    R.string.goals_of_target,
                    CurrencyFormatter.format(goal.targetAmount, currencyCode)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Dimens.extraSmall)
            )
        }

        LinearProgressIndicator(
            progress = { progress.fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.barTrackHeight)
                .clip(ChipShape)
                // The bar carries no text of its own, so the share is spoken instead.
                .semantics { contentDescription = progressDescription },
            color = barColor,
            trackColor = MaterialTheme.extendedColors.chartTrack,
            strokeCap = StrokeCap.Round
        )

        if (progress.isAchieved) {
            Text(
                text = stringResource(R.string.goals_achieved_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = stringResource(
                    R.string.goals_remaining,
                    CurrencyFormatter.format(progress.remaining, currencyCode)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            progress.requiredMonthly?.let { monthly ->
                RequiredMonthlyPanel(
                    monthly = monthly,
                    currencyCode = currencyCode,
                    deadlineLabel = deadlineLabel,
                    isOverdue = progress.isOverdue
                )
            }
        }

        DeadlineRow(
            deadline = deadline,
            daysRemaining = progress.daysRemaining,
            label = deadlineLabel
        )

        goal.note?.let { note ->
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
            TextButton(onClick = onContribute) {
                Text(stringResource(R.string.goals_contribute_action))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.goals_edit_action),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onArchive) {
                Icon(
                    imageVector = Icons.Filled.Archive,
                    contentDescription = stringResource(R.string.goals_archive_action),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.goals_delete_action),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * The monthly contribution needed to arrive on time, given a panel of its own.
 *
 * It is the only number on the card the user can act on today, and in the run of body text
 * it read as one more statistic beside the total and the remainder.
 */
@Composable
private fun RequiredMonthlyPanel(
    monthly: Double,
    currencyCode: String,
    deadlineLabel: String,
    isOverdue: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.medium)
            .background(appCardInsetColor())
            .padding(Dimens.smallPlus),
        verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)
    ) {
        Text(
            text = stringResource(R.string.goals_required_monthly_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AmountText(
            amount = monthly,
            currencyCode = currencyCode,
            style = MaterialTheme.typography.moneyLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = if (isOverdue) {
                stringResource(R.string.goals_required_monthly_overdue)
            } else {
                stringResource(R.string.goals_required_monthly_caption, deadlineLabel)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeadlineRow(
    deadline: LocalDate?,
    daysRemaining: Long?,
    label: String
) {
    val isPast = deadline != null && daysRemaining != null && daysRemaining < 0L
    val text = when {
        deadline == null -> stringResource(R.string.goals_no_deadline)
        daysRemaining == null -> stringResource(R.string.goals_deadline, label)
        daysRemaining < 0L -> stringResource(R.string.goals_deadline_overdue, label, -daysRemaining)
        daysRemaining == 0L -> stringResource(R.string.goals_deadline_today)
        else -> stringResource(R.string.goals_deadline_days_left, label, daysRemaining)
    }
    val tint = if (isPast) {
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
private fun GoalStatusChip(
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
