package com.jamesalem.expensetracker.ui.setting.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.ui.setting.components.SettingItem
import com.jamesalem.expensetracker.ui.setting.components.SettingsCard

@Composable
fun CurrencySetting(
    appSettings: AppSettings,
    onCurrencyClick: () -> Unit,
    onDecimalClick: () -> Unit, // UPDATED: Changed signature to () -> Unit
    onGroupingSeparatorChange: (Boolean) -> Unit
) {
    SettingsCard {
        SettingItem(
            title    = stringResource(R.string.default_currency),
            subtitle = appSettings.defaultCurrency,
            icon     = Icons.Filled.CurrencyExchange,
            onClick  = onCurrencyClick
        )

        SettingItem(
            title   = stringResource(R.string.decimal_places),
            subtitle= appSettings.decimalPlaces.toString(),
            onClick = onDecimalClick // This now correctly matches () -> Unit
        )

        SettingItem(
            title = stringResource(R.string.use_grouping_separators),
            action = {
                Switch(
                    checked         = appSettings.useGroupingSeparator,
                    onCheckedChange = onGroupingSeparatorChange,
                    colors          = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        )
    }
}