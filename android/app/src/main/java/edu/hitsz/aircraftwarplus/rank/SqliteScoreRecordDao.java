package edu.hitsz.aircraftwarplus.rank;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;

import edu.hitsz.dao.GameDifficulty;
import edu.hitsz.dao.ScoreRecord;
import edu.hitsz.dao.ScoreRecordDao;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static edu.hitsz.aircraftwarplus.rank.RankDbHelper.SCORES;

final class SqliteScoreRecordDao implements ScoreRecordDao {
    private final RankDbHelper helper;
    private final String difficulty;

    SqliteScoreRecordDao(RankDbHelper helper, GameDifficulty difficulty) {
        this.helper = helper;
        this.difficulty = difficulty.name();
    }

    @Override
    public List<ScoreRecord> getAllRecords() {
        List<ScoreRecord> records = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().query(SCORES,
                new String[]{"_id", "player_name", "score", "recorded_at"},
                "difficulty = ?", new String[]{difficulty}, null, null, "_id ASC")) {
            while (cursor.moveToNext()) {
                records.add(new StoredRecord(cursor.getLong(0), cursor.getString(1),
                        cursor.getInt(2), LocalDateTime.parse(cursor.getString(3))));
            }
        }
        return records;
    }

    @Override
    public void addRecord(ScoreRecord record) {
        if (record != null) {
            helper.getWritableDatabase().insertOrThrow(SCORES, null, valuesFor(record));
        }
    }

    ScoreRecord recordRound(String roundId, ScoreRecord record) {
        ContentValues values = valuesFor(record);
        values.put("round_id", roundId);
        SQLiteDatabase database = helper.getWritableDatabase();
        if (database.insertWithOnConflict(SCORES, null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1) {
            return record;
        }
        try (Cursor cursor = database.query(SCORES, new String[]{"player_name", "score", "recorded_at"},
                "round_id = ? AND difficulty = ?", new String[]{roundId, difficulty}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return new ScoreRecord(cursor.getString(0), cursor.getInt(1), LocalDateTime.parse(cursor.getString(2)));
            }
        }
        throw new SQLException("无法保存对局成绩");
    }

    @Override
    public boolean deleteRecord(ScoreRecord record) {
        if (record == null) {
            return false;
        }
        SQLiteDatabase database = helper.getWritableDatabase();
        if (record instanceof StoredRecord stored) {
            return database.delete(SCORES, "_id = ? AND difficulty = ?",
                    new String[]{Long.toString(stored.id), difficulty}) > 0;
        }
        return database.delete(SCORES, """
                _id = (SELECT _id FROM scores
                    WHERE difficulty = ? AND player_name = ? AND score = ? AND recorded_at = ?
                    ORDER BY _id LIMIT 1)
                """, new String[]{difficulty, record.getPlayerName(), Integer.toString(record.getScore()),
                record.getRecordTime().toString()}) > 0;
    }

    static long idOf(ScoreRecord record) {
        return ((StoredRecord) record).id;
    }

    private ContentValues valuesFor(ScoreRecord record) {
        ContentValues values = new ContentValues();
        values.put("difficulty", difficulty);
        values.put("player_name", record.getPlayerName());
        values.put("score", record.getScore());
        values.put("recorded_at", record.getRecordTime().toString());
        return values;
    }

    private static final class StoredRecord extends ScoreRecord {
        private final long id;

        private StoredRecord(long id, String playerName, int score, LocalDateTime recordTime) {
            super(playerName, score, recordTime);
            this.id = id;
        }
    }
}
