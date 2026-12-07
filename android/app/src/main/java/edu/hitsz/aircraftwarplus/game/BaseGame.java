package edu.hitsz.aircraftwarplus.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import edu.hitsz.aircraftwar.protocol.SceneFrame;
import edu.hitsz.application.GameEngine;
import edu.hitsz.application.GameSettings;
import edu.hitsz.application.mode.GameOverInfo;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.basic.Sprite;
import edu.hitsz.dao.GameDifficulty;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

@SuppressLint("ViewConstructor")
public final class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private static final int SNAPSHOT_INTERVAL_MILLIS = 100;
    private static final int WORLD_WIDTH = GameRenderer.WIDTH;
    private static final int WORLD_HEIGHT = GameRenderer.HEIGHT;

    private final GameRenderer renderer;
    private final GameEngine engine;
    private final Consumer<GameOverInfo> onGameOver;
    private final IntConsumer onScore;
    private volatile Consumer<SceneFrame> observer;
    private Thread gameThread;
    private boolean surfaceReady;
    private boolean active;
    private int backgroundTop;
    private volatile Touch target;

    private record Touch(float x, float y) {
    }

    public BaseGame(Context context, GameDifficulty difficulty, Consumer<GameOverInfo> onGameOver,
            Consumer<GameEngine.Sound> onSound) {
        this(context, difficulty, onGameOver, onSound, score -> {});
    }

    public BaseGame(Context context, GameDifficulty difficulty, Consumer<GameOverInfo> onGameOver,
                    Consumer<GameEngine.Sound> onSound, IntConsumer onScore) {
        super(context);
        this.onGameOver = onGameOver;
        this.onScore = onScore;
        renderer = new GameRenderer(getResources(), difficulty);
        engine = GameEngine.create(new GameSettings(difficulty), onSound);
        getHolder().addCallback(this);
    }

    public void setObserver(Consumer<SceneFrame> observer) {
        this.observer = observer;
    }

    public void setActive(boolean active) {
        this.active = active;
        if (active) {
            startLoop();
        } else {
            stopLoop();
        }
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        surfaceReady = true;
        startLoop();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        // 每帧从 Canvas 读取当前尺寸。
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        surfaceReady = false;
        stopLoop();
    }

    private void startLoop() {
        if (active && surfaceReady && gameThread == null && !engine.isGameOver()) {
            gameThread = new Thread(this, "AircraftWar-Game");
            gameThread.start();
        }
    }

    private void stopLoop() {
        if (gameThread == null) {
            return;
        }
        gameThread.interrupt();
        boolean interrupted = false;
        while (gameThread.isAlive()) {
            try {
                gameThread.join();
            } catch (InterruptedException exception) {
                interrupted = true;
            }
        }
        gameThread = null;
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void run() {
        SurfaceHolder holder = getHolder();
        int previousScore = engine.getScore();
        long nextSnapshot = 0;
        while (!Thread.currentThread().isInterrupted() && !engine.isGameOver()) {
            long frameStart = SystemClock.uptimeMillis();
            Touch next = target;
            if (next != null) {
                engine.getHeroAircraft().setLocation(next.x(), next.y());
            }
            engine.action();
            int score = engine.getScore();
            if (score != previousScore) {
                previousScore = score;
                onScore.accept(score);
            }
            SceneFrame frame = captureFrame();
            Canvas canvas = holder.lockCanvas();
            if (canvas != null) {
                try {
                    renderer.draw(canvas, frame);
                    backgroundTop = (backgroundTop + 1) % WORLD_HEIGHT;
                } finally {
                    holder.unlockCanvasAndPost(canvas);
                }
            }
            Consumer<SceneFrame> recipient = observer;
            if (recipient != null && frameStart >= nextSnapshot) {
                nextSnapshot = frameStart + SNAPSHOT_INTERVAL_MILLIS;
                recipient.accept(frame);
            }
            if (engine.isGameOver()) {
                onGameOver.accept(new GameOverInfo(engine.getDifficulty(), engine.getScore()));
                break;
            }
            long remaining = GameEngine.FRAME_MILLIS - (SystemClock.uptimeMillis() - frameStart);
            if (remaining > 0) {
                try {
                    Thread.sleep(remaining);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private SceneFrame captureFrame() {
        List<SceneFrame.Pose> poses = new ArrayList<>();
        addPoses(poses, engine.getEnemyBullets());
        addPoses(poses, engine.getHeroBullets());
        addPoses(poses, engine.getEnemyAircrafts());
        addPoses(poses, engine.getItems());
        poses.add(poseOf(engine.getHeroAircraft()));
        return new SceneFrame(backgroundTop, engine.getScore(), engine.getHeroAircraft().getHp(),
                engine.getComboCount(), engine.getComboScoreRewardText(), engine.getComboHpRewardText(), poses);
    }

    private static void addPoses(List<SceneFrame.Pose> poses, List<? extends AbstractFlyingObject> aircraft) {
        for (AbstractFlyingObject object : aircraft) {
            poses.add(poseOf(object));
        }
    }

    private static SceneFrame.Pose poseOf(AbstractFlyingObject object) {
        return new SceneFrame.Pose(object.getSprite().name(), object.getLocationX(), object.getLocationY());
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                int width = getWidth();
                int height = getHeight();
                float scale = GameRenderer.fitScale(width, height);
                if (scale > 0) {
                    float x = (event.getX() - (width - WORLD_WIDTH * scale) / 2) / scale;
                    float y = (event.getY() - (height - WORLD_HEIGHT * scale) / 2) / scale;
                    float halfWidth = Sprite.HERO.getWidth() / 2f;
                    float halfHeight = Sprite.HERO.getHeight() / 2f;
                    target = new Touch(Math.max(halfWidth, Math.min(WORLD_WIDTH - halfWidth, x)),
                            Math.max(halfHeight, Math.min(WORLD_HEIGHT - halfHeight, y)));
                }
            }
            case MotionEvent.ACTION_UP -> performClick();
            default -> { }
        }
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }
}
