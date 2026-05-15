package com.psytrak.app.data.repository

import android.content.Context
import androidx.lifecycle.LiveData
import com.psytrak.app.data.local.AppDatabase
import com.psytrak.app.data.remote.FirebaseRepository
import com.psytrak.app.model.MoodLog
import com.psytrak.app.model.UserProfile
import com.psytrak.app.model.WellnessScore
import com.psytrak.app.utils.DateUtils
import com.psytrak.app.utils.UsageStatsHelper
import com.psytrak.app.utils.WellnessEngine

class MainRepository(private val context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val remote = FirebaseRepository()

    val currentUserId: String? get() = remote.currentUserId

    // ──────────────────────────────────────────
    // AUTH
    // ──────────────────────────────────────────

    suspend fun login(email: String, password: String) = remote.login(email, password)
    suspend fun signUp(email: String, password: String) = remote.signUp(email, password)
    suspend fun sendPasswordReset(email: String) = remote.sendPasswordReset(email)
    suspend fun logout() {
        androidx.work.WorkManager.getInstance(context).cancelAllWork()
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            db.clearAllTables()
        }
        remote.logout()
    }
    fun isLoggedIn() = remote.isLoggedIn()

    // ──────────────────────────────────────────
    // USER PROFILE
    // ──────────────────────────────────────────

    suspend fun saveProfile(profile: UserProfile) = remote.saveUserProfile(profile)
    suspend fun getProfile(uid: String) = remote.getUserProfile(uid)

    // ──────────────────────────────────────────
    // MOOD LOGS
    // ──────────────────────────────────────────

    fun getMoodLogsLive(userId: String, fromDate: String): LiveData<List<MoodLog>> =
        db.moodLogDao().getMoodLogs(userId, fromDate)

    suspend fun saveMoodLog(moodLog: MoodLog) {
        db.moodLogDao().insert(moodLog)
        remote.syncMoodLog(moodLog)
    }

    suspend fun getMoodForDate(userId: String, dateKey: String): MoodLog? =
        db.moodLogDao().getByDate(userId, dateKey)

    suspend fun getMoodStreak(userId: String): Int {
        var streak = 0
        val today = DateUtils.today()
        for (i in 0..29) {
            val dateKey = DateUtils.daysAgo(i)
            if (db.moodLogDao().getByDate(userId, dateKey) != null) streak++
            else if (i > 0) break   // streak broken (skip today gap)
        }
        return streak
    }

    // ──────────────────────────────────────────
    // WELLNESS
    // ──────────────────────────────────────────

    fun getLatestWellnessScore(userId: String): LiveData<WellnessScore?> =
        db.wellnessScoreDao().getLatest(userId)

    fun getWeeklyScores(userId: String): LiveData<List<WellnessScore>> {
        val from7 = DateUtils.daysAgo(7)
        return db.wellnessScoreDao().getWeeklyScores(userId, from7)
    }

    fun getHistoryScores(userId: String): LiveData<List<WellnessScore>> {
        val from30 = DateUtils.daysAgo(30)
        return db.wellnessScoreDao().getHistoryScores(userId, from30)
    }

    /**
     * Retrieves the most recent [limit] wellness scores for [userId] by
     * iterating over the last [limit] days and collecting any stored scores.
     *
     * This avoids adding a new DAO query (which would require a schema-aware
     * change) and reuses the existing [WellnessScoreDao.getByDate] method.
     *
     * @param userId The user whose score history to retrieve.
     * @param limit  Maximum number of historical days to look back (default 7).
     * @return A list of [WellnessScore] objects, most recent first,
     *         containing only days that have a stored score.
     */
    suspend fun getScoreHistory(userId: String, limit: Int = 7): List<WellnessScore> {
        val scores = mutableListOf<WellnessScore>()
        for (i in 1..limit) {  // start at 1 to skip today
            val dateKey = DateUtils.daysAgo(i)
            val score = db.wellnessScoreDao().getByDate(userId, dateKey)
            if (score != null) scores.add(score)
        }
        return scores
    }

    /**
     * Returns the sentiment score (0–3) from today's most recent journal entry,
     * or null if no journal entry exists for [dateKey].
     *
     * The mapping is derived from the stored sentiment label string:
     * "POSITIVE" → 0, "NEUTRAL" → 1, "NEGATIVE" → 2.
     * The highly-negative level (3) is only produced by the updated AI prompt
     * and would need to be stored separately; for existing entries that only
     * have a label, we cap at 2.
     *
     * @param userId  The current user's ID.
     * @param dateKey The date to look up (format "yyyy-MM-dd").
     * @return Sentiment score 0–3, or null when no entry exists.
     */
    suspend fun getJournalSentimentForDate(userId: String, dateKey: String): Int? {
        // Use Room's underlying SQLite query directly to avoid adding a new
        // method to the JournalDao interface (schema/DAO changes are out of scope).
        val query = androidx.sqlite.db.SimpleSQLiteQuery(
            "SELECT sentiment FROM journal_entries WHERE userId = ? AND dateKey = ? ORDER BY timestamp DESC LIMIT 1",
            arrayOf<Any>(userId, dateKey)
        )
        val cursor = db.openHelper.readableDatabase.query(query)
        return cursor.use {
            if (it.moveToFirst()) {
                val sentiment = it.getString(0) ?: "NEUTRAL"
                mapSentimentToScore(sentiment)
            } else {
                null
            }
        }
    }

    /**
     * Maps a sentiment label string to a numeric severity score.
     *
     * @param label One of "POSITIVE", "NEUTRAL", or "NEGATIVE".
     * @return 0 for positive, 1 for neutral, 2 for negative.
     */
    private fun mapSentimentToScore(label: String): Int = when (label.uppercase()) {
        "POSITIVE" -> 0
        "NEUTRAL"  -> 1
        "NEGATIVE" -> 2
        else       -> 1
    }

    suspend fun computeAndSaveScore(userId: String, dateKey: String): WellnessScore {
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val summary = UsageStatsHelper.getDailyUsageSummary(context, dateKey)
            val moodLog = db.moodLogDao().getByDate(userId, dateKey)

            // Get user profile for custom goals
            val profile = remote.getUserProfile(userId).getOrNull()
            val goal = profile?.dailyScreenTimeGoalMinutes ?: 120

            // Fetch last 7 days of scores for anomaly detection (Fix 1)
            val historicalScores = getScoreHistory(userId, limit = 7)

            // Fetch today's journal sentiment as mood fallback (Fix 4)
            val journalSentiment = getJournalSentimentForDate(userId, dateKey)

            val score = WellnessEngine.calculateScore(
                summary,
                moodLog,
                userId,
                goal,
                historicalScores,
                journalSentiment
            )
            db.wellnessScoreDao().insert(score)
            remote.syncWellnessScore(score)

            // Save usage stats locally
            val statsToSave = summary.topApps.map { it.copy(dateKey = dateKey) }
            db.appUsageStatDao().deleteForDate(dateKey)
            db.appUsageStatDao().insertAll(statsToSave)

            // Prune rows older than 30 days to keep the table bounded
            val cutoffDate = DateUtils.daysAgo(30)
            db.appUsageStatDao().deleteOlderThan(cutoffDate)

            // Fix 7: Keep 90 days of mood history
            db.moodLogDao().deleteOlderThan(userId, DateUtils.daysAgo(90))

            score
        }
    }

    suspend fun refreshHistoricalScores(userId: String) {
        // Fetch profile to avoid backfilling before account creation
        val profile = remote.getUserProfile(userId).getOrNull()
        val createdAt = profile?.createdAt ?: System.currentTimeMillis()
        val createdDateKey = DateUtils.dateKeyOf(java.util.Date(createdAt))

        // Clean up any erroneously generated scores from before the account existed
        // (This fixes the state for users affected by the old bug)
        db.wellnessScoreDao().deleteOlderThan(userId, createdDateKey)

        // Look back up to 7 days and fill gaps
        for (i in 0..7) {
            val dateKey = DateUtils.daysAgo(i)
            
            // Stop if we reach a date before the user's account existed
            if (dateKey < createdDateKey) {
                break
            }

            val existing = db.wellnessScoreDao().getByDate(userId, dateKey)
            if (existing == null) {
                computeAndSaveScore(userId, dateKey)
            }
        }
    }

    // ──────────────────────────────────────────
    // APP USAGE
    // ──────────────────────────────────────────

    fun getTopAppsLive(dateKey: String) =
        db.appUsageStatDao().getTopAppsForDate(dateKey)

    fun hasUsagePermission() = UsageStatsHelper.hasUsagePermission(context)
}
