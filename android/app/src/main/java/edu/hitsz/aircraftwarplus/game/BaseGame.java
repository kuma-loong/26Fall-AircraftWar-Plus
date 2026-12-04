package edu.hitsz.aircraftwarplus.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.application.GameEngine;
import edu.hitsz.application.GameSettings;
import edu.hitsz.application.mode.GameOverInfo;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.basic.Playfield;
import edu.hitsz.basic.Sprite;
import edu.hitsz.dao.GameDifficulty;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

@SuppressLint("ViewConstructor")
public final class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private static final int WORLD_WIDTH = Playfield.DEFAULT_WIDTH;
    private static final int WORLD_HEIGHT = Playfield.DEFAULT_HEIGHT;

    private final Bitmap background;
    private final ImageManager images;
    private final GameEngine engine;
    private final Consumer<GameOverInfo> onGameOver;
    private final IntConsumer onScore;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint hudPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect backgroundBounds = new Rect();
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
        images = new ImageManager(getResources());
        background = images.load(switch (difficulty) {
            case EASY -> R.drawable.bg_easy;
            case NORMAL -> R.drawable.bg_normal;
            case HARD -> R.drawable.bg_hard;
        });
        for (Sprite sprite : Sprite.values()) {
            images.load(resourceFor(sprite));
        }
        engine = GameEngine.create(new GameSettings(difficulty), onSound);
        hudPaint.setTextSize(21);
        hudPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        getHolder().addCallback(this);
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
            Canvas canvas = holder.lockCanvas();
            if (canvas != null) {
                try {
                    drawFrame(canvas);
                } finally {
                    holder.unlockCanvasAndPost(canvas);
                }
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

    private void drawFrame(Canvas canvas) {
        canvas.drawColor(Color.BLACK);
        float scale = fitScale(canvas.getWidth(), canvas.getHeight());
        canvas.save();
        canvas.translate((canvas.getWidth() - WORLD_WIDTH * scale) / 2,
                (canvas.getHeight() - WORLD_HEIGHT * scale) / 2);
        canvas.scale(scale, scale);
        canvas.clipRect(0, 0, WORLD_WIDTH, WORLD_HEIGHT);

        backgroundBounds.set(0, backgroundTop - WORLD_HEIGHT, WORLD_WIDTH, backgroundTop);
        canvas.drawBitmap(background, null, backgroundBounds, paint);
        backgroundBounds.offset(0, WORLD_HEIGHT);
        canvas.drawBitmap(background, null, backgroundBounds, paint);
        backgroundTop = (backgroundTop + 1) % WORLD_HEIGHT;

        for (AbstractFlyingObject bullet : engine.getEnemyBullets()) {
            drawSprite(canvas, bullet);
        }
        for (AbstractFlyingObject bullet : engine.getHeroBullets()) {
            drawSprite(canvas, bullet);
        }
        for (AbstractFlyingObject enemy : engine.getEnemyAircrafts()) {
            drawSprite(canvas, enemy);
        }
        for (AbstractFlyingObject item : engine.getItems()) {
            drawSprite(canvas, item);
        }
        drawSprite(canvas, engine.getHeroAircraft());
        drawHud(canvas);
        canvas.restore();
    }

    private void drawSprite(Canvas canvas, AbstractFlyingObject object) {
        Bitmap bitmap = images.load(resourceFor(object.getSprite()));
        canvas.drawBitmap(bitmap, object.getLocationX() - bitmap.getWidth() / 2,
                object.getLocationY() - bitmap.getHeight() / 2, paint);
    }

    private void drawHud(Canvas canvas) {
        hudPaint.setColor(Color.WHITE);
        hudPaint.setTextAlign(Paint.Align.LEFT);
        hudPaint.setShadowLayer(3, 1, 1, Color.BLACK);
        canvas.drawText("SCORE: " + engine.getScore(), 12, 25, hudPaint);
        canvas.drawText("LIFE: " + engine.getHeroAircraft().getHp(), 12, 49, hudPaint);
        if (engine.getComboCount() > 1) {
            canvas.drawText("COMBO: x" + engine.getComboCount(), 12, 73, hudPaint);
        }
        hudPaint.setTextAlign(Paint.Align.RIGHT);
        hudPaint.setColor(0xffffa500);
        canvas.drawText(engine.getComboScoreRewardText(), WORLD_WIDTH - 12, 25, hudPaint);
        hudPaint.setColor(0xffff8066);
        canvas.drawText(engine.getComboHpRewardText(), WORLD_WIDTH - 12, 49, hudPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                int width = getWidth();
                int height = getHeight();
                float scale = fitScale(width, height);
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

    private static float fitScale(int width, int height) {
        return Math.min((float) width / WORLD_WIDTH, (float) height / WORLD_HEIGHT);
    }

    private static int resourceFor(Sprite sprite) {
        return switch (sprite) {
            case HERO -> R.drawable.hero;
            case MOB -> R.drawable.mob;
            case ELITE -> R.drawable.elite;
            case ELITE_PLUS -> R.drawable.elite_plus;
            case ACE -> R.drawable.ace;
            case BOSS -> R.drawable.boss;
            case HERO_BULLET -> R.drawable.bullet_hero;
            case ENEMY_BULLET -> R.drawable.bullet_enemy;
            case BLOOD -> R.drawable.prop_blood;
            case BOMB -> R.drawable.prop_bomb;
            case FIRE -> R.drawable.prop_bullet;
            case SUPER_FIRE -> R.drawable.prop_bullet_plus;
            case FREEZE -> R.drawable.prop_freeze;
        };
    }
}
