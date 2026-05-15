package com.psytrak.app.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "app_usage_stats",
    indices = [Index(value = ["packageName", "firstUsed"], unique = true)]
)
data class AppUsageStat(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val packageName: String = "",
    val appName: String = "",
    val totalTimeMinutes: Long = 0,
    val launchCount: Int = 0,
    val categoryName: String = AppCategory.OTHER.name,   // stored as String for Room
    val firstUsed: Long = 0,
    val lastUsed: Long = 0,
    val dateKey: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    // Convenience property — not stored in DB
    val category: AppCategory
        get() = try { AppCategory.valueOf(categoryName) } catch (e: Exception) { AppCategory.OTHER }
}

enum class AppCategory {
    SOCIAL_MEDIA, ENTERTAINMENT, PRODUCTIVITY, COMMUNICATION, HEALTH, OTHER
}

data class DailyUsageSummary(
    val dateKey: String,
    val totalScreenTimeMinutes: Long,
    val socialMediaMinutes: Long,
    val entertainmentMinutes: Long,
    val productivityMinutes: Long,
    val communicationMinutes: Long,
    val otherAppsMinutes: Long,
    val lateNightActivityMinutes: Long,   // 11PM – 5AM
    val unlockCount: Int,
    val topApps: List<AppUsageStat>,
    val sessions: List<AppSession> = emptyList()
)
