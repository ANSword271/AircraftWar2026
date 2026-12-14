package edu.hitsz.infrastructure.persistence;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.domain.record.Record;
import edu.hitsz.domain.record.RecordDao;

/**
 * 基于 SQLite 数据库的排行榜 DAO 实现类
 * 支持区分游戏模式的 CRUD 查询与同名数据更新
 */
public class RecordDaoImpl implements RecordDao {

    private final RecordDbHelper dbHelper;

    public RecordDaoImpl(Context context) {
        this.dbHelper = new RecordDbHelper(context);
    }

    /**
     * 按指定游戏模式查询排行榜，并按得分从高到低 (score DESC) 排序
     */
    @Override
    public List<Record> getRecordsByMode(String gameMode) {
        List<Record> recordList = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                RecordDbHelper.TABLE_NAME,
                null,
                RecordDbHelper.COLUMN_GAME_MODE + "=?",
                new String[]{gameMode},
                null,
                null,
                RecordDbHelper.COLUMN_SCORE + " DESC"
        );

        if (cursor != null) {
            while (cursor.moveToNext()) {
                Record record = parseRecordFromCursor(cursor);
                recordList.add(record);
            }
            cursor.close();
        }

        return recordList;
    }

    /**
     * 查询所有排行榜记录，按得分降序排序
     */
    @Override
    public List<Record> getAllRecords() {
        List<Record> recordList = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                RecordDbHelper.TABLE_NAME,
                null,
                null,
                null,
                null,
                null,
                RecordDbHelper.COLUMN_SCORE + " DESC"
        );

        if (cursor != null) {
            while (cursor.moveToNext()) {
                Record record = parseRecordFromCursor(cursor);
                recordList.add(record);
            }
            cursor.close();
        }

        return recordList;
    }

    /**
     * 根据玩家姓名与游戏模式查找已有记录
     */
    @Override
    public Record getRecordByNameAndMode(String username, String gameMode) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                RecordDbHelper.TABLE_NAME,
                null,
                RecordDbHelper.COLUMN_NAME + "=? AND " + RecordDbHelper.COLUMN_GAME_MODE + "=?",
                new String[]{username, gameMode},
                null,
                null,
                null
        );

        Record record = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                record = parseRecordFromCursor(cursor);
            }
            cursor.close();
        }

        return record;
    }

    /**
     * 向数据库中插入一条新的游戏得分记录
     */
    @Override
    public void addRecord(Record record) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(RecordDbHelper.COLUMN_NAME, record.getUsername());
        values.put(RecordDbHelper.COLUMN_SCORE, record.getScore());
        values.put(RecordDbHelper.COLUMN_TIME, record.getTime());
        values.put(RecordDbHelper.COLUMN_GAME_MODE, record.getGameMode());

        db.insert(RecordDbHelper.TABLE_NAME, null, values);
    }

    /**
     * 更新已有记录的得分与时间
     */
    @Override
    public void updateRecord(Record record) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(RecordDbHelper.COLUMN_SCORE, record.getScore());
        values.put(RecordDbHelper.COLUMN_TIME, record.getTime());

        db.update(
                RecordDbHelper.TABLE_NAME,
                values,
                RecordDbHelper.COLUMN_ID + "=?",
                new String[]{String.valueOf(record.getId())}
        );
    }

    /**
     * 根据记录 _id 主键从数据库中删除指定行
     */
    @Override
    public void deleteRecord(int id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                RecordDbHelper.TABLE_NAME,
                RecordDbHelper.COLUMN_ID + "=?",
                new String[]{String.valueOf(id)}
        );
    }

    // 内部从 Cursor 解析 Record 对象的辅助方法
    private Record parseRecordFromCursor(Cursor cursor) {
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(RecordDbHelper.COLUMN_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(RecordDbHelper.COLUMN_NAME));
        int score = cursor.getInt(cursor.getColumnIndexOrThrow(RecordDbHelper.COLUMN_SCORE));
        String time = cursor.getString(cursor.getColumnIndexOrThrow(RecordDbHelper.COLUMN_TIME));
        String gameMode = cursor.getString(cursor.getColumnIndexOrThrow(RecordDbHelper.COLUMN_GAME_MODE));

        return new Record(id, name, score, time, gameMode);
    }
}
