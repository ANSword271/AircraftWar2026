package aircraftwar.server.protocol;

import java.util.Locale;

/**
 * 联机对战支持的难度。
 */
public enum Difficulty {
    EASY,
    NORMAL,
    HARD;

    /**
     * 将协议中的难度字符串转换为枚举，忽略大小写。
     */
    public static Difficulty fromWireName(String value) {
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
