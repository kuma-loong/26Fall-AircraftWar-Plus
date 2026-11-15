package edu.hitsz.application.mode;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.Game;
import edu.hitsz.application.GameSettings;
import edu.hitsz.dao.GameDifficulty;

/**
 * 困难难度游戏，支持更强的递进与 Boss 血量增长。
 */
public class HardGame extends Game {
    public HardGame() {
        this(new GameSettings(GameDifficulty.HARD));
    }

    public HardGame(GameSettings settings) {
        super(new edu.hitsz.application.rules.HardGame(
                settings == null ? new GameSettings(GameDifficulty.HARD) : settings,
                HeroAircraft.getInstance(), Game::playSound));
    }
}
