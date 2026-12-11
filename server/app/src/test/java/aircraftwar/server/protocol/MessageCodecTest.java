package aircraftwar.server.protocol;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

/**
 * 通信协议编解码测试。
 */
public class MessageCodecTest {

    private final MessageCodec codec = new MessageCodec();

    @Test
    public void decodeJoin_trimsNameAndParsesDifficulty() throws Exception {
        ProtocolMessages.ClientMessage message = codec.decodeClient(
                "{\"type\":\"JOIN\",\"name\":\"  玩家一  \",\"difficulty\":\"normal\"}"
        );

        ProtocolMessages.Join join = (ProtocolMessages.Join) message;
        assertEquals(MessageType.JOIN, join.type());
        assertEquals("玩家一", join.name());
        assertEquals(Difficulty.NORMAL, join.difficulty());
    }

    @Test
    public void decodeClientMessages_preservesScoreAndControlTypes() throws Exception {
        assertEquals(
                new ProtocolMessages.Score(MessageType.SCORE, 120),
                codec.decodeClient("{\"type\":\"SCORE\",\"score\":120}")
        );
        assertEquals(
                new ProtocolMessages.Dead(MessageType.DEAD, 330),
                codec.decodeClient("{\"type\":\"DEAD\",\"score\":330}")
        );
        assertEquals(
                new ProtocolMessages.Pong(MessageType.PONG),
                codec.decodeClient("{\"type\":\"PONG\"}")
        );
    }

    @Test
    public void encodeStart_producesSingleLineJsonWithAllRequiredFields() {
        String json = codec.encode(new ProtocolMessages.Start(
                MessageType.START,
                "match-1",
                "player-1",
                "对手",
                Difficulty.HARD,
                3_000
        ));

        assertFalse(json.contains("\n"));
        JsonObject object = JsonParser.parseString(json).getAsJsonObject();
        assertEquals("START", object.get("type").getAsString());
        assertEquals("match-1", object.get("matchId").getAsString());
        assertEquals("player-1", object.get("playerId").getAsString());
        assertEquals("对手", object.get("opponentName").getAsString());
        assertEquals("HARD", object.get("difficulty").getAsString());
        assertEquals(3_000, object.get("startsInMs").getAsInt());
    }

    @Test
    public void decodeJoin_rejectsInvalidNameAndDifficulty() {
        ProtocolException emptyName = assertThrows(
                ProtocolException.class,
                () -> codec.decodeClient(
                        "{\"type\":\"JOIN\",\"name\":\"   \",\"difficulty\":\"EASY\"}"
                )
        );
        assertEquals("INVALID_NAME", emptyName.getCode());

        ProtocolException invalidDifficulty = assertThrows(
                ProtocolException.class,
                () -> codec.decodeClient(
                        "{\"type\":\"JOIN\",\"name\":\"玩家\",\"difficulty\":\"EXPERT\"}"
                )
        );
        assertEquals("INVALID_DIFFICULTY", invalidDifficulty.getCode());
    }

    @Test
    public void decodeClient_rejectsMalformedUnknownAndServerOnlyMessages() {
        assertEquals(
                "INVALID_JSON",
                assertThrows(
                        ProtocolException.class,
                        () -> codec.decodeClient("not-json")
                ).getCode()
        );
        assertEquals(
                "UNKNOWN_MESSAGE_TYPE",
                assertThrows(
                        ProtocolException.class,
                        () -> codec.decodeClient("{\"type\":\"MOVE\"}")
                ).getCode()
        );
        assertEquals(
                "CLIENT_MESSAGE_NOT_ALLOWED",
                assertThrows(
                        ProtocolException.class,
                        () -> codec.decodeClient("{\"type\":\"START\"}")
                ).getCode()
        );
        assertEquals(
                "INVALID_SCORE",
                assertThrows(
                        ProtocolException.class,
                        () -> codec.decodeClient("{\"type\":\"SCORE\",\"score\":-1}")
                ).getCode()
        );
        assertEquals(
                "INVALID_SCORE",
                assertThrows(
                        ProtocolException.class,
                        () -> codec.decodeClient("{\"type\":\"SCORE\",\"score\":1.5}")
                ).getCode()
        );
    }
}
