package edu.hitsz.infrastructure.network.protocol;

/**
 * 表示服务端返回了不可解析或不完整的协议消息。
 */
public final class BattleProtocolException extends Exception {

    private final String code;

    public BattleProtocolException(String code, String message) {
        super(message);
        this.code = code;
    }

    public BattleProtocolException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
