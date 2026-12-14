package edu.hitsz.infrastructure.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;

/**
 * 短音效播放器，负责子弹命中、炸弹、补给和游戏结束音效。
 */
public final class MySoundPool {

    private static final int MAX_STREAMS = 8;

    private final SoundPool soundPool;
    private final Map<Integer, Integer> soundIds = new HashMap<>();
    private boolean enabled = true;

    public MySoundPool(Context context) {
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(MAX_STREAMS)
                .setAudioAttributes(attributes)
                .build();

        Context appContext = context.getApplicationContext();
        load(appContext, R.raw.bullet_hit);
        load(appContext, R.raw.bomb_explosion);
        load(appContext, R.raw.get_supply);
        load(appContext, R.raw.game_over);
    }

    private void load(Context context, int resourceId) {
        soundIds.put(resourceId, soundPool.load(context, resourceId, 1));
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            soundPool.autoPause();
        }
    }

    public void play(int resourceId) {
        if (!enabled) {
            return;
        }
        Integer soundId = soundIds.get(resourceId);
        if (soundId == null || soundId == 0) {
            return;
        }
        soundPool.play(soundId, 1f, 1f, 1, 0, 1f);
    }

    public void release() {
        soundPool.release();
    }
}