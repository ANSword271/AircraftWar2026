package edu.hitsz.presentation.record;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Collections;
import java.util.List;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.domain.record.Record;
import edu.hitsz.domain.record.RecordDao;
import edu.hitsz.infrastructure.network.RankApiClient;
import edu.hitsz.presentation.common.Event;

import okhttp3.Call;

/**
 * 排行榜界面的 ViewModel
 * 负责管理排行榜数据状态 (LiveData) 与用户操作消息通知，符合 MVVM 架构规范
 */
public class RecordViewModel extends ViewModel {

    private final MutableLiveData<List<Record>> recordsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> messageEvent = new MutableLiveData<>();

    private final Handler main = new Handler(Looper.getMainLooper());
    final MutableLiveData<Boolean> addressError = new MutableLiveData<>(false);
    final MutableLiveData<String> emptyText = new MutableLiveData<>();
    final MutableLiveData<String> uploadStatus = new MutableLiveData<>();
    private Call query;
    private int generation;
    private boolean uploading;
    private boolean uploaded;

    // 切换难度或切回本地榜后，已排队的旧回调也不能覆盖新列表。
    private void cancelQuery() {
        addressError.setValue(false);
        generation++;
        if (query != null) query.cancel();
        query = null;
    }

    void clearList(String text) {
        cancelQuery();
        emptyText.setValue(text);
        recordsLiveData.setValue(Collections.emptyList());
    }

    void loadCloud(RankApiClient api, GameDifficulty difficulty, String mode) {
        clearList("正在加载云排行榜…");
        int current = generation;
        query = api.query(difficulty, mode, (rows, error) -> main.post(() -> {
            if (current != generation) return;
            addressError.setValue(error != null);
            emptyText.setValue(error == null ? "该难度还没有云端成绩" : "加载失败，" + error);
            if (rows != null) recordsLiveData.setValue(rows);
        }));
    }

    boolean isUploading() {
        return uploading;
    }

    boolean isUploaded() {
        return uploaded;
    }

    void upload(RankApiClient api, String name, int score, GameDifficulty difficulty) {
        if (uploading || uploaded) return;
        uploading = true;
        uploadStatus.setValue("正在上传成绩…");
        api.upload(name, score, difficulty, (updated, error) -> main.post(() -> {
            uploading = false;
            uploaded = error == null;
            if (uploaded) {
                messageEvent.setValue(new Event<>(updated ? "云端成绩已更新" : "已保留云端最高分"));
                uploadStatus.setValue(null);
            } else {
                uploadStatus.setValue("上传失败，" + error + "。点击重试");
            }
        }));
    }

    @Override protected void onCleared() {
        cancelQuery();
    }

    public LiveData<List<Record>> getRecordsLiveData() {
        return recordsLiveData;
    }

    public LiveData<Event<String>> getMessageEvent() {
        return messageEvent;
    }

    /**
     * 加载特定模式的排行榜数据
     */
    public void loadRecords(RecordDao recordDao, String gameMode) {
        cancelQuery();
        emptyText.setValue("该模式下暂无排行榜记录");
        if (recordDao != null) {
            List<Record> list = recordDao.getRecordsByMode(gameMode);
            recordsLiveData.setValue(list);
        }
    }

    /**
     * 删除指定排行榜记录
     */
    public void deleteRecord(RecordDao recordDao, Record record, String gameMode) {
        if (recordDao != null && record != null) {
            recordDao.deleteRecord(record.getId());
            messageEvent.setValue(new Event<>("记录已成功删除"));
            loadRecords(recordDao, gameMode);
        }
    }
}
