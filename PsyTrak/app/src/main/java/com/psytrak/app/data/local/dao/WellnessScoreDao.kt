package com.psytrak.app.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.psytrak.app.model.WellnessScore

@Dao
interface WellnessScoreDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInternal(score: WellnessScore): Long

    @Query("SELECT id FROM wellness_scores WHERE userId = :userId AND dateKey = :dateKey LIMIT 1")
    suspend fun getIdByDate(userId: String, dateKey: String): Long?

    @Transaction
    suspend fun insert(score: WellnessScore): Long {
        val existingId = getIdByDate(score.userId, score.dateKey)
        return if (existingId != null) {
            insertInternal(score.copy(id = existingId))
        } else {
            insertInternal(score)
        }
    }

    @Query("SELECT * FROM wellness_scores WHERE userId = :userId ORDER BY timestamp DESC LIMIT 1")
    fun getLatest(userId: String): LiveData<WellnessScore?>

    @Query("SELECT * FROM wellness_scores WHERE userId = :userId AND dateKey = :dateKey LIMIT 1")
    suspend fun getByDate(userId: String, dateKey: String): WellnessScore?

    @Query("""
        SELECT * FROM wellness_scores 
        WHERE userId = :userId AND dateKey >= :fromDate 
        ORDER BY dateKey DESC
    """)
    fun getWeeklyScores(userId: String, fromDate: String): LiveData<List<WellnessScore>>

    @Query("""
        SELECT * FROM wellness_scores 
        WHERE userId = :userId AND dateKey >= :fromDate 
        ORDER BY dateKey DESC
    """)
    fun getHistoryScores(userId: String, fromDate: String): LiveData<List<WellnessScore>>

    @Query("SELECT AVG(score) FROM wellness_scores WHERE userId = :userId AND dateKey >= :fromDate")
    suspend fun getAverageScore(userId: String, fromDate: String): Float?

    @Query("DELETE FROM wellness_scores WHERE userId = :userId AND dateKey < :beforeDate")
    suspend fun deleteOlderThan(userId: String, beforeDate: String)
}
