// ui/components/cards/StatusColors.kt
package com.jamesalem.expensetracker.ui.components.cards

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine
import com.jamesalem.expensetracker.data.math.SafeSpendEngine
import com.jamesalem.expensetracker.ui.theme.extendedColors

/**
 * Engine statuses mapped to theme colours.
 *
 * Each card previously carried its own copy of the same four hex literals, so the bands
 * drifted apart as they were edited and none of them changed in dark mode — amber #F59E0B
 * on a #0F172A card is legible, but red #EF4444 beside it is not, and the two were being
 * treated as interchangeable. Colour is decided here rather than beside the engines for
 * the same reason: a domain model has no way to know which theme is showing.
 */
@Composable
internal fun paceStatusColor(status: SafeSpendEngine.PaceStatus): Color {
    val extended = MaterialTheme.extendedColors
    return when (status) {
        SafeSpendEngine.PaceStatus.SAFE -> extended.incomeColor
        SafeSpendEngine.PaceStatus.ON_TRACK -> MaterialTheme.colorScheme.primary
        SafeSpendEngine.PaceStatus.CAUTION -> extended.warningColor
        SafeSpendEngine.PaceStatus.OVER_BUDGET -> extended.expenseColor
    }
}

@Composable
internal fun healthRatingColor(rating: FinancialHealthEngine.HealthRating): Color {
    val extended = MaterialTheme.extendedColors
    return when (rating) {
        FinancialHealthEngine.HealthRating.EXCELLENT -> extended.incomeColor
        FinancialHealthEngine.HealthRating.GOOD -> MaterialTheme.colorScheme.primary
        FinancialHealthEngine.HealthRating.FAIR -> extended.warningColor
        FinancialHealthEngine.HealthRating.NEEDS_ATTENTION -> extended.expenseColor
    }
}

/** Colour for a 0-100 sub-score, using the same four bands as the overall rating. */
@Composable
internal fun scoreColor(score: Int): Color {
    val extended = MaterialTheme.extendedColors
    return when {
        score >= 80 -> extended.incomeColor
        score >= 60 -> MaterialTheme.colorScheme.primary
        score >= 40 -> extended.warningColor
        else -> extended.expenseColor
    }
}

/**
 * Colour for a runway in days. Thresholds are the conventional emergency-fund bands: six
 * months comfortable, three months adequate, one month fragile.
 */
@Composable
internal fun runwayColor(days: Int): Color {
    val extended = MaterialTheme.extendedColors
    return when {
        days >= 180 -> extended.incomeColor
        days >= 90 -> MaterialTheme.colorScheme.primary
        days >= 30 -> extended.warningColor
        else -> extended.expenseColor
    }
}
