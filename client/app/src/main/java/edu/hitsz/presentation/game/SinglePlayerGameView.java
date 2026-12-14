package edu.hitsz.presentation.game;

import android.content.Context;
import android.graphics.Canvas;

import edu.hitsz.application.GameConfig;
import edu.hitsz.application.game.Game;
import edu.hitsz.application.game.GameSurfaceView;
import edu.hitsz.application.game.NormalGame;

/**
 * 单人模式 SurfaceView，实现单机 HUD、阵亡通知和 GAME OVER 遮罩。
 */
public final class SinglePlayerGameView extends GameSurfaceView {

    public interface OnGameOverListener {
        void onGameOver(int score);
    }

    private OnGameOverListener onGameOverListener;
    private boolean gameOverNotified;

    public SinglePlayerGameView(Context context) {
        this(context, new NormalGame());
    }

    public SinglePlayerGameView(Context context, Game game) {
        super(context, game, true);
    }

    public void setOnGameOverListener(OnGameOverListener listener) {
        this.onGameOverListener = listener;
    }

    @Override
    protected void onFrameUpdated(Game game) {
        if (gameOverNotified || !game.isGameOver()) {
            return;
        }
        gameOverNotified = true;
        OnGameOverListener listener = onGameOverListener;
        if (listener == null) {
            return;
        }
        int score = game.getScoreValue();
        post(() -> {
            playGameOverSound();
            listener.onGameOver(score);
        });
    }

    @Override
    protected void drawHud(Canvas canvas, Game game) {
        canvas.drawText("SCORE: " + game.getScoreValue(), 10, 25, textPaint);
        canvas.drawText("LIFE: " + game.getHeroHp(), 10, 50, textPaint);
    }

    @Override
    protected void drawOverlay(Canvas canvas, Game game) {
        if (game.isGameOver()) {
            drawGameOver(canvas, game);
        }
    }

    private void drawGameOver(Canvas canvas, Game game) {
        canvas.drawRect(
                0,
                0,
                GameConfig.WORLD_WIDTH,
                GameConfig.WORLD_HEIGHT,
                overlayPaint
        );
        textPaint.setTextSize(48);
        textPaint.setTextAlign(android.graphics.Paint.Align.CENTER);
        canvas.drawText(
                "GAME OVER",
                GameConfig.WORLD_WIDTH / 2f,
                GameConfig.WORLD_HEIGHT / 2f,
                textPaint
        );
        textPaint.setTextSize(22);
        canvas.drawText(
                "SCORE: " + game.getScoreValue(),
                GameConfig.WORLD_WIDTH / 2f,
                GameConfig.WORLD_HEIGHT / 2f + 45,
                textPaint
        );
        textPaint.setTextAlign(android.graphics.Paint.Align.LEFT);
        textPaint.setTextSize(22);
    }
}
