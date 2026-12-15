package edu.hitsz.presentation.record;

import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.infrastructure.network.RankApiClient;
import edu.hitsz.infrastructure.network.ServerSettings;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.lifecycle.ViewModelProvider;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.presentation.home.HomeActivity;
import edu.hitsz.R;
import edu.hitsz.domain.record.Record;
import edu.hitsz.domain.record.RecordDao;
import edu.hitsz.infrastructure.persistence.RecordDaoImpl;

/**
 * 排行榜主界面 Activity (遵循 MVVM 架构)
 * 支持按“简单”、“正常”、“困难”模式单独展示排行榜数据
 */
public class RecordActivity extends ComponentActivity {

    public static final String EXTRA_GAME_MODE = "edu.hitsz.extra.GAME_MODE";

    private static final String UPLOAD_NAME = "rank.name";
    private static final String UPLOAD_SCORE = "rank.score";
    private static final String LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK";
    private RecordViewModel viewModel;
    private boolean cloud;
    private boolean pendingUpload;
    private boolean requestingPermission;
    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                requestingPermission = false;
                if (!cloud) return;
                if (granted) loadCloud();
                else viewModel.clearList("请允许本地网络访问后点击刷新");
            });

    public static Intent uploadIntent(Context context, String mode, String name, int score) {
        return new Intent(context, RecordActivity.class).putExtra(EXTRA_GAME_MODE, mode)
                .putExtra(UPLOAD_NAME, name).putExtra(UPLOAD_SCORE, score);
    }

    private ListView listViewRecords;
    private TextView textEmptyRecords;
    private TextView textDifficultyTitle;

    private TextView tabModeEasy;
    private TextView tabModeNormal;
    private TextView tabModeHard;

    private RecordDao recordDao;
    private RecordAdapter adapter;
    private final List<Record> recordList = new ArrayList<>();

    // 当前选中的游戏模式，默认为 "简单"
    private String currentMode = "简单";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_record);

        listViewRecords = findViewById(R.id.list_view_records);
        textEmptyRecords = findViewById(R.id.text_empty_records);
        textDifficultyTitle = findViewById(R.id.text_record_difficulty_title);

        tabModeEasy = findViewById(R.id.tab_mode_easy);
        tabModeNormal = findViewById(R.id.tab_mode_normal);
        tabModeHard = findViewById(R.id.tab_mode_hard);

        TextView buttonBackMenu = findViewById(R.id.button_back_menu);

        // 如果 Intent 中带有了游戏模式，则默认选中对应模式
        String modeExtra = getIntent().getStringExtra(EXTRA_GAME_MODE);
        if (modeExtra != null && !modeExtra.trim().isEmpty()) {
            currentMode = modeExtra;
        }

        pendingUpload = getIntent().hasExtra(UPLOAD_NAME);
        cloud = pendingUpload;
        if (savedInstanceState != null) {
            cloud = savedInstanceState.getBoolean("cloud");
            currentMode = savedInstanceState.getString("mode", currentMode);
            pendingUpload = savedInstanceState.getBoolean("pendingUpload");
        }

        // 初始化 DAO 与 MVVM ViewModel
        recordDao = new RecordDaoImpl(this);
        viewModel = new ViewModelProvider(this).get(RecordViewModel.class);

        // 初始化 Adapter
        adapter = new RecordAdapter(this, recordList, (record, position) -> showDeleteDialog(record));
        listViewRecords.setAdapter(adapter);

        // 观察 ViewModel 数据流 (MVVM LiveData)
        observeViewModel();

        // 绑定模式切换 Tab 点击事件
        tabModeEasy.setOnClickListener(v -> switchMode("简单"));
        tabModeNormal.setOnClickListener(v -> switchMode("正常"));
        tabModeHard.setOnClickListener(v -> switchMode("困难"));

        findViewById(R.id.tab_local).setOnClickListener(v -> selectSource(false));
        findViewById(R.id.tab_cloud).setOnClickListener(v -> selectSource(true));
        findViewById(R.id.rank_host).setOnClickListener(v -> editHost());
        findViewById(R.id.rank_refresh).setOnClickListener(v -> loadCloud());
        findViewById(R.id.upload_status).setOnClickListener(v -> {
            pendingUpload = true;
            loadCloud();
        });

        // 初始化选中模式与数据刷新
        switchMode(currentMode);

        // 返回主菜单按钮
        buttonBackMenu.setOnClickListener(v -> {
            Intent intent = new Intent(RecordActivity.this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }

    /**
     * 订阅 ViewModel 的 LiveData 状态变化
     */
    private void observeViewModel() {
        viewModel.emptyText.observe(this, textEmptyRecords::setText);
        viewModel.uploadStatus.observe(this, status -> {
            renderUploadStatus();
            if (cloud && !viewModel.isUploading()) loadCloud();
        });
        viewModel.getRecordsLiveData().observe(this, latestRecords -> {
            recordList.clear();
            if (latestRecords != null) {
                recordList.addAll(latestRecords);
            }

            adapter.notifyDataSetChanged();

            if (recordList.isEmpty()) {
                textEmptyRecords.setVisibility(View.VISIBLE);
                listViewRecords.setVisibility(View.GONE);
            } else {
                textEmptyRecords.setVisibility(View.GONE);
                listViewRecords.setVisibility(View.VISIBLE);
            }
        });

        viewModel.getMessageEvent().observe(this, event -> {
            String message = event.getContentIfNotHandled();
            if (message != null) {
                Toast.makeText(RecordActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * 切换显示的游戏模式榜单
     */
    private void switchMode(String mode) {
        this.currentMode = mode;
        textDifficultyTitle.setText(cloud ? currentMode + "模式  ·  单机与联机前 20 名" : "模式：" + currentMode);
        adapter.setCloud(cloud);
        findViewById(R.id.delete_header).setVisibility(cloud ? View.GONE : View.VISIBLE);
        findViewById(R.id.cloud_tools).setVisibility(cloud ? View.VISIBLE : View.GONE);
        findViewById(R.id.tab_cloud).setBackgroundResource(cloud ? R.drawable.bg_difficulty_normal : R.drawable.bg_button_secondary);
        findViewById(R.id.tab_local).setBackgroundResource(cloud ? R.drawable.bg_button_secondary : R.drawable.bg_difficulty_normal);
        renderUploadStatus();

        // 更新 Tab 按钮视觉选中状态
        updateTabStyles();

        // 通过 ViewModel 驱动数据重新加载
        if (cloud) loadCloud();
        else viewModel.loadRecords(recordDao, currentMode);
    }

    private void selectSource(boolean useCloud) {
        cloud = useCloud;
        switchMode(currentMode);
    }

    private void renderUploadStatus() {
        TextView status = findViewById(R.id.upload_status);
        String message = viewModel.uploadStatus.getValue();
        status.setText(message);
        status.setEnabled(!viewModel.isUploading());
        status.setVisibility(cloud && message != null ? View.VISIBLE : View.GONE);
        findViewById(R.id.rank_host).setEnabled(!viewModel.isUploading());
    }

    private GameDifficulty difficulty(String label) {
        if (getString(R.string.difficulty_hard).equals(label)) return GameDifficulty.HARD;
        if (getString(R.string.difficulty_normal).equals(label)) return GameDifficulty.NORMAL;
        return GameDifficulty.EASY;
    }

    private void loadCloud() {
        String host = ServerSettings.host(this);
        TextView address = findViewById(R.id.rank_host);
        address.setText("修改地址  " + host + ":8080");
        if (Build.VERSION.SDK_INT >= 37 && checkSelfPermission(LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
            viewModel.clearList("云排行榜需要本地网络权限");
            if (!requestingPermission) {
                requestingPermission = true;
                permission.launch(LOCAL_NETWORK);
            }
            return;
        }
        RankApiClient api;
        try {
            api = new RankApiClient(host);
        } catch (IllegalArgumentException e) {
            viewModel.clearList("服务器地址无效，请点击上方修改地址");
            return;
        }
        // 上传始终使用结算时的难度，查询使用当前选中的难度。
        if (pendingUpload && !viewModel.isUploaded()) {
            pendingUpload = false;
            viewModel.upload(api, getIntent().getStringExtra(UPLOAD_NAME),
                    getIntent().getIntExtra(UPLOAD_SCORE, -1),
                    difficulty(getIntent().getStringExtra(EXTRA_GAME_MODE)));
        }
        if (viewModel.isUploading()) viewModel.clearList("上传结束后将刷新榜单");
        else viewModel.loadCloud(api, difficulty(currentMode), currentMode);
    }

    private void editHost() {
        EditText input = new EditText(this);
        input.setSingleLine();
        input.setText(ServerSettings.host(this));
        input.selectAll();
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("服务器地址")
                .setMessage("与联机大厅共用地址。只填电脑 IP 或主机名，云榜端口固定为 8080。")
                .setView(input).setNegativeButton("取消", null)
                .setPositiveButton("保存并刷新", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String host = input.getText().toString().trim();
            try {
                new RankApiClient(host);
            } catch (IllegalArgumentException e) {
                input.setError("请填写有效的 IP 或主机名");
                return;
            }
            ServerSettings.saveHost(this, host);
            dialog.dismiss();
            loadCloud();
        });
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putBoolean("cloud", cloud);
        out.putString("mode", currentMode);
        out.putBoolean("pendingUpload", pendingUpload || viewModel.isUploading());
        super.onSaveInstanceState(out);
    }

    /**
     * 更新模式 Tab 的高亮样式
     */
    private void updateTabStyles() {
        tabModeEasy.setBackgroundResource(currentMode.equals("简单") ? R.drawable.bg_difficulty_easy : R.drawable.bg_button_secondary);
        tabModeEasy.setTextColor(currentMode.equals("简单") ? Color.parseColor("#F5FAFF") : Color.parseColor("#B3C3D9"));

        tabModeNormal.setBackgroundResource(currentMode.equals("正常") ? R.drawable.bg_difficulty_normal : R.drawable.bg_button_secondary);
        tabModeNormal.setTextColor(currentMode.equals("正常") ? Color.parseColor("#F5FAFF") : Color.parseColor("#B3C3D9"));

        tabModeHard.setBackgroundResource(currentMode.equals("困难") ? R.drawable.bg_difficulty_hard : R.drawable.bg_button_secondary);
        tabModeHard.setTextColor(currentMode.equals("困难") ? Color.parseColor("#F5FAFF") : Color.parseColor("#B3C3D9"));
    }

    /**
     * 确认删除对话框
     */
    private void showDeleteDialog(Record record) {
        new AlertDialog.Builder(this)
                .setTitle("删除提示")
                .setMessage("确定要删除玩家 [" + record.getUsername() + "] 在 " + currentMode + " 模式下得分为 " + record.getScore() + " 的记录吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    // 通过 ViewModel 执行删除与刷新的 UI 事务
                    viewModel.deleteRecord(recordDao, record, currentMode);
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
