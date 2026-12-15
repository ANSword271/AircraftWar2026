package aircraftwar.server.rank;

import aircraftwar.server.protocol.Difficulty;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 单机、联机共用同一张表。一个昵称在每个难度下只占一个名次。 */
public final class RankDao {
    public record Entry(String name, int score, long createdAt) {}

    private final String url;

    public RankDao(Path database) throws SQLException {
        url = "jdbc:sqlite:" + database.toAbsolutePath();
        try (Connection db = DriverManager.getConnection(url);
             var statement = db.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS ranks (
                        name TEXT NOT NULL,
                        difficulty TEXT NOT NULL,
                        score INTEGER NOT NULL CHECK(score >= 0),
                        created_at INTEGER NOT NULL,
                        PRIMARY KEY(difficulty, name)
                    )
                    """);
            statement.execute("""
                    CREATE INDEX IF NOT EXISTS rank_order
                    ON ranks(difficulty, score DESC, created_at, name)
                    """);
        }
    }

    /** 在同一条 SQL 中比较并更新，避免并发上传时低分覆盖高分。 */
    public boolean save(String name, Difficulty difficulty, int score) throws SQLException {
        String sql = """
                INSERT INTO ranks(name, difficulty, score, created_at) VALUES (?, ?, ?, ?)
                ON CONFLICT(difficulty, name) DO UPDATE
                SET score = excluded.score, created_at = excluded.created_at
                WHERE excluded.score > ranks.score
                """;
        try (Connection db = DriverManager.getConnection(url);
             var statement = db.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, difficulty.name());
            statement.setInt(3, score);
            statement.setLong(4, System.currentTimeMillis());
            return statement.executeUpdate() == 1;
        }
    }

    public List<Entry> top(Difficulty difficulty) throws SQLException {
        String sql = """
                SELECT name, score, created_at FROM ranks WHERE difficulty = ?
                ORDER BY score DESC, created_at, name LIMIT 20
                """;
        try (Connection db = DriverManager.getConnection(url);
             var statement = db.prepareStatement(sql)) {
            statement.setString(1, difficulty.name());
            List<Entry> entries = new ArrayList<>();
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    entries.add(new Entry(rows.getString(1), rows.getInt(2), rows.getLong(3)));
                }
            }
            return entries;
        }
    }
}
