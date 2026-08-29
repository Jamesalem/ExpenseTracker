// ui/components/EmptyState.kt
package com.jamesalem.expensetracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.ExpenseTrackerTheme

/**
 * The app's empty state.
 *
 * Replaces the pattern of a grey box with a bare sentence in it. An empty state has to do
 * three things: say what would be here, say why it is not, and offer the one action that
 * fills it — so title, body and action are separate slots rather than one string.
 *
 * @param compact drops the icon badge and tightens spacing, for empty states that sit
 * inside a card next to other content rather than owning a whole screen.
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    compact: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = Dimens.medium,
                vertical = if (compact) Dimens.medium else Dimens.large
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            if (compact) Dimens.small else Dimens.smallPlus,
            Alignment.CenterVertically
        )
    ) {
        if (!compact) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimens.iconL)
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Dimens.iconM)
            )
        }

        Text(
            text = title,
            style = if (compact) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.titleMedium
            },
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                // Measured line length: past roughly 280dp a centred paragraph becomes
                // hard to track back to the next line.
                modifier = Modifier.widthIn(max = 280.dp)
            )
        }

        if (actionLabel != null && onAction != null) {
            FilledTonalButton(onClick = onAction) {
                Text(text = actionLabel)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyStatePreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        EmptyState(
            icon = Icons.Outlined.PieChart,
            title = "Nothing to chart yet",
            body = "Add your first expense and this card will break your spending down by category.",
            actionLabel = "Add expense",
            onAction = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyStateCompactPreview() {
    ExpenseTrackerTheme(darkTheme = true) {
        EmptyState(
            icon = Icons.Outlined.PieChart,
            title = "No spending this month",
            body = "Categories appear here once you log an expense.",
            compact = true
        )
    }
}
