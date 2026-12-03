package edu.hitsz.aircraftwar.server;

import edu.hitsz.aircraftwar.protocol.Message;
import edu.hitsz.aircraftwar.protocol.Protocol;
import edu.hitsz.aircraftwar.protocol.RoomState;
import edu.hitsz.aircraftwar.protocol.SceneFrame;
import edu.hitsz.aircraftwar.protocol.WireConnection;

import java.util.LinkedHashMap;
import java.util.Map;

import static edu.hitsz.aircraftwar.protocol.Message.Type.*;

final class MatchRoom {
    private final Map<WireConnection, Contestant> players = new LinkedHashMap<>();
    private String difficulty;
    private boolean playing;
    private WireConnection spectator;

    synchronized void receive(WireConnection connection, Message message) {
        Contestant player = players.get(connection);
        if (player == null) {
            if (message.type() == JOIN) {
                join(connection, message);
            } else {
                connection.finish(Message.reject("VERSION"));
            }
            return;
        }

        switch (message.type()) {
            case PING -> connection.send(Message.signal(PONG));
            case READY -> ready(player);
            case SCORE, FINISH -> score(player, message);
            case SPECTATE_REQUEST -> startSpectating(connection, player);
            case SPECTATE_STOP -> stopSpectating(connection);
            case SPECTATE_FRAME -> relayFrame(player, message);
            default -> { }
        }
    }

    synchronized void disconnected(WireConnection connection) {
        if (players.remove(connection) == null) {
            return;
        }
        if (playing) {
            players.keySet().forEach(peer -> peer.finish(Message.signal(INTERRUPTED)));
            reset();
        } else {
            players.values().forEach(player -> player.ready = false);
            publish(ROOM);
        }
    }

    private void join(WireConnection connection, Message message) {
        if (!Integer.valueOf(Protocol.VERSION).equals(message.version())
                || !Protocol.validDifficulty(message.difficulty())) {
            connection.finish(Message.reject("VERSION"));
            return;
        }
        if (players.size() == 2) {
            connection.finish(Message.reject("FULL"));
            return;
        }
        if (players.isEmpty()) {
            difficulty = message.difficulty();
        }
        players.put(connection, new Contestant());
        publish(ROOM);
    }

    private void ready(Contestant player) {
        if (playing || players.size() != 2 || player.ready) {
            return;
        }
        player.ready = true;
        playing = players.values().stream().allMatch(member -> member.ready);
        publish(playing ? START : ROOM);
    }

    private void score(Contestant player, Message message) {
        Integer score = message.score();
        if (!playing || player.finished || score == null || score < player.score) {
            return;
        }
        player.score = score;
        player.finished = message.type() == FINISH;
        if (players.values().stream().allMatch(member -> member.finished)) {
            publish(RESULT);
            reset();
        } else {
            publish(ROOM);
        }
    }

    private void startSpectating(WireConnection connection, Contestant player) {
        if (!playing || !player.finished || spectator == connection) {
            return;
        }
        WireConnection source = opponentOf(connection);
        if (source != null && !players.get(source).finished) {
            spectator = connection;
            spectator.send(Message.signal(SPECTATE_START));
            source.send(Message.signal(SPECTATE_START));
        }
    }

    private void stopSpectating(WireConnection connection) {
        if (connection == spectator) {
            spectator = null;
            WireConnection source = opponentOf(connection);
            if (source != null) {
                source.send(Message.signal(SPECTATE_STOP));
            }
        }
    }

    private void relayFrame(Contestant player, Message message) {
        SceneFrame frame = message.frame();
        if (playing && spectator != null && !player.finished && frame != null
                && frame.poses() != null && frame.poses().size() <= 2048) {
            spectator.send(message);
        }
    }

    private WireConnection opponentOf(WireConnection connection) {
        for (WireConnection candidate : players.keySet()) {
            if (candidate != connection) {
                return candidate;
            }
        }
        return null;
    }

    private void publish(Message.Type type) {
        players.forEach((connection, player) -> {
            Contestant opponent = players.get(opponentOf(connection));
            RoomState.Outcome outcome = type == RESULT ? player.outcomeAgainst(opponent) : null;
            RoomState state = new RoomState(difficulty, player.status(),
                    opponent == null ? null : opponent.status(), outcome);
            Message update = Message.room(type, state);
            if (type == RESULT) {
                connection.finish(update);
            } else {
                connection.send(update);
            }
        });
    }

    private void reset() {
        players.clear();
        playing = false;
        spectator = null;
    }

    private static final class Contestant {
        private int score;
        private boolean ready;
        private boolean finished;

        RoomState.Player status() {
            return new RoomState.Player(score, ready, finished);
        }

        RoomState.Outcome outcomeAgainst(Contestant opponent) {
            return switch (Integer.compare(score, opponent.score)) {
                case -1 -> RoomState.Outcome.LOSS;
                case 1 -> RoomState.Outcome.WIN;
                default -> RoomState.Outcome.DRAW;
            };
        }
    }
}
