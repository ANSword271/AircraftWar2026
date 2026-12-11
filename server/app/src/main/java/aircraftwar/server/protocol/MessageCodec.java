package aircraftwar.server.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * 负责单行 JSON 消息的编解码与基础字段校验。
 */
public final class MessageCodec {

    private static final int MAX_MESSAGE_LENGTH = 16 * 1024;
    private static final int MAX_NAME_LENGTH = 16;
    private final Gson gson = new GsonBuilder()
            .disableHtmlEscaping() // 关闭 HTML 字符转义，避免将某些字符编码成 Unicode 形式
            .create();

    /**
     * 解析客户端发送的一行 JSON。
     */
    public ProtocolMessages.ClientMessage decodeClient(String line) throws ProtocolException {
        if (line == null || line.isBlank()) {
            throw new ProtocolException("EMPTY_MESSAGE", "消息不能为空");
        }
        if (line.length() > MAX_MESSAGE_LENGTH) {
            throw new ProtocolException("MESSAGE_TOO_LARGE", "消息长度超过限制");
        }

        // 将消息字符串解析为 json 对象
        final JsonObject object;
        try {
            JsonElement root = JsonParser.parseString(line);
            if (!root.isJsonObject()) {
                throw new ProtocolException("INVALID_JSON", "消息必须是 JSON 对象");
            }
            object = root.getAsJsonObject();
        } catch (JsonParseException | IllegalStateException exception) {
            throw new ProtocolException("INVALID_JSON", "消息不是合法 JSON", exception);
        }

        // 将 json 对象解析为对应的 ProtocolMessages 对象
        MessageType type = parseType(object);
        try {
            return switch (type) {
                case JOIN -> new ProtocolMessages.Join(type, parseName(object), parseDifficulty(object));
                case SCORE -> new ProtocolMessages.Score(type, parseScore(object));
                case DEAD -> new ProtocolMessages.Dead(type, parseScore(object));
                case LEAVE -> new ProtocolMessages.Leave(type);
                case PONG -> new ProtocolMessages.Pong(type);
                default -> throw new ProtocolException(
                        "CLIENT_MESSAGE_NOT_ALLOWED",
                        "客户端不允许发送消息类型: " + type
                );
            };
        } catch (ProtocolException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new ProtocolException("INVALID_FIELD", "消息字段格式错误", exception);
        }
    }

    /**
     * 将服务端消息编码为不带换行符的单行 JSON。
     */
    public String encode(ProtocolMessages.ServerMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("服务端消息不能为空");
        }
        String json = gson.toJson(message);
        if (json.indexOf('\n') >= 0 || json.indexOf('\r') >= 0) {
            throw new IllegalStateException("编码后的消息不能包含换行符");
        }
        return json;
    }

    // region: 从 json 对象中解析信息的辅助函数
    private MessageType parseType(JsonObject object) throws ProtocolException {
        JsonElement typeElement = object.get("type");
        if (typeElement == null || !typeElement.isJsonPrimitive()
                || !typeElement.getAsJsonPrimitive().isString()) {
            throw new ProtocolException("MISSING_TYPE", "消息缺少字符串类型字段 type");
        }

        MessageType type = MessageType.fromWireName(typeElement.getAsString());
        if (type == null) {
            throw new ProtocolException(
                    "UNKNOWN_MESSAGE_TYPE",
                    "未知消息类型: " + typeElement.getAsString()
            );
        }
        return type;
    }

    private String parseName(JsonObject object) throws ProtocolException {
        JsonElement nameElement = object.get("name");
        if (nameElement == null || !nameElement.isJsonPrimitive()
                || !nameElement.getAsJsonPrimitive().isString()) {
            throw new ProtocolException("INVALID_NAME", "name 必须是非空字符串");
        }

        String name = nameElement.getAsString().trim();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new ProtocolException(
                    "INVALID_NAME",
                    "昵称长度必须为 1 到 " + MAX_NAME_LENGTH + " 个字符"
            );
        }
        return name;
    }

    private Difficulty parseDifficulty(JsonObject object) throws ProtocolException {
        JsonElement difficultyElement = object.get("difficulty");
        if (difficultyElement == null || !difficultyElement.isJsonPrimitive()
                || !difficultyElement.getAsJsonPrimitive().isString()) {
            throw new ProtocolException("INVALID_DIFFICULTY", "difficulty 必须是字符串");
        }

        Difficulty difficulty = Difficulty.fromWireName(difficultyElement.getAsString());
        if (difficulty == null) {
            throw new ProtocolException(
                    "INVALID_DIFFICULTY",
                    "未知难度: " + difficultyElement.getAsString()
            );
        }
        return difficulty;
    }

    private int parseScore(JsonObject object) throws ProtocolException {
        JsonElement scoreElement = object.get("score");
        if (scoreElement == null || !scoreElement.isJsonPrimitive()
                || !scoreElement.getAsJsonPrimitive().isNumber()) {
            throw new ProtocolException("INVALID_SCORE", "score 必须是非负整数");
        }

        String rawScore = scoreElement.getAsString();
        if (!rawScore.matches("[0-9]+")) {
            throw new ProtocolException("INVALID_SCORE", "score 必须是非负整数");
        }

        long score;
        try {
            score = Long.parseLong(rawScore);
        } catch (NumberFormatException exception) {
            throw new ProtocolException("INVALID_SCORE", "score 超出整数范围", exception);
        }
        if (score < 0 || score > Integer.MAX_VALUE) {
            throw new ProtocolException(
                    "INVALID_SCORE",
                    "score 必须位于 0 到 " + Integer.MAX_VALUE + " 之间"
            );
        }
        return (int) score;
    }
    // endregion
}
