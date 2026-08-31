package com.jamesalem.expensetracker.ui.setting.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jamesalem.expensetracker.BuildConfig
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.ui.setting.components.SettingItem
import com.jamesalem.expensetracker.ui.setting.components.SettingsCard

@Composable
fun AboutSetting(
    onPrivacyPolicyClick: () -> Unit,
    onTermsOfServiceClick: () -> Unit = {}
) {
    SettingsCard {
        SettingItem(
            title = stringResource(R.string.about_privacy_title),
            subtitle = stringResource(R.string.about_privacy_subtitle),
            icon = Icons.Default.PrivacyTip,
            onClick = onPrivacyPolicyClick
        )

        SettingItem(
            title = stringResource(R.string.about_terms_title),
            subtitle = stringResource(R.string.about_terms_subtitle),
            icon = Icons.Default.Description,
            onClick = onTermsOfServiceClick
        )
        
        // Read from the build rather than written out here, where it had drifted a
        // release behind and told the user the wrong version.
        SettingItem(
            title = stringResource(R.string.about_version_title),
            subtitle = BuildConfig.VERSION_NAME,
            icon = Icons.Default.Info,
            onClick = {}
        )
    }
}
