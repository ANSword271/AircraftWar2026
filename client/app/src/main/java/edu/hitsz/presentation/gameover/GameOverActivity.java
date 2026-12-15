package edu.hitsz.presentation.gameover;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.lifecycle.ViewModelProvider;

import edu.hitsz.presentation.game.GameActivity;
import edu.hitsz.R;
import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.infrastructure.audio.GameAudioManager;
import edu.hitsz.presentation.home.HomeActivity;
import edu.hitsz.presentation.record.RecordActivity;
import edu.hitsz.domain.record.Record;
import edu.hitsz.domain.record.RecordDao;
import edu.hitsz.infrastructure.persistence.RecordDaoImpl;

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

        promptSaveRecord(score);
    }

    /**
     * 提示输入玩家姓名保存得分，并执行同名高分覆盖/不覆盖判断逻辑
     */
    private void promptSaveRecord(int score) {
        String modeName = getString(getDifficultyLabelRes(difficulty));
        android.widget.EditText input = new android.widget.EditText(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        form.setPadding(padding, 0, padding, 0);
        CheckBox upload = new CheckBox(this);
        upload.setText("同时上传至云排行榜");
        form.addView(input);
        form.addView(upload);
        input.setSingleLine();
        input.setHint("请输入玩家姓名");
        input.setText("玩家1");
        input.setSelection(input.getText().length());

        new android.app.AlertDialog.Builder(this)
                .setTitle("记录得分 (" + modeName + "模式)")
                .setMessage("当前得分：" + score + "，请输入姓名保存到排行榜：")
                .setView(form)
                .setCancelable(false)
                .setPositiveButton("保存并查看排行榜", (dialog, which) -> {
                    String username = input.getText().toString().trim();
                    if (username.isEmpty()) {
                        username = "匿名玩家";
                    }
                    String time = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA).format(new java.util.Date());
                    RecordDao dao = new RecordDaoImpl(this);

                    // 检查当前模式下是否已有同名玩家的记录
                    Record existingRecord = dao.getRecordByNameAndMode(username, modeName);
                    if (existingRecord != null) {
                        if (score > existingRecord.getScore()) {
                            // 新分数更高，覆盖更新原记录的分数和时间
                            existingRecord.setScore(score);
                            existingRecord.setTime(time);
                            dao.updateRecord(existingRecord);
                            Toast.makeText(this, "打破个人纪录！高分覆盖为 " + score + " 分", Toast.LENGTH_LONG).show();
                        } else {
                            // 新分数未超越，提示并保持原高分记录不更新
                            Toast.makeText(this, "已存在最高纪录 (" + existingRecord.getScore() + " 分)，本次得分未超越，未作覆盖", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        // 无同名记录，直接插入新记录
                        dao.addRecord(new Record(username, score, time, modeName));
                        Toast.makeText(this, "成绩保存成功！", Toast.LENGTH_SHORT).show();
                    }

                    // 跳转至排行榜界面展示对应模式的榜单
                    Intent intent = upload.isChecked()
                            ? RecordActivity.uploadIntent(this, modeName, username, score)
                            : new Intent(this, RecordActivity.class).putExtra(RecordActivity.EXTRA_GAME_MODE, modeName);
                    startActivity(intent);
                })
                .setNegativeButton("不保存", null)
                .show();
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
                    String modeName = getString(getDifficultyLabelRes(difficulty));
                    Intent intent = new Intent(this, RecordActivity.class);
                    intent.putExtra(RecordActivity.EXTRA_GAME_MODE, modeName);
                    startActivity(intent);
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
        Intent intent = new Intent(this, HomeActivity.class);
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
