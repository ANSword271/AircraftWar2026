package edu.hitsz.presentation.home;

import android.content.Intent;

import edu.hitsz.presentation.record.RecordActivity;
import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Switch;

import androidx.activity.ComponentActivity;
import androidx.lifecycle.ViewModelProvider;

import edu.hitsz.presentation.game.GameActivity;
import edu.hitsz.presentation.online.OnlineLobbyActivity;
import edu.hitsz.R;
import edu.hitsz.infrastructure.audio.GameAudioManager;
import edu.hitsz.domain.gameplay.GameDifficulty;

/**
 * 首页菜单控制器。
 * 负责绑定控件、观察导航事件和执行页面跳转。
 */
public class HomeActivity extends ComponentActivity {

    private HomeViewModel viewModel;
    private GameAudioManager audioManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 保持窗口常亮
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // 允许内容扩展到系统栏区域
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_home);
        findViewById(R.id.button_home_ranks).setOnClickListener(
                view -> startActivity(new Intent(this, RecordActivity.class))
        );
        audioManager = GameAudioManager.acquire(this);
        bindAudioSwitch();

        // 通过 ViewModelProvider 获取 HomeViewModel 对象，避免旋转屏幕时 ViewModel 状态被销毁
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        bindActions();
        observeNavigation();
        hideSystemBars();
    }

    private void bindAudioSwitch() {
        Switch audioSwitch = findViewById(R.id.switch_audio_enabled);
        audioSwitch.setChecked(audioManager.isAudioEnabled());
        audioSwitch.setOnCheckedChangeListener(
                (button, checked) -> audioManager.setAudioEnabled(checked)
        );
    }

    private void bindActions() {
        findViewById(R.id.button_easy).setOnClickListener(
                view -> viewModel.selectDifficulty(GameDifficulty.EASY)
        );
        findViewById(R.id.button_normal).setOnClickListener(
                view -> viewModel.selectDifficulty(GameDifficulty.NORMAL)
        );
        findViewById(R.id.button_hard).setOnClickListener(
                view -> viewModel.selectDifficulty(GameDifficulty.HARD)
        );
        findViewById(R.id.button_two_player).setOnClickListener(
                view -> viewModel.openOnlineLobby()
        );
    }

    // 注册 HomeViewModel.navigation 的观察者
    private void observeNavigation() {
        viewModel.getNavigation().observe(this, event -> {
            HomeNavigationAction action = event.getContentIfNotHandled();
            if (action == null) {
                return;
            }
            switch (action.getTarget()) {
                case START_GAME:
                    startActivity(GameActivity.createIntent(this, action.getDifficulty()));
                    break;
                case OPEN_ONLINE_LOBBY:
                    startActivity(new Intent(this, OnlineLobbyActivity.class));
                    break;
                default:
                    throw new IllegalStateException("未知导航动作: " + action.getTarget());
            }
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    @Override
    protected void onDestroy() {
        if (audioManager != null) {
            audioManager.release();
            audioManager = null;
        }
        super.onDestroy();
    }

    /**
     * 隐藏系统栏区域，避免遮挡游戏界面
     */
    private void hideSystemBars() {
        WindowInsetsController controller = getWindow().getInsetsController();
        if (controller == null) {
            return;
        }
        controller.hide(WindowInsets.Type.systemBars());
        // 边缘滑动时临时显示系统栏
        controller.setSystemBarsBehavior(
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        );
    }
}