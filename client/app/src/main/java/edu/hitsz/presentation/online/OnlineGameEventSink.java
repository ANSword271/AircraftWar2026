package edu.hitsz.presentation.online;

/**
 * 联机游戏视图向状态层上报本机进度的最小接口。
 */
public interface OnlineGameEventSink {

    void sendScore(int score);

    void markLocalDead(int score);
}
