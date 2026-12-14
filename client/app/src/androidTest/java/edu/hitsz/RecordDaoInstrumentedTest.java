package edu.hitsz;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import edu.hitsz.domain.record.Record;
import edu.hitsz.domain.record.RecordDao;
import edu.hitsz.infrastructure.persistence.RecordDaoImpl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * RecordDao 数据库操作的 Android 单元测试（支持模式区分与更新）
 */
@RunWith(AndroidJUnit4.class)
public class RecordDaoInstrumentedTest {

    private RecordDao recordDao;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("rank.db");
        recordDao = new RecordDaoImpl(context);
    }

    @Test
    public void testAddAndGetRecordsByMode() {
        // 插入不同模式的记录
        Record r1 = new Record("张三", 500, "2026-11-28 10:00", "简单");
        Record r2 = new Record("李四", 800, "2026-11-28 11:00", "简单");
        Record r3 = new Record("王五", 990, "2026-11-28 12:00", "困难");

        recordDao.addRecord(r1);
        recordDao.addRecord(r2);
        recordDao.addRecord(r3);

        // 测试按模式过滤："简单" 模式应包含 2 条记录，且降序排列
        List<Record> easyRecords = recordDao.getRecordsByMode("简单");
        assertNotNull(easyRecords);
        assertEquals(2, easyRecords.size());
        assertEquals("李四", easyRecords.get(0).getUsername());
        assertEquals(800, easyRecords.get(0).getScore());

        // 测试 "困难" 模式应包含 1 条记录
        List<Record> hardRecords = recordDao.getRecordsByMode("困难");
        assertNotNull(hardRecords);
        assertEquals(1, hardRecords.size());
        assertEquals("王五", hardRecords.get(0).getUsername());
    }

    @Test
    public void testUpdateRecord() {
        Record r1 = new Record("赵六", 300, "2026-11-28 13:00", "正常");
        recordDao.addRecord(r1);

        Record existing = recordDao.getRecordByNameAndMode("赵六", "正常");
        assertNotNull(existing);
        assertEquals(300, existing.getScore());

        // 更新得分与时间
        existing.setScore(660);
        existing.setTime("2026-11-29 14:00");
        recordDao.updateRecord(existing);

        Record updated = recordDao.getRecordByNameAndMode("赵六", "正常");
        assertNotNull(updated);
        assertEquals(660, updated.getScore());
    }
}
