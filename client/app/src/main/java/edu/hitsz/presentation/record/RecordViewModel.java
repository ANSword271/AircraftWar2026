package edu.hitsz.presentation.record;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import edu.hitsz.presentation.common.Event;
import edu.hitsz.domain.record.Record;
import edu.hitsz.domain.record.RecordDao;

/**
 * 排行榜界面的 ViewModel
 * 负责管理排行榜数据状态 (LiveData) 与用户操作消息通知，符合 MVVM 架构规范
 */
public class RecordViewModel extends ViewModel {

    private final MutableLiveData<List<Record>> recordsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> messageEvent = new MutableLiveData<>();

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
