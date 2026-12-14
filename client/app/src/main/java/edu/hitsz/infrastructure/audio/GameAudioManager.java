package edu.hitsz.infrastructure.audio;

import android.content.Context;
import android.content.SharedPreferences;

import edu.hitsz.R;

/**
 * 游戏音频统一入口，统一管理背景音乐、音效、开关状态和资源引用计数。
 */
public final class GameAudioManager {

    private static final String PREFERENCES_NAME = "game_audio";
    private static final String KEY_AUDIO_ENABLED = "audio_enabled";

    private static GameAudioManager instance;

    private final SharedPreferences preferences;
    private final MyMediaPlayer mediaPlayer;
    private final MySoundPool soundPool;
    private boolean audioEnabled;
    private int requestedMusicResourceId;
    private int referenceCount;

    private GameAudioManager(Context context) {
        Context appContext = context.getApplicationContext();
        // 初始化 SharedPreferences ————一种轻量级键值存储，用于存储音频开关设置
        preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        audioEnabled = preferences.getBoolean(KEY_AUDIO_ENABLED, true);
        mediaPlayer = new MyMediaPlayer(appContext);
        soundPool = new MySoundPool(appContext);
        mediaPlayer.setEnabled(audioEnabled);
        soundPool.setEnabled(audioEnabled);
    }

    // region：GameAudioManager实例状态管理
    public static synchronized GameAudioManager acquire(Context context) {
        if (instance == null) {
            instance = new GameAudioManager(context);
        }
        instance.referenceCount++;
        return instance;
    }

    public synchronized void release() {
        if (referenceCount == 0) {
            return;
        }
        referenceCount--;
        if (referenceCount == 0) {
            mediaPlayer.release();
            soundPool.release();
            instance = null;
        }
    }

    public boolean isAudioEnabled() {
        return audioEnabled;
    }

    public synchronized void setAudioEnabled(boolean enabled) {
        if (audioEnabled == enabled) {
            return;
        }
        audioEnabled = enabled;
        // 把音频开始设置保存到 SharedPreferences 中
        preferences.edit().putBoolean(KEY_AUDIO_ENABLED, enabled).apply();
        mediaPlayer.setEnabled(enabled);
        soundPool.setEnabled(enabled);
        if (enabled && requestedMusicResourceId != 0) {
            mediaPlayer.play(requestedMusicResourceId, true, false);
        }
    }
    // endregion

    // region：音乐播放管理
    public synchronized void startNormalMusic() {
        startNormalMusic(false);
    }

    public synchronized void startNormalMusic(boolean restart) {
        requestedMusicResourceId = R.raw.bgm;
        if (audioEnabled) {
            mediaPlayer.play(requestedMusicResourceId, true, restart);
        }
    }

    public synchronized void startBossMusic() {
        startBossMusic(false);
    }

    public synchronized void startBossMusic(boolean restart) {
        requestedMusicResourceId = R.raw.bgm_boss;
        if (audioEnabled) {
            mediaPlayer.play(requestedMusicResourceId, true, restart);
        }
    }

    /**
     * 暂停当前音乐，但保留当前曲目，适合应用进入后台后。
     */
    public synchronized void pauseGameMusic() {
        mediaPlayer.pause();
    }

    /**
     * 停止游戏音乐并清除恢复目标，适合离开游戏或游戏结束。
     */
    public synchronized void stopGameMusic() {
        requestedMusicResourceId = 0;
        mediaPlayer.pause();
    }
    // endregion

    // region：音效播放管理
    public void playBulletHit() {
        soundPool.play(R.raw.bullet_hit);
    }

    public void playBombExplosion() {
        soundPool.play(R.raw.bomb_explosion);
    }

    public void playGetSupply() {
        soundPool.play(R.raw.get_supply);
    }

    public synchronized void playGameOver() {
        stopGameMusic();
        soundPool.play(R.raw.game_over);
    }
    // endregion
}