// ui/components/StatTile.kt
package com.jamesalem.expensetracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme
import com.jamesalem.expensetracker.ui.theme.TileShape
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.moneyLarge
import com.jamesalem.expensetracker.ui.theme.numeric

enum class TrendDirection { Up, Down, Flat }

/**
 * A period-over-period change shown beside a metric.
 *
 * Direction and desirability are separate fields on purpose: spending going up and income
 * going up point the same way but mean opposite things, and colouring both green is the
 * single most common way a finance dashboard misleads.
 */
@Immutable
data class StatTrend(
    val label: String,
    val direction: TrendDirection,
    val isFavourable: Boolean
)

/**
 * A single metric: quiet label, loud value.
 *
 * The value uses the tabular money style so a row of tiles keeps its columns aligned as
 * the underlying numbers change.
 */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    caption: String? = null,
    trend: StatTrend? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: (() -> Unit)? = null
) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Column(
        modifier = modifier
            .clip(TileShape)
            .background(containerColor)
            .then(clickModifier)
            .padding(horizontal = Dimens.smallPlus, vertical = Dimens.smallPlus),
        verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimens.iconS)
                )
                Spacer(Modifier.width(Dimens.xSmallPlus))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = value,
            style = MaterialTheme.typography.moneyLarge,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (trend != null) {
            TrendChip(trend)
        }

        if (caption != null) {
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TrendChip(trend: StatTrend) {
    val extended = MaterialTheme.extendedColors
    val tint = when {
        trend.direction == TrendDirection.Flat -> MaterialTheme.colorScheme.onSurfaceVariant
        trend.isFavourable -> extended.incomeColor
        else -> extended.expenseColor
    }
    val arrow = when (trend.direction) {
        TrendDirection.Up -> Icons.Default.TrendingUp
        TrendDirection.Down -> Icons.Default.TrendingDown
        TrendDirection.Flat -> Icons.Default.TrendingFlat
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = arrow,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(Dimens.iconS)
        )
        Spacer(Modifier.width(Dimens.extraSmall))
        Text(
            text = trend.label,
            style = MaterialTheme.typography.numeric,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(showBackground = true, widthDp = 200)
@Composable
private fun StatTilePreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        StatTile(
            label = "Spent this month",
            value = "$1,284.50",
            icon = Icons.Outlined.Savings,
            trend = StatTrend("12% vs last month", TrendDirection.Up, isFavourable = false),
            caption = "Across 34 transactions"
        )
    }
}

@Preview(showBackground = true, widthDp = 200)
@Composable
private fun StatTileDarkPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        StatTile(
            label = "Saved this month",
            value = "$420.00",
            trend = StatTrend("8% vs last month", TrendDirection.Up, isFavourable = true)
        )
    }
}
