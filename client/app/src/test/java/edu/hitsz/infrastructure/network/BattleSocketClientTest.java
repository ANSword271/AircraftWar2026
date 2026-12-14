package edu.hitsz.infrastructure.network;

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
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.infrastructure.network.protocol.BattleMessages;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 使用真实本地 TCP 连接验证 Android 客户端的收发、心跳和连接失败处理。
 */
public class BattleSocketClientTest {

    private ServerSocket serverSocket;
    private BattleSocketClient client;

    @Before
    public void setUp() throws Exception {
        serverSocket = new ServerSocket(
                0,
                20,
                InetAddress.getByName("127.0.0.1")
        );
        serverSocket.setSoTimeout(3_000);
        client = new BattleSocketClient();
    }

    @After
    public void tearDown() throws Exception {
        if (client != null) {
            client.close();
        }
        if (serverSocket != null) {
            serverSocket.close();
        }
    }

    @Test
    public void clientSendsJoinAndScoresReceivesMessagesAndAnswersPing() throws Exception {
        QueueListener listener = new QueueListener();
        client.connect(
                "127.0.0.1",
                serverSocket.getLocalPort(),
                "玩家甲",
                GameDifficulty.NORMAL,
                listener
        );

        Socket peer;
        try (Socket accepted = serverSocket.accept()) {
            peer = accepted;
            peer.setSoTimeout(3_000);
            BufferedReader serverReader = new BufferedReader(
                    new InputStreamReader(peer.getInputStream(), StandardCharsets.UTF_8)
            );
            BufferedWriter serverWriter = new BufferedWriter(
                    new OutputStreamWriter(peer.getOutputStream(), StandardCharsets.UTF_8)
            );

            JsonObject join = readJson(serverReader);
            assertEquals("JOIN", join.get("type").getAsString());
            assertEquals("玩家甲", join.get("name").getAsString());
            assertEquals("NORMAL", join.get("difficulty").getAsString());

            writeLine(serverWriter, "{\"type\":\"WAITING\"}");
            writeLine(serverWriter, "{\"type\":\"START\",\"matchId\":\"m1\","
                    + "\"playerId\":\"p1\",\"opponentName\":\"乙\","
                    + "\"difficulty\":\"NORMAL\",\"startsInMs\":3000}");

            assertTrue(listener.messageQueue.poll(2, TimeUnit.SECONDS)
                    instanceof BattleMessages.Waiting);
            BattleMessages.ServerMessage start = listener.messageQueue.poll(2, TimeUnit.SECONDS);
            assertTrue(start instanceof BattleMessages.Start);

            client.send(new BattleMessages.Score(120));
            JsonObject score = readJson(serverReader);
            assertEquals("SCORE", score.get("type").getAsString());
            assertEquals(120, score.get("score").getAsInt());

            writeLine(serverWriter, "{\"type\":\"PING\"}");
            JsonObject pong = readJson(serverReader);
            assertEquals("PONG", pong.get("type").getAsString());
        }
    }

    @Test
    public void close_disconnectsEstablishedSocket() throws Exception {
        QueueListener listener = new QueueListener();
        client.connect(
                "127.0.0.1",
                serverSocket.getLocalPort(),
                "玩家丙",
                GameDifficulty.EASY,
                listener
        );

        try (Socket accepted = serverSocket.accept()) {
            accepted.setSoTimeout(3_000);
            BufferedReader serverReader = new BufferedReader(
                    new InputStreamReader(accepted.getInputStream(), StandardCharsets.UTF_8)
            );
            assertEquals("JOIN", readJson(serverReader).get("type").getAsString());

            client.close();

            assertNull(serverReader.readLine());
        }
    }

    @Test
    public void unreachableServer_reportsConnectionFailure() throws Exception {
        QueueListener listener = new QueueListener();
        int closedPort;
        try (ServerSocket temporary = new ServerSocket(
                0,
                1,
                InetAddress.getByName("127.0.0.1")
        )) {
            closedPort = temporary.getLocalPort();
        }

        client.connect(
                "127.0.0.1",
                closedPort,
                "玩家乙",
                GameDifficulty.EASY,
                listener
        );

        QueueListener.Failure failure = listener.failureQueue.poll(6, TimeUnit.SECONDS);
        assertNotNull(failure);
        assertEquals("CONNECTION_FAILED", failure.code);
        assertFalse(failure.message.isEmpty());
    }

    private static JsonObject readJson(BufferedReader reader) throws IOException {
        String line = reader.readLine();
        if (line == null) {
            throw new IOException("连接提前关闭");
        }
        return JsonParser.parseString(line).getAsJsonObject();
    }

    private static void writeLine(BufferedWriter writer, String line) throws IOException {
        writer.write(line);
        writer.newLine();
        writer.flush();
    }

    private static final class QueueListener implements OnlineBattleConnection.Listener {

        private final BlockingQueue<BattleMessages.ServerMessage> messageQueue =
                new LinkedBlockingQueue<>();
        private final BlockingQueue<Failure> failureQueue = new LinkedBlockingQueue<>();

        @Override
        public void onMessage(BattleMessages.ServerMessage message) {
            messageQueue.offer(message);
        }

        @Override
        public void onFailure(String code, String message) {
            failureQueue.offer(new Failure(code, message));
        }

        private record Failure(String code, String message) {
        }
    }
}
