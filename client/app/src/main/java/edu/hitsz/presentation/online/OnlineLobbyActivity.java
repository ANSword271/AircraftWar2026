package edu.hitsz.presentation.online;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.lifecycle.ViewModelProvider;

import edu.hitsz.R;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.game.Game;
import edu.hitsz.application.game.GameDifficulty;
import edu.hitsz.application.game.GameFactory;

/**
 * 联网大厅与联机战斗状态宿主。
 * 大厅和战斗区域位于同一个 Activity 中，使 ViewModel 持有的 Socket 连接不会因页面跳转丢失。
 */
public class OnlineLobbyActivity extends ComponentActivity {

    // Preferences 字段名
    private static final String PREFS_NAME = "online_battle_preferences";
    private static final String PREF_PLAYER_NAME = "player_name";
    private static final String PREF_SERVER_HOST = "server_host";
    private static final String PREF_SERVER_PORT = "server_port";
    private static final String PREF_DIFFICULTY = "difficulty";
    // InstanceState 字段名
    private static final String STATE_COUNTDOWN_DEADLINE = "countdown_deadline";
    // 网络权限申请的相关常量
    private static final int REQUEST_LOCAL_NETWORK_PERMISSION = 1001;
    private static final int LOCAL_NETWORK_PERMISSION_MIN_SDK = 37;
    private static final String PERMISSION_ACCESS_LOCAL_NETWORK =
            "android.permission.ACCESS_LOCAL_NETWORK";
    // Intent 字段名
    private static final String EXTRA_AUTO_CONNECT = "online.rematch.autoConnect";
    private static final String EXTRA_REMATCH_HOST = "online.rematch.host";
    private static final String EXTRA_REMATCH_PORT = "online.rematch.port";
    private static final String EXTRA_REMATCH_NAME = "online.rematch.name";
    private static final String EXTRA_REMATCH_DIFFICULTY = "online.rematch.difficulty";

    private OnlineBattleViewModel viewModel;
    private OnlineGameView onlineGameView;
    private boolean resultLaunching;

    // UI 组件
    private View lobbyScroll;       // 联机大厅界面
    private View battleContainer;   // 联机战斗界面
    private EditText playerNameInput;
    private EditText serverHostInput;
    private EditText serverPortInput;
    private RadioGroup difficultyGroup;
    private TextView lobbyStatus;
    private Button connectButton;
    private Button cancelButton;

    private FrameLayout gameSurfaceContainer;
    private TextView battlePlaceholder;
    private View countdownOverlay;
    private TextView countdownText;
    private View battleStatusOverlay;
    private TextView battleStatusText;
    private TextView battleResultText;
    private Button battleBackButton;

    // 倒计时相关
    private boolean pendingConnectAfterPermission;
    private CountDownTimer countdownTimer;
    private long countdownDeadline;
    private String countdownMatchId;

    public static Intent createRematchIntent(
            Context context,
            String serverHost,
            int serverPort,
            String playerName,
            GameDifficulty difficulty
    ) {
        return new Intent(context, OnlineLobbyActivity.class)
                .putExtra(EXTRA_AUTO_CONNECT, true)
                .putExtra(EXTRA_REMATCH_HOST, serverHost)
                .putExtra(EXTRA_REMATCH_PORT, serverPort)
                .putExtra(EXTRA_REMATCH_NAME, playerName)
                .putExtra(EXTRA_REMATCH_DIFFICULTY, difficulty.name());
    }

    // region: Activity 回调
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_online_lobby);
        ImageManager.initialize(this);

        restoreCountdownState(savedInstanceState);
        bindViews();
        loadPreferences();
        boolean autoConnect = savedInstanceState == null && applyRematchIntent();
        viewModel = new ViewModelProvider(this).get(OnlineBattleViewModel.class);
        bindActions();
        observeNavigation();
        renderState(viewModel.getUiState().getValue());
        hideSystemBars();
        if (autoConnect) {
            connectToServer();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putLong(STATE_COUNTDOWN_DEADLINE, countdownDeadline);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        cancelTimerOnly();
        stopOnlineGameView();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }
    // endregion

    private void restoreCountdownState(Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            countdownDeadline = savedInstanceState.getLong(STATE_COUNTDOWN_DEADLINE, 0L);
        }
    }

    /**
     * 将 UI 控件绑定到对应的属性中，避免重复查找
     */
    private void bindViews() {
        lobbyScroll = findViewById(R.id.lobby_scroll);
        battleContainer = findViewById(R.id.container_online_battle);
        playerNameInput = findViewById(R.id.input_online_player_name);
        serverHostInput = findViewById(R.id.input_online_server_host);
        serverPortInput = findViewById(R.id.input_online_server_port);
        difficultyGroup = findViewById(R.id.group_online_difficulty);
        lobbyStatus = findViewById(R.id.text_online_lobby_status);
        connectButton = findViewById(R.id.button_online_connect);
        cancelButton = findViewById(R.id.button_online_cancel);

        gameSurfaceContainer = findViewById(R.id.container_online_game_surface);
        battlePlaceholder = findViewById(R.id.text_online_battle_placeholder);
        countdownOverlay = findViewById(R.id.overlay_online_countdown);
        countdownText = findViewById(R.id.text_online_countdown);
        battleStatusOverlay = findViewById(R.id.overlay_online_battle_status);
        battleStatusText = findViewById(R.id.text_online_battle_status);
        battleResultText = findViewById(R.id.text_online_battle_result);
        battleBackButton = findViewById(R.id.button_online_battle_back);
    }

    // region: 加载 Preferences
    /**
     * 加载复用 Preferences 中存储的玩家，服务器地址，端口和难度信息
     */
    private void loadPreferences() {
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        playerNameInput.setText(preferences.getString(PREF_PLAYER_NAME, "玩家1"));
        serverHostInput.setText(preferences.getString(PREF_SERVER_HOST, "10.0.2.2"));
        serverPortInput.setText(preferences.getString(PREF_SERVER_PORT, "8888"));
        GameDifficulty difficulty = GameDifficulty.fromName(
                preferences.getString(PREF_DIFFICULTY, GameDifficulty.NORMAL.name())
        );
        selectDifficulty(difficulty == null ? GameDifficulty.NORMAL : difficulty);
    }

    private void selectDifficulty(GameDifficulty difficulty) {
        switch (difficulty) {
            case EASY:
                difficultyGroup.check(R.id.radio_online_easy);
                break;
            case NORMAL:
                difficultyGroup.check(R.id.radio_online_normal);
                break;
            case HARD:
                difficultyGroup.check(R.id.radio_online_hard);
                break;
            default:
                throw new IllegalArgumentException("未知难度: " + difficulty);
        }
    }
    // endregion

    /**
     * 提取 Intent 中可能含有的重新匹配相关信息并存储到属性中
     * @return 是否由“重新匹配”按钮跳转而来，即是否要自动发起连接
     */
    private boolean applyRematchIntent() {
        Intent intent = getIntent();
        if (!intent.getBooleanExtra(EXTRA_AUTO_CONNECT, false)) {
            return false;
        }
        String host = intent.getStringExtra(EXTRA_REMATCH_HOST);
        int port = intent.getIntExtra(EXTRA_REMATCH_PORT, -1);
        String playerName = intent.getStringExtra(EXTRA_REMATCH_NAME);
        GameDifficulty rematchDifficulty = GameDifficulty.fromName(
                intent.getStringExtra(EXTRA_REMATCH_DIFFICULTY)
        );
        if (host == null || port < 1 || playerName == null || rematchDifficulty == null) {
            return false;
        }
        serverHostInput.setText(host);
        serverPortInput.setText(String.valueOf(port));
        playerNameInput.setText(playerName);
        selectDifficulty(rematchDifficulty);
        return true;
    }

    // region: 按键事件
    private void bindActions() {
        connectButton.setOnClickListener(view -> connectToServer());
        cancelButton.setOnClickListener(view -> cancelAndReturn());
        battleBackButton.setOnClickListener(view -> finish());
        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        handleBackPressed();
                    }
                }
        );
    }

    // region: 连接操作逻辑
    private void connectToServer() {
        hideKeyboard();
        final OnlineLobbyInput input;
        try {
            input = OnlineLobbyInput.parse(
                    playerNameInput.getText().toString(),
                    serverHostInput.getText().toString(),
                    serverPortInput.getText().toString(),
                    selectedDifficulty()
            );
        } catch (IllegalArgumentException exception) {
            String message = exception.getMessage();
            lobbyStatus.setText(getString(R.string.online_status_error_format, message));
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            return;
        }

        savePreferences(input);
        // 若没有访问本地网络所需的运行时权限，向用户发起请求
        if (!ensureLocalNetworkPermission()) {
            pendingConnectAfterPermission = true;
            requestPermissions(
                    new String[]{PERMISSION_ACCESS_LOCAL_NETWORK},
                    REQUEST_LOCAL_NETWORK_PERMISSION
            );
            return;
        }
        connectWithInput(input);
    }

    private void hideKeyboard() {
        View focused = getCurrentFocus();
        if (focused == null) {
            return;
        }
        InputMethodManager manager = (InputMethodManager) getSystemService(
                Context.INPUT_METHOD_SERVICE
        );
        if (manager != null) {
            manager.hideSoftInputFromWindow(focused.getWindowToken(), 0);
        }
        focused.clearFocus();
    }

    private GameDifficulty selectedDifficulty() {
        int checkedId = difficultyGroup.getCheckedRadioButtonId();
        if (checkedId == R.id.radio_online_easy) {
            return GameDifficulty.EASY;
        }
        if (checkedId == R.id.radio_online_normal) {
            return GameDifficulty.NORMAL;
        }
        if (checkedId == R.id.radio_online_hard) {
            return GameDifficulty.HARD;
        }
        return null;
    }

    /**
     * 将输入的玩家，服务器地址，端口和难度信息保存到 Preferences 中，供以后复用
     */
    private void savePreferences(OnlineLobbyInput input) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(PREF_PLAYER_NAME, input.getPlayerName())
                .putString(PREF_SERVER_HOST, input.getServerHost())
                .putString(PREF_SERVER_PORT, String.valueOf(input.getServerPort()))
                .putString(PREF_DIFFICULTY, input.getDifficulty().name())
                .apply();
    }

    /**
     * 确认是否具有访问本地网络所需要的运行时权限
     */
    private boolean ensureLocalNetworkPermission() {
        if (Build.VERSION.SDK_INT < LOCAL_NETWORK_PERMISSION_MIN_SDK) {
            return true;
        }
        return checkSelfPermission(PERMISSION_ACCESS_LOCAL_NETWORK)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_LOCAL_NETWORK_PERMISSION) {
            return;
        }
        boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        boolean shouldConnect = pendingConnectAfterPermission;
        pendingConnectAfterPermission = false;
        if (granted && shouldConnect) {
            connectToServer();
        } else if (!granted) {
            lobbyStatus.setText(R.string.online_local_network_permission_required);
            Toast.makeText(
                    this,
                    R.string.online_local_network_permission_required,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void connectWithInput(OnlineLobbyInput input) {
        try {
            viewModel.connect(
                    input.getServerHost(),
                    input.getServerPort(),
                    input.getPlayerName(),
                    input.getDifficulty()
            );
        } catch (RuntimeException exception) {
            lobbyStatus.setText(getString(
                    R.string.online_status_error_format,
                    exception.getMessage()
            ));
        }
    }
    // endregion

    private void cancelAndReturn() {
        cancelCountdown();
        stopOnlineGameView();
        viewModel.sendLeave();
        finish();
    }

    // region: 返回操作逻辑
    /**
     * 执行返回操作时的处理
     */
    private void handleBackPressed() {
        OnlineBattleUiState state = viewModel.getUiState().getValue();
        if (state != null && shouldConfirmMatchExit(state.getStatus())) {
            showExitConfirmation();
        } else {
            finish();
        }
    }

    private boolean shouldConfirmMatchExit(OnlineBattleUiState.Status status) {
        return status == OnlineBattleUiState.Status.COUNTDOWN
                || status == OnlineBattleUiState.Status.PLAYING
                || status == OnlineBattleUiState.Status.LOCAL_DEAD;
    }

    private void showExitConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.online_exit_confirm_title)
                .setMessage(R.string.online_exit_confirm_message)
                .setNegativeButton(R.string.online_exit_continue, null)
                .setPositiveButton(R.string.online_exit_confirm, (dialog, which) -> {
                    cancelCountdown();
                    stopOnlineGameView();
                    viewModel.sendLeave();
                    finish();
                })
                .show();
    }
    // endregion
    // endregion

    private void observeNavigation() {
        viewModel.getUiState().observe(this, this::renderState);
        viewModel.getFinishedEvent().observe(this, event -> {
            if (event.getContentIfNotHandled() == null) {
                return;
            }
            OnlineBattleUiState state = viewModel.getUiState().getValue();
            if (state != null && state.getStatus() == OnlineBattleUiState.Status.FINISHED) {
                openOnlineResult(state);
            }
        });
    }

    // region: UI 状态变化响应
    /**
     * 响应 UI 状态变化
     */
    private void renderState(OnlineBattleUiState state) {
        if (state == null) {
            return;
        }
        switch (state.getStatus()) {
            case IDLE:
                showLobby();
                connectButton.setEnabled(true);
                cancelButton.setText(R.string.online_back_home);
                lobbyStatus.setText(R.string.online_status_ready);
                break;
            case CONNECTING:
                showLobby();
                connectButton.setEnabled(false);
                cancelButton.setText(R.string.online_cancel_connect);
                lobbyStatus.setText(R.string.online_status_connecting);
                break;
            case WAITING:
                showLobby();
                connectButton.setEnabled(false);
                cancelButton.setText(R.string.online_cancel_connect);
                lobbyStatus.setText(R.string.online_status_waiting);
                break;
            case COUNTDOWN:
                showBattle();
                connectButton.setEnabled(false);
                battleStatusOverlay.setVisibility(View.GONE);
                startCountdown(state);
                break;
            case PLAYING:
                showBattle();
                cancelCountdown();
                countdownOverlay.setVisibility(View.GONE);
                battleStatusOverlay.setVisibility(View.GONE);
                ensureOnlineGameView(state);
                break;
            case LOCAL_DEAD:
                showBattle();
                cancelCountdown();
                countdownOverlay.setVisibility(View.GONE);
                if (onlineGameView != null) {
                    onlineGameView.updateHudState(state);
                    onlineGameView.showLocalDeadWaiting();
                    battleStatusOverlay.setVisibility(View.GONE);
                } else {
                    showBattleStatus(
                            R.string.online_local_dead_waiting,
                            null,
                            false
                    );
                }
                break;
            case FINISHED:
                cancelCountdown();
                stopOnlineGameView();
                openOnlineResult(state);
                break;
            case ERROR:
            case DISCONNECTED:
                renderErrorState(state);
                break;
            default:
                throw new IllegalStateException("未知联机状态: " + state.getStatus());
        }
    }

    private void showLobby() {
        stopOnlineGameView();
        lobbyScroll.setVisibility(View.VISIBLE);
        battleContainer.setVisibility(View.GONE);
        countdownOverlay.setVisibility(View.GONE);
        battleStatusOverlay.setVisibility(View.GONE);
    }

    private void showBattle() {
        lobbyScroll.setVisibility(View.GONE);
        battleContainer.setVisibility(View.VISIBLE);
    }

    /**
     * 确保 OnlineGameView 对象已创建
     */
    private void ensureOnlineGameView(OnlineBattleUiState state) {
        if (onlineGameView == null) {
            Game game = GameFactory.create(state.getDifficulty());
            onlineGameView = new OnlineGameView(this, game, viewModel);
            gameSurfaceContainer.addView(
                    onlineGameView,
                    new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                    )
            );
            battlePlaceholder.setVisibility(View.GONE);
        }
        onlineGameView.updateHudState(state);
    }

    private void stopOnlineGameView() {
        if (onlineGameView == null) {
            return;
        }
        onlineGameView.shutdownGame();
        gameSurfaceContainer.removeView(onlineGameView);
        onlineGameView = null;
        battlePlaceholder.setVisibility(View.VISIBLE);
    }

    private void startCountdown(OnlineBattleUiState state) {
        long now = SystemClock.elapsedRealtime();
        if (!state.getMatchId().equals(countdownMatchId)) {
            countdownMatchId = state.getMatchId();
            if (countdownDeadline <= 0L) {
                countdownDeadline = now + Math.max(0, state.getStartsInMs());
            }
        }

        cancelTimerOnly();
        countdownOverlay.setVisibility(View.VISIBLE);
        long remaining = Math.max(0, countdownDeadline - now);
        countdownTimer = new CountDownTimer(remaining, 200) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = (millisUntilFinished + 999) / 1000;
                countdownText.setText(getString(
                        R.string.online_countdown_value,
                        (int) seconds
                ));
            }

            @Override
            public void onFinish() {
                countdownText.setText(getString(R.string.online_countdown_value, 0));
                countdownOverlay.setVisibility(View.GONE);
                viewModel.beginBattle();
            }
        };
        countdownTimer.start();
    }

    private void openOnlineResult(OnlineBattleUiState state) {
        if (resultLaunching || state.getResult() == null) {
            return;
        }
        resultLaunching = true;
        startActivity(OnlineResultActivity.createIntent(this, state, state.getResult()));
        finish();
    }

    private void renderErrorState(OnlineBattleUiState state) {
        cancelCountdown();
        stopOnlineGameView();
        String detail = state.getErrorMessage();
        if (detail == null || detail.isBlank()) {
            detail = state.getErrorCode();
        }
        String message = getString(R.string.online_status_error_format, detail);
        if (battleContainer.getVisibility() == View.VISIBLE) {
            showBattleStatus(message, null, true);
        } else {
            showLobby();
            connectButton.setEnabled(false);
            cancelButton.setText(R.string.online_back_home);
            lobbyStatus.setText(message);
        }
    }

    private void showBattleStatus(Integer titleRes, String detail, boolean showBack) {
        battleStatusOverlay.setVisibility(View.VISIBLE);
        battleStatusText.setText(titleRes == null ? "" : getString(titleRes));
        if (detail == null || detail.isEmpty()) {
            battleResultText.setVisibility(View.GONE);
        } else {
            battleResultText.setText(detail);
            battleResultText.setVisibility(View.VISIBLE);
        }
        battleBackButton.setVisibility(showBack ? View.VISIBLE : View.GONE);
    }

    private void showBattleStatus(String title, String detail, boolean showBack) {
        battleStatusOverlay.setVisibility(View.VISIBLE);
        battleStatusText.setText(title);
        if (detail == null || detail.isEmpty()) {
            battleResultText.setVisibility(View.GONE);
        } else {
            battleResultText.setText(detail);
            battleResultText.setVisibility(View.VISIBLE);
        }
        battleBackButton.setVisibility(showBack ? View.VISIBLE : View.GONE);
    }
    // endregion

    // region: 倒计时管理
    /**
     * 清除定时器
     */
    private void cancelTimerOnly() {
        if (countdownTimer != null) {
            countdownTimer.cancel();
            countdownTimer = null;
        }
    }

    /**
     * 清除定时器，绑定的对局 ID，以及对应的倒计时结束时间
     */
    private void cancelCountdown() {
        cancelTimerOnly();
        countdownDeadline = 0L;
        countdownMatchId = null;
    }
    // endregion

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
