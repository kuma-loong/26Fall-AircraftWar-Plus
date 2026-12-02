package edu.hitsz.aircraftwarplus.settings;

import android.content.Context;
import android.content.SharedPreferences;

import edu.hitsz.aircraftwarplus.ui.GameUi;
import edu.hitsz.dao.GameDifficulty;

public final class GamePreferences {
    private static final String DIFFICULTY = "difficulty";
    private static final String MUSIC = "music";
    private final SharedPreferences preferences;

    public GamePreferences(Context context) {
        preferences = context.getSharedPreferences("game_settings", Context.MODE_PRIVATE);
    }

    public GameDifficulty getDifficulty() {
        return GameUi.parseDifficulty(preferences.getString(DIFFICULTY, null));
    }

    public void setDifficulty(GameDifficulty difficulty) {
        preferences.edit().putString(DIFFICULTY, difficulty.name()).apply();
    }

    public boolean isMusicEnabled() {
        return preferences.getBoolean(MUSIC, true);
    }

    public void setMusicEnabled(boolean enabled) {
        preferences.edit().putBoolean(MUSIC, enabled).apply();
    }
}
