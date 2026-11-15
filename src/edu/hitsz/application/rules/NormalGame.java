package edu.hitsz.application.rules;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.GameEngine;
import edu.hitsz.application.GameSettings;
import java.util.function.Consumer;

/**
 * 普通难度游戏，仅提升敌机生成速度、血量和速度。
 */
public class NormalGame extends GameEngine {
    private static final int UPGRADE_INTERVAL = 300;

    public NormalGame(GameSettings settings, HeroAircraft hero, Consumer<Sound> playSound) {
        super(settings, hero, playSound);
        initializeDifficulty();
        finalizeDifficultyInitialization();
    }

    @Override
    protected void initializeDifficulty() {
        enemyMaxNumber = 5;
        mobWeight = 0.45;
        eliteWeight = 0.25;
        elitePlusWeight = 0.20;
        aceWeight = 0.10;
        setHeroShootCycle(12);
        setEnemyShootCycle(20);
        setEnemySpawnCycle(20);
        enemyHpScale = 1.00;
        enemySpeedScale = 1.00;
        bossEnabled = true;
        bossThreshold = 300;
    }

    @Override
    protected void progressDifficulty() {
        if (!reachedFrameInterval(UPGRADE_INTERVAL)) {
            return;
        }
        setEnemySpawnCycle(Math.max(12, getEnemySpawnCycle() - 1));
        enemyHpScale += 0.10;
        enemySpeedScale += 0.10;
        printDifficultyUpgrade(
                "敌机增多，速度加快。"
        );
    }
}
