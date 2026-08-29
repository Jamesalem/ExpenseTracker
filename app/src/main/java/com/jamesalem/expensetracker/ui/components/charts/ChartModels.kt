// ui/components/charts/ChartModels.kt
package com.jamesalem.expensetracker.ui.components.charts

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.jamesalem.expensetracker.ui.theme.extendedColors
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * One categorical measurement.
 *
 * Deliberately a plain UI model rather than anything from `data/`: a chart should be
 * drawable from a preview, a test, or a screen that has not been written yet, without
 * dragging a Room entity or an engine result type into the drawing code.
 */
@Immutable
data class ChartSlice(
    val label: String,
    val value: Double,
    val color: Color
)

/**
 * One point on a time series. [label] is the axis caption ("Mar", "12"), already
 * formatted by the caller, because only the caller knows the user's locale preference for
 * the period being shown.
 */
@Immutable
data class ChartPoint(
    val label: String,
    val value: Double
)

/** The active categorical palette, resolved for the current theme. */
@Composable
fun rememberChartPalette(): List<Color> = MaterialTheme.extendedColors.chartColors

/**
 * Turn the `List<Pair<String, Double>>` shape the view models already emit into slices.
 *
 * Colour is assigned by rank, not by label hash, so within one chart the largest category
 * always takes the first palette entry and the bars read as an ordered ramp. For a colour
 * that stays with a category across screens and across months, use
 * `rememberCategoryColor(label)` from the theme package instead.
 *
 * Negative values are dropped rather than clamped: a negative "spend" is a refund, and
 * silently rendering it as a zero-length bar would claim the category exists with no
 * spending, which is a different statement.
 */
@Composable
fun rememberChartSlices(
    data: List<Pair<String, Double>>,
    palette: List<Color> = rememberChartPalette()
): List<ChartSlice> = remember(data, palette) {
    data.asSequence()
        .filter { it.second > 0.0 }
        .sortedByDescending { it.second }
        .mapIndexed { index, (label, value) ->
            ChartSlice(
                label = label,
                value = value,
                color = palette[index % palette.size]
            )
        }
        .toList()
}

/**
 * Default numeric formatter for chart values when no currency formatter is supplied.
 *
 * Drops the fractional part above 100 because two decimal places on a bar label is noise
 * at that magnitude, and a NumberFormat instance is built per call because NumberFormat is
 * not safe to share across threads.
 */
val DefaultChartValueFormatter: (Double) -> String = { value ->
    NumberFormat.getNumberInstance(Locale.getDefault()).apply {
        maximumFractionDigits = if (abs(value) >= 100.0) 0 else 2
        minimumFractionDigits = 0
    }.format(value)
}

/**
 * Percentage label for a share of a total. Anything that rounds to zero becomes "<1%" so a
 * present-but-tiny category is never labelled as nothing.
 */
internal fun formatShare(fraction: Float): String {
    val percent = fraction * 100f
    return when {
        percent <= 0f -> "0%"
        percent < 1f -> "<1%"
        else -> String.format(Locale.getDefault(), "%.0f%%", percent)
    }
}
