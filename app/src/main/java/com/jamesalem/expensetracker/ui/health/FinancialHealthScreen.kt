package com.jamesalem.expensetracker.ui.health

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.viewmodel.DashboardViewModel
import com.jamesalem.expensetracker.data.viewmodel.SettingsViewModel
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.AppCardTone
import com.jamesalem.expensetracker.ui.components.EmptyState
import com.jamesalem.expensetracker.ui.components.SectionHeader
import com.jamesalem.expensetracker.ui.components.SkeletonCard
import com.jamesalem.expensetracker.ui.components.cards.formatHealthPercent
import com.jamesalem.expensetracker.ui.components.cards.healthConfidenceBody
import com.jamesalem.expensetracker.ui.components.cards.healthConfidenceLabel
import com.jamesalem.expensetracker.ui.components.cards.healthNextStepBody
import com.jamesalem.expensetracker.ui.components.cards.healthNextStepHeadline
import com.jamesalem.expensetracker.ui.components.cards.healthPillarTitle
import com.jamesalem.expensetracker.ui.components.cards.healthPillarValueSummary
import com.jamesalem.expensetracker.ui.components.cards.healthRatingColor
import com.jamesalem.expensetracker.ui.components.cards.healthRatingLabel
import com.jamesalem.expensetracker.ui.components.cards.healthRequirementBody
import com.jamesalem.expensetracker.ui.components.cards.healthRequirementLabel
import com.jamesalem.expensetracker.ui.components.cards.healthUnavailableBody
import com.jamesalem.expensetracker.ui.components.cards.scoreColor
import com.jamesalem.expensetracker.ui.components.charts.DonutChart
import com.jamesalem.expensetracker.ui.navigation.AppScreenTopBar
import com.jamesalem.expensetracker.ui.theme.ChipShape
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.numeric

/**
 * The financial health screen.
 *
 * It shows one of two things and never blurs them. Before there is enough history it is a
 * checklist: the previous version put a confident 43/100 in front of someone who had
 * logged three expenses, which is not a low score but a made-up one. Once a score exists,
 * every pillar states its own value against its own target, and a pillar the app cannot
 * measure asks for the missing input instead of scoring zero for it — a gap in the data
 * and a bad result are different facts and have to look different.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialHealthScreen(
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    onOpenSettings: () -> Unit,
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by dashboardViewModel.uiState.collectAsState()
    var showSavingsDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            AppScreenTopBar(
                title = stringResource(R.string.financial_health_title),
                onBack = onBack
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is DashboardViewModel.DashboardUiState.Loading -> {
                // A skeleton rather than a spinner: the layout below is known, so showing
                // its shape stops the screen jumping when the numbers arrive.
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(Dimens.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(Dimens.medium)
                ) {
                    repeat(3) { SkeletonCard(lines = 3) }
                }
            }

            is DashboardViewModel.DashboardUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
            }

            is DashboardViewModel.DashboardUiState.Success -> {
                val settings = state.settings

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(Dimens.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(Dimens.medium)
                ) {
                    when (val result = state.healthResult) {
                        is FinancialHealthEngine.HealthResult.NotReady -> readinessSection(
                            result = result,
                            onAddTransaction = onAddTransaction,
                            onOpenSavings = { showSavingsDialog = true }
                        )

                        is FinancialHealthEngine.HealthResult.Ready -> scoreSection(
                            score = result.score,
                            settings = settings,
                            onAddTransaction = onAddTransaction,
                            onOpenSettings = onOpenSettings,
                            onOpenSavings = { showSavingsDialog = true }
                        )
                    }
                }

                if (showSavingsDialog) {
                    DeclaredSavingsDialog(
                        currentAmount = settings.declaredSavings,
                        currencyCode = settings.defaultCurrency,
                        onDismiss = { showSavingsDialog = false },
                        onSave = { amount -> settingsViewModel.setDeclaredSavings(amount) }
                    )
                }
            }
        }
    }
}

private fun LazyListScope.readinessSection(
    result: FinancialHealthEngine.HealthResult.NotReady,
    onAddTransaction: () -> Unit,
    onOpenSavings: () -> Unit
) {
    item { ReadinessHeroCard(result) }

    item { SectionHeader(title = stringResource(R.string.health_readiness_checklist)) }

    items(result.steps, key = { it.requirement.name }) { step ->
        ReadinessStepCard(
            step = step,
            onAddTransaction = onAddTransaction,
            onOpenSavings = onOpenSavings
        )
    }
}

private fun LazyListScope.scoreSection(
    score: FinancialHealthEngine.HealthScore,
    settings: AppSettings,
    onAddTransaction: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSavings: () -> Unit
) {
    item { HealthHeroCard(score) }

    // The next step sits directly under the score rather than at the foot of the list:
    // its whole value is being read at the same moment as the number it would move.
    item { SectionHeader(title = stringResource(R.string.health_next_step_title)) }

    item {
        val step = score.nextStep
        if (step == null) {
            AppCard(tone = AppCardTone.Plain) {
                EmptyState(
                    icon = Icons.Outlined.TaskAlt,
                    title = stringResource(R.string.health_next_step_clear_title),
                    body = stringResource(R.string.health_next_step_clear_body),
                    compact = true
                )
            }
        } else {
            NextStepCard(
                step = step,
                settings = settings,
                onOpenSettings = onOpenSettings,
                onOpenSavings = onOpenSavings
            )
        }
    }

    item { SectionHeader(title = stringResource(R.string.health_pillars_title)) }

    items(score.pillars, key = { it.id.name }) { pillar ->
        when (pillar) {
            is FinancialHealthEngine.Pillar.Measured -> MeasuredPillarCard(pillar)
            is FinancialHealthEngine.Pillar.Unavailable -> UnavailablePillarCard(
                pillar = pillar,
                onAddTransaction = onAddTransaction,
                onOpenSettings = onOpenSettings,
                onOpenSavings = onOpenSavings
            )
        }
    }
}

@Composable
private fun ReadinessHeroCard(result: FinancialHealthEngine.HealthResult.NotReady) {
    val tint = MaterialTheme.colorScheme.primary
    val done = result.steps.count { it.done }
    val total = result.steps.size
    val progressDescription =
        stringResource(R.string.health_readiness_progress_description, done, total)

    AppCard(tone = AppCardTone.Elevated) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.health_readiness_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.health_readiness_progress, done, total),
                style = MaterialTheme.typography.numeric,
                color = tint,
                maxLines = 1
            )
        }

        LinearProgressIndicator(
            progress = { result.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.small)
                .clip(ChipShape)
                .semantics { contentDescription = progressDescription },
            color = tint,
            trackColor = MaterialTheme.extendedColors.chartTrack,
            strokeCap = StrokeCap.Round
        )

        Text(
            text = stringResource(R.string.health_readiness_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * One line of the checklist. A completed step keeps its explanation but loses its button,
 * so the list reads as progress rather than as a set of outstanding demands.
 */
@Composable
private fun ReadinessStepCard(
    step: FinancialHealthEngine.ReadinessStep,
    onAddTransaction: () -> Unit,
    onOpenSavings: () -> Unit
) {
    val doneTint = MaterialTheme.extendedColors.incomeColor
    val pendingTint = MaterialTheme.colorScheme.onSurfaceVariant
    val stateDescription = stringResource(
        if (step.done) R.string.health_step_done else R.string.health_step_pending
    )

    AppCard(tone = AppCardTone.Plain) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (step.done) {
                    Icons.Default.CheckCircle
                } else {
                    Icons.Default.RadioButtonUnchecked
                },
                contentDescription = stateDescription,
                tint = if (step.done) doneTint else pendingTint,
                modifier = Modifier.size(Dimens.iconM)
            )
            Spacer(Modifier.width(Dimens.smallPlus))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)
            ) {
                Text(
                    text = healthRequirementLabel(step.requirement),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = healthRequirementBody(step.requirement),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!step.done) {
            when (step.requirement) {
                FinancialHealthEngine.Requirement.MIN_TRANSACTIONS,
                FinancialHealthEngine.Requirement.INCOME_LOGGED -> {
                    FilledTonalButton(onClick = onAddTransaction) {
                        Text(stringResource(R.string.health_action_add_transaction))
                    }
                }

                // The savings balance is the one input the app can never observe, so it
                // is the fastest way to make a second pillar measurable.
                FinancialHealthEngine.Requirement.ONE_MORE_PILLAR -> {
                    FilledTonalButton(onClick = onOpenSavings) {
                        Text(stringResource(R.string.health_action_add_savings))
                    }
                }

                // Nothing to press: this one only passes with time.
                FinancialHealthEngine.Requirement.ONE_FULL_MONTH -> Unit
            }
        }
    }
}

@Composable
private fun HealthHeroCard(score: FinancialHealthEngine.HealthScore) {
    val ratingTint = healthRatingColor(score.rating)
    val ratingLabel = healthRatingLabel(score.rating)
    val confidenceLabel = healthConfidenceLabel(score.confidence)

    AppCard(tone = AppCardTone.Elevated) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
        ) {
            DonutChart(
                fraction = score.total / 100f,
                centerValue = "${score.total}",
                centerLabel = stringResource(R.string.health_score_center_label),
                color = ratingTint,
                overrunColor = ratingTint,
                contentDescription = stringResource(
                    R.string.health_score_description,
                    score.total,
                    ratingLabel,
                    confidenceLabel
                )
            )

            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.small)) {
                HealthChip(label = ratingLabel, tint = ratingTint)
                HealthChip(
                    label = confidenceLabel,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = healthConfidenceBody(score.confidence),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * The recommended change, with what it is worth. Showing the projected gain beside the
 * action is the point of the card: it lets the effort be judged before it is made,
 * instead of asking the user to trust that a vague tip helps.
 */
@Composable
private fun NextStepCard(
    step: FinancialHealthEngine.NextStep,
    settings: AppSettings,
    onOpenSettings: () -> Unit,
    onOpenSavings: () -> Unit
) {
    val gainDescription =
        stringResource(R.string.health_next_step_gain_description, step.projectedGain)

    AppCard(tone = AppCardTone.Accent) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.TipsAndUpdates,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(Dimens.iconM)
                )
                Spacer(Modifier.width(Dimens.smallPlus))
                Text(
                    text = healthNextStepHeadline(
                        step = step,
                        currencyCode = settings.defaultCurrency,
                        decimalPlaces = settings.decimalPlaces,
                        useGrouping = settings.useGroupingSeparator
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Box(
                modifier = Modifier
                    .clip(ChipShape)
                    .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f))
                    .padding(horizontal = Dimens.smallPlus, vertical = Dimens.extraSmall)
                    // "+8 points" is a glance-value, not a sentence; TalkBack gets the
                    // spelled-out form instead of reading the plus sign as punctuation.
                    .semantics(mergeDescendants = true) {
                        contentDescription = gainDescription
                    }
            ) {
                Text(
                    text = stringResource(R.string.health_next_step_gain, step.projectedGain),
                    style = MaterialTheme.typography.numeric,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
            }
        }

        Text(
            text = healthNextStepBody(
                step = step,
                currencyCode = settings.defaultCurrency,
                decimalPlaces = settings.decimalPlaces,
                useGrouping = settings.useGroupingSeparator
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )

        when (step.kind) {
            FinancialHealthEngine.StepKind.GROW_BUFFER -> {
                FilledTonalButton(onClick = onOpenSavings) {
                    Text(stringResource(R.string.health_action_update_savings))
                }
            }

            FinancialHealthEngine.StepKind.TRIM_TO_BUDGET -> {
                FilledTonalButton(onClick = onOpenSettings) {
                    Text(stringResource(R.string.health_action_set_budget))
                }
            }

            // Spending less and cancelling a subscription both happen outside this
            // screen, so there is no honest destination to offer here.
            FinancialHealthEngine.StepKind.FREE_UP_CASH,
            FinancialHealthEngine.StepKind.REDUCE_COMMITMENTS -> Unit
        }
    }
}

@Composable
private fun MeasuredPillarCard(pillar: FinancialHealthEngine.Pillar.Measured) {
    val tint = scoreColor(pillar.score)

    AppCard(tone = AppCardTone.Plain) {
        PillarHeader(
            id = pillar.id,
            tint = tint,
            trailing = {
                Text(
                    text = stringResource(R.string.health_pillar_score, pillar.score),
                    style = MaterialTheme.typography.numeric,
                    color = tint,
                    maxLines = 1
                )
            }
        )

        LinearProgressIndicator(
            progress = { pillar.score / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.xSmallPlus)
                .clip(ChipShape),
            color = tint,
            trackColor = MaterialTheme.extendedColors.chartTrack,
            strokeCap = StrokeCap.Round
        )

        Text(
            text = healthPillarValueSummary(pillar),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                // The weight is renormalised across whatever is measurable, so it is
                // worth stating: a pillar's share changes when another becomes available.
                text = stringResource(
                    R.string.health_pillar_weight,
                    formatHealthPercent(pillar.weight)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            HealthChip(
                label = stringResource(
                    if (pillar.meetsTarget) {
                        R.string.health_pillar_on_target
                    } else {
                        R.string.health_pillar_below_target
                    }
                ),
                tint = tint
            )
        }
    }
}

/**
 * A pillar with no data. Rendered as an invitation with a button rather than a zero,
 * because the redistributed weight means the score genuinely does not penalise the gap.
 */
@Composable
private fun UnavailablePillarCard(
    pillar: FinancialHealthEngine.Pillar.Unavailable,
    onAddTransaction: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSavings: () -> Unit
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant

    AppCard(tone = AppCardTone.Plain) {
        PillarHeader(
            id = pillar.id,
            tint = tint,
            trailing = {
                HealthChip(
                    label = stringResource(R.string.health_pillar_not_measured),
                    tint = tint
                )
            }
        )

        Text(
            text = healthUnavailableBody(pillar.reason),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = stringResource(R.string.health_pillar_not_measured_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        when (pillar.reason) {
            FinancialHealthEngine.UnavailableReason.NO_INCOME,
            FinancialHealthEngine.UnavailableReason.NO_SPENDING -> {
                FilledTonalButton(onClick = onAddTransaction) {
                    Text(stringResource(R.string.health_action_add_transaction))
                }
            }

            FinancialHealthEngine.UnavailableReason.NO_BUDGET -> {
                FilledTonalButton(onClick = onOpenSettings) {
                    Text(stringResource(R.string.health_action_set_budget))
                }
            }

            FinancialHealthEngine.UnavailableReason.NO_SAVINGS_DECLARED -> {
                FilledTonalButton(onClick = onOpenSavings) {
                    Text(stringResource(R.string.health_action_add_savings))
                }
            }
        }
    }
}

@Composable
private fun PillarHeader(
    id: FinancialHealthEngine.PillarId,
    tint: Color,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(Dimens.iconL)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = pillarIcon(id),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(Dimens.iconS)
                )
            }
            Spacer(Modifier.width(Dimens.small))
            Text(
                text = healthPillarTitle(id),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        trailing()
    }
}

@Composable
private fun HealthChip(label: String, tint: Color) {
    Box(
        modifier = Modifier
            .clip(ChipShape)
            .background(tint.copy(alpha = 0.16f))
            .padding(horizontal = Dimens.smallPlus, vertical = Dimens.extraSmall)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}

private fun pillarIcon(id: FinancialHealthEngine.PillarId): ImageVector = when (id) {
    FinancialHealthEngine.PillarId.SAVINGS_RATE -> Icons.Default.Savings
    FinancialHealthEngine.PillarId.BUDGET_ADHERENCE -> Icons.Default.Speed
    FinancialHealthEngine.PillarId.EMERGENCY_RUNWAY -> Icons.Default.Timelapse
    FinancialHealthEngine.PillarId.COMMITMENT_LOAD -> Icons.Default.Wallet
}
