package edu.hitsz.domain.record;

import java.util.List;

/**
 * 排行榜数据访问对象接口 (DAO模式)
 * 定义排行榜数据的增删改查规范，支持按模式分类与同名覆盖操作
 */
public interface RecordDao {

    /**
     * 获取指定游戏模式下的排行榜记录（按得分从高到低降序排列）
     * @param gameMode 游戏模式（如 "简单", "普通", "困难"）
     * @return 记录列表
     */
    List<Record> getRecordsByMode(String gameMode);

    /**
     * 获取所有排行榜记录
     * @return 所有记录列表
     */
    List<Record> getAllRecords();

    /**
     * 根据玩家姓名与游戏模式查找是否已有记录
     * @param username 玩家姓名
     * @param gameMode 游戏模式
     * @return 查找到的 Record 实体，若不存在则返回 null
     */
    Record getRecordByNameAndMode(String username, String gameMode);

    /**
     * 添加一条新的游戏得分记录
     * @param record 待添加的记录
     */
    void addRecord(Record record);

    /**
     * 更新已存在的游戏得分记录（包含新分数与新时间）
     * @param record 待更新的记录
     */
    void updateRecord(Record record);

    /**
     * 根据主键ID删除指定记录
     * @param id 记录ID
     */
    void deleteRecord(int id);
}
