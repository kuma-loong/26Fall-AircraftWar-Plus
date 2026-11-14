package edu.hitsz.aircraftwarplus;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

final class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private static final int WORLD_WIDTH = 512;
    private static final int WORLD_HEIGHT = 768;
    private static final long FRAME_MILLIS = 40;

    private final Bitmap background;
    private final Bitmap hero;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect backgroundBounds = new Rect();
    private Thread gameThread;
    private boolean surfaceReady;
    private boolean active;
    private int backgroundTop;

    BaseGame(Context context) {
        super(context);
        ImageManager images = new ImageManager(getResources());
        background = images.load(R.drawable.bg_easy);
        hero = images.load(R.drawable.hero);
        getHolder().addCallback(this);
    }

    void setActive(boolean active) {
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
        if (active && surfaceReady && gameThread == null) {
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
        while (!Thread.currentThread().isInterrupted()) {
            long frameStart = SystemClock.uptimeMillis();
            Canvas canvas = holder.lockCanvas();
            if (canvas != null) {
                try {
                    drawFrame(canvas);
                } finally {
                    holder.unlockCanvasAndPost(canvas);
                }
            }
            long remaining = FRAME_MILLIS - (SystemClock.uptimeMillis() - frameStart);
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
        float scale = Math.min((float) canvas.getWidth() / WORLD_WIDTH,
                (float) canvas.getHeight() / WORLD_HEIGHT);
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

        canvas.drawBitmap(hero, (WORLD_WIDTH - hero.getWidth()) / 2f,
                WORLD_HEIGHT - hero.getHeight() * 1.5f, paint);
        canvas.restore();
    }
}
