package com.psytrak.app.data.local.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomDatabaseKt;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.psytrak.app.model.WellnessScore;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Float;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class WellnessScoreDao_Impl implements WellnessScoreDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<WellnessScore> __insertionAdapterOfWellnessScore;

  private final SharedSQLiteStatement __preparedStmtOfDeleteOlderThan;

  public WellnessScoreDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfWellnessScore = new EntityInsertionAdapter<WellnessScore>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `wellness_scores` (`id`,`userId`,`score`,`riskLevel`,`screenTimePenalty`,`lateNightPenalty`,`addictionScore`,`moodWeight`,`anomalyPenalty`,`dateKey`,`timestamp`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final WellnessScore entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getUserId());
        statement.bindLong(3, entity.getScore());
        statement.bindString(4, entity.getRiskLevel());
        statement.bindLong(5, entity.getScreenTimePenalty());
        statement.bindLong(6, entity.getLateNightPenalty());
        statement.bindLong(7, entity.getAddictionScore());
        statement.bindLong(8, entity.getMoodWeight());
        statement.bindLong(9, entity.getAnomalyPenalty());
        statement.bindString(10, entity.getDateKey());
        statement.bindLong(11, entity.getTimestamp());
      }
    };
    this.__preparedStmtOfDeleteOlderThan = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM wellness_scores WHERE userId = ? AND dateKey < ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertInternal(final WellnessScore score,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfWellnessScore.insertAndReturnId(score);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insert(final WellnessScore score, final Continuation<? super Long> $completion) {
    return RoomDatabaseKt.withTransaction(__db, (__cont) -> WellnessScoreDao.DefaultImpls.insert(WellnessScoreDao_Impl.this, score, __cont), $completion);
  }

  @Override
  public Object deleteOlderThan(final String userId, final String beforeDate,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteOlderThan.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, userId);
        _argIndex = 2;
        _stmt.bindString(_argIndex, beforeDate);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteOlderThan.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object getIdByDate(final String userId, final String dateKey,
      final Continuation<? super Long> $completion) {
    final String _sql = "SELECT id FROM wellness_scores WHERE userId = ? AND dateKey = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, userId);
    _argIndex = 2;
    _statement.bindString(_argIndex, dateKey);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Long>() {
      @Override
      @Nullable
      public Long call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Long _result;
          if (_cursor.moveToFirst()) {
            if (_cursor.isNull(0)) {
              _result = null;
            } else {
              _result = _cursor.getLong(0);
            }
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public LiveData<WellnessScore> getLatest(final String userId) {
    final String _sql = "SELECT * FROM wellness_scores WHERE userId = ? ORDER BY timestamp DESC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, userId);
    return __db.getInvalidationTracker().createLiveData(new String[] {"wellness_scores"}, false, new Callable<WellnessScore>() {
      @Override
      @Nullable
      public WellnessScore call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfScore = CursorUtil.getColumnIndexOrThrow(_cursor, "score");
          final int _cursorIndexOfRiskLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "riskLevel");
          final int _cursorIndexOfScreenTimePenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "screenTimePenalty");
          final int _cursorIndexOfLateNightPenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "lateNightPenalty");
          final int _cursorIndexOfAddictionScore = CursorUtil.getColumnIndexOrThrow(_cursor, "addictionScore");
          final int _cursorIndexOfMoodWeight = CursorUtil.getColumnIndexOrThrow(_cursor, "moodWeight");
          final int _cursorIndexOfAnomalyPenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "anomalyPenalty");
          final int _cursorIndexOfDateKey = CursorUtil.getColumnIndexOrThrow(_cursor, "dateKey");
          final int _cursorIndexOfTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "timestamp");
          final WellnessScore _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUserId;
            _tmpUserId = _cursor.getString(_cursorIndexOfUserId);
            final int _tmpScore;
            _tmpScore = _cursor.getInt(_cursorIndexOfScore);
            final String _tmpRiskLevel;
            _tmpRiskLevel = _cursor.getString(_cursorIndexOfRiskLevel);
            final int _tmpScreenTimePenalty;
            _tmpScreenTimePenalty = _cursor.getInt(_cursorIndexOfScreenTimePenalty);
            final int _tmpLateNightPenalty;
            _tmpLateNightPenalty = _cursor.getInt(_cursorIndexOfLateNightPenalty);
            final int _tmpAddictionScore;
            _tmpAddictionScore = _cursor.getInt(_cursorIndexOfAddictionScore);
            final int _tmpMoodWeight;
            _tmpMoodWeight = _cursor.getInt(_cursorIndexOfMoodWeight);
            final int _tmpAnomalyPenalty;
            _tmpAnomalyPenalty = _cursor.getInt(_cursorIndexOfAnomalyPenalty);
            final String _tmpDateKey;
            _tmpDateKey = _cursor.getString(_cursorIndexOfDateKey);
            final long _tmpTimestamp;
            _tmpTimestamp = _cursor.getLong(_cursorIndexOfTimestamp);
            _result = new WellnessScore(_tmpId,_tmpUserId,_tmpScore,_tmpRiskLevel,_tmpScreenTimePenalty,_tmpLateNightPenalty,_tmpAddictionScore,_tmpMoodWeight,_tmpAnomalyPenalty,_tmpDateKey,_tmpTimestamp);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getByDate(final String userId, final String dateKey,
      final Continuation<? super WellnessScore> $completion) {
    final String _sql = "SELECT * FROM wellness_scores WHERE userId = ? AND dateKey = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, userId);
    _argIndex = 2;
    _statement.bindString(_argIndex, dateKey);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<WellnessScore>() {
      @Override
      @Nullable
      public WellnessScore call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfScore = CursorUtil.getColumnIndexOrThrow(_cursor, "score");
          final int _cursorIndexOfRiskLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "riskLevel");
          final int _cursorIndexOfScreenTimePenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "screenTimePenalty");
          final int _cursorIndexOfLateNightPenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "lateNightPenalty");
          final int _cursorIndexOfAddictionScore = CursorUtil.getColumnIndexOrThrow(_cursor, "addictionScore");
          final int _cursorIndexOfMoodWeight = CursorUtil.getColumnIndexOrThrow(_cursor, "moodWeight");
          final int _cursorIndexOfAnomalyPenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "anomalyPenalty");
          final int _cursorIndexOfDateKey = CursorUtil.getColumnIndexOrThrow(_cursor, "dateKey");
          final int _cursorIndexOfTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "timestamp");
          final WellnessScore _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUserId;
            _tmpUserId = _cursor.getString(_cursorIndexOfUserId);
            final int _tmpScore;
            _tmpScore = _cursor.getInt(_cursorIndexOfScore);
            final String _tmpRiskLevel;
            _tmpRiskLevel = _cursor.getString(_cursorIndexOfRiskLevel);
            final int _tmpScreenTimePenalty;
            _tmpScreenTimePenalty = _cursor.getInt(_cursorIndexOfScreenTimePenalty);
            final int _tmpLateNightPenalty;
            _tmpLateNightPenalty = _cursor.getInt(_cursorIndexOfLateNightPenalty);
            final int _tmpAddictionScore;
            _tmpAddictionScore = _cursor.getInt(_cursorIndexOfAddictionScore);
            final int _tmpMoodWeight;
            _tmpMoodWeight = _cursor.getInt(_cursorIndexOfMoodWeight);
            final int _tmpAnomalyPenalty;
            _tmpAnomalyPenalty = _cursor.getInt(_cursorIndexOfAnomalyPenalty);
            final String _tmpDateKey;
            _tmpDateKey = _cursor.getString(_cursorIndexOfDateKey);
            final long _tmpTimestamp;
            _tmpTimestamp = _cursor.getLong(_cursorIndexOfTimestamp);
            _result = new WellnessScore(_tmpId,_tmpUserId,_tmpScore,_tmpRiskLevel,_tmpScreenTimePenalty,_tmpLateNightPenalty,_tmpAddictionScore,_tmpMoodWeight,_tmpAnomalyPenalty,_tmpDateKey,_tmpTimestamp);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public LiveData<List<WellnessScore>> getWeeklyScores(final String userId, final String fromDate) {
    final String _sql = "\n"
            + "        SELECT * FROM wellness_scores \n"
            + "        WHERE userId = ? AND dateKey >= ? \n"
            + "        ORDER BY dateKey DESC\n"
            + "    ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, userId);
    _argIndex = 2;
    _statement.bindString(_argIndex, fromDate);
    return __db.getInvalidationTracker().createLiveData(new String[] {"wellness_scores"}, false, new Callable<List<WellnessScore>>() {
      @Override
      @Nullable
      public List<WellnessScore> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfScore = CursorUtil.getColumnIndexOrThrow(_cursor, "score");
          final int _cursorIndexOfRiskLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "riskLevel");
          final int _cursorIndexOfScreenTimePenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "screenTimePenalty");
          final int _cursorIndexOfLateNightPenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "lateNightPenalty");
          final int _cursorIndexOfAddictionScore = CursorUtil.getColumnIndexOrThrow(_cursor, "addictionScore");
          final int _cursorIndexOfMoodWeight = CursorUtil.getColumnIndexOrThrow(_cursor, "moodWeight");
          final int _cursorIndexOfAnomalyPenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "anomalyPenalty");
          final int _cursorIndexOfDateKey = CursorUtil.getColumnIndexOrThrow(_cursor, "dateKey");
          final int _cursorIndexOfTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "timestamp");
          final List<WellnessScore> _result = new ArrayList<WellnessScore>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final WellnessScore _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUserId;
            _tmpUserId = _cursor.getString(_cursorIndexOfUserId);
            final int _tmpScore;
            _tmpScore = _cursor.getInt(_cursorIndexOfScore);
            final String _tmpRiskLevel;
            _tmpRiskLevel = _cursor.getString(_cursorIndexOfRiskLevel);
            final int _tmpScreenTimePenalty;
            _tmpScreenTimePenalty = _cursor.getInt(_cursorIndexOfScreenTimePenalty);
            final int _tmpLateNightPenalty;
            _tmpLateNightPenalty = _cursor.getInt(_cursorIndexOfLateNightPenalty);
            final int _tmpAddictionScore;
            _tmpAddictionScore = _cursor.getInt(_cursorIndexOfAddictionScore);
            final int _tmpMoodWeight;
            _tmpMoodWeight = _cursor.getInt(_cursorIndexOfMoodWeight);
            final int _tmpAnomalyPenalty;
            _tmpAnomalyPenalty = _cursor.getInt(_cursorIndexOfAnomalyPenalty);
            final String _tmpDateKey;
            _tmpDateKey = _cursor.getString(_cursorIndexOfDateKey);
            final long _tmpTimestamp;
            _tmpTimestamp = _cursor.getLong(_cursorIndexOfTimestamp);
            _item = new WellnessScore(_tmpId,_tmpUserId,_tmpScore,_tmpRiskLevel,_tmpScreenTimePenalty,_tmpLateNightPenalty,_tmpAddictionScore,_tmpMoodWeight,_tmpAnomalyPenalty,_tmpDateKey,_tmpTimestamp);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public LiveData<List<WellnessScore>> getHistoryScores(final String userId,
      final String fromDate) {
    final String _sql = "\n"
            + "        SELECT * FROM wellness_scores \n"
            + "        WHERE userId = ? AND dateKey >= ? \n"
            + "        ORDER BY dateKey DESC\n"
            + "    ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, userId);
    _argIndex = 2;
    _statement.bindString(_argIndex, fromDate);
    return __db.getInvalidationTracker().createLiveData(new String[] {"wellness_scores"}, false, new Callable<List<WellnessScore>>() {
      @Override
      @Nullable
      public List<WellnessScore> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfScore = CursorUtil.getColumnIndexOrThrow(_cursor, "score");
          final int _cursorIndexOfRiskLevel = CursorUtil.getColumnIndexOrThrow(_cursor, "riskLevel");
          final int _cursorIndexOfScreenTimePenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "screenTimePenalty");
          final int _cursorIndexOfLateNightPenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "lateNightPenalty");
          final int _cursorIndexOfAddictionScore = CursorUtil.getColumnIndexOrThrow(_cursor, "addictionScore");
          final int _cursorIndexOfMoodWeight = CursorUtil.getColumnIndexOrThrow(_cursor, "moodWeight");
          final int _cursorIndexOfAnomalyPenalty = CursorUtil.getColumnIndexOrThrow(_cursor, "anomalyPenalty");
          final int _cursorIndexOfDateKey = CursorUtil.getColumnIndexOrThrow(_cursor, "dateKey");
          final int _cursorIndexOfTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "timestamp");
          final List<WellnessScore> _result = new ArrayList<WellnessScore>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final WellnessScore _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpUserId;
            _tmpUserId = _cursor.getString(_cursorIndexOfUserId);
            final int _tmpScore;
            _tmpScore = _cursor.getInt(_cursorIndexOfScore);
            final String _tmpRiskLevel;
            _tmpRiskLevel = _cursor.getString(_cursorIndexOfRiskLevel);
            final int _tmpScreenTimePenalty;
            _tmpScreenTimePenalty = _cursor.getInt(_cursorIndexOfScreenTimePenalty);
            final int _tmpLateNightPenalty;
            _tmpLateNightPenalty = _cursor.getInt(_cursorIndexOfLateNightPenalty);
            final int _tmpAddictionScore;
            _tmpAddictionScore = _cursor.getInt(_cursorIndexOfAddictionScore);
            final int _tmpMoodWeight;
            _tmpMoodWeight = _cursor.getInt(_cursorIndexOfMoodWeight);
            final int _tmpAnomalyPenalty;
            _tmpAnomalyPenalty = _cursor.getInt(_cursorIndexOfAnomalyPenalty);
            final String _tmpDateKey;
            _tmpDateKey = _cursor.getString(_cursorIndexOfDateKey);
            final long _tmpTimestamp;
            _tmpTimestamp = _cursor.getLong(_cursorIndexOfTimestamp);
            _item = new WellnessScore(_tmpId,_tmpUserId,_tmpScore,_tmpRiskLevel,_tmpScreenTimePenalty,_tmpLateNightPenalty,_tmpAddictionScore,_tmpMoodWeight,_tmpAnomalyPenalty,_tmpDateKey,_tmpTimestamp);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getAverageScore(final String userId, final String fromDate,
      final Continuation<? super Float> $completion) {
    final String _sql = "SELECT AVG(score) FROM wellness_scores WHERE userId = ? AND dateKey >= ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, userId);
    _argIndex = 2;
    _statement.bindString(_argIndex, fromDate);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Float>() {
      @Override
      @Nullable
      public Float call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Float _result;
          if (_cursor.moveToFirst()) {
            final Float _tmp;
            if (_cursor.isNull(0)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getFloat(0);
            }
            _result = _tmp;
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
