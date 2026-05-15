package com.psytrak.app.utils

import com.psytrak.app.model.DailyUsageSummary
import com.psytrak.app.model.MoodLog
import com.psytrak.app.model.MoodType
import com.psytrak.app.model.WellnessScore
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for the four bytecode audit fixes applied to WellnessEngine.
 *
 * Fix 1: Anomaly detection — calculateScore() uses historical scores to
 *         compute a non-zero anomalyPenalty when a screen-time spike is
 *         detected.
 *
 * Fix 3: Goal-relative recommendations — generateRecommendations() uses
 *         the user's custom goal instead of hardcoded thresholds.
 *
 * Fix 4: Journal sentiment fallback — calculateScore() uses journal
 *         sentiment as a mood-weight proxy when no mood is logged.
 */
class WellnessEngineTest {

    // ─── Helpers ─────────────────────────────────────────────────

    private fun makeSummary(
        totalScreenTimeMinutes: Long = 0,
        socialMediaMinutes: Long = 0,
        entertainmentMinutes: Long = 0,
        lateNightActivityMinutes: Long = 0
    ) = DailyUsageSummary(
        dateKey = "2026-05-01",
        totalScreenTimeMinutes = totalScreenTimeMinutes,
        socialMediaMinutes = socialMediaMinutes,
        entertainmentMinutes = entertainmentMinutes,
        productivityMinutes = 0,
        communicationMinutes = 0,
        otherAppsMinutes = 0,
        lateNightActivityMinutes = lateNightActivityMinutes,
        unlockCount = 0,
        topApps = emptyList()
    )

    /**
     * Creates a mock WellnessScore with the given screenTimePenalty.
     * Used to build a fake historical scores list.
     */
    private fun makeHistoricalScore(screenTimePenalty: Int, dateKey: String = "2026-04-30") =
        WellnessScore(
            userId = "testUser",
            score = 80,
            riskLevel = "HEALTHY",
            screenTimePenalty = screenTimePenalty,
            lateNightPenalty = 0,
            addictionScore = 0,
            moodWeight = 0,
            anomalyPenalty = 0,
            dateKey = dateKey
        )

    // ═══════════════════════════════════════════════════════════
    // FIX 1 — Anomaly Detection Tests
    // ═══════════════════════════════════════════════════════════

    @Test
    fun `anomalyPenalty is 0 when fewer than 3 historical scores exist`() {
        val summary = makeSummary(totalScreenTimeMinutes = 300)
        val history = listOf(
            makeHistoricalScore(2, "2026-04-30"),
            makeHistoricalScore(2, "2026-04-29")
        )
        val score = WellnessEngine.calculateScore(
            summary, null, "testUser",
            screenTimeGoalMinutes = 120,
            historicalScores = history
        )
        assertEquals(0, score.anomalyPenalty)
    }

    @Test
    fun `anomalyPenalty is 0 when no historical scores are provided`() {
        val summary = makeSummary(totalScreenTimeMinutes = 300)
        val score = WellnessEngine.calculateScore(
            summary, null, "testUser",
            screenTimeGoalMinutes = 120,
            historicalScores = emptyList()
        )
        assertEquals(0, score.anomalyPenalty)
    }

    @Test
    fun `anomalyPenalty is 10 when today screen time penalty is more than 2x average`() {
        // Historical average screenTimePenalty = 2
        // Today's screen time = 600 min → penalty = min(30, (600-120)/30) = 16
        // 16 > 2 * 2.0 = 4 → anomalyPenalty = 10
        val history = listOf(
            makeHistoricalScore(2, "2026-04-30"),
            makeHistoricalScore(2, "2026-04-29"),
            makeHistoricalScore(2, "2026-04-28")
        )
        val summary = makeSummary(totalScreenTimeMinutes = 600)
        val score = WellnessEngine.calculateScore(
            summary, null, "testUser",
            screenTimeGoalMinutes = 120,
            historicalScores = history
        )
        assertEquals(10, score.anomalyPenalty)
    }

    @Test
    fun `anomalyPenalty is 5 when today screen time penalty is between 1_5x and 2x average`() {
        // Historical average screenTimePenalty = 4
        // Today's screen time = 360 min → penalty = min(30, (360-120)/30) = 8
        // 8 > 4 * 1.5 = 6 → yes, 8 > 4 * 2.0 = 8 → no (not strictly greater)
        // So anomalyPenalty = 5
        val history = listOf(
            makeHistoricalScore(4, "2026-04-30"),
            makeHistoricalScore(4, "2026-04-29"),
            makeHistoricalScore(4, "2026-04-28")
        )
        val summary = makeSummary(totalScreenTimeMinutes = 360)
        val score = WellnessEngine.calculateScore(
            summary, null, "testUser",
            screenTimeGoalMinutes = 120,
            historicalScores = history
        )
        assertEquals(5, score.anomalyPenalty)
    }

    @Test
    fun `anomalyPenalty is 0 when today usage is within normal range`() {
        // Historical average screenTimePenalty = 4
        // Today's screen time = 240 min → penalty = min(30, (240-120)/30) = 4
        // 4 > 4 * 1.5 = 6 → no → anomalyPenalty = 0
        val history = listOf(
            makeHistoricalScore(4, "2026-04-30"),
            makeHistoricalScore(4, "2026-04-29"),
            makeHistoricalScore(4, "2026-04-28")
        )
        val summary = makeSummary(totalScreenTimeMinutes = 240)
        val score = WellnessEngine.calculateScore(
            summary, null, "testUser",
            screenTimeGoalMinutes = 120,
            historicalScores = history
        )
        assertEquals(0, score.anomalyPenalty)
    }

    // ═══════════════════════════════════════════════════════════
    // FIX 3 — Goal-Relative Recommendation Tests
    // ═══════════════════════════════════════════════════════════

    @Test
    fun `screen time recommendation triggers when exceeding custom goal of 60 min`() {
        val score = WellnessScore(userId = "testUser", score = 70, dateKey = "2026-05-01")
        val summary = makeSummary(totalScreenTimeMinutes = 90) // > 60 min goal
        val recs = WellnessEngine.generateRecommendations(score, summary, screenTimeGoalMinutes = 60)
        assertTrue("Should contain screen time recommendation",
            recs.any { it.contains("Your goal is") })
    }

    @Test
    fun `no screen time recommendation when under custom goal`() {
        val score = WellnessScore(userId = "testUser", score = 85, dateKey = "2026-05-01")
        val summary = makeSummary(totalScreenTimeMinutes = 50) // < 60 min goal
        val recs = WellnessEngine.generateRecommendations(score, summary, screenTimeGoalMinutes = 60)
        assertFalse("Should NOT contain screen time recommendation",
            recs.any { it.contains("Your goal is") })
    }

    @Test
    fun `social media recommendation triggers at 40 percent of goal`() {
        val score = WellnessScore(userId = "testUser", score = 70, dateKey = "2026-05-01")
        // 40% of 100 = 40 min threshold; 50 > 40 → should trigger
        val summary = makeSummary(
            totalScreenTimeMinutes = 50,
            socialMediaMinutes = 50
        )
        val recs = WellnessEngine.generateRecommendations(score, summary, screenTimeGoalMinutes = 100)
        assertTrue("Should contain social media recommendation",
            recs.any { it.contains("Social media") })
    }

    @Test
    fun `entertainment recommendation triggers at 50 percent of goal`() {
        val score = WellnessScore(userId = "testUser", score = 70, dateKey = "2026-05-01")
        // 50% of 100 = 50 min threshold; 60 > 50 → should trigger
        val summary = makeSummary(
            totalScreenTimeMinutes = 60,
            entertainmentMinutes = 60
        )
        val recs = WellnessEngine.generateRecommendations(score, summary, screenTimeGoalMinutes = 100)
        assertTrue("Should contain entertainment recommendation",
            recs.any { it.contains("Entertainment") })
    }

    @Test
    fun `no screen time rec at 240 min if goal is 480 min`() {
        val score = WellnessScore(userId = "testUser", score = 70, dateKey = "2026-05-01")
        // Old hardcoded threshold was 240; with a 480-min goal, 240 should NOT trigger
        val summary = makeSummary(totalScreenTimeMinutes = 240)
        val recs = WellnessEngine.generateRecommendations(score, summary, screenTimeGoalMinutes = 480)
        assertFalse("Should NOT trigger screen time rec with large goal",
            recs.any { it.contains("Your goal is") })
    }

    // ═══════════════════════════════════════════════════════════
    // FIX 4 — Journal Sentiment Fallback Tests
    // ═══════════════════════════════════════════════════════════

    @Test
    fun `mood weight uses mood log when available, ignoring journal sentiment`() {
        val summary = makeSummary(totalScreenTimeMinutes = 100)
        val moodLog = MoodLog(
            userId = "testUser",
            mood = MoodType.HAPPY.name,
            dateKey = "2026-05-01"
        )
        val score = WellnessEngine.calculateScore(
            summary, moodLog, "testUser",
            journalSentimentScore = 3 // highly negative — should be ignored
        )
        assertEquals("Mood log should take precedence over journal", 0, score.moodWeight)
    }

    @Test
    fun `mood weight uses journal sentiment when no mood log`() {
        val summary = makeSummary(totalScreenTimeMinutes = 100)
        val score = WellnessEngine.calculateScore(
            summary, null, "testUser",
            journalSentimentScore = 2 // negative
        )
        assertEquals("Negative journal → moodWeight 10", 10, score.moodWeight)
    }

    @Test
    fun `mood weight uses positive journal sentiment as zero penalty`() {
        val summary = makeSummary(totalScreenTimeMinutes = 100)
        val score = WellnessEngine.calculateScore(
            summary, null, "testUser",
            journalSentimentScore = 0 // positive
        )
        assertEquals("Positive journal → moodWeight 0", 0, score.moodWeight)
    }

    @Test
    fun `mood weight uses highly negative journal sentiment as 15 penalty`() {
        val summary = makeSummary(totalScreenTimeMinutes = 100)
        val score = WellnessEngine.calculateScore(
            summary, null, "testUser",
            journalSentimentScore = 3 // highly negative
        )
        assertEquals("Highly negative journal → moodWeight 15", 15, score.moodWeight)
    }

    @Test
    fun `mood weight defaults to 5 when no mood and no journal`() {
        val summary = makeSummary(totalScreenTimeMinutes = 100)
        val score = WellnessEngine.calculateScore(
            summary, null, "testUser",
            journalSentimentScore = null
        )
        assertEquals("No mood, no journal → default moodWeight 5", 5, score.moodWeight)
    }
}
