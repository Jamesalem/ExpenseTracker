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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.AppCardTone
import com.jamesalem.expensetracker.ui.components.appCardInsetColor
import com.jamesalem.expensetracker.ui.components.charts.DonutChart
import com.jamesalem.expensetracker.ui.theme.ChipShape
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.numeric

@Composable
fun HealthScoreCard(
    healthScore: FinancialHealthEngine.HealthScoreBreakdown,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ratingTint = healthRatingColor(healthScore.rating)
    val insetColor = appCardInsetColor()

    AppCard(
        modifier = modifier,
        tone = AppCardTone.Plain,
        onClick = onClick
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
                        .background(ratingTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = ratingTint,
                        modifier = Modifier.size(Dimens.iconS)
                    )
                }
                Spacer(Modifier.width(Dimens.small))
                Text(
                    text = "Financial Health Score",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = healthScore.rating.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = ratingTint,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimens.iconM)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.medium)
        ) {
            // Part-to-whole with exactly two parts and the number in the middle, which is
            // the one shape a ring is genuinely good at.
            DonutChart(
                fraction = healthScore.totalScore / 100f,
                centerValue = "${healthScore.totalScore}",
                centerLabel = "of 100",
                color = ratingTint,
                overrunColor = ratingTint,
                diameter = Dimens.donutSizeCompact,
                strokeWidth = Dimens.small,
                contentDescription = "Financial health score ${healthScore.totalScore} " +
                    "out of 100, rated ${healthScore.rating.label}."
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)
            ) {
                Text(
                    text = healthScore.primaryRecommendation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap to explore your 4-pillar financial resilience breakdown",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.small)
        ) {
            PillarPill("Savings", healthScore.savingsRateScore, insetColor, Modifier.weight(1f))
            PillarPill("Budget", healthScore.budgetAdherenceScore, insetColor, Modifier.weight(1f))
            PillarPill("Runway", healthScore.runwayScore, insetColor, Modifier.weight(1f))
            PillarPill("Debt/Bills", healthScore.fixedCostScore, insetColor, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PillarPill(
    label: String,
    score: Int,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    val barColor = scoreColor(score)

    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(containerColor)
            .padding(horizontal = Dimens.xSmallPlus, vertical = Dimens.xSmallPlus)
            .semantics { contentDescription = "$label pillar, $score out of 100" },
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
            text = "$score",
            style = MaterialTheme.typography.numeric,
            color = barColor,
            maxLines = 1
        )
        LinearProgressIndicator(
            progress = { score / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.borderMedium * 2)
                .clip(ChipShape),
            color = barColor,
            trackColor = MaterialTheme.extendedColors.chartTrack
        )
    }
}
