package com.jamesalem.expensetracker.ui.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.math.AnomalyDetector
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.ui.components.AmountText
import com.jamesalem.expensetracker.ui.components.AppCard
import com.jamesalem.expensetracker.ui.components.AppCardTone
import com.jamesalem.expensetracker.ui.theme.Dimens
import com.jamesalem.expensetracker.ui.theme.moneySmall
import java.util.Locale

@Composable
fun AnomalyAlertCard(
    anomalies: List<AnomalyDetector.AnomalyResult>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    if (anomalies.isEmpty()) return

    val topAnomaly = anomalies.first()

    AppCard(
        modifier = modifier,
        tone = AppCardTone.Alert,
        contentPadding = PaddingValues(Dimens.medium)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(Dimens.smallIconButton)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(Dimens.iconM)
                )
            }

            Spacer(Modifier.width(Dimens.smallPlus))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.extraSmall / 2)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Spending Anomaly Detected",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(Dimens.small))
                    AmountText(
                        amount = topAnomaly.amount,
                        currencyCode = currencyCode,
                        style = MaterialTheme.typography.moneySmall,
                        // The container already carries the error tint; a second red on
                        // top of it stops reading as emphasis and starts reading as noise.
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                Text(
                    // Composed here rather than in the detector: only the UI knows the
                    // locale and the currency to state the usual figure in.
                    text = stringResource(
                        R.string.anomaly_reason,
                        topAnomaly.category,
                        String.format(Locale.getDefault(), "%.1f", topAnomaly.multipleOfUsual),
                        CurrencyFormatter.format(topAnomaly.medianCategorySpend, currencyCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
