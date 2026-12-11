package edu.hitsz.aircraftwarplus.rank;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import edu.hitsz.aircraftwar.protocol.Protocol;
import edu.hitsz.aircraftwar.protocol.RankEntry;
import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.aircraftwarplus.network.RankClient;
import edu.hitsz.aircraftwarplus.network.ServerEndpoint;
import edu.hitsz.aircraftwarplus.network.ServerPicker;
import edu.hitsz.aircraftwarplus.ui.GameUi;
import edu.hitsz.application.mode.GameOverInfo;
import edu.hitsz.dao.GameDifficulty;
import edu.hitsz.dao.ScoreRecord;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class OnlineLeaderboardActivity extends Activity {
    private static final String EXTRA_DIFFICULTY = "difficulty";
    private static final String EXTRA_NAME = "name";
    private static final String EXTRA_ROUND = "round";
    private static final String EXTRA_SCORE = "score";
    private static final String EXTRA_RANK_HOST = "rank_host";
    private static final String EXTRA_RANK_SCHEME = "rank_scheme";
    private static final String EXTRA_RANK_PORT = "rank_port";
    private static final String STATE_UPLOADED = "uploaded";

    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private GameDifficulty difficulty;
    private RankAdapter adapter;
    private TextView status;
    private Button retry;
    private ServerPicker picker;
    private ServerEndpoint matchEndpoint;
    private RankEntry pendingScore;
    private boolean uploaded;

    public static Intent intent(Context context, GameDifficulty difficulty) {
        return new Intent(context, OnlineLeaderboardActivity.class)
                .putExtra(EXTRA_DIFFICULTY, difficulty.name());
    }

    public static Intent saveAndUpload(Context context, GameOverInfo result, String playerName, String roundId) {
        return intent(context, result.difficulty())
                .putExtra(EXTRA_NAME, playerName)
                .putExtra(EXTRA_ROUND, roundId)
                .putExtra(EXTRA_SCORE, result.score());
    }

    public static Intent saveAndUpload(Context context, GameOverInfo result, String playerName, String roundId,
                                ServerEndpoint endpoint) {
        return saveAndUpload(context, result, playerName, roundId)
                .putExtra(EXTRA_RANK_HOST, endpoint.host())
                .putExtra(EXTRA_RANK_SCHEME, endpoint.rankScheme())
                .putExtra(EXTRA_RANK_PORT, endpoint.rankPort());
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent intent = getIntent();
        difficulty = GameUi.parseDifficulty(intent.getStringExtra(EXTRA_DIFFICULTY));
        String host = intent.getStringExtra(EXTRA_RANK_HOST);
        if (host != null) {
            matchEndpoint = new ServerEndpoint(host, host, Protocol.MATCH_PORT,
                    intent.getStringExtra(EXTRA_RANK_SCHEME),
                    intent.getIntExtra(EXTRA_RANK_PORT, Protocol.RANK_PORT));
        }
        uploaded = state != null && state.getBoolean(STATE_UPLOADED);
        String id = intent.getStringExtra(EXTRA_ROUND);
        if (!uploaded && id != null) {
            pendingScore = new RankEntry(id, intent.getStringExtra(EXTRA_NAME), difficulty.name(),
                    intent.getIntExtra(EXTRA_SCORE, 0), null);
        }
        FrameLayout root = GameUi.createContent(this);
        getLayoutInflater().inflate(R.layout.activity_leaderboard, root, true);
        TextView title = findViewById(R.id.rank_title);
        title.setText(getString(R.string.online_rank_title, getString(GameUi.difficultyLabel(difficulty))));
        status = findViewById(R.id.rank_status);
        retry = findViewById(R.id.refresh_scores);
        retry.setOnClickListener(view -> refresh());
        findViewById(R.id.return_to_menu).setOnClickListener(view -> finish());
        ListView list = findViewById(R.id.rank_list);
        adapter = new RankAdapter(getLayoutInflater(), null);
        list.setEmptyView(status);
        list.setAdapter(adapter);
        picker = new ServerPicker(this);
        refresh();
    }

    private void refresh() {
        retry.setVisibility(View.GONE);
        RankEntry entry = pendingScore;
        if (entry == null) {
            connect();
            return;
        }
        status.setText(R.string.saving_local_score);
        network.execute(() -> {
            try (RankDbHelper database = new RankDbHelper(getApplicationContext())) {
                SqliteScoreRecordDao dao = new SqliteScoreRecordDao(database, difficulty);
                ScoreRecord saved = dao.recordRound(entry.roundId(), new ScoreRecord(entry.name(), entry.score(), null));
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        pendingScore = new RankEntry(entry.roundId(), saved.getPlayerName(),
                                difficulty.name(), saved.getScore(), null);
                        connect();
                    }
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> unavailable(R.string.score_database_error));
            }
        });
    }

    private void connect() {
        status.setText(R.string.finding_server);
        if (matchEndpoint == null) {
            picker.select(this::load, () -> unavailable(pendingScore == null
                    ? R.string.server_not_found : R.string.score_saved_server_not_found));
        } else {
            load(matchEndpoint);
        }
    }

    private void load(ServerEndpoint endpoint) {
        RankEntry upload = pendingScore;
        status.setText(upload == null ? R.string.loading_scores : R.string.uploading_score);
        network.execute(() -> {
            RankClient client = new RankClient(endpoint);
            if (upload != null) {
                try {
                    client.upload(upload);
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            pendingScore = null;
                            uploaded = true;
                            Toast.makeText(this, R.string.score_uploaded, Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (IOException | RuntimeException exception) {
                    runOnUiThread(() -> unavailable(R.string.score_upload_failed));
                    return;
                }
            }
            try {
                List<ScoreRecord> scores = toRecords(client.list(difficulty.name()));
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        status.setText(R.string.no_scores);
                        adapter.show(scores);
                        retry.setText(R.string.refresh_scores);
                        retry.setVisibility(View.VISIBLE);
                    }
                });
            } catch (IOException | RuntimeException exception) {
                runOnUiThread(() -> unavailable(R.string.online_rank_unavailable));
            }
        });
    }

    private List<ScoreRecord> toRecords(List<RankEntry> entries) {
        List<ScoreRecord> records = new ArrayList<>(entries.size());
        for (RankEntry entry : entries) {
            LocalDateTime time = LocalDateTime.ofInstant(Instant.parse(entry.recordedAt()), ZoneId.systemDefault());
            records.add(new ScoreRecord(entry.name(), entry.score(), time));
        }
        return records;
    }

    private void unavailable(int message) {
        if (!isFinishing() && !isDestroyed()) {
            adapter.show(List.of());
            status.setText(message);
            retry.setText(R.string.retry);
            retry.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putBoolean(STATE_UPLOADED, uploaded);
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onDestroy() {
        picker.close();
        network.shutdown();
        super.onDestroy();
    }
}
