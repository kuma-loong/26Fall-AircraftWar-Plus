package edu.hitsz.aircraftwar.server;

import edu.hitsz.aircraftwar.protocol.RankEntry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

final class RankStore {
    private final String databaseUrl;

    RankStore(Path file) throws IOException, SQLException {
        Path database = file.toAbsolutePath();
        Files.createDirectories(database.getParent());
        databaseUrl = "jdbc:sqlite:" + database;
        try (var connection = open(); var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS scores (
                        id INTEGER PRIMARY KEY,
                        round_id TEXT NOT NULL UNIQUE,
                        name TEXT NOT NULL,
                        difficulty TEXT NOT NULL,
                        score INTEGER NOT NULL,
                        recorded_at TEXT NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE INDEX IF NOT EXISTS scores_by_difficulty
                    ON scores(difficulty, score DESC, id)
                    """);
        }
    }

    synchronized void save(RankEntry entry) throws SQLException {
        try (var connection = open(); var insert = connection.prepareStatement("""
                INSERT INTO scores (round_id, name, difficulty, score, recorded_at)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT(round_id) DO NOTHING
                """)) {
            insert.setString(1, entry.roundId());
            insert.setString(2, entry.name().trim());
            insert.setString(3, entry.difficulty());
            insert.setInt(4, entry.score());
            insert.setString(5, Instant.now().toString());
            insert.executeUpdate();
        }
    }

    synchronized List<RankEntry> top(String difficulty) throws SQLException {
        List<RankEntry> result = new ArrayList<>();
        try (var connection = open(); var query = connection.prepareStatement("""
                SELECT round_id, name, difficulty, score, recorded_at FROM scores
                WHERE difficulty = ? ORDER BY score DESC, id ASC LIMIT 20
                """)) {
            query.setString(1, difficulty);
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    result.add(new RankEntry(rows.getString(1), rows.getString(2), rows.getString(3),
                            rows.getInt(4), rows.getString(5)));
                }
            }
        }
        return result;
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(databaseUrl);
    }
}
