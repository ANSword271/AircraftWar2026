package edu.hitsz.presentation.online;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;

import edu.hitsz.application.game.Game;
import edu.hitsz.application.game.GameSurfaceView;

/**
 * 联机战斗 SurfaceView。
 *
 * 只实现联机进度上报和 HUD；阵亡等待与结算遮罩由 Activity 根据 ViewModel 状态绘制。
 */
@SuppressLint("ViewConstructor")
public final class OnlineGameView extends GameSurfaceView {

    private final OnlineGameEventSink eventSink;
    private int lastReportedScore;
    private boolean localDeathReported;

    public OnlineGameView(
            Context context,
            Game game,
            OnlineGameEventSink eventSink
    ) {
        super(context, game, false);
        if (eventSink == null) {
            throw new IllegalArgumentException("联机事件接收器不能为空");
        }
        this.eventSink = eventSink;
    }

    @Override
    protected void onFrameUpdated(Game game) {
        if (localDeathReported) {
            return;
        }

        int score = game.getScoreValue();
        if (score > lastReportedScore) {
            lastReportedScore = score;
            eventSink.sendScore(score);
        }

        if (game.isGameOver()) {
            localDeathReported = true;
            eventSink.markLocalDead(score);
            playGameOverSound();
        }
    }

    @Override
    protected void drawHud(Canvas canvas, Game game) {
        canvas.drawText("SCORE: " + game.getScoreValue(), 10, 25, textPaint);
        canvas.drawText("LIFE: " + game.getHeroHp(), 10, 50, textPaint);
    }
}
