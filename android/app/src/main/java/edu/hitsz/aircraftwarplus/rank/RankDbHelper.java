package edu.hitsz.aircraftwarplus.rank;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

final class RankDbHelper extends SQLiteOpenHelper {
    static final String SCORES = "scores";

    RankDbHelper(Context context) {
        super(context.getApplicationContext(), "leaderboard.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase database) {
        database.execSQL("""
                CREATE TABLE scores (
                    _id INTEGER PRIMARY KEY AUTOINCREMENT,
                    difficulty TEXT NOT NULL,
                    player_name TEXT NOT NULL,
                    score INTEGER NOT NULL,
                    recorded_at TEXT NOT NULL,
                    round_id TEXT UNIQUE
                )
                """);
        database.execSQL("CREATE INDEX scores_by_difficulty ON scores (difficulty)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        throw new IllegalStateException("缺少排行榜数据库升级路径 " + oldVersion + " → " + newVersion);
    }
}
