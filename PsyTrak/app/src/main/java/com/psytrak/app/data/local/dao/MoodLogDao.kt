package com.psytrak.app.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.psytrak.app.model.MoodLog

@Dao
interface MoodLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInternal(moodLog: MoodLog): Long

    @Query("SELECT id FROM mood_logs WHERE userId = :userId AND dateKey = :dateKey LIMIT 1")
    suspend fun getIdByDate(userId: String, dateKey: String): Long?

    @Transaction
    suspend fun insert(moodLog: MoodLog): Long {
        val existingId = getIdByDate(moodLog.userId, moodLog.dateKey)
        return if (existingId != null) {
            insertInternal(moodLog.copy(id = existingId))
        } else {
            insertInternal(moodLog)
        }
    }

    @Query("""
        SELECT * FROM mood_logs 
        WHERE userId = :userId AND dateKey >= :fromDate 
        ORDER BY timestamp DESC
    """)
    fun getMoodLogs(userId: String, fromDate: String): LiveData<List<MoodLog>>

    @Query("SELECT * FROM mood_logs WHERE userId = :userId ORDER BY timestamp DESC")
    fun getAllByUser(userId: String): LiveData<List<MoodLog>>

    @Query("SELECT * FROM mood_logs WHERE userId = :userId AND dateKey = :dateKey ORDER BY timestamp DESC LIMIT 1")
    suspend fun getByDate(userId: String, dateKey: String): MoodLog?

    @Query("DELETE FROM mood_logs WHERE userId = :userId AND dateKey = :dateKey")
    suspend fun deleteForDate(userId: String, dateKey: String)

    @Query("DELETE FROM mood_logs WHERE userId = :userId AND dateKey < :fromDate")
    suspend fun deleteOlderThan(userId: String, fromDate: String)

    @Query("SELECT * FROM mood_logs WHERE userId = :userId ORDER BY timestamp DESC LIMIT 30")
    suspend fun getLast30Days(userId: String): List<MoodLog>

    @Query("SELECT COUNT(*) FROM mood_logs WHERE userId = :userId AND dateKey >= :fromDate")
    suspend fun getStreakCount(userId: String, fromDate: String): Int

    @Delete
    suspend fun delete(moodLog: MoodLog)
}
