// ui/components/cards/BudgetCard.kt
package com.jamesalem.expensetracker.ui.components.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.AppCardTone
import com.jamesalem.expensetracker.ui.theme.ChipShape
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.progressColor

/**
 * Compact budget summary for a list or a column of cards.
 *
 * Stays a linear bar rather than a ring: at this size a donut would push the card to twice
 * the height for the same one number. The ring form lives in
 * `ui.components.charts.DonutChart` for the case where budget is the hero of a screen.
 */
@Composable
fun BudgetCard(
    budget: Double?,
    totalSpent: Double,
    currencyCode: String,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(
        modifier = modifier,
        tone = AppCardTone.Plain,
        verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.monthly_budget),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.edit_budget),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (budget != null && budget > 0) {
            val rawProgress = (totalSpent / budget).toFloat()
            val progress = rawProgress.coerceIn(0f, 1f)
            val remaining = budget - totalSpent

            Text(
                text = stringResource(
                    R.string.budget_usage,
                    CurrencyFormatter.format(totalSpent, currencyCode),
                    CurrencyFormatter.format(budget, currencyCode),
                    (rawProgress * 100).toInt()
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            val usedLabel = stringResource(
                R.string.a11y_budget_used,
                (rawProgress * 100).toInt()
            )

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dimens.barTrackHeight)
                    .clip(ChipShape)
                    // The bar itself carries no text, so TalkBack gets the share spoken.
                    .semantics {
                        contentDescription = usedLabel
                    },
                color = progressColor(rawProgress),
                trackColor = MaterialTheme.extendedColors.chartTrack,
                strokeCap = StrokeCap.Round
            )

            Text(
                text = stringResource(
                    R.string.budget_remaining,
                    CurrencyFormatter.format(remaining, currencyCode)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (remaining >= 0) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.extendedColors.expenseColor
                }
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)) {
                Text(
                    text = stringResource(R.string.no_budget_set),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.set_budget_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
