package com.psytrak.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import com.google.firebase.FirebaseApp
import com.psytrak.app.data.repository.MainRepository
import com.psytrak.app.utils.NotificationScheduler

class PsyTrakApp : Application() {

    val repository: MainRepository by lazy {
        MainRepository(applicationContext)
    }

    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES) // Premium Dark Theme Default
        FirebaseApp.initializeApp(this)
        createNotificationChannels()
        NotificationScheduler.scheduleAll(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val channels = listOf(
                NotificationChannel(
                    CHANNEL_WELLNESS,
                    "Wellness Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Wellness score and health alerts" },

                NotificationChannel(
                    CHANNEL_REMINDERS,
                    "Daily Reminders",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Mood logging and screen time reminders" },

                NotificationChannel(
                    CHANNEL_SUMMARY,
                    "Weekly Summary",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Weekly analytics summaries" }
            )

            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    companion object {
        const val CHANNEL_WELLNESS = "psytrak_wellness"
        const val CHANNEL_REMINDERS = "psytrak_reminders"
        const val CHANNEL_SUMMARY = "psytrak_summary"
    }
}
