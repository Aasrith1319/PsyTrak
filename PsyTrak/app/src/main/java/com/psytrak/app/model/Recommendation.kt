package com.psytrak.app.model

data class Recommendation(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val iconRes: Int = 0,
    val priority: Int = 0,     // lower = higher priority
    val category: RecommendationCategory = RecommendationCategory.GENERAL
)

enum class RecommendationCategory {
    SCREEN_TIME, SLEEP, MOOD, SOCIAL_MEDIA, PRODUCTIVITY, GENERAL
}
