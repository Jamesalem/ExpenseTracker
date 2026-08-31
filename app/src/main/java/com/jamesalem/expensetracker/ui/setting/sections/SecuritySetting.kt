// ui/setting/sections/SecuritySetting.kt
package com.jamesalem.expensetracker.ui.setting.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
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
fun SecuritySetting(
    appSettings: AppSettings,
    onAppLockToggle: (Boolean) -> Unit,
    onBiometricsToggle: (Boolean) -> Unit,
    onSecuritySettingsClick: () -> Unit,
    onSecureScreenToggle: (Boolean) -> Unit
) {
    SettingsCard {
        SettingItem(
            title = stringResource(R.string.enable_app_lock),
            action = {
                Switch(
                    checked         = appSettings.useAppLock,
                    onCheckedChange = onAppLockToggle,
                    colors          = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        )

        if (appSettings.useAppLock) {
            SettingItem(
                title = stringResource(R.string.use_biometrics),
                action = {
                    Switch(
                        checked         = appSettings.useBiometrics,
                        onCheckedChange = onBiometricsToggle,
                        colors          = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            )

            SettingItem(
                title    = stringResource(R.string.security_settings),
                subtitle = if (appSettings.appLockPin != null)
                    stringResource(R.string.pin_set)
                else
                    stringResource(R.string.no_pin_set),
                icon     = Icons.Filled.Security,
                onClick  = onSecuritySettingsClick
            )
        }

        // Independent of the app lock: the recents thumbnail leaks balances to anyone who
        // picks the phone up, whether or not opening the app needs a PIN.
        SettingItem(
            title    = stringResource(R.string.secure_screen_title),
            subtitle = stringResource(R.string.secure_screen_subtitle),
            action   = {
                Switch(
                    checked         = appSettings.secureScreen,
                    onCheckedChange = onSecureScreenToggle,
                    colors          = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        )
    }
}
