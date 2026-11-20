package edu.hitsz.aircraftwarplus;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import edu.hitsz.application.mode.GameOverInfo;
import edu.hitsz.dao.GameDifficulty;

public class GameActivity extends Activity {
    static final String EXTRA_DIFFICULTY = "difficulty";
    private static final String STATE_SCORE = "result_score";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private BaseGame game;
    private GameAudio audio;
    private GameOverInfo result;
    private AlertDialog resultDialog;

    static Intent intent(Context context, GameDifficulty difficulty) {
        return new Intent(context, GameActivity.class).putExtra(EXTRA_DIFFICULTY, difficulty.name());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        GameDifficulty difficulty = GameUi.parseDifficulty(getIntent().getStringExtra(EXTRA_DIFFICULTY));
        audio = new GameAudio(this, new GamePreferences(this).isMusicEnabled());
        game = new BaseGame(this, difficulty,
                event -> mainHandler.post(() -> onGameOver(event)),
                sound -> mainHandler.post(() -> audio.onSound(sound)));
        GameUi.setContent(this, game);

        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_SCORE)) {
            result = new GameOverInfo(difficulty, savedInstanceState.getInt(STATE_SCORE));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (result == null) {
            audio.setActive(true);
            game.setActive(true);
        } else {
            showResult();
        }
    }

    @Override
    protected void onPause() {
        game.setActive(false);
        audio.setActive(false);
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (result != null) {
            outState.putInt(STATE_SCORE, result.score());
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        audio.release();
        if (resultDialog != null) {
            resultDialog.dismiss();
        }
        super.onDestroy();
    }

    private void onGameOver(GameOverInfo event) {
        if (result == null && !isFinishing()) {
            result = event;
            showResult();
        }
    }

    private void showResult() {
        if (resultDialog == null) {
            resultDialog = new AlertDialog.Builder(this)
                    .setTitle(R.string.game_over)
                    .setMessage(getString(R.string.final_score, result.score()))
                    .setCancelable(false)
                    .setPositiveButton(R.string.return_to_menu, (dialog, which) -> finish())
                    .show();
        }
    }
}
