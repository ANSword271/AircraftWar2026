package aircraftwar.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;

/**
 * 通过真实 TCP 连接验证服务端匹配、分数同步、阵亡与结算流程。
 */
public class BattleServerIntegrationTest {

    private BattleServer server;
    private TestClient first;
    private TestClient second;

    @Before
    public void setUp() throws Exception {
        server = new BattleServer(0);
        server.start();
    }

    @After
    public void tearDown() throws Exception {
        closeQuietly(first);
        closeQuietly(second);
        server.close();
    }

    @Test
    public void sameDifficultyPlayers_receiveWaitingThenStart() throws Exception {
        JsonObject firstStart = createMatchedPair();
        JsonObject secondStart = second.readJson();

        assertEquals("START", firstStart.get("type").getAsString());
        assertEquals("START", secondStart.get("type").getAsString());
        assertEquals(
                firstStart.get("matchId").getAsString(),
                secondStart.get("matchId").getAsString()
        );
        assertNotEquals(
                firstStart.get("playerId").getAsString(),
                secondStart.get("playerId").getAsString()
        );
        assertEquals("玩家乙", firstStart.get("opponentName").getAsString());
        assertEquals("玩家甲", secondStart.get("opponentName").getAsString());
        assertEquals(3_000, firstStart.get("startsInMs").getAsInt());
    }

    @Test
    public void differentDifficultyPlayers_onlyReceiveWaiting() throws Exception {
        first = connect();
        second = connect();

        first.sendJoin("简单玩家", "EASY");
        assertEquals("WAITING", first.readType());
        second.sendJoin("困难玩家", "HARD");
        assertEquals("WAITING", second.readType());

        assertThrows(SocketTimeoutException.class, second::readJson);
    }

    @Test
    public void malformedJson_receivesProtocolErrorWithoutClosingConnection() throws Exception {
        first = connect();

        first.sendRaw("{not-json");
        JsonObject error = first.readJson();

        assertEquals("ERROR", error.get("type").getAsString());
        assertEquals("INVALID_JSON", error.get("code").getAsString());

        first.sendJoin("仍可连接", "EASY");
        assertEquals("WAITING", first.readType());
    }

    @Test
    public void scoreAndDeathMessages_syncScoresAndSettleIdentically() throws Exception {
        JsonObject firstStart = createMatchedPair();
        JsonObject secondStart = second.readJson();
        String firstPlayerId = firstStart.get("playerId").getAsString();

        first.sendScore(300);
        assertEquals(300, second.readJson().get("score").getAsInt());

        second.sendScore(100);
        assertEquals(100, first.readJson().get("score").getAsInt());

        first.sendDead(300);
        JsonObject opponentDead = second.readJson();
        assertEquals("OPPONENT_DEAD", opponentDead.get("type").getAsString());
        assertEquals(300, opponentDead.get("score").getAsInt());

        second.sendScore(250);
        JsonObject continuedScore = first.readJson();
        assertEquals("OPPONENT_SCORE", continuedScore.get("type").getAsString());
        assertEquals(250, continuedScore.get("score").getAsInt());

        second.sendDead(250);
        JsonObject firstSeesDead = first.readJson();
        assertEquals("OPPONENT_DEAD", firstSeesDead.get("type").getAsString());

        JsonObject firstResult = first.readJson();
        JsonObject secondResult = second.readJson();
        assertEquals("RESULT", firstResult.get("type").getAsString());
        assertEquals(firstResult, secondResult);
        assertEquals("BOTH_DEAD", firstResult.get("reason").getAsString());
        assertEquals(firstPlayerId, firstResult.get("winnerId").getAsString());
        assertEquals(2, firstResult.getAsJsonArray("players").size());
    }

    @Test
    public void disconnectDuringMatch_awardsWinToRemainingPlayer() throws Exception {
        createMatchedPair();
        JsonObject secondStart = second.readJson();
        String secondPlayerId = secondStart.get("playerId").getAsString();

        first.close();
        JsonObject result = second.readJson();

        assertEquals("RESULT", result.get("type").getAsString());
        assertEquals("OPPONENT_DISCONNECTED", result.get("reason").getAsString());
        assertEquals(secondPlayerId, result.get("winnerId").getAsString());
    }

    private JsonObject createMatchedPair() throws Exception {
        first = connect();
        second = connect();
        first.sendJoin("玩家甲", "NORMAL");
        assertEquals("WAITING", first.readType());
        second.sendJoin("玩家乙", "NORMAL");
        return first.readJson();
    }

    private TestClient connect() throws IOException {
        return new TestClient(new InetSocketAddress("127.0.0.1", server.getPort()));
    }

    private static void closeQuietly(TestClient client) {
        if (client != null) {
            client.close();
        }
    }

    private static final class TestClient implements AutoCloseable {

        private final Socket socket;
        private final BufferedReader reader;
        private final BufferedWriter writer;

        private TestClient(InetSocketAddress address) throws IOException {
            socket = new Socket();
            socket.connect(address, 2_000);
            socket.setSoTimeout(2_000);
            reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)
            );
            writer = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8)
            );
        }

        private void sendJoin(String name, String difficulty) throws IOException {
            sendRaw("{\"type\":\"JOIN\",\"name\":\"" + name
                    + "\",\"difficulty\":\"" + difficulty + "\"}");
        }

        private void sendScore(int score) throws IOException {
            sendRaw("{\"type\":\"SCORE\",\"score\":" + score + "}");
        }

        private void sendDead(int score) throws IOException {
            sendRaw("{\"type\":\"DEAD\",\"score\":" + score + "}");
        }

        private void sendRaw(String line) throws IOException {
            writer.write(line);
            writer.newLine();
            writer.flush();
        }

        private JsonObject readJson() throws IOException {
            String line = reader.readLine();
            if (line == null) {
                throw new IOException("服务端提前关闭了连接");
            }
            return JsonParser.parseString(line).getAsJsonObject();
        }

        private String readType() throws IOException {
            return readJson().get("type").getAsString();
        }

        @Override
        public void close() {
            try {
                socket.close();
            } catch (IOException ignored) {
                // 测试清理阶段只需要尽力关闭连接。
            }
        }
    }
}
