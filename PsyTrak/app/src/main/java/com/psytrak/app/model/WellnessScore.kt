package com.psytrak.app.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class RiskLevel(val label: String, val colorRes: String) {
    HEALTHY("Healthy", "#4CAF50"),
    MILD_CONCERN("Mild Concern", "#FFC107"),
    MODERATE_CONCERN("Moderate Concern", "#FF9800"),
    HIGH_CONCERN("High Concern", "#F44336")
}

@Entity(
    tableName = "wellness_scores",
    indices = [Index(value = ["userId", "dateKey"], unique = true)]
)
data class WellnessScore(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "",
    val score: Int = 0,              // 0-100
    val riskLevel: String = RiskLevel.HEALTHY.name,
    val screenTimePenalty: Int = 0,
    val lateNightPenalty: Int = 0,
    val addictionScore: Int = 0,
    val moodWeight: Int = 0,
    val anomalyPenalty: Int = 0,
    val dateKey: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    fun getRiskLevelEnum(): RiskLevel = try {
        RiskLevel.valueOf(riskLevel)
    } catch (e: IllegalArgumentException) {
        RiskLevel.HEALTHY
    }

    companion object {
        fun fromScore(score: Int): RiskLevel = when {
            score >= 75 -> RiskLevel.HEALTHY
            score >= 50 -> RiskLevel.MILD_CONCERN
            score >= 30 -> RiskLevel.MODERATE_CONCERN
            else        -> RiskLevel.HIGH_CONCERN
        }
    }
}
