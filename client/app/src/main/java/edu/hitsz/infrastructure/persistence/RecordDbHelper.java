package edu.hitsz.infrastructure.persistence;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite 数据库帮助类
 * 用于创建排行榜数据库 rank.db 以及管理包含 game_mode 的 rank 数据表
 */
public class RecordDbHelper extends SQLiteOpenHelper {

    // 数据库文件名
    private static final String DB_NAME = "rank.db";
    // 数据库版本号升级为 2，以应用包含 game_mode 列的最新结构
    private static final int DB_VERSION = 2;

    // 表名
    public static final String TABLE_NAME = "rank";
    // 列名定义
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_SCORE = "score";
    public static final String COLUMN_TIME = "time";
    public static final String COLUMN_GAME_MODE = "game_mode";

    public RecordDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // 首次创建数据库时调用，执行建表 SQL
    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_NAME + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_NAME + " TEXT, "
                + COLUMN_SCORE + " INTEGER, "
                + COLUMN_TIME + " TEXT, "
                + COLUMN_GAME_MODE + " TEXT)";
        db.execSQL(sql);
    }

    // 数据库版本升级时调用
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }
}
