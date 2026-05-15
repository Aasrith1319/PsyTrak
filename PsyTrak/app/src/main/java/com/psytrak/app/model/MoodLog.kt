package com.psytrak.app.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MoodType(val label: String, val emoji: String, val score: Int) {
    HAPPY("Happy", "😊", 5),
    NEUTRAL("Neutral", "😐", 3),
    SAD("Sad", "😢", 2),
    STRESSED("Stressed", "😰", 1),
    ANXIOUS("Anxious", "😟", 1)
}

@Entity(
    tableName = "mood_logs",
    indices = [Index(value = ["userId", "dateKey"], unique = true)]
)
data class MoodLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val mood: String = MoodType.NEUTRAL.name,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val dateKey: String = ""   // e.g. "2024-01-15" for calendar lookup
) {
    fun getMoodType(): MoodType = try {
        MoodType.valueOf(mood)
    } catch (e: IllegalArgumentException) {
        MoodType.NEUTRAL
    }
}
