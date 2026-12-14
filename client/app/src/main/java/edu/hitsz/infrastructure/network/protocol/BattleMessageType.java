package edu.hitsz.infrastructure.network.protocol;

import java.util.Locale;

/**
 * 联机对战协议中的消息类型。
 */
public enum BattleMessageType {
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
     * 将线上字符串转换为消息类型，未知类型返回 null。
     */
    public static BattleMessageType fromWireName(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public boolean isClientMessage() {
        return this == JOIN || this == SCORE || this == DEAD || this == LEAVE || this == PONG;
    }

    public boolean isServerMessage() {
        return !isClientMessage();
    }
}
