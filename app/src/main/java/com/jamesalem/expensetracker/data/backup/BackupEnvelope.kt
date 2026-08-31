// data/backup/BackupEnvelope.kt
package com.jamesalem.expensetracker.data.backup

import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.model.BackupFrequency
import com.jamesalem.expensetracker.data.model.Budget
import com.jamesalem.expensetracker.data.model.BudgetPeriod
import com.jamesalem.expensetracker.data.model.Category
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.model.Debt
import com.jamesalem.expensetracker.data.model.SavingsGoal
import com.jamesalem.expensetracker.data.model.Subscription
import com.jamesalem.expensetracker.data.model.ThemeMode
import com.jamesalem.expensetracker.data.model.TimeEntry
import kotlinx.serialization.Serializable
import java.time.DayOfWeek

/**
 * Version of the backup format this build writes. Bump it whenever a change would make
 * an older build misread a newer file; import refuses anything above this number.
 */
// Bumped to 2 when savings goals and debts joined the export. Version 1 files
// still open: the new lists simply default to empty.
const val BACKUP_SCHEMA_VERSION = 2

/**
 * Everything a restore needs to rebuild the user's data, wrapped in a version header so
 * a file written today can still be read (or knowingly rejected) years from now.
 */
@Serializable
data class BackupEnvelope(
    val schemaVersion: Int = BACKUP_SCHEMA_VERSION,
    val appVersion: String = "",
    val exportedAtEpochMillis: Long = 0L,
    val expenses: List<Expense> = emptyList(),
    val categories: List<Category> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val subscriptions: List<Subscription> = emptyList(),
    val timeEntries: List<TimeEntry> = emptyList(),
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val settings: BackupSettings = BackupSettings()
)

/**
 * Serialisable projection of [AppSettings].
 *
 * [AppSettings] is a Room entity whose enum fields go through type converters, so it is
 * not a stable wire format. Just as importantly, the app-lock PIN and biometric flags are
 * deliberately absent: security state must not travel in a file the user shares around.
 */
@Serializable
data class BackupSettings(
    val hasCompletedOnboarding: Boolean = false,
    val defaultCurrency: String = "USD",
    val decimalPlaces: Int = 2,
    val useGroupingSeparator: Boolean = true,
    val budgetPeriod: String = BudgetPeriod.MONTHLY.name,
    val budgetAmount: Double = 0.0,
    /**
     * The emergency buffer the user typed in. Not derivable from anything else in the
     * file — the app cannot see a savings account — so leaving it out loses it for good
     * on a restore, and the health score quietly drops a pillar.
     */
    val declaredSavings: Double? = null,
    val customCategories: List<String> = emptyList(),
    val themeMode: String = ThemeMode.SYSTEM.name,
    val enableNotifications: Boolean = true,
    val notificationTime: String = AppSettings.DEFAULT_NOTIFICATION_TIME,
    val weeklyReminderDay: String = DayOfWeek.MONDAY.name,
    val loggingReminderEnabled: Boolean = false,
    val loggingReminderTime: String = AppSettings.DEFAULT_LOGGING_REMINDER_TIME,
    val timerSoundUri: String? = null,
    val pomodoroDurationMinutes: Int = 25,
    val lastBackupTimestamp: Long? = null,
    val autoBackupEnabled: Boolean = false,
    val autoBackupFrequency: String = BackupFrequency.WEEKLY.name
)

fun AppSettings.toBackupSettings(): BackupSettings = BackupSettings(
    hasCompletedOnboarding = hasCompletedOnboarding,
    defaultCurrency = defaultCurrency,
    decimalPlaces = decimalPlaces,
    useGroupingSeparator = useGroupingSeparator,
    budgetPeriod = budgetPeriod.name,
    budgetAmount = budgetAmount,
    declaredSavings = declaredSavings,
    customCategories = customCategories,
    themeMode = themeMode.name,
    enableNotifications = enableNotifications,
    notificationTime = notificationTime,
    weeklyReminderDay = weeklyReminderDay.name,
    loggingReminderEnabled = loggingReminderEnabled,
    loggingReminderTime = loggingReminderTime,
    timerSoundUri = timerSoundUri,
    pomodoroDurationMinutes = pomodoroDurationMinutes,
    lastBackupTimestamp = lastBackupTimestamp,
    autoBackupEnabled = autoBackupEnabled,
    autoBackupFrequency = autoBackupFrequency.name
)

/**
 * Folds the restorable fields onto [current], which keeps whatever the device already
 * holds for the fields a backup never carries (the app lock and biometric settings).
 * Enum names and times are parsed leniently so a hand-edited file cannot brick startup.
 */
fun BackupSettings.applyTo(current: AppSettings): AppSettings = current.copy(
    hasCompletedOnboarding = hasCompletedOnboarding,
    defaultCurrency = defaultCurrency,
    decimalPlaces = decimalPlaces,
    useGroupingSeparator = useGroupingSeparator,
    budgetPeriod = enumOrDefault(budgetPeriod, current.budgetPeriod),
    budgetAmount = budgetAmount,
    declaredSavings = declaredSavings,
    customCategories = customCategories,
    themeMode = enumOrDefault(themeMode, current.themeMode),
    enableNotifications = enableNotifications,
    notificationTime = AppSettings.normaliseTimeOfDay(
        notificationTime,
        AppSettings.DEFAULT_NOTIFICATION_TIME
    ),
    weeklyReminderDay = runCatching { DayOfWeek.valueOf(weeklyReminderDay) }
        .getOrDefault(current.weeklyReminderDay),
    loggingReminderEnabled = loggingReminderEnabled,
    loggingReminderTime = AppSettings.normaliseTimeOfDay(
        loggingReminderTime,
        AppSettings.DEFAULT_LOGGING_REMINDER_TIME
    ),
    timerSoundUri = timerSoundUri,
    pomodoroDurationMinutes = pomodoroDurationMinutes,
    lastBackupTimestamp = lastBackupTimestamp,
    autoBackupEnabled = autoBackupEnabled,
    autoBackupFrequency = enumOrDefault(autoBackupFrequency, current.autoBackupFrequency)
)

private inline fun <reified T : Enum<T>> enumOrDefault(name: String, fallback: T): T =
    runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
