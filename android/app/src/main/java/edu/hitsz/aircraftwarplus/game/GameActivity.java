package edu.hitsz.aircraftwarplus.game;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.FrameLayout;

import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.aircraftwarplus.rank.LeaderboardActivity;
import edu.hitsz.aircraftwarplus.rank.OnlineLeaderboardActivity;
import edu.hitsz.aircraftwarplus.rank.ScoreSaveDialog;
import edu.hitsz.aircraftwarplus.settings.GamePreferences;
import edu.hitsz.aircraftwarplus.ui.GameUi;
import edu.hitsz.application.mode.GameOverInfo;
import edu.hitsz.dao.GameDifficulty;

import java.util.UUID;

public class GameActivity extends Activity {
    public static final String EXTRA_DIFFICULTY = "difficulty";
    private static final String STATE_ROUND = "round_id";
    private static final String STATE_SCORE = "result_score";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private BaseGame game;
    private GameAudio audio;
    private GameOverInfo result;
    private String roundId;
    private AlertDialog resultDialog;

    public static Intent intent(Context context, GameDifficulty difficulty) {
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
        FrameLayout root = GameUi.createContent(this);
        root.addView(game, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_SCORE)) {
            result = new GameOverInfo(difficulty, savedInstanceState.getInt(STATE_SCORE));
            roundId = savedInstanceState.getString(STATE_ROUND);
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
            outState.putString(STATE_ROUND, roundId);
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
            roundId = UUID.randomUUID().toString();
            showResult();
        }
    }

    private void showResult() {
        if (resultDialog != null) {
            return;
        }
        resultDialog = ScoreSaveDialog.create(this, result,
                name -> {
                    startActivity(LeaderboardActivity.scoredRound(this, result, name, roundId));
                    finish();
                },
                name -> {
                    startActivity(OnlineLeaderboardActivity.upload(this, result, name, roundId));
                    finish();
                })
                .setTitle(R.string.game_over)
                .setCancelable(false)
                .setNegativeButton(R.string.return_to_menu, (dialog, which) -> finish())
                .show();
    }
}
