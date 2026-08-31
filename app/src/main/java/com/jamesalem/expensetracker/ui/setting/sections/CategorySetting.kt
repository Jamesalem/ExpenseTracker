// ui/setting/sections/CategorySetting.kt
package com.jamesalem.expensetracker.ui.setting.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.ui.setting.components.SettingItem
import com.jamesalem.expensetracker.ui.setting.components.SettingsCard

@Composable
fun CategorySetting(
    appSettings: AppSettings,
    onCategoryClick: () -> Unit
) {
    SettingsCard {
        SettingItem(
            title    = stringResource(R.string.manage_categories),
            subtitle = pluralStringResource(
                R.plurals.category_count,
                appSettings.customCategories.size,
                appSettings.customCategories.size
            ),
            icon     = Icons.Filled.Category,
            onClick  = onCategoryClick
        )
    }
}
