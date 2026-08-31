// AppSettings.kt
package com.jamesalem.expensetracker.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek

@Entity(tableName = "app_settings")
@Immutable
data class AppSettings(
    @PrimaryKey val id: Long = 1L,

    val hasCompletedOnboarding: Boolean = false,

    // Currency Settings
    val defaultCurrency: String = "USD",
    val decimalPlaces: Int = 2,
    val useGroupingSeparator: Boolean = true,

    // Budget Settings
    val budgetPeriod: BudgetPeriod = BudgetPeriod.MONTHLY,
    val budgetAmount: Double = 0.0,

    // Categories
    val customCategories: List<String> = emptyList(),

    // Theme
    val themeMode: ThemeMode = ThemeMode.SYSTEM,

    // Notifications
    val enableNotifications: Boolean = true,
    val notificationTime: String = DEFAULT_NOTIFICATION_TIME,  // HH:mm for Budget Summary
    val weeklyReminderDay: DayOfWeek = DayOfWeek.MONDAY,
    
    // Daily Logging Reminder
    val loggingReminderEnabled: Boolean = false,
    val loggingReminderTime: String = DEFAULT_LOGGING_REMINDER_TIME, // HH:mm
    
    // Timer Settings
    val timerSoundUri: String? = null,
    val pomodoroDurationMinutes: Int = 25,

    // Security
    val useAppLock: Boolean = false,
    val appLockPin: String? = null,
    val useBiometrics: Boolean = false,

    // Data Management
    val lastBackupTimestamp: Long? = null,
    val autoBackupEnabled: Boolean = false,
    val autoBackupFrequency: BackupFrequency = BackupFrequency.WEEKLY,

    // What the user has set aside, which the app cannot observe: money in a
    // savings account is never a transaction here. Null means not yet told,
    // which the health engine treats as unmeasurable rather than as zero.
    val declaredSavings: Double? = null,

    // Keeps balances out of the task-switcher thumbnail and blocks screenshots. On by
    // default: an app whose whole claim is privacy should not leak the user's finances
    // to anyone who glances at their recents list. Left switchable because blocking
    // screenshots also blocks legitimate ones.
    val secureScreen: Boolean = true
) {
    // No validation here on purpose: Room hydrates rows written by older builds through
    // this constructor, and throwing would crash the app at launch with no way back in.
    // Times are normalised on the read and write paths instead.
    companion object {
        const val DEFAULT_NOTIFICATION_TIME = "20:00"
        const val DEFAULT_LOGGING_REMINDER_TIME = "21:00"

        private val TIME_OF_DAY = Regex("^([01]?\\d|2[0-3]):[0-5]\\d\$")

        fun getDefault() = AppSettings()

        /** Returns [value] when it is a valid 24-hour HH:mm time, otherwise [fallback]. */
        fun normaliseTimeOfDay(value: String?, fallback: String): String =
            if (value != null && TIME_OF_DAY.matches(value)) value else fallback
    }
}

enum class BackupFrequency(val displayName: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

enum class ThemeMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System Default")
}

enum class BudgetPeriod(val displayName: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}
