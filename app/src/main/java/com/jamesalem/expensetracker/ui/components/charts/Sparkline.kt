// ui/components/charts/Sparkline.kt
package com.jamesalem.expensetracker.ui.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jamesalem.expensetracker.ui.components.rememberAnimationsEnabled
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme

/**
 * Word-sized trend line for use inside a card, beside the number it describes.
 *
 * No axes, no labels, no gridlines: a sparkline answers "which way and how bumpy", and
 * anything else drawn at this size is noise. The exact values belong to the metric sitting
 * next to it.
 *
 * @param values ordered oldest to newest.
 * @param contentDescription spoken summary. Defaults to direction and endpoints, since the
 * shape itself is invisible to a screen reader.
 */
@Composable
fun Sparkline(
    values: List<Double>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    showFill: Boolean = true,
    strokeWidth: Dp = 2.dp,
    height: Dp = Dimens.sparklineHeight,
    animated: Boolean = true,
    contentDescription: String? = null
) {
    val usable = remember(values) { values.filter { it.isFinite() } }
    val animate = rememberAnimationsEnabled(animated)
    val entryProgress = rememberChartEntryProgress(animate)

    val emptyColor = MaterialTheme.colorScheme.outlineVariant
    val summary = remember(usable, contentDescription) {
        contentDescription ?: buildSparklineSummary(usable)
    }

    val fill = remember(lineColor) {
        Brush.verticalGradient(
            listOf(lineColor.copy(alpha = 0.24f), Color.Transparent)
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { this.contentDescription = summary }
    ) {
        val stroke = strokeWidth.toPx()

        // Both degenerate cases resolve to a rule through the middle: with no data it is
        // a muted placeholder that keeps the card's layout stable, and with one reading it
        // is an honest "no trend yet" rather than an invented slope.
        if (usable.size < 2) {
            drawLine(
                color = if (usable.isEmpty()) emptyColor else lineColor.copy(alpha = 0.45f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            if (usable.size == 1) {
                drawCircle(
                    color = lineColor,
                    radius = stroke * 1.6f * entryProgress.value.coerceIn(0f, 1f),
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            }
            return@Canvas
        }

        val min = usable.minOrNull() ?: 0.0
        val max = usable.maxOrNull() ?: 0.0
        val span = (max - min).takeIf { it != 0.0 } ?: 1.0
        val step = size.width / (usable.size - 1)
        // Inset by the stroke so the extremes are not shaved off by the canvas edge.
        val top = stroke
        val usableHeight = (size.height - stroke * 2f).coerceAtLeast(1f)
        val reveal = entryProgress.value.coerceIn(0f, 1f)

        val coordinates = usable.mapIndexed { index, value ->
            val normalized = ((value - min) / span).toFloat()
            val targetY = top + usableHeight * (1f - normalized)
            Offset(index * step, size.height + (targetY - size.height) * reveal)
        }

        val path = smoothPath(coordinates)

        if (showFill) {
            val area = Path().apply {
                addPath(path)
                lineTo(coordinates.last().x, size.height)
                lineTo(coordinates.first().x, size.height)
                close()
            }
            drawPath(path = area, brush = fill)
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun buildSparklineSummary(values: List<Double>): String = when {
    values.isEmpty() -> "Trend unavailable, no data yet."
    values.size == 1 -> "Trend unavailable, only one reading so far."
    else -> {
        val direction = when {
            values.last() > values.first() -> "trending up"
            values.last() < values.first() -> "trending down"
            else -> "flat"
        }
        "Sparkline over ${values.size} periods, $direction."
    }
}

@Preview(showBackground = true, widthDp = 200)
@Composable
private fun SparklinePreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Column(
            modifier = Modifier.padding(Dimens.medium),
            verticalArrangement = Arrangement.spacedBy(Dimens.medium)
        ) {
            Sparkline(
                values = listOf(12.0, 18.0, 9.0, 22.0, 30.0, 26.0, 41.0),
                modifier = Modifier.fillMaxWidth()
            )
            Sparkline(
                values = listOf(41.0),
                modifier = Modifier.width(120.dp)
            )
            Sparkline(
                values = emptyList(),
                modifier = Modifier.width(120.dp)
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 200)
@Composable
private fun SparklineDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        Column(modifier = Modifier.padding(Dimens.medium)) {
            Sparkline(
                values = listOf(41.0, 26.0, 30.0, 22.0, 9.0, 18.0, 12.0),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
