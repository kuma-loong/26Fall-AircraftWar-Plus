package edu.hitsz.aircraftwar.protocol;

import java.util.List;

public record SceneFrame(int backgroundTop, int score, int hp, int combo,
                         String scoreReward, String hpReward, List<Pose> poses) {
    public record Pose(String sprite, int x, int y) {
    }
}
