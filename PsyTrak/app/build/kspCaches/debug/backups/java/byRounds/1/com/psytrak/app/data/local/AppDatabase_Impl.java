package com.psytrak.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import com.psytrak.app.data.local.dao.AppUsageStatDao;
import com.psytrak.app.data.local.dao.AppUsageStatDao_Impl;
import com.psytrak.app.data.local.dao.HabitDao;
import com.psytrak.app.data.local.dao.HabitDao_Impl;
import com.psytrak.app.data.local.dao.JournalDao;
import com.psytrak.app.data.local.dao.JournalDao_Impl;
import com.psytrak.app.data.local.dao.MoodLogDao;
import com.psytrak.app.data.local.dao.MoodLogDao_Impl;
import com.psytrak.app.data.local.dao.WellnessScoreDao;
import com.psytrak.app.data.local.dao.WellnessScoreDao_Impl;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile MoodLogDao _moodLogDao;

  private volatile WellnessScoreDao _wellnessScoreDao;

  private volatile AppUsageStatDao _appUsageStatDao;

  private volatile JournalDao _journalDao;

  private volatile HabitDao _habitDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(4) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `mood_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` TEXT NOT NULL, `mood` TEXT NOT NULL, `note` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `dateKey` TEXT NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_mood_logs_userId_dateKey` ON `mood_logs` (`userId`, `dateKey`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `wellness_scores` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` TEXT NOT NULL, `score` INTEGER NOT NULL, `riskLevel` TEXT NOT NULL, `screenTimePenalty` INTEGER NOT NULL, `lateNightPenalty` INTEGER NOT NULL, `addictionScore` INTEGER NOT NULL, `moodWeight` INTEGER NOT NULL, `anomalyPenalty` INTEGER NOT NULL, `dateKey` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_wellness_scores_userId_dateKey` ON `wellness_scores` (`userId`, `dateKey`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `app_usage_stats` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `packageName` TEXT NOT NULL, `appName` TEXT NOT NULL, `totalTimeMinutes` INTEGER NOT NULL, `launchCount` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `firstUsed` INTEGER NOT NULL, `lastUsed` INTEGER NOT NULL, `dateKey` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_app_usage_stats_packageName_firstUsed` ON `app_usage_stats` (`packageName`, `firstUsed`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` TEXT NOT NULL, `dateKey` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `content` TEXT NOT NULL, `sentiment` TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` TEXT NOT NULL, `name` TEXT NOT NULL, `icon` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `habit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` TEXT NOT NULL, `habitId` INTEGER NOT NULL, `dateKey` TEXT NOT NULL, `completed` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'a0bb5533069c8e61e667705a3146b016')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `mood_logs`");
        db.execSQL("DROP TABLE IF EXISTS `wellness_scores`");
        db.execSQL("DROP TABLE IF EXISTS `app_usage_stats`");
        db.execSQL("DROP TABLE IF EXISTS `journal_entries`");
        db.execSQL("DROP TABLE IF EXISTS `habits`");
        db.execSQL("DROP TABLE IF EXISTS `habit_logs`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsMoodLogs = new HashMap<String, TableInfo.Column>(6);
        _columnsMoodLogs.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMoodLogs.put("userId", new TableInfo.Column("userId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMoodLogs.put("mood", new TableInfo.Column("mood", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMoodLogs.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMoodLogs.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMoodLogs.put("dateKey", new TableInfo.Column("dateKey", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysMoodLogs = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesMoodLogs = new HashSet<TableInfo.Index>(1);
        _indicesMoodLogs.add(new TableInfo.Index("index_mood_logs_userId_dateKey", true, Arrays.asList("userId", "dateKey"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoMoodLogs = new TableInfo("mood_logs", _columnsMoodLogs, _foreignKeysMoodLogs, _indicesMoodLogs);
        final TableInfo _existingMoodLogs = TableInfo.read(db, "mood_logs");
        if (!_infoMoodLogs.equals(_existingMoodLogs)) {
          return new RoomOpenHelper.ValidationResult(false, "mood_logs(com.psytrak.app.model.MoodLog).\n"
                  + " Expected:\n" + _infoMoodLogs + "\n"
                  + " Found:\n" + _existingMoodLogs);
        }
        final HashMap<String, TableInfo.Column> _columnsWellnessScores = new HashMap<String, TableInfo.Column>(11);
        _columnsWellnessScores.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("userId", new TableInfo.Column("userId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("score", new TableInfo.Column("score", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("riskLevel", new TableInfo.Column("riskLevel", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("screenTimePenalty", new TableInfo.Column("screenTimePenalty", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("lateNightPenalty", new TableInfo.Column("lateNightPenalty", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("addictionScore", new TableInfo.Column("addictionScore", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("moodWeight", new TableInfo.Column("moodWeight", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("anomalyPenalty", new TableInfo.Column("anomalyPenalty", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("dateKey", new TableInfo.Column("dateKey", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWellnessScores.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysWellnessScores = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesWellnessScores = new HashSet<TableInfo.Index>(1);
        _indicesWellnessScores.add(new TableInfo.Index("index_wellness_scores_userId_dateKey", true, Arrays.asList("userId", "dateKey"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoWellnessScores = new TableInfo("wellness_scores", _columnsWellnessScores, _foreignKeysWellnessScores, _indicesWellnessScores);
        final TableInfo _existingWellnessScores = TableInfo.read(db, "wellness_scores");
        if (!_infoWellnessScores.equals(_existingWellnessScores)) {
          return new RoomOpenHelper.ValidationResult(false, "wellness_scores(com.psytrak.app.model.WellnessScore).\n"
                  + " Expected:\n" + _infoWellnessScores + "\n"
                  + " Found:\n" + _existingWellnessScores);
        }
        final HashMap<String, TableInfo.Column> _columnsAppUsageStats = new HashMap<String, TableInfo.Column>(10);
        _columnsAppUsageStats.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppUsageStats.put("packageName", new TableInfo.Column("packageName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppUsageStats.put("appName", new TableInfo.Column("appName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppUsageStats.put("totalTimeMinutes", new TableInfo.Column("totalTimeMinutes", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppUsageStats.put("launchCount", new TableInfo.Column("launchCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppUsageStats.put("categoryName", new TableInfo.Column("categoryName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppUsageStats.put("firstUsed", new TableInfo.Column("firstUsed", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppUsageStats.put("lastUsed", new TableInfo.Column("lastUsed", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppUsageStats.put("dateKey", new TableInfo.Column("dateKey", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAppUsageStats.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysAppUsageStats = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesAppUsageStats = new HashSet<TableInfo.Index>(1);
        _indicesAppUsageStats.add(new TableInfo.Index("index_app_usage_stats_packageName_firstUsed", true, Arrays.asList("packageName", "firstUsed"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoAppUsageStats = new TableInfo("app_usage_stats", _columnsAppUsageStats, _foreignKeysAppUsageStats, _indicesAppUsageStats);
        final TableInfo _existingAppUsageStats = TableInfo.read(db, "app_usage_stats");
        if (!_infoAppUsageStats.equals(_existingAppUsageStats)) {
          return new RoomOpenHelper.ValidationResult(false, "app_usage_stats(com.psytrak.app.model.AppUsageStat).\n"
                  + " Expected:\n" + _infoAppUsageStats + "\n"
                  + " Found:\n" + _existingAppUsageStats);
        }
        final HashMap<String, TableInfo.Column> _columnsJournalEntries = new HashMap<String, TableInfo.Column>(6);
        _columnsJournalEntries.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJournalEntries.put("userId", new TableInfo.Column("userId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJournalEntries.put("dateKey", new TableInfo.Column("dateKey", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJournalEntries.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJournalEntries.put("content", new TableInfo.Column("content", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsJournalEntries.put("sentiment", new TableInfo.Column("sentiment", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysJournalEntries = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesJournalEntries = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoJournalEntries = new TableInfo("journal_entries", _columnsJournalEntries, _foreignKeysJournalEntries, _indicesJournalEntries);
        final TableInfo _existingJournalEntries = TableInfo.read(db, "journal_entries");
        if (!_infoJournalEntries.equals(_existingJournalEntries)) {
          return new RoomOpenHelper.ValidationResult(false, "journal_entries(com.psytrak.app.model.JournalEntry).\n"
                  + " Expected:\n" + _infoJournalEntries + "\n"
                  + " Found:\n" + _existingJournalEntries);
        }
        final HashMap<String, TableInfo.Column> _columnsHabits = new HashMap<String, TableInfo.Column>(5);
        _columnsHabits.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabits.put("userId", new TableInfo.Column("userId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabits.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabits.put("icon", new TableInfo.Column("icon", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabits.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysHabits = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesHabits = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoHabits = new TableInfo("habits", _columnsHabits, _foreignKeysHabits, _indicesHabits);
        final TableInfo _existingHabits = TableInfo.read(db, "habits");
        if (!_infoHabits.equals(_existingHabits)) {
          return new RoomOpenHelper.ValidationResult(false, "habits(com.psytrak.app.model.Habit).\n"
                  + " Expected:\n" + _infoHabits + "\n"
                  + " Found:\n" + _existingHabits);
        }
        final HashMap<String, TableInfo.Column> _columnsHabitLogs = new HashMap<String, TableInfo.Column>(5);
        _columnsHabitLogs.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabitLogs.put("userId", new TableInfo.Column("userId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabitLogs.put("habitId", new TableInfo.Column("habitId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabitLogs.put("dateKey", new TableInfo.Column("dateKey", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabitLogs.put("completed", new TableInfo.Column("completed", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysHabitLogs = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesHabitLogs = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoHabitLogs = new TableInfo("habit_logs", _columnsHabitLogs, _foreignKeysHabitLogs, _indicesHabitLogs);
        final TableInfo _existingHabitLogs = TableInfo.read(db, "habit_logs");
        if (!_infoHabitLogs.equals(_existingHabitLogs)) {
          return new RoomOpenHelper.ValidationResult(false, "habit_logs(com.psytrak.app.model.HabitLog).\n"
                  + " Expected:\n" + _infoHabitLogs + "\n"
                  + " Found:\n" + _existingHabitLogs);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "a0bb5533069c8e61e667705a3146b016", "0d430369669646f9cbe043c593c1bf02");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "mood_logs","wellness_scores","app_usage_stats","journal_entries","habits","habit_logs");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    try {
      super.beginTransaction();
      _db.execSQL("DELETE FROM `mood_logs`");
      _db.execSQL("DELETE FROM `wellness_scores`");
      _db.execSQL("DELETE FROM `app_usage_stats`");
      _db.execSQL("DELETE FROM `journal_entries`");
      _db.execSQL("DELETE FROM `habits`");
      _db.execSQL("DELETE FROM `habit_logs`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(MoodLogDao.class, MoodLogDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(WellnessScoreDao.class, WellnessScoreDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(AppUsageStatDao.class, AppUsageStatDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(JournalDao.class, JournalDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(HabitDao.class, HabitDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public MoodLogDao moodLogDao() {
    if (_moodLogDao != null) {
      return _moodLogDao;
    } else {
      synchronized(this) {
        if(_moodLogDao == null) {
          _moodLogDao = new MoodLogDao_Impl(this);
        }
        return _moodLogDao;
      }
    }
  }

  @Override
  public WellnessScoreDao wellnessScoreDao() {
    if (_wellnessScoreDao != null) {
      return _wellnessScoreDao;
    } else {
      synchronized(this) {
        if(_wellnessScoreDao == null) {
          _wellnessScoreDao = new WellnessScoreDao_Impl(this);
        }
        return _wellnessScoreDao;
      }
    }
  }

  @Override
  public AppUsageStatDao appUsageStatDao() {
    if (_appUsageStatDao != null) {
      return _appUsageStatDao;
    } else {
      synchronized(this) {
        if(_appUsageStatDao == null) {
          _appUsageStatDao = new AppUsageStatDao_Impl(this);
        }
        return _appUsageStatDao;
      }
    }
  }

  @Override
  public JournalDao journalDao() {
    if (_journalDao != null) {
      return _journalDao;
    } else {
      synchronized(this) {
        if(_journalDao == null) {
          _journalDao = new JournalDao_Impl(this);
        }
        return _journalDao;
      }
    }
  }

  @Override
  public HabitDao habitDao() {
    if (_habitDao != null) {
      return _habitDao;
    } else {
      synchronized(this) {
        if(_habitDao == null) {
          _habitDao = new HabitDao_Impl(this);
        }
        return _habitDao;
      }
    }
  }
}
