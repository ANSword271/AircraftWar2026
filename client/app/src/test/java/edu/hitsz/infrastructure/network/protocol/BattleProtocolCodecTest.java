package edu.hitsz.infrastructure.network.protocol;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import edu.hitsz.domain.gameplay.GameDifficulty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Android 客户端协议编解码测试。
 */
public class BattleProtocolCodecTest {

    private final BattleProtocolCodec codec = new BattleProtocolCodec();

    @Test
    public void encodeJoin_containsRequiredFieldsAndSingleLine() {
        String json = codec.encodeClient(new BattleMessages.Join("玩家一", GameDifficulty.HARD));

        assertFalse(json.contains("\n"));
        JsonObject object = JsonParser.parseString(json).getAsJsonObject();
        assertEquals("JOIN", object.get("type").getAsString());
        assertEquals("玩家一", object.get("name").getAsString());
        assertEquals("HARD", object.get("difficulty").getAsString());
    }

    @Test
    public void decodeStart_readsMatchAndOpponentInformation() throws Exception {
        BattleMessages.ServerMessage message = codec.decodeServer(
                "{\"type\":\"START\",\"matchId\":\"m1\",\"playerId\":\"p1\","
                        + "\"opponentName\":\"对手\",\"difficulty\":\"NORMAL\","
                        + "\"startsInMs\":3000}"
        );

        assertTrue(message instanceof BattleMessages.Start);
        BattleMessages.Start start = (BattleMessages.Start) message;
        assertEquals("m1", start.matchId());
        assertEquals("p1", start.playerId());
        assertEquals("对手", start.opponentName());
        assertEquals(GameDifficulty.NORMAL, start.difficulty());
        assertEquals(3000, start.startsInMs());
    }

    @Test
    public void decodeResult_readsPlayersAndOutcome() throws Exception {
        BattleMessages.ServerMessage message = codec.decodeServer(
                "{\"type\":\"RESULT\",\"reason\":\"BOTH_DEAD\",\"winnerId\":\"p1\","
                        + "\"players\":["
                        + "{\"playerId\":\"p1\",\"name\":\"甲\",\"score\":300},"
                        + "{\"playerId\":\"p2\",\"name\":\"乙\",\"score\":200}]}"
        );

        assertTrue(message instanceof BattleMessages.Result);
        BattleMessages.Result result = (BattleMessages.Result) message;
        assertEquals("BOTH_DEAD", result.reason());
        assertEquals(2, result.players().size());
        assertEquals(300, result.players().get(0).score());
    }

    @Test
    public void decodeServer_handlesPing() throws Exception {
        assertTrue(codec.decodeServer("{\"type\":\"PING\"}") instanceof BattleMessages.Ping);
    }

    @Test
    public void codecRejectsMalformedUnknownAndClientOnlyMessages() {
        assertEquals(
                "INVALID_JSON",
                assertThrows(
                        BattleProtocolException.class,
                        () -> codec.decodeServer("not-json")
                ).getCode()
        );
        assertEquals(
                "UNKNOWN_MESSAGE_TYPE",
                assertThrows(
                        BattleProtocolException.class,
                        () -> codec.decodeServer("{\"type\":\"MOVE\"}")
                ).getCode()
        );
        assertEquals(
                "SERVER_MESSAGE_NOT_ALLOWED",
                assertThrows(
                        BattleProtocolException.class,
                        () -> codec.decodeServer("{\"type\":\"SCORE\",\"score\":10}")
                ).getCode()
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> codec.encodeClient(new BattleMessages.Score(-1))
        );
    }
}
