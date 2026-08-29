package com.jamesalem.expensetracker.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jamesalem.expensetracker.data.backup.BackupManager
import com.jamesalem.expensetracker.data.repository.SettingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

@HiltWorker
class AutoBackupWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val backupManager: BackupManager,
    private val settingsRepo: SettingsRepository
) : CoroutineWorker(context, params) {

    private companion object {
        const val BACKUP_DIR = "auto_backups"
        const val FILE_PREFIX = "expense_backup_"
        const val FILE_SUFFIX = ".json"
        const val BACKUPS_TO_KEEP = 5
    }

    override suspend fun doWork(): Result {
        return try {
            val settings = settingsRepo.appSettings.firstOrNull() ?: return Result.success()
            if (!settings.autoBackupEnabled) return Result.success()

            withContext(Dispatchers.IO) {
                val json = backupManager.export()

                val backupDir = File(context.filesDir, BACKUP_DIR)
                if (!backupDir.exists()) {
                    backupDir.mkdirs()
                }

                val backupFile = File(backupDir, "$FILE_PREFIX${System.currentTimeMillis()}$FILE_SUFFIX")
                backupFile.writeText(json)

                pruneOldBackups(backupDir, keep = backupFile)

                // Update settings with last backup timestamp
                val now = System.currentTimeMillis()
                settingsRepo.updateSettings(settings.copy(lastBackupTimestamp = now))
            }

            Timber.d("Auto-backup successfully completed")
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "AutoBackupWorker failed")
            Result.retry()
        }
    }

    /**
     * Keeps the newest [BACKUPS_TO_KEEP] rotations. Only files this worker wrote are
     * considered, and the one just written is never a candidate, so nothing else that
     * happens to share the directory can be deleted.
     */
    private fun pruneOldBackups(backupDir: File, keep: File) {
        val rotations = backupDir.listFiles()
            ?.filter {
                it.isFile && it != keep &&
                    it.name.startsWith(FILE_PREFIX) && it.name.endsWith(FILE_SUFFIX)
            }
            ?.sortedByDescending { it.lastModified() }
            ?: return

        rotations.drop(BACKUPS_TO_KEEP - 1).forEach { it.delete() }
    }
}
