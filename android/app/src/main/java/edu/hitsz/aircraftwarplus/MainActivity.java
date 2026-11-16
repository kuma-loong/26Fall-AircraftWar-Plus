package edu.hitsz.aircraftwarplus;

import android.app.Activity;
import android.os.Bundle;

import edu.hitsz.dao.GameDifficulty;

public class MainActivity extends Activity {
    private BaseGame game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        game = new BaseGame(this, GameDifficulty.EASY);
        setContentView(game);
    }

    @Override
    protected void onResume() {
        super.onResume();
        game.setActive(true);
    }

    @Override
    protected void onPause() {
        game.setActive(false);
        super.onPause();
    }
}
