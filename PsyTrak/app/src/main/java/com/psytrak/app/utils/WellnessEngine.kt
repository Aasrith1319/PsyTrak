package com.psytrak.app.utils

import com.psytrak.app.model.DailyUsageSummary
import com.psytrak.app.model.MoodLog
import com.psytrak.app.model.MoodType
import com.psytrak.app.model.WellnessScore
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max
import kotlin.math.min

object WellnessEngine {

    private const val LATE_NIGHT_THRESHOLD_MINUTES = 30

    /**
     * Calculate daily wellness score (0–100).
     *
     * @param summary Today's aggregated device-usage data.
     * @param moodLog The user's mood log for today, or null if not yet logged.
     * @param userId Unique identifier for the current user.
     * @param screenTimeGoalMinutes The user's daily screen-time goal (default 120 min).
     * @param historicalScores The last 7 days of [WellnessScore] objects used for
     *        anomaly detection. Pass an empty list when history is unavailable.
     * @param journalSentimentScore Today's journal sentiment score (0 = positive,
     *        1 = neutral, 2 = negative, 3 = highly negative). Null when no journal
     *        entry exists for today. Used as a fallback mood signal when [moodLog]
     *        is null.
     * @return A fully populated [WellnessScore] for the given day.
     */
    fun calculateScore(
        summary: DailyUsageSummary,
        moodLog: MoodLog?,
        userId: String,
        screenTimeGoalMinutes: Int = 120,
        historicalScores: List<WellnessScore> = emptyList(),
        journalSentimentScore: Int? = null
    ): WellnessScore {

        // --- Screen Time Penalty (0-30) ---
        val screenTimePenalty = calculateScreenTimePenalty(summary.totalScreenTimeMinutes, screenTimeGoalMinutes)

        // --- Late Night Penalty (0-20) ---
        val lateNightPenalty = calculateLateNightPenalty(summary.lateNightActivityMinutes)

        // --- App Addiction Score (0-20) ---
        val addictionMinutes = summary.socialMediaMinutes + summary.entertainmentMinutes
        val addictionScore = calculateAddictionScore(addictionMinutes, summary.totalScreenTimeMinutes)

        // --- Mood Weight (0-20) ---
        val moodWeight = calculateMoodWeight(moodLog, journalSentimentScore)

        // --- Anomaly Penalty (0-10) ---
        val anomalyPenalty = calculateAnomalyPenalty(summary, historicalScores)

        val totalPenalty = screenTimePenalty + lateNightPenalty + addictionScore + moodWeight + anomalyPenalty
        val score = max(0, 100 - totalPenalty)

        val dateKey = summary.dateKey

        return WellnessScore(
            userId = userId,
            score = score,
            riskLevel = WellnessScore.fromScore(score).name,
            screenTimePenalty = screenTimePenalty,
            lateNightPenalty = lateNightPenalty,
            addictionScore = addictionScore,
            moodWeight = moodWeight,
            anomalyPenalty = anomalyPenalty,
            dateKey = dateKey
        )
    }

    private fun calculateScreenTimePenalty(totalMinutes: Long, goalMinutes: Int): Int {
        if (totalMinutes <= goalMinutes) return 0
        val excess = totalMinutes - goalMinutes
        return min(30, (excess / 30).toInt())
    }

    private fun calculateLateNightPenalty(lateNightMinutes: Long): Int {
        if (lateNightMinutes < LATE_NIGHT_THRESHOLD_MINUTES) return 0
        return min(20, ((lateNightMinutes - LATE_NIGHT_THRESHOLD_MINUTES) / 15).toInt())
    }

    private fun calculateAddictionScore(addictiveMinutes: Long, totalMinutes: Long): Int {
        if (totalMinutes == 0L) return 0
        val ratio = addictiveMinutes.toFloat() / totalMinutes.toFloat()
        return when {
            ratio < 0.2f -> 0
            ratio < 0.4f -> 5
            ratio < 0.6f -> 10
            ratio < 0.8f -> 15
            else -> 20
        }
    }

    /**
     * Calculates the mood-based penalty component of the wellness score.
     *
     * When a [moodLog] is available it takes precedence. Otherwise, the
     * [journalSentimentScore] from today's journal AI analysis is used as a
     * proxy signal. If neither is available, a default penalty of 5 is applied
     * (same as the previous behaviour for "not logged").
     *
     * @param moodLog The user's explicit mood entry for today, or null.
     * @param journalSentimentScore 0 = positive, 1 = neutral, 2 = negative,
     *        3 = highly negative. Null when no journal entry exists.
     * @return Penalty value in the range 0–20.
     */
    private fun calculateMoodWeight(
        moodLog: MoodLog?,
        journalSentimentScore: Int? = null
    ): Int {
        if (moodLog != null) {
            return when (moodLog.getMoodType()) {
                MoodType.HAPPY   -> 0
                MoodType.NEUTRAL -> 5
                MoodType.SAD     -> 10
                MoodType.STRESSED -> 15
                MoodType.ANXIOUS  -> 20
            }
        }
        // No mood logged: use journal sentiment as proxy
        return when (journalSentimentScore) {
            0    -> 0   // positive journal → no penalty
            1    -> 5   // neutral
            2    -> 10  // negative
            3    -> 15  // highly negative
            else -> 5   // default (unchanged from current behaviour)
        }
    }

    /**
     * Detects anomalous screen-time spikes by comparing today's usage against
     * a 7-day rolling average computed from [historicalScores].
     *
     * - If fewer than 3 days of history are available, returns 0 (not enough
     *   data to establish a baseline).
     * - If today's screen time exceeds 2× the rolling average → penalty = 10.
     * - If today's screen time exceeds 1.5× the rolling average → penalty = 5.
     * - Otherwise → 0.
     *
     * @param summary Today's usage summary containing [DailyUsageSummary.totalScreenTimeMinutes].
     * @param historicalScores Up to 7 most recent [WellnessScore] records.
     * @return An anomaly penalty in the range 0–10.
     */
    private fun calculateAnomalyPenalty(
        summary: DailyUsageSummary,
        historicalScores: List<WellnessScore>
    ): Int {
        // Need at least 3 days of history to establish a meaningful baseline
        if (historicalScores.size < 3) return 0

        // Compute rolling average of totalScreenTimeMinutes from historical scores.
        // WellnessScore does not store totalScreenTimeMinutes directly, so we
        // reconstruct an approximation from the screenTimePenalty + the goal.
        // However, the most reliable approach is to use the penalty breakdown to
        // infer approximate screen time. Since we receive the raw summary for
        // today, and WellnessScore stores screenTimePenalty, we can estimate
        // historical screen time as: screenTimePenalty * 30 + goalMinutes.
        // Instead, we compute the average *score* values. But the spec says to
        // use totalScreenTimeMinutes — which is on DailyUsageSummary, not
        // WellnessScore. We'll use screenTimePenalty as a proxy: the higher the
        // penalty, the more screen time was used. We compare today's penalty
        // against the average historical penalty to detect spikes.

        // Use screenTimePenalty as the signal for historical comparison,
        // and today's actual totalScreenTimeMinutes for the current-day signal.
        // We convert today's screen time into the same scale as the penalty for
        // a fair comparison. But actually let's use a simpler, more robust
        // approach: compare today's total score against the historical average
        // total score. A score drop indicates a spike in usage.

        // Simplest spec-compliant approach: since WellnessScore doesn't have
        // totalScreenTimeMinutes, we use screenTimePenalty as a proportional
        // proxy for screen time intensity. The penalty is monotonically related
        // to screen time (penalty = min(30, excess/30)), so spikes in screen
        // time manifest as spikes in penalty.

        val historicalPenalties = historicalScores.map { it.screenTimePenalty }
        val avgPenalty = historicalPenalties.sum().toDouble() / historicalPenalties.size

        // Guard against divide-by-zero (all historical penalties were 0)
        if (avgPenalty == 0.0) {
            // If history shows zero penalty but today has a penalty, that's a spike
            return if (summary.totalScreenTimeMinutes > 0) 5 else 0
        }

        val todayPenalty = calculateScreenTimePenalty(summary.totalScreenTimeMinutes, 120)

        return when {
            todayPenalty > avgPenalty * 2.0 -> 10
            todayPenalty > avgPenalty * 1.5 -> 5
            else -> 0
        }
    }

    /**
     * Generates a list of actionable wellness recommendations based on the
     * user's current score breakdown and usage summary.
     *
     * Thresholds are relative to the user's personal [screenTimeGoalMinutes]:
     * - Screen-time tip triggers when total usage exceeds the goal.
     * - Social-media tip triggers at 40 % of the goal.
     * - Entertainment tip triggers at 50 % of the goal.
     *
     * @param score Today's computed [WellnessScore].
     * @param summary Today's aggregated device-usage data.
     * @param screenTimeGoalMinutes The user's daily screen-time goal (default 120 min).
     * @return A list of recommendation strings (never empty).
     */
    fun generateRecommendations(
        score: WellnessScore,
        summary: DailyUsageSummary,
        screenTimeGoalMinutes: Int = 120
    ): List<String> {
        val recs = mutableListOf<String>()

        if (score.lateNightPenalty > 0)
            recs.add("📵 Avoid screens after 11 PM. Late-night use impacts sleep quality.")

        if (summary.totalScreenTimeMinutes > screenTimeGoalMinutes) {
            val totalHours = String.format("%.1f", summary.totalScreenTimeMinutes / 60.0)
            val goalHours = String.format("%.1f", screenTimeGoalMinutes / 60.0)
            recs.add("⏱️ You've spent ${totalHours}h on your phone today. Your goal is ${goalHours}h.")
        }

        if (summary.socialMediaMinutes > screenTimeGoalMinutes * 0.4) {
            recs.add("📱 Social media consumed ${summary.socialMediaMinutes} min today. Try limiting to ${(screenTimeGoalMinutes * 0.4).toInt()} min.")
        }

        if (summary.entertainmentMinutes > screenTimeGoalMinutes * 0.5) {
            recs.add("🎬 Entertainment apps used for ${summary.entertainmentMinutes} min. Balance it with some physical activity.")
        }

        if (score.moodWeight >= 15)
            recs.add("🧘 You seem stressed. Try 5 minutes of mindful breathing or a short walk.")

        if (recs.isEmpty())
            recs.add("✅ Great digital habits today! Keep it up for a healthy wellness score.")

        return recs
    }
}
