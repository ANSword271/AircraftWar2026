package edu.hitsz.presentation.record;

import android.app.AlertDialog;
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

    private ListView listViewRecords;
    private TextView textEmptyRecords;
    private TextView textDifficultyTitle;

    private TextView tabModeEasy;
    private TextView tabModeNormal;
    private TextView tabModeHard;

    private RecordDao recordDao;
    private RecordViewModel viewModel;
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
        textDifficultyTitle.setText("模式：" + currentMode);

        // 更新 Tab 按钮视觉选中状态
        updateTabStyles();

        // 通过 ViewModel 驱动数据重新加载
        viewModel.loadRecords(recordDao, currentMode);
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
