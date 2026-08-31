package com.jamesalem.expensetracker.data.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.backup.BackupManager
import com.jamesalem.expensetracker.data.backup.ImportResult
import com.jamesalem.expensetracker.data.model.AppSettings
import com.jamesalem.expensetracker.data.model.BackupFrequency
import com.jamesalem.expensetracker.data.model.BudgetPeriod
import com.jamesalem.expensetracker.data.model.ThemeMode
import com.jamesalem.expensetracker.data.dao.SubscriptionDao
import com.jamesalem.expensetracker.data.repository.BudgetRepository
import com.jamesalem.expensetracker.data.repository.ExpenseRepository
import com.jamesalem.expensetracker.data.repository.SettingsRepository
import com.jamesalem.expensetracker.receivers.TimerReceiver
import com.jamesalem.expensetracker.data.util.SecurityUtil
import com.jamesalem.expensetracker.workers.AutoBackupWorker
import com.jamesalem.expensetracker.workers.LoggingReminderWorker
import com.jamesalem.expensetracker.workers.NotificationWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val expenseRepo: ExpenseRepository,
    private val budgetRepo: BudgetRepository,
    private val subscriptionDao: SubscriptionDao,
    private val backupManager: BackupManager,
    @ApplicationContext private val context: Context,
    private val workManager: WorkManager
) : ViewModel() {

    sealed class SettingsUiState {
        data object Loading : SettingsUiState()
        data class Success(val settings: AppSettings) : SettingsUiState()
        data class Error(val message: String) : SettingsUiState()
    }
    private val _uiState = MutableStateFlow<SettingsUiState>(SettingsUiState.Loading)
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    private val _restoreResult = MutableStateFlow<Pair<Boolean, String?>?>(null)
    val restoreResult: StateFlow<Pair<Boolean, String?>?> = _restoreResult.asStateFlow()

    val appSettings = settingsRepo.appSettings

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            settingsRepo.appSettings
                .catch { e ->
                    _uiState.value = SettingsUiState.Error("Error loading settings: ${e.message}")
                }
                .collect { settings ->
                    _uiState.value = SettingsUiState.Success(settings)
                }
        }
    }

    private suspend fun updateSettings(newSettings: AppSettings) {
        try {
            settingsRepo.updateSettings(newSettings)
        } catch (e: Exception) {
            Timber.e(e, "Failed to update settings")
            _userMessage.emit(context.getString(R.string.settings_update_failed))
        }
    }

    fun completeOnboarding(selectedCurrency: String) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(defaultCurrency = selectedCurrency, hasCompletedOnboarding = true))
        // Relabelling is only safe here: onboarding runs before the user has any history
        // whose amounts could be denominated in the previous currency.
        expenseRepo.relabelCurrencyCodeWithoutConversion(selectedCurrency)
    }

    /**
     * Changes the currency new entries are recorded in. Existing expenses keep the code
     * they were logged with, because their amounts were never converted; use
     * [convertHistoricalCurrency] when the user wants history restated instead.
     */
    fun setCurrency(currency: String) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(defaultCurrency = currency))
        _userMessage.emit(context.getString(R.string.currency_updated_to, currency))
    }

    fun convertHistoricalCurrency(newCurrency: String, exchangeRate: Double) = viewModelScope.launch {
        val current = appSettings.first()
        val updatedBudget = current.budgetAmount * exchangeRate
        updateSettings(current.copy(defaultCurrency = newCurrency, budgetAmount = updatedBudget))
        expenseRepo.convertCurrencyAmounts(newCurrency, exchangeRate)
        budgetRepo.convertBudgetAmounts(exchangeRate)
        subscriptionDao.convertSubscriptionAmounts(exchangeRate)
        _userMessage.emit(context.getString(R.string.currency_converted_to, newCurrency))
    }

    fun setDecimalPlaces(decimalPlaces: Int) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(decimalPlaces = decimalPlaces))
    }

    fun setGroupingSeparator(useGrouping: Boolean) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(useGroupingSeparator = useGrouping))
    }

    /**
     * Records what the user has set aside. Passing null clears it, which the health
     * engine reads as "not told" rather than as a balance of zero.
     */
    fun setDeclaredSavings(amount: Double?) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(declaredSavings = amount?.coerceAtLeast(0.0)))
    }

    fun setBudget(amount: Double, period: BudgetPeriod) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(budgetAmount = amount, budgetPeriod = period))
    }

    fun setTheme(theme: ThemeMode) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(themeMode = theme))
    }

    fun setAutoBackup(enabled: Boolean, frequency: BackupFrequency) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(autoBackupEnabled = enabled, autoBackupFrequency = frequency))
        scheduleAutoBackup(enabled, frequency)
    }

    private suspend fun scheduleAutoBackup(enabled: Boolean, frequency: BackupFrequency) {
        workManager.cancelUniqueWork("auto_backup_work")
        if (!enabled) return

        try {
            val intervalDays = when (frequency) {
                BackupFrequency.DAILY -> 1L
                BackupFrequency.WEEKLY -> 7L
                BackupFrequency.MONTHLY -> 30L
            }

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<AutoBackupWorker>(intervalDays, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()

            workManager.enqueueUniquePeriodicWork(
                "auto_backup_work",
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to schedule the automatic backup")
            _userMessage.emit(context.getString(R.string.auto_backup_schedule_failed))
        }
    }

    fun setSecurity(useLock: Boolean, pin: String? = null, useBiometrics: Boolean = false) = viewModelScope.launch {
        val current = appSettings.first()
        val resolvedPin = when {
            pin.isNullOrBlank() -> current.appLockPin
            pin.contains("$") -> pin // already a stored hash, preserve it
            else -> hashPinOrNull(pin) ?: return@launch
        }
        updateSettings(current.copy(useAppLock = useLock, appLockPin = resolvedPin, useBiometrics = useBiometrics))
    }

    /**
     * Turns FLAG_SECURE on or off. MainActivity applies it from the same flow, so the
     * change takes hold without a restart.
     */
    fun setSecureScreen(enabled: Boolean) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(secureScreen = enabled))
    }

    fun setupNewPin(rawPin: String) = viewModelScope.launch {
        val current = appSettings.first()
        val hashedPin = if (rawPin.contains("$")) rawPin else hashPinOrNull(rawPin) ?: return@launch
        updateSettings(current.copy(useAppLock = true, appLockPin = hashedPin))
    }

    /**
     * Checks [enteredPin] against the stored value and, when it matches a PIN still held
     * in an older hash format, quietly re-stores it with the current one.
     */
    suspend fun verifyAndUpgradePin(enteredPin: String): Boolean {
        val current = appSettings.first()
        val stored = current.appLockPin
        if (!SecurityUtil.verifyPin(enteredPin, stored)) return false

        if (SecurityUtil.needsUpgrade(stored)) {
            hashPinOrNull(enteredPin)?.let { updateSettings(current.copy(appLockPin = it)) }
        }
        return true
    }

    private suspend fun hashPinOrNull(rawPin: String): String? =
        try {
            SecurityUtil.hashPin(rawPin)
        } catch (e: Exception) {
            Timber.e(e, "Failed to store the PIN in the keystore")
            _userMessage.emit(context.getString(R.string.pin_secure_failed))
            null
        }

    fun updateCustomCategories(categories: List<String>) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(customCategories = categories))
    }

    fun setNotifications(
        enabled: Boolean,
        time: String? = null,
        weeklyDay: DayOfWeek? = null
    ) = viewModelScope.launch {
        val base = appSettings.first()
        // Times arrive as free text from the picker dialogs; anything unparseable is
        // coerced here so a bad value can never reach storage or the scheduler.
        val resolvedTime = AppSettings.normaliseTimeOfDay(
            time ?: base.notificationTime,
            AppSettings.DEFAULT_NOTIFICATION_TIME
        )
        updateSettings(
            base.copy(
                enableNotifications = enabled,
                notificationTime = resolvedTime,
                weeklyReminderDay = weeklyDay ?: base.weeklyReminderDay
            )
        )
        scheduleNotifications(enabled, resolvedTime, weeklyDay)
    }

    fun setLoggingReminder(enabled: Boolean, time: String? = null) = viewModelScope.launch {
        val base = appSettings.first()
        val resolvedTime = AppSettings.normaliseTimeOfDay(
            time ?: base.loggingReminderTime,
            AppSettings.DEFAULT_LOGGING_REMINDER_TIME
        )
        updateSettings(
            base.copy(
                loggingReminderEnabled = enabled,
                loggingReminderTime = resolvedTime
            )
        )
        scheduleLoggingReminder(enabled, resolvedTime)
    }

    fun setTimerSound(uri: String?) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(timerSoundUri = uri))
        _userMessage.emit(context.getString(R.string.timer_sound_updated))
    }

    fun setPomodoroDuration(minutes: Int) = viewModelScope.launch {
        val current = appSettings.first()
        updateSettings(current.copy(pomodoroDurationMinutes = minutes))
        _userMessage.emit(context.getString(R.string.pomodoro_duration_updated, minutes))
    }

    fun exportBackupToUri(targetUri: Uri) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val json = backupManager.export()
                    context.contentResolver.openOutputStream(targetUri)?.use { it.write(json.toByteArray()) }
                }
                _userMessage.emit(context.getString(R.string.backup_saved))
            } catch (e: Exception) {
                Timber.e(e, "Failed to write a backup")
                _userMessage.emit(context.getString(R.string.backup_save_failed))
            }
        }
    }

    fun performRestore(uri: Uri) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val json = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.use { it.readText() }.orEmpty()
                    backupManager.import(json)
                }
                when (result) {
                    is ImportResult.Success -> {
                        _restoreResult.value = true to context.getString(R.string.restore_success)
                        _userMessage.emit(context.getString(R.string.restore_success))
                    }
                    is ImportResult.Failure -> {
                        val message = describeRestoreFailure(result)
                        _restoreResult.value = false to message
                        _userMessage.emit(message)
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to restore a backup")
                _restoreResult.value = false to context.getString(R.string.restore_generic_failed)
                _userMessage.emit(context.getString(R.string.restore_generic_failed))
            }
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            try {
                val testWorkRequest = androidx.work.OneTimeWorkRequestBuilder<NotificationWorker>().build()
                workManager.enqueue(testWorkRequest)
                _userMessage.emit(context.getString(R.string.notif_test_sent))
            } catch (e: Exception) {
                Timber.e(e, "Failed to post the test notification")
                _userMessage.emit(context.getString(R.string.notif_test_failed))
            }
        }
    }

    fun sendTestTimerAlarm() {
        viewModelScope.launch {
            try {
                val intent = Intent(context, TimerReceiver::class.java).apply {
                    putExtra("task_title", "Test Alarm Check")
                }
                context.sendBroadcast(intent)
                _userMessage.emit(context.getString(R.string.alarm_test_sent))
            } catch (e: Exception) {
                Timber.e(e, "Failed to post the test alarm")
                _userMessage.emit(context.getString(R.string.alarm_test_failed))
            }
        }
    }

    fun clearRestoreResult() { _restoreResult.value = null }

    private suspend fun scheduleNotifications(
        enabled: Boolean,
        time: String,
        weeklyDay: DayOfWeek?
    ) {
        workManager.cancelUniqueWork("budget_notification")
        if (!enabled) return

        try {
            val parts = time.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: return

            val now = ZonedDateTime.now(ZoneId.systemDefault())
            val todayTarget = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)

            val firstRun = if (weeklyDay != null) {
                now.with(TemporalAdjusters.nextOrSame(weeklyDay)).withHour(hour).withMinute(minute).withSecond(0).withNano(0)
            } else {
                if (todayTarget.isAfter(now)) todayTarget else todayTarget.plusDays(1)
            }

            val initialDelay = ChronoUnit.SECONDS.between(now, firstRun)
            val intervalDays = if (weeklyDay != null) 7L else 1L

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(intervalDays, TimeUnit.DAYS)
                .setInitialDelay(initialDelay, TimeUnit.SECONDS)
                .setConstraints(constraints)
                .build()

            workManager.enqueueUniquePeriodicWork(
                "budget_notification",
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to schedule notifications")
            _userMessage.emit(context.getString(R.string.notif_schedule_failed))
        }
    }

    private suspend fun scheduleLoggingReminder(enabled: Boolean, time: String) {
        workManager.cancelUniqueWork("logging_reminder")
        if (!enabled) return

        try {
            val parts = time.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: return

            val now = ZonedDateTime.now(ZoneId.systemDefault())
            val target = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
            val firstRun = if (target.isAfter(now)) target else target.plusDays(1)
            val initialDelay = ChronoUnit.SECONDS.between(now, firstRun)

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<LoggingReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(initialDelay, TimeUnit.SECONDS)
                .setConstraints(constraints)
                .build()

            workManager.enqueueUniquePeriodicWork(
                "logging_reminder",
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to schedule the logging reminder")
            _userMessage.emit(context.getString(R.string.reminder_schedule_failed))
        }
    }

    /**
     * Puts a restore failure into words.
     *
     * The backup layer reports a reason rather than a sentence, because it has no locale;
     * the wording belongs here, where the app's resources are in reach.
     */
    private fun describeRestoreFailure(failure: ImportResult.Failure): String = when (failure.reason) {
        ImportResult.Reason.EMPTY_FILE -> context.getString(R.string.restore_empty_file)
        ImportResult.Reason.NOT_A_BACKUP -> context.getString(R.string.restore_not_a_backup)
        ImportResult.Reason.NEWER_FORMAT -> context.getString(
            R.string.restore_newer_format,
            failure.fileFormat,
            failure.supportedFormat
        )
        ImportResult.Reason.UNREADABLE -> context.getString(R.string.restore_unreadable)
        ImportResult.Reason.WRITE_FAILED -> context.getString(R.string.restore_write_failed)
    }

}
