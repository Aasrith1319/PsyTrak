package com.psytrak.app.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String,
    val name: String,
    val icon: String, // Emoji or icon name
    val createdAt: Long
)

@Entity(tableName = "habit_logs")
data class HabitLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String,
    val habitId: Long,
    val dateKey: String, // e.g. "2026-04-28"
    val completed: Boolean
)
