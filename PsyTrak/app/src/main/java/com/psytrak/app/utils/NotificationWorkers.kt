package com.psytrak.app.utils

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.psytrak.app.PsyTrakApp
import com.psytrak.app.R
import com.psytrak.app.data.remote.FirebaseRepository
import com.psytrak.app.ui.dashboard.MainActivity
import android.os.Build
import android.app.AlarmManager
import java.util.concurrent.TimeUnit

// ─────────────────────────────────────────────
// Daily Mood Reminder Worker
// ─────────────────────────────────────────────

class MoodReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as PsyTrakApp
        val repo = app.repository
        val userId = repo.currentUserId ?: return Result.success()
        val today  = DateUtils.today()

        // Only notify if no mood has been logged today
        val existingMood = repo.getMoodForDate(userId, today)
        if (existingMood != null) return Result.success()

        showNotification(
            applicationContext,
            "Time to log your mood! 😊",
            "How are you feeling today? Track your mood for a complete wellness score.",
            PsyTrakApp.CHANNEL_REMINDERS,
            1001
        )
        return Result.success()
    }
}

// ─────────────────────────────────────────────
// Screen Time Warning Worker
// ─────────────────────────────────────────────

class ScreenTimeWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!UsageStatsHelper.hasUsagePermission(applicationContext)) return Result.success()

        val app = applicationContext as PsyTrakApp
        val repository = app.repository
        val uid = repository.currentUserId ?: return Result.success()
        
        // Get user goal
        val profile = repository.getProfile(uid).getOrNull()
        val goal = profile?.dailyScreenTimeGoalMinutes ?: 120

        val summary = UsageStatsHelper.getDailyUsageSummary(
            applicationContext, DateUtils.today()
        )

        if (summary.totalScreenTimeMinutes > goal) {
            showNotification(
                applicationContext,
                "📱 Screen time alert",
                "You've used your phone for ${DateUtils.formatMinutes(summary.totalScreenTimeMinutes)} today. Your goal is ${DateUtils.formatMinutes(goal.toLong())}. Consider a break!",
                PsyTrakApp.CHANNEL_WELLNESS,
                1002
            )
        }
        return Result.success()
    }
}

// ─────────────────────────────────────────────
// Weekly Summary Worker
// ─────────────────────────────────────────────

class WeeklySummaryWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as PsyTrakApp
        val repo = app.repository
        val userId = repo.currentUserId ?: return Result.success()

        // Only notify if at least 3 days of score history exist
        val scores = repo.getScoreHistory(userId, limit = 7)
        if (scores.size < 3) return Result.success()

        showNotification(
            applicationContext,
            "📊 Your weekly PsyTrak summary is ready",
            "Check your wellness trends and insights for the past 7 days.",
            PsyTrakApp.CHANNEL_SUMMARY,
            1003
        )
        return Result.success()
    }
}

// ─────────────────────────────────────────────
// Helper
// ─────────────────────────────────────────────

internal fun showNotification(
    context: Context,
    title: String,
    message: String,
    channelId: String,
    notificationId: Int
) {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    val pendingIntent = PendingIntent.getActivity(
        context, notificationId, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, channelId)
        .setContentTitle(title)
        .setContentText(message)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()

    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(notificationId, notification)
}

// ─────────────────────────────────────────────
// Scheduler
// ─────────────────────────────────────────────

object NotificationScheduler {

    fun scheduleAll(context: Context) {
        val workManager = WorkManager.getInstance(context)

        // Daily mood reminder – repeating every 24h
        workManager.enqueueUniquePeriodicWork(
            "mood_reminder",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<MoodReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(12, TimeUnit.HOURS)
                .build()
        )

        // Screen time check – every 4 hours
        workManager.enqueueUniquePeriodicWork(
            "screen_time_check",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ScreenTimeWorker>(4, TimeUnit.HOURS).build()
        )

        // Weekly summary – every 7 days
        workManager.enqueueUniquePeriodicWork(
            "weekly_summary",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WeeklySummaryWorker>(7, TimeUnit.DAYS).build()
        )
    }

    private fun scheduleExact(
        alarmManager: AlarmManager,
        triggerAtMs: Long,
        pendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent
                )
            } else {
                // Fall back to inexact — fires within a ~15 min window
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent
            )
        }
    }
}
