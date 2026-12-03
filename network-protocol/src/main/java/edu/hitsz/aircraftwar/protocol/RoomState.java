package edu.hitsz.aircraftwar.protocol;

public record RoomState(String difficulty, Player self, Player opponent, Outcome outcome) {
    public record Player(int score, boolean ready, boolean finished) {
    }

    public enum Outcome {
        WIN, LOSS, DRAW
    }
}
