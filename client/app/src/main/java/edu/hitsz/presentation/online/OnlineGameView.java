package edu.hitsz.presentation.online;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;

import edu.hitsz.R;
import edu.hitsz.domain.gameplay.GameConfig;
import edu.hitsz.domain.gameplay.Game;
import edu.hitsz.presentation.game.GameSurfaceView;

/**
 * 联机战斗 SurfaceView，负责全屏战场上的悬浮 HUD 和联机进度上报。
 */
@SuppressLint("ViewConstructor")
public final class OnlineGameView extends GameSurfaceView {

    private static final float HUD_HEIGHT = 88f;

    private final OnlineGameEventSink eventSink;
    private final String youLabel;
    private final String opponentDeadLabel;

    private final Paint hudBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hudTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint hudLabelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint healthBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint healthFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF hudBackgroundRect = new RectF();
    private final RectF healthBackgroundRect = new RectF(18f, 62f, 134f, 69f);
    private final RectF healthFillRect = new RectF();

    private volatile OnlineBattleHudSnapshot hudSnapshot = OnlineBattleHudSnapshot.EMPTY;
    private volatile boolean localDeadWaiting;
    private int lastReportedScore;
    private boolean localDeathReported;

    public OnlineGameView(
            Context context,
            Game game,
            OnlineGameEventSink eventSink
    ) {
        super(context, game);
        if (eventSink == null) {
            throw new IllegalArgumentException("联机事件接收器不能为空");
        }
        this.eventSink = eventSink;
        youLabel = context.getString(R.string.online_hud_you);
        opponentDeadLabel = context.getString(R.string.online_hud_opponent_dead);
        initializeHudPaints();
    }

    private void initializeHudPaints() {
        hudBackgroundPaint.setShader(new LinearGradient(
                0f,
                0f,
                0f,
                HUD_HEIGHT,
                new int[]{
                        Color.argb(225, 5, 9, 20),
                        Color.argb(145, 5, 9, 20),
                        Color.argb(0, 5, 9, 20)
                },
                new float[]{0f, 0.68f, 1f},
                Shader.TileMode.CLAMP
        ));

        hudTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
        hudTextPaint.setTextSize(27f);
        hudTextPaint.setColor(Color.WHITE);
        hudTextPaint.setShadowLayer(3f, 0f, 1.5f, Color.BLACK);

        hudLabelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        hudLabelPaint.setTextSize(11f);
        hudLabelPaint.setColor(Color.rgb(179, 195, 217));
        hudLabelPaint.setShadowLayer(2f, 0f, 1f, Color.BLACK);

        healthBackgroundPaint.setColor(Color.argb(170, 5, 9, 20));
        healthFillPaint.setColor(Color.rgb(97, 242, 194));
        dividerPaint.setColor(Color.argb(95, 85, 230, 255));
        dividerPaint.setStrokeWidth(1.2f);
    }

    public void updateHudState(OnlineBattleUiState state) {
        if (state != null) {
            hudSnapshot = OnlineBattleHudSnapshot.from(state);
        }
    }

    public void showLocalDeadWaiting() {
        localDeadWaiting = true;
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
        OnlineBattleHudSnapshot snapshot = hudSnapshot;

        hudBackgroundRect.set(0f, 0f, GameConfig.WORLD_WIDTH, HUD_HEIGHT);
        canvas.drawRect(hudBackgroundRect, hudBackgroundPaint);

        canvas.drawText(youLabel, 18f, 23f, hudLabelPaint);
        hudTextPaint.setTextAlign(Paint.Align.LEFT);
        hudTextPaint.setColor(Color.WHITE);
        canvas.drawText(String.valueOf(game.getScoreValue()), 18f, 52f, hudTextPaint);

        drawHealthBar(canvas, game);

        canvas.drawLine(256f, 17f, 256f, 64f, dividerPaint);

        hudTextPaint.setTextAlign(Paint.Align.RIGHT);
        String opponentLabel = snapshot.opponentName;
        if (snapshot.opponentDead) {
            opponentLabel = opponentLabel + " · " + opponentDeadLabel;
        }
        opponentLabel = TextUtils.ellipsize(
                opponentLabel,
                hudLabelPaint,
                228f,
                TextUtils.TruncateAt.END
        ).toString();
        hudLabelPaint.setColor(snapshot.opponentDead
                ? Color.rgb(255, 107, 129)
                : Color.rgb(85, 230, 255));
        canvas.drawText(opponentLabel, 494f, 23f, hudLabelPaint);

        hudTextPaint.setColor(snapshot.opponentDead
                ? Color.argb(185, 255, 255, 255)
                : Color.WHITE);
        canvas.drawText(String.valueOf(snapshot.opponentScore), 494f, 52f, hudTextPaint);

        hudTextPaint.setTextAlign(Paint.Align.LEFT);
        hudTextPaint.setColor(Color.WHITE);
        hudLabelPaint.setColor(Color.rgb(179, 195, 217));
    }

    private void drawHealthBar(Canvas canvas, Game game) {
        int maxHp = Math.max(1, game.getHeroAircraft().getMaxHp());
        int hp = Math.max(0, Math.min(maxHp, game.getHeroHp()));
        float ratio = hp / (float) maxHp;

        if (ratio > 0.6f) {
            healthFillPaint.setColor(Color.rgb(97, 242, 194));
        } else if (ratio > 0.3f) {
            healthFillPaint.setColor(Color.rgb(255, 196, 92));
        } else {
            healthFillPaint.setColor(Color.rgb(255, 107, 129));
        }

        canvas.drawRoundRect(healthBackgroundRect, 3.5f, 3.5f, healthBackgroundPaint);
        healthFillRect.set(
                healthBackgroundRect.left,
                healthBackgroundRect.top,
                healthBackgroundRect.left + healthBackgroundRect.width() * ratio,
                healthBackgroundRect.bottom
        );
        canvas.drawRoundRect(healthFillRect, 3.5f, 3.5f, healthFillPaint);

        hudLabelPaint.setTextAlign(Paint.Align.LEFT);
        hudLabelPaint.setColor(Color.rgb(179, 195, 217));
        canvas.drawText("HP " + hp, 140f, 68.5f, hudLabelPaint);
    }

    @Override
    protected void drawOverlay(Canvas canvas, Game game) {
        if (!localDeadWaiting) {
            return;
        }

        canvas.drawRect(
                0f,
                0f,
                GameConfig.WORLD_WIDTH,
                GameConfig.WORLD_HEIGHT,
                overlayPaint
        );
        String waitingText = getContext().getString(R.string.online_local_dead_waiting);
        textPaint.setTextSize(24f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(
                waitingText,
                GameConfig.WORLD_WIDTH / 2f,
                GameConfig.WORLD_HEIGHT / 2f,
                textPaint
        );
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(22f);

        // 遮罩之后重新绘制 HUD，保证阵亡等待期间仍可看到对手实时分数。
        drawHud(canvas, game);
    }
}
