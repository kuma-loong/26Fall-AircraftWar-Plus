package edu.hitsz.application;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.audio.AudioManager;
import edu.hitsz.application.mode.GameOverInfo;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.dao.GameDifficulty;
import edu.hitsz.item.AbstractItem;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;

/** 桌面游戏面板，负责 Swing 绘制、输入与调度。 */
public abstract class Game extends JPanel {
    private final GameEngine engine;
    private final HeroAircraft heroAircraft;
    private final Timer timer;
    private Consumer<GameOverInfo> onGameOver;
    private boolean gameOverHandled;
    private int backGroundTop;

    protected Game(GameEngine engine) {
        this.engine = engine;
        this.heroAircraft = engine.getHeroAircraft();
        ImageManager.setBackgroundByDifficulty(engine.getDifficulty());
        setPreferredSize(new Dimension(GameViewport.getWidth(), GameViewport.getHeight()));
        setSize(getPreferredSize());
        new HeroController(this, heroAircraft);
        timer = new Timer(GameEngine.FRAME_MILLIS, event -> action());
    }

    public final void start() {
        if (!timer.isRunning()) {
            AudioManager.playBgm();
            timer.start();
        }
    }

    public final void action() {
        if (engine.isGameOver()) {
            return;
        }
        engine.action();
        repaint();
        if (engine.isGameOver()) {
            timer.stop();
            if (!gameOverHandled && onGameOver != null) {
                gameOverHandled = true;
                onGameOver.accept(new GameOverInfo(engine.getDifficulty(), engine.getScore()));
            }
        }
    }

    public final void setOnGameOver(Consumer<GameOverInfo> onGameOver) {
        this.onGameOver = onGameOver;
    }

    protected static void playSound(GameEngine.Sound sound) {
        switch (sound) {
            case HERO_HIT -> { }
            case ENEMY_HIT -> AudioManager.playBulletHit();
            case PICKUP -> AudioManager.playGetSupply();
            case BOMB -> {
                AudioManager.playGetSupply();
                AudioManager.playBombExplosion();
            }
            case BOSS_START -> AudioManager.playBossBgm();
            case BOSS_END -> AudioManager.resumeNormalBgm();
            case GAME_OVER -> {
                AudioManager.stopAllLoopingMusic();
                AudioManager.playGameOver();
                System.out.println("Game Over!");
            }
        }
    }

    @Override
    public void paint(Graphics g) {
        super.paint(g);
        g.drawImage(ImageManager.BACKGROUND_IMAGE, 0, backGroundTop - GameViewport.getHeight(), null);
        g.drawImage(ImageManager.BACKGROUND_IMAGE, 0, backGroundTop, null);
        backGroundTop += 1;
        if (backGroundTop == GameViewport.getHeight()) {
            backGroundTop = 0;
        }

        paintImageWithPositionRevised(g, engine.getEnemyBullets());
        paintImageWithPositionRevised(g, engine.getHeroBullets());
        paintImageWithPositionRevised(g, engine.getEnemyAircrafts());
        paintImageWithPositionRevised(g, engine.getItems());
        g.drawImage(ImageManager.HERO_IMAGE, heroAircraft.getLocationX() - ImageManager.HERO_IMAGE.getWidth() / 2,
                heroAircraft.getLocationY() - ImageManager.HERO_IMAGE.getHeight() / 2, null);
        paintScoreAndLife(g);
        paintComboOverlay(g);
    }

    private void paintImageWithPositionRevised(Graphics g, List<? extends AbstractFlyingObject> objects) {
        for (AbstractFlyingObject object : objects) {
            BufferedImage image = ImageManager.get(object);
            assert image != null : objects.getClass().getName() + " has no image!";
            g.drawImage(image, object.getLocationX() - image.getWidth() / 2,
                    object.getLocationY() - image.getHeight() / 2, null);
        }
    }

    private void paintScoreAndLife(Graphics g) {
        int x = 10;
        int y = 25;
        g.setColor(Color.RED);
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("SCORE: " + engine.getScore(), x, y);
        y += 20;
        g.drawString("LIFE: " + heroAircraft.getHp(), x, y);
        if (engine.getComboCount() > 1) {
            y += 20;
            g.drawString("COMBO: x" + engine.getComboCount(), x, y);
        }
    }

    private void paintComboOverlay(Graphics g) {
        if (!(g instanceof Graphics2D graphics2D)) {
            return;
        }
        graphics2D.setFont(new Font("SansSerif", Font.BOLD, 20));

        String scoreReward = engine.getComboScoreRewardText();
        if (!scoreReward.isEmpty()) {
            drawRightAlignedHudText(graphics2D, scoreReward, 25, new Color(255, 140, 0));
        }
        String hpReward = engine.getComboHpRewardText();
        if (!hpReward.isEmpty()) {
            drawRightAlignedHudText(graphics2D, hpReward, 47, new Color(255, 99, 71));
        }
    }

    private void drawRightAlignedHudText(Graphics2D graphics2D, String text, int baselineY, Color color) {
        graphics2D.setColor(color);
        int textWidth = graphics2D.getFontMetrics().stringWidth(text);
        int x = Math.max(20, GameViewport.getWidth() - textWidth - 12);
        graphics2D.drawString(text, x, baselineY);
    }

    public final GameDifficulty getDifficulty() {
        return engine.getDifficulty();
    }

    public final int getEnemyMaxNumber() {
        return engine.getEnemyMaxNumber();
    }

    public final double getHeroShootCycle() {
        return engine.getHeroShootCycle();
    }

    public final double getEnemyShootCycle() {
        return engine.getEnemyShootCycle();
    }

    public final double getEnemySpawnCycle() {
        return engine.getEnemySpawnCycle();
    }

    public final double getEnemyHpScale() {
        return engine.getEnemyHpScale();
    }

    public final double getEnemySpeedScale() {
        return engine.getEnemySpeedScale();
    }

    public final boolean isBossEnabled() {
        return engine.isBossEnabled();
    }

    public final int getBossThreshold() {
        return engine.getBossThreshold();
    }

    public final int getScore() {
        return engine.getScore();
    }

    public final int getBossSpawnCount() {
        return engine.getBossSpawnCount();
    }

    final int getComboCount() {
        return engine.getComboCount();
    }

    public final List<AbstractAircraft> getEnemyAircrafts() {
        return engine.getEnemyAircrafts();
    }

    public final List<BaseBullet> getEnemyBullets() {
        return engine.getEnemyBullets();
    }

    public final List<AbstractItem> getItems() {
        return engine.getItems();
    }

    final void debugSetScore(int score) {
        engine.debugSetScore(score);
    }

    final void debugForceSpawnBoss() {
        engine.debugForceSpawnBoss();
    }

    final void debugPostProcess() {
        engine.debugPostProcess();
    }

    final void debugActivateItem(AbstractItem item) {
        engine.debugActivateItem(item);
    }

    final void debugConfigureEnemyOnSpawn(AbstractAircraft enemyAircraft) {
        engine.debugConfigureEnemyOnSpawn(enemyAircraft);
    }

    final void debugRegisterHeroBulletHit() {
        engine.debugRegisterHeroBulletHit();
    }

    final void debugRegisterEnemyDestroyed(int baseScore) {
        engine.debugRegisterEnemyDestroyed(baseScore);
    }
}
