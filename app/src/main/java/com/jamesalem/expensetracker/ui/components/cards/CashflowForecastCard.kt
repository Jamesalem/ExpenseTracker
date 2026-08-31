package com.jamesalem.expensetracker.ui.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.math.CashflowForecaster
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.AppCardTone
import com.jamesalem.expensetracker.ui.components.StatTile
import com.jamesalem.expensetracker.ui.components.appCardInsetColor
import com.jamesalem.expensetracker.ui.components.charts.Sparkline
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.extendedColors
import androidx.compose.ui.res.stringResource

@Composable
fun CashflowForecastCard(
    forecast: CashflowForecaster.CashflowForecastResult,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val runwayTint = runwayColor(forecast.estimatedRunwayDays)
    val criticalTint = MaterialTheme.extendedColors.expenseColor
    val insetColor = appCardInsetColor()

    // The forecast already carries a projected balance per day; a sparkline turns the two
    // summary numbers below into a shape, which is what makes a projection legible.
    val projection = remember(forecast.forecastPoints) {
        forecast.forecastPoints.map { it.forecastedBalance }
    }

    AppCard(modifier = modifier, tone = AppCardTone.Plain) {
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
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoGraph,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Dimens.iconS)
                    )
                }
                Spacer(Modifier.width(Dimens.small))
                Text(
                    text = "30-Day Cash Flow Forecast",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (forecast.isRunwayCritical) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = criticalTint,
                        modifier = Modifier.size(Dimens.iconS)
                    )
                    Spacer(Modifier.width(Dimens.extraSmall))
                    Text(
                        text = "Low Runway",
                        style = MaterialTheme.typography.labelSmall,
                        color = criticalTint
                    )
                }
            }
        }

        if (projection.size > 1) {
            Sparkline(
                values = projection,
                lineColor = runwayTint,
                contentDescription = stringResource(
                    R.string.a11y_forecast_sparkline,
                    projection.size,
                    CurrencyFormatter.format(
                        forecast.forecastedEndOfMonthBalance,
                        currencyCode
                    )
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.smallPlus)
        ) {
            StatTile(
                label = "End-of-Month Est.",
                value = CurrencyFormatter.format(
                    forecast.forecastedEndOfMonthBalance,
                    currencyCode
                ),
                valueColor = if (forecast.forecastedEndOfMonthBalance < 0) {
                    criticalTint
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                containerColor = insetColor,
                modifier = Modifier.weight(1f)
            )

            StatTile(
                label = "Financial Runway",
                value = if (forecast.estimatedRunwayDays >= 365) {
                    "12+ Months"
                } else {
                    "${forecast.estimatedRunwayDays} Days"
                },
                valueColor = runwayTint,
                containerColor = insetColor,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Holt-Winters statistical model trained on your past net flow trends. " +
                "Projected with 95% confidence intervals.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
