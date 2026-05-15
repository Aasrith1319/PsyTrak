package com.psytrak.app.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.psytrak.app.model.AppUsageStat

@Dao
interface AppUsageStatDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stats: List<AppUsageStat>)

    @Query("SELECT * FROM app_usage_stats WHERE dateKey = :dateKey ORDER BY totalTimeMinutes DESC LIMIT 10")
    fun getTopAppsForDate(dateKey: String): LiveData<List<AppUsageStat>>

    @Query("SELECT * FROM app_usage_stats WHERE dateKey = :dateKey ORDER BY totalTimeMinutes DESC")
    suspend fun getAllForDate(dateKey: String): List<AppUsageStat>

    @Query("SELECT SUM(totalTimeMinutes) FROM app_usage_stats WHERE dateKey = :dateKey")
    suspend fun getTotalTimeForDate(dateKey: String): Long?

    @Query("DELETE FROM app_usage_stats WHERE dateKey = :dateKey")
    suspend fun deleteForDate(dateKey: String)

    @Query("DELETE FROM app_usage_stats WHERE dateKey < :beforeDate")
    suspend fun deleteOlderThan(beforeDate: String)
}
