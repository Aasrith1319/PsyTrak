package com.psytrak.app.model

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val age: Int? = null,
    val sleepGoalHours: Int = 8,
    val dailyScreenTimeGoalMinutes: Int = 120,
    val cloudSyncEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
