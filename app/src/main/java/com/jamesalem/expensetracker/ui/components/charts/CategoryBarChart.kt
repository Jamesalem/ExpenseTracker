// ui/components/charts/CategoryBarChart.kt
package com.jamesalem.expensetracker.ui.components.charts

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jamesalem.expensetracker.ui.components.EmptyState
import com.jamesalem.expensetracker.ui.components.rememberAnimationsEnabled
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import com.jamesalem.expensetracker.ui.theme.chartLabel
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.moneySmall

/**
 * Ranked horizontal bars — the app's primary breakdown chart.
 *
 * This replaces the two pie charts. A pie asks the reader to compare angles, which people
 * do badly and which gets worse as slices multiply; real category lists here routinely run
 * past eight entries, at which point a pie is a ring of unreadable slivers and a legend.
 * Bars put every value on a common baseline, so ranking is read rather than estimated.
 *
 * Horizontal rather than vertical because the labels are category names of wildly varying
 * length: on a vertical chart they have to be rotated or truncated to nothing, whereas a
 * horizontal chart gives each one a full-width line of its own.
 *
 * @param slices already-coloured measurements; see [rememberChartSlices].
 * @param maxRows rows to show before the tail is folded into a single "Other" row. Beyond
 * roughly seven rows the ranking stops being the point and the chart becomes a table.
 * @param valueFormatter formats the amount beside each label; pass a currency formatter.
 * @param animated call-site override for the entry animation. System reduced-motion is
 * honoured independently and always wins.
 */
@Composable
fun CategoryBarChart(
    slices: List<ChartSlice>,
    modifier: Modifier = Modifier,
    maxRows: Int = 6,
    otherLabel: String = "Other",
    valueFormatter: (Double) -> String = DefaultChartValueFormatter,
    animated: Boolean = true,
    emptyTitle: String = "No spending to break down",
    emptyBody: String? = "Categories appear here once this period has expenses."
) {
    val otherColor = MaterialTheme.colorScheme.onSurfaceVariant
    val rows = rememberCollapsedRows(slices, maxRows, otherLabel, otherColor)
    val total = remember(rows) { rows.sumOf { it.value } }

    if (rows.isEmpty() || total <= 0.0) {
        EmptyState(
            icon = Icons.Outlined.BarChart,
            title = emptyTitle,
            body = emptyBody,
            modifier = modifier,
            compact = true
        )
        return
    }

    val animate = rememberAnimationsEnabled(animated)
    // Held as State and read inside the draw lambda below: an in-flight animation then
    // invalidates only the draw phase instead of recomposing every row each frame.
    val entryProgress = rememberChartEntryProgress(animate)
    val largest = remember(rows) { rows.maxOf { it.value } }
    val trackColor = MaterialTheme.extendedColors.chartTrack

    // A canvas is invisible to TalkBack, so the whole chart carries one spoken summary.
    // Per-row semantics would make the reader step through a dozen nodes to learn what the
    // sighted user takes in at a glance.
    val summary = remember(rows, total) { buildChartSummary(rows, total, valueFormatter) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = summary },
        verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
    ) {
        rows.forEach { row ->
            // Bars are scaled against the largest value, not the total. Against the total
            // every bar in a well-spread month is short and the differences vanish.
            val share = (row.value / total).toFloat()
            val target = (row.value / largest).toFloat().coerceIn(0f, 1f)
            val settled = animatedChartValue(target, animate, label = "categoryBar")

            CategoryBarRow(
                label = row.label,
                color = row.color,
                trackColor = trackColor,
                valueText = valueFormatter(row.value),
                shareText = formatShare(share),
                fraction = { settled.value * entryProgress.value }
            )
        }
    }
}

@Composable
private fun CategoryBarRow(
    label: String,
    color: Color,
    trackColor: Color,
    valueText: String,
    shareText: String,
    fraction: () -> Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.xSmallPlus)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(Dimens.iconXS)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(Dimens.small))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(Dimens.small))
            Text(
                text = valueText,
                style = MaterialTheme.typography.moneySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Spacer(Modifier.width(Dimens.small))
            Text(
                text = shareText,
                style = MaterialTheme.typography.chartLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 1,
                // Fixed width so the percentages form a column instead of ragging against
                // the varying width of the amounts to their left.
                modifier = Modifier.widthIn(min = 36.dp)
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.barTrackHeight)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, cornerRadius = radius)

            val filled = size.width * fraction().coerceIn(0f, 1f)
            if (filled > 0.5f) {
                drawRoundRect(
                    color = color,
                    // Never narrower than the pill's own height, or a small category
                    // renders as a clipped sliver that reads as zero.
                    size = Size(filled.coerceAtLeast(size.height), size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

/**
 * Fold everything past [maxRows] into one row, so a month with thirty categories does not
 * produce thirty near-identical stubs. The tail keeps its total, so the percentages still
 * sum to 100 and nothing goes silently missing.
 */
@Composable
private fun rememberCollapsedRows(
    slices: List<ChartSlice>,
    maxRows: Int,
    otherLabel: String,
    otherColor: Color
): List<ChartSlice> = remember(slices, maxRows, otherLabel, otherColor) {
    val ranked = slices.filter { it.value > 0.0 }.sortedByDescending { it.value }
    val limit = maxRows.coerceAtLeast(1)
    if (ranked.size <= limit) {
        ranked
    } else {
        val head = ranked.take(limit - 1)
        val tail = ranked.drop(limit - 1)
        head + ChartSlice(
            label = otherLabel,
            value = tail.sumOf { it.value },
            // Neutral rather than a ninth palette colour: "Other" is an absence of
            // identity, and giving it a hue implies it is a category like the rest.
            color = otherColor
        )
    }
}

private fun buildChartSummary(
    rows: List<ChartSlice>,
    total: Double,
    valueFormatter: (Double) -> String
): String {
    val body = rows.joinToString(separator = ", ") { row ->
        val share = formatShare((row.value / total).toFloat())
        "${row.label} ${valueFormatter(row.value)}, $share"
    }
    return "Spending by category. ${rows.size} rows, total ${valueFormatter(total)}. $body"
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CategoryBarChartPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Box(Modifier.padding(Dimens.medium)) {
            CategoryBarChart(slices = previewSlices())
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CategoryBarChartDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        Box(Modifier.padding(Dimens.medium)) {
            CategoryBarChart(slices = previewSlices())
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CategoryBarChartSingleValuePreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Box(Modifier.padding(Dimens.medium)) {
            CategoryBarChart(
                slices = listOf(ChartSlice("Rent", 1450.0, rememberChartPalette().first()))
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun CategoryBarChartEmptyPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Box(Modifier.padding(Dimens.medium)) {
            CategoryBarChart(slices = emptyList())
        }
    }
}

@Composable
private fun previewSlices(): List<ChartSlice> = rememberChartSlices(
    listOf(
        "Rent" to 1450.0,
        "Groceries and household" to 612.4,
        "Transport" to 288.0,
        "Dining out" to 194.75,
        "Utilities" to 132.0,
        "Subscriptions" to 64.99,
        "Pharmacy" to 41.2,
        "Gifts" to 18.0
    )
)
