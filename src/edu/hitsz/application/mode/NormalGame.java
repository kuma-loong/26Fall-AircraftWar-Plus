package edu.hitsz.application.mode;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.Game;
import edu.hitsz.application.GameSettings;
import edu.hitsz.dao.GameDifficulty;

/**
 * 普通难度游戏，仅提升敌机生成速度、血量和速度。
 */
public class NormalGame extends Game {
    public NormalGame() {
        this(new GameSettings(GameDifficulty.NORMAL));
    }

    public NormalGame(GameSettings settings) {
        super(new edu.hitsz.application.rules.NormalGame(
                settings == null ? new GameSettings(GameDifficulty.NORMAL) : settings,
                HeroAircraft.getInstance(), Game::playSound));
    }
}
