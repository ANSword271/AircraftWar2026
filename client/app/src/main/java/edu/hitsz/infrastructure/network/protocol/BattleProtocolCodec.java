package edu.hitsz.infrastructure.network.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * Android 客户端的单行 JSON 协议编解码器。
 */
public final class BattleProtocolCodec {

    private static final int MAX_MESSAGE_LENGTH = 16 * 1024;

    private final Gson gson = new GsonBuilder()
            .disableHtmlEscaping()
            .create();

    public String encodeClient(BattleMessages.ClientMessage message) {
        if (message == null || message.type() == null || !message.type().isClientMessage()) {
            throw new IllegalArgumentException("只能发送客户端消息");
        }
        validateClientMessage(message);
        String json = gson.toJson(message);
        if (json.indexOf('\n') >= 0 || json.indexOf('\r') >= 0) {
            throw new IllegalStateException("编码后的消息不能包含换行符");
        }
        return json;
    }

    public BattleMessages.ServerMessage decodeServer(String line)
            throws BattleProtocolException {
        if (line == null || line.isBlank()) {
            throw new BattleProtocolException("EMPTY_MESSAGE", "消息不能为空");
        }
        if (line.length() > MAX_MESSAGE_LENGTH) {
            throw new BattleProtocolException("MESSAGE_TOO_LARGE", "消息长度超过限制");
        }

        final JsonObject object;
        try {
            JsonElement root = JsonParser.parseString(line);
            if (!root.isJsonObject()) {
                throw new BattleProtocolException("INVALID_JSON", "消息必须是 JSON 对象");
            }
            object = root.getAsJsonObject();
        } catch (JsonParseException | IllegalStateException exception) {
            throw new BattleProtocolException("INVALID_JSON", "消息不是合法 JSON", exception);
        }

        BattleMessageType type = parseType(object);
        if (!type.isServerMessage()) {
            throw new BattleProtocolException(
                    "SERVER_MESSAGE_NOT_ALLOWED",
                    "客户端不能处理该服务端类型: " + type
            );
        }

        try {
            return switch (type) {
                case WAITING -> new BattleMessages.Waiting(type);
                case START -> validateStart(parse(object, BattleMessages.Start.class));
                case OPPONENT_SCORE -> validateScore(
                        parse(object, BattleMessages.OpponentScore.class)
                );
                case OPPONENT_DEAD -> validateScore(
                        parse(object, BattleMessages.OpponentDead.class)
                );
                case RESULT -> validateResult(parse(object, BattleMessages.Result.class));
                case MATCH_ABORTED -> validateAborted(
                        parse(object, BattleMessages.MatchAborted.class)
                );
                case ERROR -> validateError(
                        parse(object, BattleMessages.ErrorMessage.class)
                );
                case PING -> new BattleMessages.Ping(type);
                default -> throw new BattleProtocolException(
                        "INVALID_FIELD",
                        "未处理的服务端消息: " + type
                );
            };
        } catch (BattleProtocolException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new BattleProtocolException("INVALID_FIELD", "消息字段格式错误", exception);
        }
    }

    // region: json 对象解析方法
    private BattleMessageType parseType(JsonObject object) throws BattleProtocolException {
        JsonElement typeElement = object.get("type");
        if (typeElement == null || !typeElement.isJsonPrimitive()
                || !typeElement.getAsJsonPrimitive().isString()) {
            throw new BattleProtocolException("MISSING_TYPE", "消息缺少字符串类型字段 type");
        }
        BattleMessageType type = BattleMessageType.fromWireName(typeElement.getAsString());
        if (type == null) {
            throw new BattleProtocolException(
                    "UNKNOWN_MESSAGE_TYPE",
                    "未知消息类型: " + typeElement.getAsString()
            );
        }
        return type;
    }

    private <T> T parse(JsonObject object, Class<T> type) {
        T message = gson.fromJson(object, type);
        if (message == null) {
            throw new IllegalStateException("消息解析结果为空");
        }
        return message;
    }
    // endregion

    // region: 消息字段合法性校验
    private BattleMessages.ServerMessage validateStart(BattleMessages.Start message)
            throws BattleProtocolException {
        requireText(message.matchId(), "START 缺少 matchId");
        requireText(message.playerId(), "START 缺少 playerId");
        requireText(message.opponentName(), "START 缺少 opponentName");
        if (message.difficulty() == null) {
            throw new BattleProtocolException("INVALID_FIELD", "START 缺少 difficulty");
        }
        if (message.startsInMs() < 0) {
            throw new BattleProtocolException("INVALID_FIELD", "START 的 startsInMs 无效");
        }
        return message;
    }

    private BattleMessages.ServerMessage validateScore(
            BattleMessages.ServerMessage message
    ) throws BattleProtocolException {
        // 区分 OpponentScore 和 OpponentDead 两种消息类型，进行不同的强转再获取分数
        int score = message instanceof BattleMessages.OpponentScore opponentScore
                ? opponentScore.score()
                : ((BattleMessages.OpponentDead) message).score();
        if (score < 0) {
            throw new BattleProtocolException("INVALID_SCORE", "score 必须是非负整数");
        }
        return message;
    }

    private BattleMessages.ServerMessage validateResult(BattleMessages.Result message)
            throws BattleProtocolException {
        requireText(message.reason(), "RESULT 缺少 reason");
        if (message.winnerId() == null) {
            throw new BattleProtocolException("INVALID_FIELD", "RESULT 缺少 winnerId");
        }
        if (message.players() == null || message.players().size() != 2) {
            throw new BattleProtocolException("INVALID_FIELD", "RESULT 必须包含两名玩家");
        }
        for (BattleMessages.PlayerResult player : message.players()) {
            requireText(player.playerId(), "RESULT 玩家缺少 playerId");
            requireText(player.name(), "RESULT 玩家缺少 name");
            if (player.score() < 0) {
                throw new BattleProtocolException("INVALID_SCORE", "玩家分数不能为负数");
            }
        }
        return message;
    }

    private BattleMessages.ServerMessage validateAborted(BattleMessages.MatchAborted message)
            throws BattleProtocolException {
        requireText(message.reason(), "MATCH_ABORTED 缺少 reason");
        return message;
    }

    private BattleMessages.ServerMessage validateError(BattleMessages.ErrorMessage message)
            throws BattleProtocolException {
        requireText(message.code(), "ERROR 缺少 code");
        requireText(message.message(), "ERROR 缺少 message");
        return message;
    }

    private void validateClientMessage(BattleMessages.ClientMessage message) {
        if (message instanceof BattleMessages.Join join) {
            if (join.name() == null || join.name().trim().isEmpty()
                    || join.name().trim().length() > 16) {
                throw new IllegalArgumentException("昵称长度必须为 1 到 16 个字符");
            }
            if (join.difficulty() == null) {
                throw new IllegalArgumentException("JOIN 缺少 difficulty");
            }
            return;
        }
        if (message instanceof BattleMessages.Score score && score.score() < 0) {
            throw new IllegalArgumentException("score 必须是非负整数");
        }
        if (message instanceof BattleMessages.Dead dead && dead.score() < 0) {
            throw new IllegalArgumentException("score 必须是非负整数");
        }
    }

    private void requireText(String value, String message) throws BattleProtocolException {
        if (value == null || value.isBlank()) {
            throw new BattleProtocolException("INVALID_FIELD", message);
        }
    }
    // endregion
}
