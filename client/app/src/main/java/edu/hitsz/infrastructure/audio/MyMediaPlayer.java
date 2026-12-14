package edu.hitsz.infrastructure.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.util.Log;

/**
 * 背景音乐播放器，负责普通 BGM 与 Boss BGM。
 * 底层借助 MediaPlayer 类实现。
 */
public final class MyMediaPlayer {

    private static final String TAG = "GameMediaPlayer";
    private static final float MUSIC_VOLUME = 0.7f;

    private final Context context;
    private final AudioAttributes audioAttributes;
    private MediaPlayer mediaPlayer;
    private int currentResourceId;
    private boolean enabled = true;

    public MyMediaPlayer(Context context) {
        this.context = context.getApplicationContext();
        audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)               // 设置音频用途
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC) // 设置内容类型
                .build();                                           // 创建不变对象
    }

    public synchronized void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            pause();
        }
    }

    /**
     * 播放背景音乐。
     *
     * @param resourceId 音频资源
     * @param loop       是否循环
     * @param restart    是否从头播放；false 时同一资源会从暂停位置恢复
     */
    public synchronized void play(int resourceId, boolean loop, boolean restart) {
        if (!enabled || resourceId == 0) {
            return;
        }

        // 复用已有 MediaPlayer
        if (currentResourceId == resourceId && mediaPlayer != null) {
            try {
                mediaPlayer.setLooping(loop);
                if (restart) {
                    mediaPlayer.seekTo(0);
                }
                if (!mediaPlayer.isPlaying()) {
                    mediaPlayer.start();
                }
                return;
            } catch (IllegalStateException exception) {
                Log.w(TAG, "背景音乐播放器状态异常，准备重建", exception);
                release();
            }
        }

        // 新建 MediaPlayer
        release();
        mediaPlayer = MediaPlayer.create(
                context,
                resourceId,
                audioAttributes,
                AudioManager.AUDIO_SESSION_ID_GENERATE
        );
        if (mediaPlayer == null) {
            Log.e(TAG, "背景音乐播放器创建失败: " + resourceId);
            return;
        }

        currentResourceId = resourceId;
        mediaPlayer.setLooping(loop);
        mediaPlayer.setVolume(MUSIC_VOLUME, MUSIC_VOLUME);
        mediaPlayer.setOnErrorListener((player, what, extra) -> {
            Log.e(TAG, "背景音乐播放失败: what=" + what + ", extra=" + extra);
            release();
            return true;
        });
        mediaPlayer.start();
    }

    /**
     * 暂停并保留播放器和播放位置，以便后续恢复。
     */
    public synchronized void pause() {
        if (mediaPlayer == null) {
            return;
        }
        try {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
            }
        } catch (IllegalStateException exception) {
            Log.w(TAG, "暂停背景音乐时状态异常，释放播放器", exception);
            release();
        }
    }

    /**
     * 彻底释放 MediaPlayer。
     */
    public synchronized void release() {
        currentResourceId = 0;
        if (mediaPlayer == null) {
            return;
        }
        mediaPlayer.release();
        mediaPlayer = null;
    }
}