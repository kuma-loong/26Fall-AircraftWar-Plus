package edu.hitsz.application.mode;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.Game;
import edu.hitsz.application.GameSettings;
import edu.hitsz.dao.GameDifficulty;

/**
 * 简单难度游戏，不生成 Boss，也不执行难度递进。
 */
public class EasyGame extends Game {

    public EasyGame() {
        this(new GameSettings(GameDifficulty.EASY));
    }

    public EasyGame(GameSettings settings) {
        super(new edu.hitsz.application.rules.EasyGame(
                settings == null ? new GameSettings(GameDifficulty.EASY) : settings,
                HeroAircraft.getInstance(), Game::playSound));
    }
}
