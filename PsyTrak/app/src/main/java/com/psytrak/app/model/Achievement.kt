package com.psytrak.app.model

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val isUnlocked: Boolean
)

object AchievementRepository {
    fun getAchievements(streak: Int, avgScore: Int): List<Achievement> {
        return listOf(
            Achievement("streak_3", "3 Day Streak", "Log your mood 3 days in a row", "🔥", streak >= 3),
            Achievement("streak_7", "1 Week Streak", "Log your mood 7 days in a row", "🔥", streak >= 7),
            Achievement("score_80", "High Scorer", "Reach a wellness score of 80+", "⭐", avgScore >= 80),
            Achievement("first_mood", "Getting Started", "Log your first mood", "😊", streak >= 1),
            Achievement("breathing", "Mindful", "Complete a breathing exercise", "🧘", true), // Mocked
            Achievement("night_owl", "Early Bird", "No phone usage after 11 PM", "🌙", true)  // Mocked
        )
    }
}
