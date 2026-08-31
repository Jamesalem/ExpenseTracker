package com.jamesalem.expensetracker.ui.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.AppCardTone
import com.jamesalem.expensetracker.ui.components.appCardInsetColor
import com.jamesalem.expensetracker.ui.components.charts.DonutChart
import com.jamesalem.expensetracker.ui.theme.ChipShape
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.numeric

/**
 * The health summary on the home and dashboard screens.
 *
 * It has two shapes because the engine has two answers. A brand-new app used to land here
 * showing a confident number built from substituted defaults; now an app without enough
 * history says so and shows how far along the checklist it is, which is the only honest
 * thing a summary card can say before a score exists.
 */
@Composable
fun HealthScoreCard(
    healthResult: FinancialHealthEngine.HealthResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(
        modifier = modifier,
        tone = AppCardTone.Plain,
        onClick = onClick
    ) {
        when (healthResult) {
            is FinancialHealthEngine.HealthResult.Ready -> ScoreContent(healthResult.score)
            is FinancialHealthEngine.HealthResult.NotReady -> ReadinessContent(healthResult)
        }
    }
}

@Composable
private fun ScoreContent(score: FinancialHealthEngine.HealthScore) {
    val ratingTint = healthRatingColor(score.rating)
    val insetColor = appCardInsetColor()
    val ratingLabel = healthRatingLabel(score.rating)
    val confidenceLabel = healthConfidenceLabel(score.confidence)

    CardHeader(tint = ratingTint, trailingLabel = ratingLabel)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.medium)
    ) {
        // Part-to-whole with exactly two parts and the number in the middle, which is
        // the one shape a ring is genuinely good at.
        DonutChart(
            fraction = score.total / 100f,
            centerValue = "${score.total}",
            centerLabel = stringResource(R.string.health_score_center_label),
            color = ratingTint,
            overrunColor = ratingTint,
            diameter = Dimens.donutSizeCompact,
            strokeWidth = Dimens.small,
            contentDescription = stringResource(
                R.string.health_score_description,
                score.total,
                ratingLabel,
                confidenceLabel
            )
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)
        ) {
            Text(
                text = confidenceLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.health_card_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.small)
    ) {
        score.pillars.forEach { pillar ->
            PillarPill(
                pillar = pillar,
                containerColor = insetColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ReadinessContent(result: FinancialHealthEngine.HealthResult.NotReady) {
    val tint = MaterialTheme.colorScheme.primary
    val done = result.steps.count { it.done }
    val total = result.steps.size
    val progressDescription =
        stringResource(R.string.health_readiness_progress_description, done, total)

    CardHeader(
        tint = tint,
        trailingLabel = stringResource(R.string.health_readiness_progress, done, total)
    )

    Text(
        text = stringResource(R.string.health_readiness_title),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )

    LinearProgressIndicator(
        progress = { result.progress },
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.small)
            .clip(ChipShape)
            .semantics { contentDescription = progressDescription },
        color = tint,
        trackColor = MaterialTheme.extendedColors.chartTrack
    )

    Text(
        text = stringResource(R.string.health_card_building_body),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CardHeader(tint: Color, trailingLabel: String) {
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
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(Dimens.iconS)
                )
            }
            Spacer(Modifier.width(Dimens.small))
            Text(
                text = stringResource(R.string.financial_health_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Dimens.iconM)
            )
        }
    }
}

/**
 * One pillar reduced to a label and a bar. An unmeasurable pillar shows a dash rather than
 * a zero-length bar, because an empty bar and a bar at zero look identical and mean
 * opposite things.
 */
@Composable
private fun PillarPill(
    pillar: FinancialHealthEngine.Pillar,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    val label = healthPillarShortLabel(pillar.id)
    val measured = pillar as? FinancialHealthEngine.Pillar.Measured
    val barColor = if (measured != null) {
        scoreColor(measured.score)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val description = if (measured != null) {
        stringResource(R.string.health_pillar_score_description, label, measured.score)
    } else {
        stringResource(R.string.health_pillar_not_measured_description, label)
    }

    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(containerColor)
            .padding(horizontal = Dimens.xSmallPlus, vertical = Dimens.xSmallPlus)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall / 2)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = measured?.score?.toString()
                ?: stringResource(R.string.health_pillar_not_measured_short),
            style = MaterialTheme.typography.numeric,
            color = barColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        LinearProgressIndicator(
            progress = { (measured?.score ?: 0) / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.borderMedium * 2)
                .clip(ChipShape),
            color = barColor,
            trackColor = MaterialTheme.extendedColors.chartTrack
        )
    }
}
