package edu.hitsz.aircraftwarplus;

import android.content.Context;
import android.content.SharedPreferences;

import edu.hitsz.dao.GameDifficulty;

final class GamePreferences {
    private static final String DIFFICULTY = "difficulty";
    private static final String MUSIC = "music";
    private final SharedPreferences preferences;

    GamePreferences(Context context) {
        preferences = context.getSharedPreferences("game_settings", Context.MODE_PRIVATE);
    }

    GameDifficulty getDifficulty() {
        return GameUi.parseDifficulty(preferences.getString(DIFFICULTY, null));
    }

    void setDifficulty(GameDifficulty difficulty) {
        preferences.edit().putString(DIFFICULTY, difficulty.name()).apply();
    }

    boolean isMusicEnabled() {
        return preferences.getBoolean(MUSIC, true);
    }

    void setMusicEnabled(boolean enabled) {
        preferences.edit().putBoolean(MUSIC, enabled).apply();
    }
}
