package edu.hitsz.aircraftwar.server;

import edu.hitsz.aircraftwar.protocol.Protocol;

import java.nio.file.Path;

public final class ServerMain {
    private ServerMain() {
    }

    public static void main(String[] args) throws Exception {
        Path database = Path.of(System.getenv().getOrDefault("AIRCRAFTWAR_DB", "data/ranks.sqlite"));
        try (var match = new MatchServer(Protocol.MATCH_PORT);
             var ranks = new RankServer(Protocol.RANK_PORT, new RankStore(database))) {
            Thread shutdown = new Thread(() -> {
                match.close();
                ranks.close();
            }, "AircraftWar-Shutdown");
            Runtime.getRuntime().addShutdownHook(shutdown);
            ranks.start();
            System.out.printf("对战 TCP %d，榜单 HTTP %d%n", Protocol.MATCH_PORT, Protocol.RANK_PORT);
            match.run();
        }
    }
}
