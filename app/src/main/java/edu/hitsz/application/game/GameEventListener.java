package edu.hitsz.application.game;

/**
 * 游戏模型向表现层发送的音频事件。
 */
public interface GameEventListener {

    void onBulletHit();

    /**
     * @param bomb true 表示炸弹道具，false 表示普通补给
     */
    void onPropCollected(boolean bomb);

    void onBossStateChanged(boolean active);
}