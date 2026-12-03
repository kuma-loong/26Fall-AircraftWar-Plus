package edu.hitsz.aircraftwar.protocol;

public record RankEntry(String roundId, String name, String difficulty, Integer score,
                        String recordedAt) {
}
