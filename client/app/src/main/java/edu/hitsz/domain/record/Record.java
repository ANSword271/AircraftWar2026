package edu.hitsz.domain.record;

/**
 * 排行榜记录实体类
 * 对应数据库中的每一条游戏得分记录，区分不同游戏模式
 */
public class Record {

    // 记录在数据库中的主键ID
    private int id;
    // 玩家姓名
    private String username;
    // 游戏得分
    private int score;
    // 记录创建时间
    private String time;
    // 游戏模式（如 "简单", "普通", "困难"）
    private String gameMode;

    // 包含所有字段的构造方法（从数据库读取数据时使用）
    public Record(int id, String username, int score, String time, String gameMode) {
        this.id = id;
        this.username = username;
        this.score = score;
        this.time = time;
        this.gameMode = gameMode;
    }

    // 不带ID的构造方法（用于插入新记录时，数据库自动生成自增ID）
    public Record(String username, int score, String time, String gameMode) {
        this.username = username;
        this.score = score;
        this.time = time;
        this.gameMode = gameMode;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getGameMode() {
        return gameMode;
    }

    public void setGameMode(String gameMode) {
        this.gameMode = gameMode;
    }

    @Override
    public String toString() {
        return "Record{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", score=" + score +
                ", time='" + time + '\'' +
                ", gameMode='" + gameMode + '\'' +
                '}';
    }
}
