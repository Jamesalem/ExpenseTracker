// ui/theme/ProgressIndicator.kt
package com.jamesalem.expensetracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Colour for a budget-consumption bar at [progress] (0f..1f).
 *
 * Four bands rather than three: the 80-100% range is the one that actually needs a
 * warning, and previously it shared the same red as an overrun, so the user got no signal
 * until it was already too late to act.
 */
@Composable
fun progressColor(progress: Float): Color {
    val colors = MaterialTheme.extendedColors
    return when {
        progress < 0.6f -> colors.incomeColor
        progress < 0.8f -> colors.budgetColor
        progress < 1.0f -> colors.warningColor
        else            -> colors.expenseColor
    }
}
