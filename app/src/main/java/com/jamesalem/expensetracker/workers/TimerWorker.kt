package com.jamesalem.expensetracker.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.repository.SettingsRepository
import com.jamesalem.expensetracker.data.util.SoundUtil
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.firstOrNull
import timber.log.Timber

@HiltWorker
class TimerWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val settingsRepo: SettingsRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val settings = settingsRepo.appSettings.firstOrNull() ?: return Result.success()
            val taskTitle = inputData.getString("task_title") ?: context.getString(R.string.notif_timer_default_task)

            SoundUtil.playCompletionSound(context, settings.timerSoundUri)
            TimerNotifier.show(context, taskTitle, settings.timerSoundUri)
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Error in TimerWorker")
            Result.failure()
        }
    }
}
