package com.psytrak.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.psytrak.app.data.local.dao.AppUsageStatDao
import com.psytrak.app.data.local.dao.HabitDao
import com.psytrak.app.data.local.dao.JournalDao
import com.psytrak.app.data.local.dao.MoodLogDao
import com.psytrak.app.data.local.dao.WellnessScoreDao
import com.psytrak.app.model.AppUsageStat
import com.psytrak.app.model.Habit
import com.psytrak.app.model.HabitLog
import com.psytrak.app.model.JournalEntry
import com.psytrak.app.model.MoodLog
import com.psytrak.app.model.WellnessScore

@Database(
    entities = [MoodLog::class, WellnessScore::class, AppUsageStat::class, JournalEntry::class, Habit::class, HabitLog::class],
    version = 4,
    exportSchema = false
)
@androidx.room.TypeConverters(RoomTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun moodLogDao(): MoodLogDao
    abstract fun wellnessScoreDao(): WellnessScoreDao
    abstract fun appUsageStatDao(): AppUsageStatDao
    abstract fun journalDao(): JournalDao
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "psytrak_database"
                ).fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
