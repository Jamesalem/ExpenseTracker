// ui/setting/sections/BudgetSetting.kt
package com.jamesalem.expensetracker.ui.setting.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Savings
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.ui.setting.components.SettingItem
import com.jamesalem.expensetracker.ui.setting.components.SettingsCard

@Composable
fun BudgetSetting(
    appSettings: AppSettings,
    onBudgetClick: () -> Unit,
    onSavingsClick: () -> Unit
) {
    SettingsCard {
        SettingItem(
            title    = stringResource(R.string.budget_settings),
            subtitle = "${appSettings.budgetAmount} ${appSettings.budgetPeriod.displayName}",
            icon     = Icons.Filled.Savings,
            onClick  = onBudgetClick
        )

        // Also reachable from the health screen, but it belongs here too: once entered it
        // is only ever edited, and nobody goes hunting for an edit inside a score.
        SettingItem(
            title    = stringResource(R.string.health_savings_title),
            subtitle = appSettings.declaredSavings?.let { amount ->
                CurrencyFormatter.format(
                    amount = amount,
                    currencyCode = appSettings.defaultCurrency,
                    decimalPlaces = appSettings.decimalPlaces,
                    useGrouping = appSettings.useGroupingSeparator
                )
            } ?: stringResource(R.string.health_savings_not_set),
            icon     = Icons.Filled.AccountBalance,
            onClick  = onSavingsClick
        )
    }
}
