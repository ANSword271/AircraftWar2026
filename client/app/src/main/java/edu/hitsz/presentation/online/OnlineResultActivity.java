package edu.hitsz.presentation.online;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;

import edu.hitsz.R;
import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.domain.online.OnlineBattleResult;
import edu.hitsz.domain.online.PlayerResult;
import edu.hitsz.presentation.home.HomeActivity;
import edu.hitsz.presentation.record.RecordActivity;

/**
 * 联网对战独立结算页。
 * 正常完赛后可上传本人得分，不向本地单人排行榜写入成绩。
 */
public class OnlineResultActivity extends ComponentActivity {

    private static final String EXTRA_PLAYER_NAME = "result.playerName";
    private static final String EXTRA_OPPONENT_NAME = "result.opponentName";
    private static final String EXTRA_PLAYER_SCORE = "result.playerScore";
    private static final String EXTRA_OPPONENT_SCORE = "result.opponentScore";
    private static final String EXTRA_OUTCOME = "result.outcome";
    private static final String EXTRA_REASON = "result.reason";
    private static final String EXTRA_DIFFICULTY = "result.difficulty";
    private static final String EXTRA_SERVER_HOST = "result.serverHost";
    private static final String EXTRA_SERVER_PORT = "result.serverPort";

    private String playerName;
    private String serverHost;
    private int serverPort;
    private GameDifficulty difficulty;

    public static Intent createIntent(
            Context context,
            OnlineBattleUiState state,
            OnlineBattleResult result
    ) {
        if (state == null || result == null) {
            throw new IllegalArgumentException("联网结算状态不能为空");
        }
        // 将本地 UI 状态信息作为兜底默认值
        String playerName = state.getPlayerName();
        String opponentName = state.getOpponentName();
        int playerScore = state.getOwnScore();
        int opponentScore = state.getOpponentScore();
        // 以服务端传递的最后结果信息为准
        for (PlayerResult player : result.getPlayers()) {
            if (player.playerId().equals(state.getPlayerId())) {
                playerName = player.name();
                playerScore = player.score();
            } else {
                opponentName = player.name();
                opponentScore = player.score();
            }
        }
        return new Intent(context, OnlineResultActivity.class)
                .putExtra(EXTRA_PLAYER_NAME, playerName == null ? "玩家" : playerName)
                .putExtra(EXTRA_OPPONENT_NAME, opponentName == null ? "对手" : opponentName)
                .putExtra(EXTRA_PLAYER_SCORE, playerScore)
                .putExtra(EXTRA_OPPONENT_SCORE, opponentScore)
                .putExtra(EXTRA_OUTCOME, result.outcomeFor(state.getPlayerId()).name())
                .putExtra(EXTRA_REASON, result.getReason())
                .putExtra(EXTRA_DIFFICULTY, state.getDifficulty().name())
                .putExtra(EXTRA_SERVER_HOST, state.getServerHost())
                .putExtra(EXTRA_SERVER_PORT, state.getServerPort());
    }

    // region: Activity 回调
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setDecorFitsSystemWindows(false);

        playerName = getIntent().getStringExtra(EXTRA_PLAYER_NAME);
        String opponentName = getIntent().getStringExtra(EXTRA_OPPONENT_NAME);
        int playerScore = getIntent().getIntExtra(EXTRA_PLAYER_SCORE, -1);
        int opponentScore = getIntent().getIntExtra(EXTRA_OPPONENT_SCORE, -1);
        OnlineBattleResult.Outcome outcome = parseOutcome(
                getIntent().getStringExtra(EXTRA_OUTCOME)
        );
        String reason = getIntent().getStringExtra(EXTRA_REASON);
        difficulty = GameDifficulty.fromName(getIntent().getStringExtra(EXTRA_DIFFICULTY));
        serverHost = getIntent().getStringExtra(EXTRA_SERVER_HOST);
        serverPort = getIntent().getIntExtra(EXTRA_SERVER_PORT, -1);

        if (playerName == null || opponentName == null || playerScore < 0 || opponentScore < 0
                || outcome == null || reason == null || difficulty == null
                || serverHost == null || serverHost.isBlank() || serverPort < 1) {
            Toast.makeText(this, R.string.online_result_invalid, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_online_result);
        renderResult(playerName, opponentName, playerScore, opponentScore, outcome, reason);
        // 仅上传本人正常完赛的成绩，不写入单机本地榜。
        View upload = findViewById(R.id.button_upload_rank);
        upload.setVisibility("BOTH_DEAD".equals(reason) ? View.VISIBLE : View.GONE);
        upload.setOnClickListener(view -> startActivity(RecordActivity.uploadIntent(
                this, difficultyLabel(difficulty), playerName, playerScore)));
        bindActions();
        hideSystemBars();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }
    // endregion

    // region: 画面渲染
    private void renderResult(
            String ownName,
            String opponentName,
            int ownScore,
            int opponentScore,
            OnlineBattleResult.Outcome outcome,
            String reason
    ) {
        TextView outcomeView = findViewById(R.id.text_online_result_outcome);
        TextView reasonView = findViewById(R.id.text_online_result_reason);
        TextView difficultyView = findViewById(R.id.text_online_result_difficulty);
        TextView ownNameView = findViewById(R.id.text_online_result_self_name);
        TextView opponentNameView = findViewById(R.id.text_online_result_opponent_name);
        TextView ownScoreView = findViewById(R.id.text_online_result_self_score);
        TextView opponentScoreView = findViewById(R.id.text_online_result_opponent_score);

        switch (outcome) {
            case WIN:
                outcomeView.setText(R.string.online_result_win);
                outcomeView.setTextColor(getColor(R.color.accent_green));
                ownScoreView.setTextColor(getColor(R.color.accent_green));
                opponentScoreView.setTextColor(getColor(R.color.text_secondary));
                break;
            case LOSE:
                outcomeView.setText(R.string.online_result_lose);
                outcomeView.setTextColor(getColor(R.color.accent_coral));
                ownScoreView.setTextColor(getColor(R.color.text_secondary));
                opponentScoreView.setTextColor(getColor(R.color.accent_cyan));
                break;
            case DRAW:
                outcomeView.setText(R.string.online_result_draw);
                outcomeView.setTextColor(getColor(R.color.accent_amber));
                ownScoreView.setTextColor(getColor(R.color.accent_amber));
                opponentScoreView.setTextColor(getColor(R.color.accent_amber));
                break;
            default:
                throw new IllegalStateException("未知结算结果: " + outcome);
        }

        reasonView.setText(resolveReasonText(outcome, reason));
        difficultyView.setText(getString(
                R.string.game_over_difficulty_format,
                difficultyLabel(difficulty)
        ));
        ownNameView.setText(ownName);
        opponentNameView.setText(opponentName);
        ownScoreView.setText(String.valueOf(ownScore));
        opponentScoreView.setText(String.valueOf(opponentScore));
    }

    private String resolveReasonText(OnlineBattleResult.Outcome outcome, String reason) {
        if ("BOTH_DEAD".equals(reason)) {
            if (outcome == OnlineBattleResult.Outcome.WIN) {
                return getString(R.string.online_result_reason_both_dead_win);
            }
            if (outcome == OnlineBattleResult.Outcome.LOSE) {
                return getString(R.string.online_result_reason_both_dead_lose);
            }
            return getString(R.string.online_result_reason_draw);
        }
        if ("PLAYER_LEFT".equals(reason)) {
            return getString(R.string.online_result_reason_player_left);
        }
        if ("OPPONENT_DISCONNECTED".equals(reason)) {
            return getString(R.string.online_result_reason_disconnected);
        }
        return getString(R.string.online_result_reason_finished);
    }

    private String difficultyLabel(GameDifficulty gameDifficulty) {
        switch (gameDifficulty) {
            case EASY:
                return getString(R.string.difficulty_easy);
            case NORMAL:
                return getString(R.string.difficulty_normal);
            case HARD:
                return getString(R.string.difficulty_hard);
            default:
                throw new IllegalArgumentException("未知难度: " + gameDifficulty);
        }
    }
    // endregion

    // region: 按钮事件
    private void bindActions() {
        findViewById(R.id.button_online_result_rematch).setOnClickListener(view -> rematch());
        findViewById(R.id.button_online_result_home).setOnClickListener(view -> returnHome());
    }

    private void rematch() {
        startActivity(OnlineLobbyActivity.createRematchIntent(
                this,
                serverHost,
                serverPort,
                playerName,
                difficulty
        ));
        finish();
    }

    private void returnHome() {
        Intent intent = new Intent(this, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
    // endregion

    private OnlineBattleResult.Outcome parseOutcome(String value) {
        if (value == null) {
            return null;
        }
        try {
            return OnlineBattleResult.Outcome.valueOf(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private void hideSystemBars() {
        WindowInsetsController controller = getWindow().getInsetsController();
        if (controller == null) {
            return;
        }
        controller.hide(WindowInsets.Type.systemBars());
        controller.setSystemBarsBehavior(
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        );
    }
}
