package edu.hitsz.aircraftwarplus.game;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.util.SparseBooleanArray;

import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.application.GameEngine;

public final class GameAudio {
    private final boolean musicEnabled;
    private final MediaPlayer normalMusic;
    private final MediaPlayer bossMusic;
    private final SoundPool effects;
    private final SparseBooleanArray loadedEffects = new SparseBooleanArray();
    private final int hit;
    private final int bomb;
    private final int pickup;
    private final int gameOver;
    private boolean active;
    private boolean bossActive;
    private boolean ended;

    public GameAudio(Context context, boolean musicEnabled) {
        this.musicEnabled = musicEnabled;
        normalMusic = musicEnabled ? createLoop(context, R.raw.bgm) : null;
        bossMusic = musicEnabled ? createLoop(context, R.raw.bgm_boss) : null;

        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        effects = new SoundPool.Builder()
                .setAudioAttributes(attributes)
                .setMaxStreams(4)
                .build();
        effects.setOnLoadCompleteListener((pool, sound, status) ->
                loadedEffects.put(sound, status == 0));
        hit = effects.load(context, R.raw.bullet_hit, 1);
        bomb = effects.load(context, R.raw.bomb_explosion, 1);
        pickup = effects.load(context, R.raw.get_supply, 1);
        gameOver = effects.load(context, R.raw.game_over, 1);
    }

    public void setActive(boolean active) {
        this.active = active;
        if (active) {
            effects.autoResume();
        } else {
            effects.autoPause();
        }
        updateMusic();
    }

    public void onSound(GameEngine.Sound sound) {
        switch (sound) {
            case HERO_HIT, ENEMY_HIT -> play(hit, 1);
            case PICKUP -> play(pickup, 1);
            case BOMB -> play(bomb, 1);
            case BOSS_START -> {
                bossActive = true;
                updateMusic();
            }
            case BOSS_END -> {
                bossActive = false;
                updateMusic();
                if (bossMusic != null) {
                    bossMusic.seekTo(0);
                }
            }
            case GAME_OVER -> {
                ended = true;
                updateMusic();
                play(gameOver, 2);
            }
        }
    }

    public void release() {
        effects.setOnLoadCompleteListener(null);
        effects.release();
        if (normalMusic != null) {
            normalMusic.release();
        }
        if (bossMusic != null) {
            bossMusic.release();
        }
    }

    private void updateMusic() {
        if (!musicEnabled) {
            return;
        }
        boolean playing = active && !ended;
        setPlaying(normalMusic, playing && !bossActive);
        setPlaying(bossMusic, playing && bossActive);
    }

    private void play(int sound, int priority) {
        if (active && loadedEffects.get(sound)) {
            effects.play(sound, 1f, 1f, priority, 0, 1f);
        }
    }

    private static MediaPlayer createLoop(Context context, int resource) {
        MediaPlayer player = MediaPlayer.create(context, resource);
        if (player != null) {
            player.setLooping(true);
        }
        return player;
    }

    private static void setPlaying(MediaPlayer player, boolean playing) {
        if (player == null || player.isPlaying() == playing) {
            return;
        }
        if (playing) {
            player.start();
        } else {
            player.pause();
        }
    }
}
