package aircraftwar.server.protocol;

import java.util.Locale;

/**
 * 通信协议中的消息类型。
 */
public enum MessageType {
    JOIN,
    SCORE,
    DEAD,
    LEAVE,
    PONG,
    WAITING,
    START,
    OPPONENT_SCORE,
    OPPONENT_DEAD,
    RESULT,
    MATCH_ABORTED,
    ERROR,
    PING;

    /**
     * 将 JSON 中的 type 字段转换为枚举，忽略大小写。
     */
    public static MessageType fromWireName(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
