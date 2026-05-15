package com.psytrak.app.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.psytrak.app.model.Habit
import com.psytrak.app.model.HabitLog

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE userId = :userId ORDER BY createdAt ASC")
    fun getAllHabits(userId: String): LiveData<List<Habit>>

    @Query("""
        SELECT COUNT(*) FROM habits
        WHERE userId = :userId AND LOWER(name) = LOWER(:name)
    """)
    suspend fun countByName(userId: String, name: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: Habit): Long

    @Query("DELETE FROM habits WHERE userId = :userId AND id NOT IN (SELECT MIN(id) FROM habits WHERE userId = :userId GROUP BY LOWER(name))")
    suspend fun deleteDuplicates(userId: String)

    @Query("SELECT * FROM habit_logs WHERE userId = :userId AND dateKey = :dateKey")
    fun getHabitLogsForDate(userId: String, dateKey: String): LiveData<List<HabitLog>>
    
    @Query("SELECT * FROM habit_logs WHERE userId = :userId AND dateKey = :dateKey AND habitId = :habitId LIMIT 1")
    suspend fun getHabitLog(userId: String, dateKey: String, habitId: Long): HabitLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLog(log: HabitLog)
}
