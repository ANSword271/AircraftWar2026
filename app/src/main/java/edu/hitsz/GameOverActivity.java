package edu.hitsz;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.lifecycle.ViewModelProvider;

import edu.hitsz.application.game.GameDifficulty;
import edu.hitsz.music.GameAudioManager;
import edu.hitsz.presentation.GameOverAction;
import edu.hitsz.presentation.GameOverViewModel;

/**
 * 单人游戏结束后的结算页面。
 */
public class GameOverActivity extends ComponentActivity {

    public static final String EXTRA_DIFFICULTY = "edu.hitsz.extra.GAME_OVER_DIFFICULTY";
    public static final String EXTRA_SCORE = "edu.hitsz.extra.GAME_OVER_SCORE";

    private GameDifficulty difficulty;
    private GameOverViewModel viewModel;
    private GameAudioManager audioManager;

    public static Intent createIntent(Context context, GameDifficulty difficulty, int score) {
        if (difficulty == null) {
            throw new IllegalArgumentException("游戏难度不能为空");
        }
        if (score < 0) {
            throw new IllegalArgumentException("游戏分数不能为负数");
        }
        return new Intent(context, GameOverActivity.class)
                .putExtra(EXTRA_DIFFICULTY, difficulty.name())
                .putExtra(EXTRA_SCORE, score);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setDecorFitsSystemWindows(false);

        difficulty = GameDifficulty.fromName(
                getIntent().getStringExtra(EXTRA_DIFFICULTY)
        );
        int score = getIntent().getIntExtra(EXTRA_SCORE, -1);
        if (difficulty == null || score < 0) {
            Toast.makeText(this, R.string.game_over_invalid, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        audioManager = GameAudioManager.acquire(this);
        setContentView(R.layout.activity_game_over);
        renderResult(score);
        viewModel = new ViewModelProvider(this).get(GameOverViewModel.class);
        bindActions();
        observeNavigation();
        hideSystemBars();
    }

    private int getDifficultyLabelRes(GameDifficulty gameDifficulty) {
        switch (gameDifficulty) {
            case EASY:
                return R.string.difficulty_easy;
            case NORMAL:
                return R.string.difficulty_normal;
            case HARD:
                return R.string.difficulty_hard;
            default:
                throw new IllegalArgumentException("未支持的难度: " + gameDifficulty);
        }
    }

    /**
     * 显示分数和难度
     */
    private void renderResult(int score) {
        TextView scoreView = findViewById(R.id.text_game_over_score);
        TextView difficultyView = findViewById(R.id.text_game_over_difficulty);
        scoreView.setText(String.valueOf(score));
        difficultyView.setText(getString(
                R.string.game_over_difficulty_format,
                getString(getDifficultyLabelRes(difficulty))
        ));
    }

    private void bindActions() {
        findViewById(R.id.button_play_again).setOnClickListener(
                view -> viewModel.playAgain()
        );
        findViewById(R.id.button_leaderboard).setOnClickListener(
                view -> viewModel.openLeaderboard()
        );
        findViewById(R.id.button_back_to_menu).setOnClickListener(
                view -> viewModel.backToMenu()
        );
    }

    private void observeNavigation() {
        viewModel.getNavigation().observe(this, event -> {
            GameOverAction action = event.getContentIfNotHandled();
            if (action == null) {
                return;
            }
            switch (action) {
                case PLAY_AGAIN:
                    startActivity(GameActivity.createIntent(this, difficulty));
                    finish();
                    break;
                case OPEN_LEADERBOARD:
                    // todo:结束界面排行榜入口
                    Toast.makeText(
                            this,
                            R.string.leaderboard_placeholder,
                            Toast.LENGTH_SHORT
                    ).show();
                    break;
                case BACK_TO_MENU:
                    navigateBackToMenu();
                    break;
                default:
                    throw new IllegalStateException("未知结算页动作: " + action);
            }
        });
    }

    private void navigateBackToMenu() {
        Intent intent = new Intent(this, MainActivity.class);
        // 清除 Activity 返回栈中菜单页面之上的页面
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (audioManager != null) {
            audioManager.release();
            audioManager = null;
        }
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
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