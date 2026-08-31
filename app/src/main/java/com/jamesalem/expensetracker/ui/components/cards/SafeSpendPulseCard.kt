package com.jamesalem.expensetracker.ui.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.math.SafeSpendEngine
import com.jamesalem.expensetracker.ui.components.AmountText
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.AppCardTone
import com.jamesalem.expensetracker.ui.theme.ChipShape
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.chartLabel
import com.jamesalem.expensetracker.ui.theme.extendedColors
import com.jamesalem.expensetracker.ui.theme.moneyDisplay
import java.util.Locale

// The velocity bar tops out at twice the target pace. Beyond that the exact multiple stops
// mattering — the message is already "far too fast" — and a taller ceiling would squash the
// 0.8x-to-1.2x band where the reading actually changes behaviour.
private const val VelocityCeiling = 2.0

@Composable
fun SafeSpendPulseCard(
    result: SafeSpendEngine.SafeSpendResult,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val statusColor = paceStatusColor(result.paceStatus)
    val containerColor = MaterialTheme.colorScheme.surfaceContainer

    val cardGradient = remember(statusColor, containerColor) {
        Brush.linearGradient(
            listOf(statusColor.copy(alpha = 0.14f), containerColor)
        )
    }

    AppCard(
        modifier = modifier,
        tone = AppCardTone.Plain,
        contentPadding = PaddingValues(Dimens.none)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardGradient)
                .padding(Dimens.cardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(Dimens.iconL)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ElectricBolt,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(Dimens.iconS)
                        )
                    }
                    Spacer(Modifier.width(Dimens.small))
                    Text(
                        text = "Safe-to-Spend Today",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(ChipShape)
                        .background(statusColor.copy(alpha = 0.16f))
                        .padding(horizontal = Dimens.smallPlus, vertical = Dimens.extraSmall)
                ) {
                    Text(
                        text = stringResource(result.paceStatus.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AmountText(
                        amount = result.dailyAllowance,
                        currencyCode = currencyCode,
                        style = MaterialTheme.typography.moneyDisplay
                    )
                    Text(
                        text = "${result.daysRemainingInMonth} days remaining in month",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (result.burnVelocity <= 1.0) {
                                Icons.Default.TrendingDown
                            } else {
                                Icons.Default.TrendingUp
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(Dimens.iconS)
                        )
                        Spacer(Modifier.width(Dimens.extraSmall))
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                "%.2fx Velocity",
                                result.burnVelocity
                            ),
                            style = MaterialTheme.typography.chartLabel,
                            color = statusColor,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = stringResource(result.paceStatus.descriptionRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall)) {
                val progress = (result.burnVelocity / VelocityCeiling)
                    .toFloat()
                    .coerceIn(0.05f, 1f)

                val velocityLabel = stringResource(
                    R.string.a11y_burn_velocity,
                    String.format(Locale.getDefault(), "%.2f", result.burnVelocity)
                )

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.small)
                        .clip(ChipShape)
                        .semantics {
                            contentDescription = velocityLabel
                        },
                    color = statusColor,
                    trackColor = MaterialTheme.extendedColors.chartTrack,
                    strokeCap = StrokeCap.Round
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("0.0x Saver", "1.0x Target", "2.0x+ High").forEach { caption ->
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.chartLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
