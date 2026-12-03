package edu.hitsz.aircraftwar.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import edu.hitsz.aircraftwar.protocol.Protocol;
import edu.hitsz.aircraftwar.protocol.RankEntry;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class RankServer implements AutoCloseable {
    private static final int MAX_BODY_BYTES = 4096;
    private final HttpServer server;
    private final ExecutorService requests = Executors.newFixedThreadPool(4);
    private final RankStore store;

    RankServer(int port, RankStore store) throws IOException {
        this.store = store;
        server = HttpServer.create(new InetSocketAddress(port), 16);
        server.setExecutor(requests);
        server.createContext(Protocol.RANK_PATH, this::ranks);
        server.createContext("/health", exchange -> {
            try (exchange) {
                reply(exchange, 200, Map.of("status", "ok", "version", Protocol.VERSION));
            }
        });
    }

    void start() {
        server.start();
    }

    private void ranks(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                if (!exchange.getRequestURI().getPath().equals(Protocol.RANK_PATH)) {
                    reply(exchange, 404, Map.of("error", "not_found"));
                    return;
                }
                switch (exchange.getRequestMethod()) {
                    case "GET" -> list(exchange);
                    case "POST" -> submit(exchange);
                    default -> {
                        exchange.getResponseHeaders().set("Allow", "GET, POST");
                        reply(exchange, 405, Map.of("error", "method_not_allowed"));
                    }
                }
            } catch (SQLException exception) {
                System.getLogger(RankServer.class.getName()).log(
                        System.Logger.Level.ERROR, "无法访问排行榜数据库", exception);
                reply(exchange, 500, Map.of("error", "storage_error"));
            }
        }
    }

    private void list(HttpExchange exchange) throws IOException, SQLException {
        String query = exchange.getRequestURI().getQuery();
        String difficulty = query != null && query.startsWith("difficulty=") ? query.substring(11) : null;
        if (!Protocol.validDifficulty(difficulty)) {
            reply(exchange, 400, Map.of("error", "invalid_difficulty"));
            return;
        }
        reply(exchange, 200, store.top(difficulty));
    }

    private void submit(HttpExchange exchange) throws IOException, SQLException {
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            reply(exchange, 413, Map.of("error", "body_too_large"));
            return;
        }
        RankEntry entry;
        try {
            entry = Protocol.decode(new String(body, StandardCharsets.UTF_8), RankEntry.class);
            if (entry == null || entry.name() == null || entry.name().isBlank()
                    || entry.name().length() > Protocol.NAME_LIMIT
                    || !Protocol.validDifficulty(entry.difficulty())
                    || entry.score() == null || entry.score() < 0 || entry.roundId() == null) {
                throw new IllegalArgumentException("成绩数据无效");
            }
            if (!UUID.fromString(entry.roundId()).toString().equals(entry.roundId())) {
                throw new IllegalArgumentException("对局标识无效");
            }
        } catch (RuntimeException exception) {
            reply(exchange, 400, Map.of("error", "invalid_score"));
            return;
        }
        store.save(entry);
        reply(exchange, 200, Map.of("status", "ok"));
    }

    private static void reply(HttpExchange exchange, int status, Object value) throws IOException {
        byte[] body = Protocol.encode(value).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }

    @Override
    public void close() {
        server.stop(0);
        requests.shutdownNow();
    }
}
