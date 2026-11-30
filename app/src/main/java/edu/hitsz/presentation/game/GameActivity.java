package edu.hitsz.presentation.game;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.ComponentActivity;

import edu.hitsz.R;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.game.BaseGame;
import edu.hitsz.application.game.Game;
import edu.hitsz.application.game.GameDifficulty;
import edu.hitsz.application.game.GameFactory;
import edu.hitsz.presentation.gameover.GameOverActivity;

/**
 * 游戏运行宿主。
 */
public class
GameActivity extends ComponentActivity {

    private GameDifficulty difficulty;

    // Intent 难度参数键名
    public static final String EXTRA_DIFFICULTY = "edu.hitsz.extra.GAME_DIFFICULTY";

    public static Intent createIntent(Context context, GameDifficulty difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException("游戏难度不能为空");
        }
        // 通过 putExtra 设置难度参数
        return new Intent(context, GameActivity.class)
                .putExtra(EXTRA_DIFFICULTY, difficulty.name());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setDecorFitsSystemWindows(false);

        // 通过 getStringExtra 获取难度参数
        difficulty = GameDifficulty.fromName(
                getIntent().getStringExtra(EXTRA_DIFFICULTY)
        );
        if (difficulty == null) {
            Toast.makeText(this, R.string.difficulty_invalid, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ImageManager.initialize(this);
        Game game = GameFactory.create(difficulty);
        BaseGame baseGame = new BaseGame(this, game);
        baseGame.setOnGameOverListener(this::openGameOver);
        setContentView(baseGame);
        hideSystemBars();
    }

    /**
     * 启动游戏结束页面
     */
    private void openGameOver(int score) {
        startActivity(GameOverActivity.createIntent(this, difficulty, score));
        finish();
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