package aircraftwar.server.protocol;

import java.util.List;

/**
 * 单行 JSON 协议中允许出现的消息定义。
 */
public final class ProtocolMessages {

    private ProtocolMessages() {
    }

    /** 客户端发送给服务端的消息。 */
    public sealed interface ClientMessage permits Join, Score, Dead, Leave, Pong {
        MessageType type();
    }

    /** 服务端发送给客户端的消息。 */
    public sealed interface ServerMessage permits Waiting, Start, OpponentScore,
            OpponentDead, Result, MatchAborted, ErrorMessage, Ping {
        MessageType type();
    }

    // 使用 record 特性自动生成 final 类
    public record Join(
            MessageType type,
            String name,
            Difficulty difficulty
    ) implements ClientMessage {
    }

    public record Score(
            MessageType type,
            int score
    ) implements ClientMessage {
    }

    public record Dead(
            MessageType type,
            int score
    ) implements ClientMessage {
    }

    public record Leave(
            MessageType type
    ) implements ClientMessage {
    }

    public record Pong(
            MessageType type
    ) implements ClientMessage {
    }

    public record Waiting(
            MessageType type
    ) implements ServerMessage {
    }

    public record Start(
            MessageType type,
            String matchId,
            String playerId,
            String opponentName,
            Difficulty difficulty,
            int startsInMs
    ) implements ServerMessage {
    }

    public record OpponentScore(
            MessageType type,
            int score
    ) implements ServerMessage {
    }

    public record OpponentDead(
            MessageType type,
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
            MessageType type,
            String reason,
            String winnerId,
            List<PlayerResult> players
    ) implements ServerMessage {
    }

    public record MatchAborted(
            MessageType type,
            String reason
    ) implements ServerMessage {
    }

    public record ErrorMessage(
            MessageType type,
            String code,
            String message
    ) implements ServerMessage {
    }

    public record Ping(
            MessageType type
    ) implements ServerMessage {
    }
}
