package com.jamesalem.expensetracker.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.repository.SettingsRepository
import com.jamesalem.expensetracker.workers.TimerNotifier
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class TimerReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepo: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        val taskTitle = intent.getStringExtra("task_title") ?: context.getString(R.string.notif_timer_default_task)

        // Reading the preferred sound suspends, and onReceive returning would let the
        // system tear the process down before the notification is posted. goAsync keeps
        // the receiver alive until finish() is called.
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val soundUriString = settingsRepo.appSettings.firstOrNull()?.timerSoundUri
                TimerNotifier.show(context, taskTitle, soundUriString)
            } catch (e: Exception) {
                Timber.e(e, "Error posting timer notification")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
