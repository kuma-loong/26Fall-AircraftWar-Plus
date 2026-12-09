package edu.hitsz.aircraftwarplus.match;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

import edu.hitsz.aircraftwar.protocol.Message;
import edu.hitsz.aircraftwar.protocol.RoomState;
import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.aircraftwarplus.game.BaseGame;
import edu.hitsz.aircraftwarplus.game.GameAudio;
import edu.hitsz.aircraftwarplus.game.SpectatorView;
import edu.hitsz.aircraftwarplus.network.MatchClient;
import edu.hitsz.aircraftwarplus.network.ServerEndpoint;
import edu.hitsz.aircraftwarplus.network.ServerPicker;
import edu.hitsz.aircraftwarplus.rank.LeaderboardActivity;
import edu.hitsz.aircraftwarplus.rank.OnlineLeaderboardActivity;
import edu.hitsz.aircraftwarplus.rank.ScoreSaveDialog;
import edu.hitsz.aircraftwarplus.settings.GamePreferences;
import edu.hitsz.aircraftwarplus.ui.GameUi;
import edu.hitsz.application.mode.GameOverInfo;
import edu.hitsz.dao.GameDifficulty;

import java.util.UUID;

public final class MatchActivity extends Activity {
    private static final String EXTRA_DIFFICULTY = "difficulty";
    private enum Phase { CONNECTING, LOBBY, PLAYING, WAITING, SPECTATING, ENDED }

    private final Handler main = new Handler(Looper.getMainLooper());
    private Phase phase = Phase.CONNECTING;
    private ServerPicker picker;
    private ServerEndpoint matchEndpoint;
    private MatchClient client;
    private GameDifficulty selection;
    private RoomState room;
    private BaseGame game;
    private GameAudio audio;
    private SpectatorView spectator;
    private boolean spectateRequested;
    private FrameLayout surface;
    private View panel;
    private TextView status;
    private TextView scores;
    private TextView finalScores;
    private Button save;
    private AlertDialog saveDialog;
    private Button action;
    private Button exit;

    public static Intent intent(Context context, GameDifficulty difficulty) {
        return new Intent(context, MatchActivity.class).putExtra(EXTRA_DIFFICULTY, difficulty.name());
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        selection = GameUi.parseDifficulty(getIntent().getStringExtra(EXTRA_DIFFICULTY));
        FrameLayout root = GameUi.createContent(this);
        getLayoutInflater().inflate(R.layout.activity_match, root, true);
        surface = findViewById(R.id.match_surface);
        panel = findViewById(R.id.match_panel);
        status = findViewById(R.id.match_status);
        scores = findViewById(R.id.match_scores);
        finalScores = findViewById(R.id.match_final_scores);
        save = findViewById(R.id.match_save);
        action = findViewById(R.id.match_action);
        exit = findViewById(R.id.match_exit);
        exit.setOnClickListener(view -> leaveView());
        picker = new ServerPicker(this);
        findServer();
    }

    private void findServer() {
        phase = Phase.CONNECTING;
        room = null;
        scores.setVisibility(View.GONE);
        showPanel(getString(R.string.finding_server), 0, null);
        picker.select(endpoint -> {
            matchEndpoint = endpoint;
            status.setText(R.string.connecting_server);
            MatchClient session = new MatchClient();
            client = session;
            session.connect(endpoint, selection.name(),
                    message -> main.post(() -> {
                        if (client == session && !isFinishing()) {
                            receive(message);
                        }
                    }),
                    () -> main.post(() -> {
                        if (client == session && !isFinishing() && phase != Phase.ENDED) {
                            end(phase == Phase.CONNECTING ? R.string.server_unreachable : R.string.match_interrupted, true);
                        }
                    }));
        }, () -> end(R.string.server_not_found, true));
    }

    private void receive(Message message) {
        switch (message.type()) {
            case ROOM -> updateRoom(message.room());
            case START -> startRound(message.room());
            case RESULT -> result(message.room());
            case INTERRUPTED -> end(R.string.match_interrupted, true);
            case SPECTATE_START -> startSpectating();
            case SPECTATE_STOP -> {
                if (game != null) {
                    game.setObserver(null);
                }
            }
            case SPECTATE_FRAME -> {
                if (spectator != null) {
                    spectator.showFrame(message.frame());
                }
            }
            case REJECTED -> end("FULL".equals(message.reason())
                    ? R.string.room_full : R.string.server_incompatible, true);
            default -> { }
        }
    }

    private void updateRoom(RoomState state) {
        if (phase == Phase.ENDED) {
            return;
        }
        room = state;
        updateScores();
        if (phase == Phase.WAITING) {
            showWaiting();
        } else if (phase == Phase.CONNECTING || phase == Phase.LOBBY) {
            phase = Phase.LOBBY;
            String difficulty = getString(GameUi.difficultyLabel(GameUi.parseDifficulty(room.difficulty())));
            if (room.opponent() == null) {
                showPanel(getString(R.string.room_waiting, difficulty), 0, null);
            } else {
                String detail = getString(R.string.room_ready_status, difficulty,
                        getString(room.self().ready() ? R.string.ready_yes : R.string.ready_no),
                        getString(room.opponent().ready() ? R.string.ready_yes : R.string.ready_no));
                showPanel(detail, room.self().ready() ? 0 : R.string.match_ready, () -> {
                    action.setEnabled(false);
                    client.send(Message.signal(Message.Type.READY));
                });
            }
        }
    }

    private void startRound(RoomState state) {
        if (phase != Phase.LOBBY) {
            return;
        }
        phase = Phase.PLAYING;
        room = state;
        updateScores();
        GameDifficulty difficulty = GameUi.parseDifficulty(state.difficulty());
        MatchClient session = client;
        audio = new GameAudio(this, new GamePreferences(this).isMusicEnabled());
        game = new BaseGame(this, difficulty, result -> main.post(() -> {
            if (phase == Phase.PLAYING && client == session) {
                phase = Phase.WAITING;
                game.setObserver(null);
                session.send(Message.score(Message.Type.FINISH, result.score()));
                showWaiting();
            }
        }), sound -> main.post(() -> {
            if (audio != null && client == session) {
                audio.onSound(sound);
            }
        }), score -> session.send(Message.score(Message.Type.SCORE, score)));
        surface.addView(game, new FrameLayout.LayoutParams(-1, -1));
        panel.setVisibility(View.GONE);
        surface.setVisibility(View.VISIBLE);
        audio.setActive(true);
        game.setActive(true);
    }

    private void showWaiting() {
        boolean canSpectate = !spectateRequested && room != null
                && room.opponent() != null && !room.opponent().finished();
        int statusLabel = spectateRequested ? R.string.spectate_loading : R.string.match_waiting_result;
        showPanel(getString(statusLabel), canSpectate ? R.string.spectate : 0, () -> {
            spectateRequested = true;
            client.send(Message.signal(Message.Type.SPECTATE_REQUEST));
            showWaiting();
        });
    }

    private void startSpectating() {
        if (phase == Phase.PLAYING) {
            MatchClient session = client;
            game.setObserver(frame -> session.send(Message.frame(frame)));
        } else if (phase == Phase.WAITING && spectateRequested) {
            phase = Phase.SPECTATING;
            detachGame();
            spectator = new SpectatorView(this, GameUi.parseDifficulty(room.difficulty()));
            surface.addView(spectator, new FrameLayout.LayoutParams(-1, -1));
            panel.setVisibility(View.GONE);
            surface.setVisibility(View.VISIBLE);
            exit.setText(R.string.spectate_exit);
            updateScores();
        }
    }

    private void leaveView() {
        if (phase == Phase.SPECTATING) {
            client.send(Message.signal(Message.Type.SPECTATE_STOP));
            stopSpectatorView();
            phase = Phase.WAITING;
            updateScores();
            showWaiting();
        } else {
            finish();
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        leaveView();
    }

    private void stopSpectatorView() {
        spectateRequested = false;
        if (spectator != null) {
            surface.removeView(spectator);
            spectator = null;
        }
        exit.setText(R.string.return_to_menu);
    }

    private void updateScores() {
        if (room != null) {
            scores.setVisibility(View.VISIBLE);
            RoomState.Player opponent = room.opponent();
            int rival = opponent == null ? 0 : opponent.score();
            int label = R.string.match_scores;
            if (phase == Phase.SPECTATING) {
                label = R.string.spectate_scores;
            } else if (phase == Phase.PLAYING && opponent != null && opponent.finished()) {
                label = R.string.match_opponent_finished;
            }
            scores.setText(getString(label, room.self().score(), rival));
        }
    }

    private void result(RoomState state) {
        phase = Phase.ENDED;
        scores.setVisibility(View.GONE);
        closeRound();
        int outcome = switch (state.outcome()) {
            case WIN -> R.string.match_win;
            case LOSS -> R.string.match_loss;
            case DRAW -> R.string.match_draw;
        };
        showPanel(getString(outcome), R.string.match_again, this::findServer);
        finalScores.setText(getString(R.string.match_scores, state.self().score(), state.opponent().score()));
        finalScores.setVisibility(View.VISIBLE);
        GameOverInfo result = new GameOverInfo(GameUi.parseDifficulty(state.difficulty()), state.self().score());
        String roundId = UUID.randomUUID().toString();
        ServerEndpoint endpoint = matchEndpoint;
        save.setVisibility(View.VISIBLE);
        save.setOnClickListener(view -> saveDialog = ScoreSaveDialog.create(this, result,
                        name -> startActivity(LeaderboardActivity.scoredRound(this, result, name, roundId)),
                        name -> startActivity(OnlineLeaderboardActivity.upload(this, result, name, roundId, endpoint)))
                .setTitle(R.string.save_score)
                .setNegativeButton(android.R.string.cancel, null)
                .show());
    }

    private void showPanel(String text, int actionLabel, Runnable onAction) {
        surface.setVisibility(View.GONE);
        panel.setVisibility(View.VISIBLE);
        status.setText(text);
        finalScores.setVisibility(View.GONE);
        save.setVisibility(View.GONE);
        save.setOnClickListener(null);
        action.setVisibility(actionLabel == 0 ? View.GONE : View.VISIBLE);
        if (actionLabel != 0) {
            action.setText(actionLabel);
            action.setEnabled(true);
            action.setOnClickListener(view -> onAction.run());
        }
    }

    private void end(int reason, boolean retry) {
        phase = Phase.ENDED;
        closeRound();
        showPanel(getString(reason), retry ? R.string.retry : 0, this::findServer);
    }

    private void closeRound() {
        if (client != null) {
            client.close();
            client = null;
        }
        stopSpectatorView();
        detachGame();
    }

    private void detachGame() {
        if (game != null) {
            game.setObserver(null);
            game.setActive(false);
            surface.removeView(game);
            game = null;
        }
        if (audio != null) {
            audio.release();
            audio = null;
        }
    }

    @Override
    protected void onStop() {
        picker.close();
        if (phase != Phase.ENDED) {
            end(R.string.match_interrupted, true);
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (saveDialog != null) {
            saveDialog.dismiss();
        }
        closeRound();
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
