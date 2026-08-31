package com.jamesalem.expensetracker.workers

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jamesalem.expensetracker.MainActivity
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.dao.SubscriptionDao
import com.jamesalem.expensetracker.data.model.BudgetPeriod
import com.jamesalem.expensetracker.data.model.Expense
import com.jamesalem.expensetracker.data.repository.ExpenseRepository
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import com.jamesalem.expensetracker.data.repository.SettingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.firstOrNull
import timber.log.Timber
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@HiltWorker
class NotificationWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val expenseRepo: ExpenseRepository,
    private val settingsRepo: SettingsRepository,
    private val subscriptionDao: SubscriptionDao
) : CoroutineWorker(context, params) {

    private companion object {
        // A fixed id so each run replaces the previous summary instead of stacking a new
        // notification on top of it every day.
        const val BUDGET_SUMMARY_NOTIFICATION_ID = 1001
    }

    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        return try {
            val settings = settingsRepo.appSettings.firstOrNull() ?: return Result.success()

            if (!settings.enableNotifications) return Result.success()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    return Result.failure()
                }
            }

            val today = LocalDate.now()
            val (startDate, endDate) = calculateDateRange(settings.budgetPeriod, today)

            val totalSpent = expenseRepo.getTotalSpentBetween(startDate, endDate)
            
            val notificationMessage = createNotificationMessage(
                totalSpent = totalSpent,
                budgetAmount = settings.budgetAmount,
                currency = settings.defaultCurrency
            )

            val dueSubs = subscriptionDao.getSubscriptionsDueOn(today.toString())

            val finalMessage = if (dueSubs.isNotEmpty()) {
                val names = dueSubs.joinToString { it.title }
                val billsLine = context.getString(R.string.notif_bills_due, names)
                // BigTextStyle is already applied below, so a newline reads as two lines
                // when expanded rather than being collapsed into one run-on sentence.
                "$notificationMessage\n$billsLine"
            } else {
                notificationMessage
            }

            showNotification(finalMessage)
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Error in NotificationWorker")
            Result.retry()
        }
    }

    private fun calculateDateRange(period: BudgetPeriod, today: LocalDate): kotlin.Pair<LocalDate, LocalDate> {
        return when (period) {
            BudgetPeriod.DAILY -> kotlin.Pair(today, today)
            BudgetPeriod.WEEKLY -> {
                val firstDayOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                kotlin.Pair(firstDayOfWeek, today)
            }
            BudgetPeriod.MONTHLY -> {
                val firstDayOfMonth = today.withDayOfMonth(1)
                kotlin.Pair(firstDayOfMonth, today)
            }
            BudgetPeriod.YEARLY -> {
                val firstDayOfYear = today.withDayOfYear(1)
                kotlin.Pair(firstDayOfYear, today)
            }
        }
    }

    private fun createNotificationMessage(
        totalSpent: Double,
        budgetAmount: Double,
        currency: String
    ): String {
        val budgetLeft = budgetAmount - totalSpent

        // Formatted through CurrencyFormatter rather than a raw "%.2f" with the code
        // appended, so the notification shows money the way the rest of the app does.
        return when {
            budgetAmount <= 0 -> context.getString(
                R.string.notif_budget_spent,
                CurrencyFormatter.format(totalSpent, currency)
            )
            budgetLeft >= 0 -> context.getString(
                R.string.notif_budget_remaining,
                CurrencyFormatter.format(budgetLeft, currency)
            )
            else -> context.getString(
                R.string.notif_budget_over,
                CurrencyFormatter.format(-budgetLeft, currency)
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun showNotification(message: String) {
        val channelId = "budget_alerts"

        createNotificationChannel(channelId)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_budget_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createPendingIntent())
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 250, 100, 250))
            .build()

        NotificationManagerCompat.from(context).notify(BUDGET_SUMMARY_NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel(channelId: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            channelId,
            context.getString(R.string.notif_channel_budget),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_budget_desc)
            enableVibration(true)
        }

        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private fun createPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
