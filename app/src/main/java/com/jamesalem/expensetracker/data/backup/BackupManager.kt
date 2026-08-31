// data/backup/BackupManager.kt
package com.jamesalem.expensetracker.data.backup

import androidx.room.withTransaction
import com.jamesalem.expensetracker.BuildConfig
import com.jamesalem.expensetracker.data.dao.BudgetDao
import com.jamesalem.expensetracker.data.dao.CategoryDao
import com.jamesalem.expensetracker.data.dao.ExpenseDao
import com.jamesalem.expensetracker.data.dao.SettingsDao
import com.jamesalem.expensetracker.data.dao.DebtDao
import com.jamesalem.expensetracker.data.dao.SavingsGoalDao
import com.jamesalem.expensetracker.data.dao.SubscriptionDao
import com.jamesalem.expensetracker.data.dao.TimeEntryDao
import com.jamesalem.expensetracker.data.local.AppDatabase
import com.jamesalem.expensetracker.data.model.AppSettings
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads and writes the app's complete offline backup. This is the only place that knows
 * which tables belong in a backup, so export and import cannot drift apart.
 */
@Singleton
class BackupManager @Inject constructor(
    private val db: AppDatabase,
    private val expenseDao: ExpenseDao,
    private val categoryDao: CategoryDao,
    private val budgetDao: BudgetDao,
    private val subscriptionDao: SubscriptionDao,
    private val timeEntryDao: TimeEntryDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val debtDao: DebtDao,
    private val settingsDao: SettingsDao
) {

    suspend fun export(): String {
        val envelope = BackupEnvelope(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAtEpochMillis = System.currentTimeMillis(),
            expenses = expenseDao.getAllExpensesOnce(),
            categories = categoryDao.getAllOnce(),
            budgets = budgetDao.getAllOnce(),
            subscriptions = subscriptionDao.getAllOnce(),
            timeEntries = timeEntryDao.getAllOnce(),
            savingsGoals = savingsGoalDao.getAllOnce(),
            debts = debtDao.getAllOnce(),
            settings = (settingsDao.getSettings() ?: AppSettings.getDefault()).toBackupSettings()
        )
        return BackupSerializer.encode(envelope)
    }

    /**
     * Replaces the local data with the contents of [json]. The whole restore runs in one
     * database transaction, so a failure part-way through leaves the user's existing data
     * intact rather than half-overwritten.
     */
    suspend fun import(json: String): ImportResult {
        val envelope = when (val decoded = BackupSerializer.decode(json)) {
            is BackupSerializer.DecodeResult.Rejected -> {
                // The serializer has no logger of its own, so the rejection is recorded
                // here; without it a failed restore would leave nothing behind to read.
                Timber.w("Backup rejected: %s", decoded.reason)
                return ImportResult.Failure(decoded.reason, decoded.fileFormat)
            }
            is BackupSerializer.DecodeResult.Ok -> decoded.envelope
        }

        return try {
            db.withTransaction {
                expenseDao.deleteAll()
                categoryDao.deleteAll()
                budgetDao.deleteAll()
                subscriptionDao.deleteAll()
                timeEntryDao.deleteAll()
                savingsGoalDao.deleteAll()
                debtDao.deleteAll()

                expenseDao.insertAll(envelope.expenses)
                categoryDao.insertAll(envelope.categories)
                budgetDao.insertAll(envelope.budgets)
                subscriptionDao.insertAll(envelope.subscriptions)
                timeEntryDao.insertAll(envelope.timeEntries)
                savingsGoalDao.insertAll(envelope.savingsGoals)
                debtDao.insertAll(envelope.debts)

                // The device keeps its own app-lock state; a backup never carries it.
                val current = settingsDao.getSettings() ?: AppSettings.getDefault()
                settingsDao.saveSettings(envelope.settings.applyTo(current))
            }

            ImportResult.Success(
                expenses = envelope.expenses.size,
                categories = envelope.categories.size,
                budgets = envelope.budgets.size,
                subscriptions = envelope.subscriptions.size,
                timeEntries = envelope.timeEntries.size,
                savingsGoals = envelope.savingsGoals.size,
                debts = envelope.debts.size
            )
        } catch (e: Exception) {
            Timber.e(e, "Backup import failed")
            ImportResult.Failure(ImportResult.Reason.WRITE_FAILED)
        }
    }
}
