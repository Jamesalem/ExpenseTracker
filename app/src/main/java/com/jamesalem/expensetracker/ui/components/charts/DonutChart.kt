// ui/components/charts/DonutChart.kt
package com.jamesalem.expensetracker.ui.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.jamesalem.expensetracker.ui.components.rememberAnimationsEnabled
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.moneyLarge

/**
 * The one circular chart the app keeps.
 *
 * A donut is appropriate here and a pie was not appropriate for categories, for the same
 * underlying reason: a circle encodes a part of a whole, and it only communicates when
 * there are exactly two parts and the whole is meaningful. "Budget used versus budget
 * remaining" is that case — the whole is the budget, there are two parts, and the reader's
 * question is "how much of the ring is filled", which is a single arc comparison people do
 * well. Spending by category is not that case: the whole ("all my spending") is not a
 * quantity anyone is trying to read, and the question is "which categories are biggest",
 * which is a ranking, and ranking by angle across a dozen slices is the thing humans are
 * measurably worst at. The hole in the middle also earns its keep here — it holds the
 * number, so the exact value is read rather than estimated from the arc.
 *
 * @param fraction consumed share of the whole. Values above 1f are drawn as a completed
 * ring plus an overshoot arc in the overrun colour, because clamping an overrun to a full
 * ring hides the single most important fact on the card.
 */
@Composable
fun DonutChart(
    fraction: Float,
    centerValue: String,
    modifier: Modifier = Modifier,
    centerLabel: String? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    overrunColor: Color = MaterialTheme.extendedColors.expenseColor,
    trackColor: Color = MaterialTheme.extendedColors.chartTrack,
    diameter: Dp = Dimens.donutSize,
    strokeWidth: Dp = Dimens.donutStroke,
    animated: Boolean = true,
    contentDescription: String? = null
) {
    val animate = rememberAnimationsEnabled(animated)
    val safeFraction = if (fraction.isFinite()) fraction.coerceAtLeast(0f) else 0f
    val settled = animatedChartValue(safeFraction, animate, label = "donutFraction")
    val entryProgress = rememberChartEntryProgress(animate)

    val summary = remember(contentDescription, safeFraction, centerValue, centerLabel) {
        contentDescription ?: buildString {
            append(centerLabel ?: "Progress")
            append(": ")
            append(centerValue)
            append(", ")
            append(formatShare(safeFraction))
            if (safeFraction > 1f) append(" of the total, over the limit")
            else append(" of the total")
        }
    }

    Box(
        modifier = modifier
            .size(diameter)
            .semantics { this.contentDescription = summary },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(diameter)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            val current = settled.value * entryProgress.value

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )

            // Twelve o'clock start: a ring that begins at three o'clock is read as though
            // it were already a quarter full.
            val primarySweep = current.coerceAtMost(1f) * 360f
            if (primarySweep > 0f) {
                drawArc(
                    color = if (current > 1f) overrunColor else color,
                    startAngle = -90f,
                    sweepAngle = primarySweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            if (current > 1f) {
                // A second lap, capped at one extra turn so a wild overrun stays readable.
                val overshoot = ((current - 1f).coerceAtMost(1f)) * 360f
                drawArc(
                    color = overrunColor.copy(alpha = 0.45f),
                    startAngle = -90f,
                    sweepAngle = overshoot,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke / 2f, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            modifier = Modifier.padding(strokeWidth + Dimens.small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall / 2)
        ) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.moneyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (centerLabel != null) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DonutChartPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Box(Modifier.padding(Dimens.medium)) {
            DonutChart(
                fraction = 0.68f,
                centerValue = "$1,284",
                centerLabel = "of $1,900 budget"
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DonutChartDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        Box(Modifier.padding(Dimens.medium)) {
            DonutChart(
                fraction = 0.42f,
                centerValue = "$806",
                centerLabel = "of $1,900 budget"
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DonutChartOverrunPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Box(Modifier.padding(Dimens.medium)) {
            DonutChart(
                fraction = 1.24f,
                centerValue = "$2,356",
                centerLabel = "24% over budget"
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DonutChartEmptyPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Box(Modifier.padding(Dimens.medium)) {
            // No budget set: an empty ring with a dash reads as "nothing to measure
            // against", which is the honest state, rather than as zero spending.
            DonutChart(
                fraction = 0f,
                centerValue = "—",
                centerLabel = "No budget set"
            )
        }
    }
}
