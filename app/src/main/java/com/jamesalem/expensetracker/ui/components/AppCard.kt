// ui/components/AppCard.kt
package com.jamesalem.expensetracker.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.jamesalem.expensetracker.ui.theme.CardShape
import com.jamesalem.expensetracker.ui.theme.Dimens

/**
 * Surface roles a card can take. Named by intent rather than by colour so a card does not
 * have to be revisited when the palette moves.
 */
enum class AppCardTone {
    /** Default content container. */
    Plain,

    /** Lifted above sibling cards — use for the one card that owns the screen. */
    Elevated,

    /** Brand-tinted, for a promoted or primary metric. */
    Accent,

    /** Error-tinted, for anomalies and overruns. */
    Alert
}

/**
 * The app's single card primitive.
 *
 * Cards across the app had each picked their own container colour, radius and interior
 * padding, so stacked cards did not line up down the left edge and tinted cards used
 * hand-mixed alphas that broke in dark mode. Everything here comes from the scheme's
 * container roles, which are defined for both themes.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    tone: AppCardTone = AppCardTone.Plain,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Dimens.cardPadding),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Dimens.smallPlus),
    content: @Composable ColumnScope.() -> Unit
) {
    val containerColor = appCardContainerColor(tone)
    val contentColor = appCardContentColor(tone)
    val elevation: Dp = if (tone == AppCardTone.Elevated) Dimens.elevationS else Dimens.none

    // Modifier.clickable rather than the clickable Card overload, so the ripple and the
    // semantics role are identical whether or not the card is interactive.
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickModifier)
                .padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content
        )
    }
}

@Composable
private fun appCardContainerColor(tone: AppCardTone): Color = when (tone) {
    AppCardTone.Plain -> MaterialTheme.colorScheme.surfaceContainer
    AppCardTone.Elevated -> MaterialTheme.colorScheme.surfaceContainerHigh
    AppCardTone.Accent -> MaterialTheme.colorScheme.primaryContainer
    AppCardTone.Alert -> MaterialTheme.colorScheme.errorContainer
}

@Composable
private fun appCardContentColor(tone: AppCardTone): Color = when (tone) {
    AppCardTone.Plain, AppCardTone.Elevated -> MaterialTheme.colorScheme.onSurface
    AppCardTone.Accent -> MaterialTheme.colorScheme.onPrimaryContainer
    AppCardTone.Alert -> MaterialTheme.colorScheme.onErrorContainer
}

/**
 * Container colour for a nested panel *inside* an [AppCard] — a metric box, a chart well.
 * One step further from the card's own tone so the nesting is legible without a border.
 */
@Composable
fun appCardInsetColor(tone: AppCardTone = AppCardTone.Plain): Color = when (tone) {
    AppCardTone.Plain -> MaterialTheme.colorScheme.surfaceContainerLow
    AppCardTone.Elevated -> MaterialTheme.colorScheme.surfaceContainer
    AppCardTone.Accent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    AppCardTone.Alert -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
}
