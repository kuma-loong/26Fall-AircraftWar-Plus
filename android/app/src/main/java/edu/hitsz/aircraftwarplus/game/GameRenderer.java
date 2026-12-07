package edu.hitsz.aircraftwarplus.game;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;

import edu.hitsz.aircraftwar.protocol.SceneFrame;
import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.basic.Playfield;
import edu.hitsz.basic.Sprite;
import edu.hitsz.dao.GameDifficulty;

import java.util.HashMap;
import java.util.Map;

final class GameRenderer {
    static final int WIDTH = Playfield.DEFAULT_WIDTH;
    static final int HEIGHT = Playfield.DEFAULT_HEIGHT;
    private final Bitmap background;
    private final Map<String, Bitmap> sprites = new HashMap<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint hudPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect backgroundBounds = new Rect();

    GameRenderer(Resources resources, GameDifficulty difficulty) {
        ImageManager images = new ImageManager(resources);
        background = images.load(switch (difficulty) {
            case EASY -> R.drawable.bg_easy;
            case NORMAL -> R.drawable.bg_normal;
            case HARD -> R.drawable.bg_hard;
        });
        for (Sprite sprite : Sprite.values()) {
            sprites.put(sprite.name(), images.load(resourceFor(sprite)));
        }
        hudPaint.setTextSize(21);
        hudPaint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    void draw(Canvas canvas, SceneFrame frame) {
        canvas.drawColor(Color.BLACK);
        float scale = fitScale(canvas.getWidth(), canvas.getHeight());
        canvas.save();
        canvas.translate((canvas.getWidth() - WIDTH * scale) / 2, (canvas.getHeight() - HEIGHT * scale) / 2);
        canvas.scale(scale, scale);
        canvas.clipRect(0, 0, WIDTH, HEIGHT);

        int top = Math.floorMod(frame.backgroundTop(), HEIGHT);
        backgroundBounds.set(0, top - HEIGHT, WIDTH, top);
        canvas.drawBitmap(background, null, backgroundBounds, paint);
        backgroundBounds.offset(0, HEIGHT);
        canvas.drawBitmap(background, null, backgroundBounds, paint);

        for (SceneFrame.Pose pose : frame.poses()) {
            if (pose != null) {
                Bitmap bitmap = sprites.get(pose.sprite());
                if (bitmap != null) {
                    canvas.drawBitmap(bitmap, pose.x() - bitmap.getWidth() / 2,
                            pose.y() - bitmap.getHeight() / 2, paint);
                }
            }
        }
        drawHud(canvas, frame);
        canvas.restore();
    }

    private void drawHud(Canvas canvas, SceneFrame frame) {
        hudPaint.setColor(Color.WHITE);
        hudPaint.setTextAlign(Paint.Align.LEFT);
        hudPaint.setShadowLayer(3, 1, 1, Color.BLACK);
        canvas.drawText("SCORE: " + frame.score(), 12, 25, hudPaint);
        canvas.drawText("LIFE: " + frame.hp(), 12, 49, hudPaint);
        if (frame.combo() > 1) {
            canvas.drawText("COMBO: x" + frame.combo(), 12, 73, hudPaint);
        }
        hudPaint.setTextAlign(Paint.Align.RIGHT);
        hudPaint.setColor(0xffffa500);
        if (frame.scoreReward() != null) {
            canvas.drawText(frame.scoreReward(), WIDTH - 12, 25, hudPaint);
        }
        hudPaint.setColor(0xffff8066);
        if (frame.hpReward() != null) {
            canvas.drawText(frame.hpReward(), WIDTH - 12, 49, hudPaint);
        }
    }

    static float fitScale(int width, int height) {
        return Math.min((float) width / WIDTH, (float) height / HEIGHT);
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
