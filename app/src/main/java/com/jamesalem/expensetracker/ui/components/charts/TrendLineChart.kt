// ui/components/charts/TrendLineChart.kt
package com.jamesalem.expensetracker.ui.components.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jamesalem.expensetracker.ui.components.EmptyState
import com.jamesalem.expensetracker.ui.components.rememberAnimationsEnabled
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import com.jamesalem.expensetracker.ui.theme.chartLabel
import com.jamesalem.expensetracker.ui.theme.extendedColors

/**
 * Smooth line and area chart for a value over time — daily balance, cumulative spend,
 * monthly totals.
 *
 * The y range is padded rather than zero-based. A balance series that oscillates between
 * 4,200 and 4,400 is a flat line against a zero baseline, and flat is exactly the wrong
 * reading. The tradeoff is that the vertical scale exaggerates change, which is why the
 * axis min and max are always printed rather than left implicit.
 *
 * @param baseline optional reference value drawn as a dashed rule — a budget, a target, or
 * zero for a net-flow series.
 * @param animated call-site override; system reduced-motion is honoured independently.
 */
@Composable
fun TrendLineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    baseline: Double? = null,
    baselineLabel: String? = null,
    valueFormatter: (Double) -> String = DefaultChartValueFormatter,
    chartHeight: Dp = Dimens.chartHeight,
    showAxisLabels: Boolean = true,
    animated: Boolean = true,
    contentDescription: String? = null,
    emptyTitle: String = "Not enough history yet",
    emptyBody: String? = "This trend fills in as you log expenses over time."
) {
    val usable = remember(points) { points.filter { it.value.isFinite() } }

    if (usable.isEmpty()) {
        EmptyState(
            icon = Icons.Outlined.Timeline,
            title = emptyTitle,
            body = emptyBody,
            modifier = modifier,
            compact = true
        )
        return
    }

    val animate = rememberAnimationsEnabled(animated)
    val entryProgress = rememberChartEntryProgress(animate)

    val gridColor = MaterialTheme.extendedColors.chartGrid
    val axisTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    val range = remember(usable, baseline) { verticalRange(usable, baseline) }
    val summary = remember(usable, contentDescription) {
        contentDescription ?: buildTrendSummary(usable, valueFormatter)
    }

    val fill = remember(lineColor) {
        Brush.verticalGradient(
            listOf(
                lineColor.copy(alpha = 0.28f),
                lineColor.copy(alpha = 0.04f),
                Color.Transparent
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { this.contentDescription = summary },
        verticalArrangement = Arrangement.spacedBy(Dimens.small)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            drawGrid(gridColor)

            if (usable.size == 1) {
                // A single reading has no trend to draw. Showing one dot on a rule states
                // "one observation" honestly; joining it to the axis would invent a slope.
                drawSinglePoint(
                    value = usable.first().value,
                    range = range,
                    color = lineColor,
                    progress = entryProgress.value
                )
            } else {
                drawSeries(
                    points = usable,
                    range = range,
                    lineColor = lineColor,
                    fill = fill,
                    progress = entryProgress
                )
            }

            if (baseline != null) {
                drawBaseline(baseline, range, axisTextColor)
            }
        }

        if (showAxisLabels) {
            TrendAxisLabels(
                points = usable,
                range = range,
                baseline = baseline,
                baselineLabel = baselineLabel,
                valueFormatter = valueFormatter,
                textColor = axisTextColor
            )
        }
    }
}

/**
 * Value range covering the data, the baseline if present, and 12% headroom top and bottom
 * so the line never touches the edge of its own canvas.
 */
private fun verticalRange(points: List<ChartPoint>, baseline: Double?): ClosedFloatingPointRange<Float> {
    var min = points.minOf { it.value }
    var max = points.maxOf { it.value }
    if (baseline != null) {
        min = minOf(min, baseline)
        max = maxOf(max, baseline)
    }
    if (min == max) {
        // A perfectly flat series would divide by zero; give it a nominal band so it
        // renders as a line through the middle.
        val nominal = if (max == 0.0) 1.0 else kotlin.math.abs(max) * 0.1
        min -= nominal
        max += nominal
    }
    val padding = (max - min) * 0.12
    return (min - padding).toFloat()..(max + padding).toFloat()
}

private fun DrawScope.yFor(value: Double, range: ClosedFloatingPointRange<Float>): Float {
    val span = (range.endInclusive - range.start).takeIf { it != 0f } ?: 1f
    val normalized = ((value.toFloat() - range.start) / span).coerceIn(0f, 1f)
    return size.height * (1f - normalized)
}

private fun DrawScope.drawGrid(color: Color) {
    // Three rules only. Denser gridlines on a chart this small compete with the series
    // they are supposed to support.
    repeat(3) { index ->
        val y = size.height * (index + 1) / 4f
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
    }
}

private fun DrawScope.drawSeries(
    points: List<ChartPoint>,
    range: ClosedFloatingPointRange<Float>,
    lineColor: Color,
    fill: Brush,
    progress: State<Float>
) {
    val reveal = progress.value.coerceIn(0f, 1f)
    val step = size.width / (points.size - 1).coerceAtLeast(1)
    val baselineY = size.height

    // The reveal interpolates each y from the bottom edge, so the curve rises into place
    // instead of being clipped in from the left. A left-to-right wipe reads as loading;
    // a rise reads as the values arriving.
    val coordinates = points.mapIndexed { index, point ->
        val targetY = yFor(point.value, range)
        Offset(index * step, baselineY + (targetY - baselineY) * reveal)
    }

    val linePath = smoothPath(coordinates)

    val areaPath = Path().apply {
        addPath(linePath)
        lineTo(coordinates.last().x, baselineY)
        lineTo(coordinates.first().x, baselineY)
        close()
    }
    drawPath(path = areaPath, brush = fill)

    drawPath(
        path = linePath,
        color = lineColor,
        style = Stroke(
            width = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    // The most recent value is the one the user came for, so it gets a marker.
    val last = coordinates.last()
    drawCircle(color = lineColor, radius = 4.dp.toPx(), center = last)
}

private fun DrawScope.drawSinglePoint(
    value: Double,
    range: ClosedFloatingPointRange<Float>,
    color: Color,
    progress: Float
) {
    val y = yFor(value, range)
    drawLine(
        color = color.copy(alpha = 0.35f),
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
    )
    drawCircle(
        color = color,
        radius = 5.dp.toPx() * progress.coerceIn(0f, 1f),
        center = Offset(size.width / 2f, y)
    )
}

private fun DrawScope.drawBaseline(
    baseline: Double,
    range: ClosedFloatingPointRange<Float>,
    color: Color
) {
    val y = yFor(baseline, range)
    drawLine(
        // Dashed and desaturated so it reads as a reference rather than a second series.
        color = color.copy(alpha = 0.55f),
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
    )
}

/**
 * Cubic path through the points using midpoint control handles.
 *
 * Straight segments make a monthly series look like a seismograph; a Catmull-Rom style
 * spline can overshoot past the data's own maximum, which on a balance chart would draw a
 * dip below zero that never happened. Midpoint handles stay inside the data envelope.
 */
internal fun smoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path

    for (index in 0 until points.size - 1) {
        val current = points[index]
        val next = points[index + 1]
        val midX = (current.x + next.x) / 2f
        path.cubicTo(midX, current.y, midX, next.y, next.x, next.y)
    }
    return path
}

@Composable
private fun TrendAxisLabels(
    points: List<ChartPoint>,
    range: ClosedFloatingPointRange<Float>,
    baseline: Double?,
    baselineLabel: String?,
    valueFormatter: (Double) -> String,
    textColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.chartLabel,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = points.last().label,
                style = MaterialTheme.typography.chartLabel,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${valueFormatter(range.start.toDouble())} – " +
                    valueFormatter(range.endInclusive.toDouble()),
                style = MaterialTheme.typography.chartLabel,
                color = textColor,
                maxLines = 1
            )
            if (baseline != null && baselineLabel != null) {
                Text(
                    text = "$baselineLabel ${valueFormatter(baseline)}",
                    style = MaterialTheme.typography.chartLabel,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun buildTrendSummary(
    points: List<ChartPoint>,
    valueFormatter: (Double) -> String
): String {
    val first = points.first()
    val last = points.last()
    if (points.size == 1) {
        return "Trend chart with a single reading: ${first.label}, ${valueFormatter(first.value)}."
    }
    val direction = when {
        last.value > first.value -> "rising"
        last.value < first.value -> "falling"
        else -> "flat"
    }
    val lowest = points.minByOrNull { it.value } ?: first
    val highest = points.maxByOrNull { it.value } ?: last
    return "Trend chart over ${points.size} periods, $direction. " +
        "Starts at ${first.label} ${valueFormatter(first.value)}, " +
        "ends at ${last.label} ${valueFormatter(last.value)}. " +
        "Lowest ${lowest.label} ${valueFormatter(lowest.value)}, " +
        "highest ${highest.label} ${valueFormatter(highest.value)}."
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TrendLineChartPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Box(Modifier.padding(Dimens.medium)) {
            TrendLineChart(
                points = previewPoints(),
                baseline = 1800.0,
                baselineLabel = "Budget"
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TrendLineChartDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        Box(Modifier.padding(Dimens.medium)) {
            TrendLineChart(
                points = previewPoints(),
                baseline = 1800.0,
                baselineLabel = "Budget"
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TrendLineChartSinglePointPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Box(Modifier.padding(Dimens.medium)) {
            TrendLineChart(points = listOf(ChartPoint("Mar", 1420.0)))
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TrendLineChartEmptyPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Box(Modifier.padding(Dimens.medium)) {
            TrendLineChart(points = emptyList())
        }
    }
}

private fun previewPoints(): List<ChartPoint> = listOf(
    ChartPoint("Sep", 1620.0),
    ChartPoint("Oct", 1485.5),
    ChartPoint("Nov", 1910.0),
    ChartPoint("Dec", 2340.75),
    ChartPoint("Jan", 1580.0),
    ChartPoint("Feb", 1712.4),
    ChartPoint("Mar", 1495.0)
)
