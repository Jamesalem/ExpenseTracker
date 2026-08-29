// data/repository/SettingsRepositoryImpl.kt
package com.jamesalem.expensetracker.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.jamesalem.expensetracker.data.dao.SettingsDao
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.model.ThemeMode
import com.jamesalem.expensetracker.data.util.PreferenceKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val settingsDao: SettingsDao,
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    override val appSettings: Flow<AppSettings> =
        combine(
            settingsDao.observeSettings(),
            dataStore.data
        ) { dbSettings, prefs ->
            val base = dbSettings ?: AppSettings.getDefault()

            // Merge DataStore preferences over the database values
            // We prioritize DataStore for security and UI preferences
            base.copy(
                themeMode = prefs[PreferenceKeys.THEME_MODE]?.let {
                    runCatching { ThemeMode.valueOf(it) }.getOrNull()
                } ?: base.themeMode,
                enableNotifications = prefs[PreferenceKeys.ENABLE_NOTIFICATIONS]
                    ?: base.enableNotifications,
                // Rows and preferences written by older builds can hold malformed times;
                // coerce them here so the rest of the app only ever sees a valid HH:mm.
                notificationTime = AppSettings.normaliseTimeOfDay(
                    prefs[PreferenceKeys.NOTIFICATION_TIME] ?: base.notificationTime,
                    AppSettings.DEFAULT_NOTIFICATION_TIME
                ),
                loggingReminderTime = AppSettings.normaliseTimeOfDay(
                    base.loggingReminderTime,
                    AppSettings.DEFAULT_LOGGING_REMINDER_TIME
                ),
                weeklyReminderDay = prefs[PreferenceKeys.WEEKLY_REMINDER_DAY]?.let {
                    runCatching { DayOfWeek.valueOf(it) }.getOrNull()
                } ?: base.weeklyReminderDay,
                useAppLock = prefs[PreferenceKeys.USE_APP_LOCK] ?: base.useAppLock,
                // DataStore is the source of truth for the PIN, but falling back to the
                // Room copy matters: a missing DataStore entry must not leave the lock
                // screen with no PIN to check against.
                appLockPin = prefs[PreferenceKeys.APP_LOCK_PIN] ?: base.appLockPin,
                useBiometrics = prefs[PreferenceKeys.USE_BIOMETRICS] ?: base.useBiometrics,
                defaultCurrency = base.defaultCurrency
            )
        }

    override suspend fun updateSettings(settings: AppSettings) {
        // Persist full object in Room for backup/general tracking
        settingsDao.saveSettings(settings)

        // Persist critical prefs in DataStore
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.THEME_MODE] = settings.themeMode.name
            prefs[PreferenceKeys.ENABLE_NOTIFICATIONS] = settings.enableNotifications
            prefs[PreferenceKeys.NOTIFICATION_TIME] = settings.notificationTime
            prefs[PreferenceKeys.WEEKLY_REMINDER_DAY] = settings.weeklyReminderDay.name
            prefs[PreferenceKeys.USE_APP_LOCK] = settings.useAppLock
            prefs[PreferenceKeys.USE_BIOMETRICS] = settings.useBiometrics

            // Clearing the PIN has to remove the key, not leave a stale one behind
            val pin = settings.appLockPin
            if (pin != null) {
                prefs[PreferenceKeys.APP_LOCK_PIN] = pin
            } else {
                prefs.remove(PreferenceKeys.APP_LOCK_PIN)
            }
        }
    }

    override suspend fun updateCurrency(currencyCode: String) {
        val current = settingsDao.getSettings() ?: AppSettings.getDefault()
        settingsDao.saveSettings(current.copy(defaultCurrency = currencyCode))
    }
}
