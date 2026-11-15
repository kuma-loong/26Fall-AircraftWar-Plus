package edu.hitsz.application.rules;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.GameEngine;
import edu.hitsz.application.GameSettings;
import java.util.function.Consumer;

/**
 * 简单难度游戏，不生成 Boss，也不执行难度递进。
 */
public class EasyGame extends GameEngine {

    public EasyGame(GameSettings settings, HeroAircraft hero, Consumer<Sound> playSound) {
        super(settings, hero, playSound);
        initializeDifficulty();
        finalizeDifficultyInitialization();
    }

    @Override
    protected void initializeDifficulty() {
        enemyMaxNumber = 4;
        mobWeight = 0.65;
        eliteWeight = 0.25;
        elitePlusWeight = 0.10;
        aceWeight = 0.00;
        setHeroShootCycle(10);
        setEnemyShootCycle(24);
        setEnemySpawnCycle(24);
        enemyHpScale = 0.90;
        enemySpeedScale = 0.90;
        bossEnabled = false;
    }

    @Override
    protected void progressDifficulty() {
        // 简单模式不递进
    }
}
