package edu.hitsz.infrastructure.network.protocol;

import java.util.List;

import edu.hitsz.domain.gameplay.GameDifficulty;

/**
 * Android 客户端使用的单行 JSON 消息 record 定义。
 */
public final class BattleMessages {

    private BattleMessages() {
    }

    // 密封接口限定实现类
    public sealed interface ClientMessage permits Join, Score, Dead, Leave, Pong {
        BattleMessageType type();
    }

    public sealed interface ServerMessage permits Waiting, Start, OpponentScore,
            OpponentDead, Result, MatchAborted, ErrorMessage, Ping {
        BattleMessageType type();
    }

    public record Join(
            BattleMessageType type,
            String name,
            GameDifficulty difficulty
    ) implements ClientMessage {
        public Join(String name, GameDifficulty difficulty) {
            this(BattleMessageType.JOIN, name, difficulty);
        }
    }

    public record Score(
            BattleMessageType type,
            int score
    ) implements ClientMessage {
        public Score(int score) {
            this(BattleMessageType.SCORE, score);
        }
    }

    public record Dead(
            BattleMessageType type,
            int score
    ) implements ClientMessage {
        public Dead(int score) {
            this(BattleMessageType.DEAD, score);
        }
    }

    public record Leave(
            BattleMessageType type
    ) implements ClientMessage {
        public Leave() {
            this(BattleMessageType.LEAVE);
        }
    }

    public record Pong(
            BattleMessageType type
    ) implements ClientMessage {
        public Pong() {
            this(BattleMessageType.PONG);
        }
    }

    public record Waiting(
            BattleMessageType type
    ) implements ServerMessage {
    }

    public record Start(
            BattleMessageType type,
            String matchId,
            String playerId,
            String opponentName,
            GameDifficulty difficulty,
            int startsInMs // 游戏开始倒计时的时长
    ) implements ServerMessage {
    }

    public record OpponentScore(
            BattleMessageType type,
            int score
    ) implements ServerMessage {
    }

    public record OpponentDead(
            BattleMessageType type,
            int score
    ) implements ServerMessage {
    }

    public record PlayerResult(
            String playerId,
            String name,
            int score
    ) {
    }

    public record Result(
            BattleMessageType type,
            String reason,
            String winnerId,
            List<PlayerResult> players
    ) implements ServerMessage {
    }

    public record MatchAborted(
            BattleMessageType type,
            String reason
    ) implements ServerMessage {
    }

    public record ErrorMessage(
            BattleMessageType type,
            String code,
            String message
    ) implements ServerMessage {
    }

    public record Ping(
            BattleMessageType type
    ) implements ServerMessage {
    }
}
