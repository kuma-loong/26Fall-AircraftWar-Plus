package edu.hitsz.aircraftwarplus.rank;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.database.SQLException;
import android.os.Bundle;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.aircraftwarplus.game.GameActivity;
import edu.hitsz.aircraftwarplus.ui.GameUi;
import edu.hitsz.dao.GameDifficulty;
import edu.hitsz.dao.ScoreBoardService;
import edu.hitsz.dao.ScoreRecord;
import edu.hitsz.application.mode.GameOverInfo;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LeaderboardActivity extends Activity {
    private static final String EXTRA_ROUND = "round";
    private static final String EXTRA_NAME = "player_name";
    private static final String EXTRA_SCORE = "score";
    private static final String STATE_SAVED = "score_saved";
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private RankDbHelper helper;
    private SqliteScoreRecordDao dao;
    private ScoreBoardService service;
    private RankAdapter adapter;
    private TextView status;
    private boolean scoreSaved;

    public static Intent intent(Context context, GameDifficulty difficulty) {
        return new Intent(context, LeaderboardActivity.class)
                .putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty.name());
    }

    public static Intent scoredRound(Context context, GameOverInfo result, String playerName) {
        return intent(context, result.difficulty())
                .putExtra(EXTRA_ROUND, UUID.randomUUID().toString())
                .putExtra(EXTRA_NAME, playerName)
                .putExtra(EXTRA_SCORE, result.score());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = getIntent();
        GameDifficulty difficulty = GameUi.parseDifficulty(intent.getStringExtra(GameActivity.EXTRA_DIFFICULTY));
        scoreSaved = savedInstanceState != null && savedInstanceState.getBoolean(STATE_SAVED);

        ViewGroup root = GameUi.createContent(this);
        getLayoutInflater().inflate(R.layout.activity_leaderboard, root, true);
        TextView title = findViewById(R.id.rank_title);
        title.setText(getString(R.string.rank_title, getString(GameUi.difficultyLabel(difficulty))));
        status = findViewById(R.id.rank_status);
        ListView list = findViewById(R.id.rank_list);
        adapter = new RankAdapter(getLayoutInflater(), this::confirmDelete);
        list.setEmptyView(status);
        list.setAdapter(adapter);
        findViewById(R.id.return_to_menu).setOnClickListener(view -> finish());

        helper = new RankDbHelper(this);
        dao = new SqliteScoreRecordDao(helper, difficulty);
        service = new ScoreBoardService(difficulty, dao);
        String round = scoreSaved ? null : intent.getStringExtra(EXTRA_ROUND);
        String name = intent.getStringExtra(EXTRA_NAME);
        int score = intent.getIntExtra(EXTRA_SCORE, 0);
        refresh(() -> {
            if (round != null) {
                dao.recordRound(round, new ScoreRecord(name, score, null));
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(STATE_SAVED, scoreSaved);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        databaseExecutor.execute(helper::close);
        databaseExecutor.shutdown();
        super.onDestroy();
    }

    private void confirmDelete(ScoreRecord record) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_score)
                .setMessage(getString(R.string.delete_score_prompt, record.getPlayerName()))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.delete_score, (dialog, which) ->
                        refresh(() -> dao.deleteRecord(record)))
                .show();
    }

    private void refresh(Runnable change) {
        databaseExecutor.execute(() -> {
            try {
                change.run();
                List<ScoreRecord> records = service.getSortedRecords();
                runOnUiThread(() -> {
                    if (!isDestroyed()) {
                        scoreSaved = true;
                        status.setText(R.string.no_scores);
                        adapter.show(records);
                    }
                });
            } catch (SQLException exception) {
                Log.e("Leaderboard", "无法访问本地排行榜", exception);
                runOnUiThread(() -> {
                    if (!isDestroyed()) {
                        status.setText(R.string.score_database_error);
                        Toast.makeText(this, R.string.score_database_error, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }
}
