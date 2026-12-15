package aircraftwar.server.rank;

import com.google.gson.JsonParser;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.Assert.*;

public class RankHttpServerTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private final HttpClient client = HttpClient.newHttpClient();
    private RankHttpServer server;
    private Path database;

    @Before public void start() throws Exception {
        database = folder.getRoot().toPath().resolve("test.db");
        server = new RankHttpServer(0, database);
        server.start();
    }

    @After public void stop() {
        server.close();
    }

    private HttpResponse<String> send(String query, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port() + "/api/ranks" + query));
        if (body != null) request.POST(HttpRequest.BodyPublishers.ofString(body));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private boolean save(String name, int score) throws Exception {
        var response = send("", """
                {"name":"%s","score":%d,"difficulty":"NORMAL"}
                """.formatted(name, score));
        assertEquals(200, response.statusCode());
        return JsonParser.parseString(response.body()).getAsJsonObject().get("updated").getAsBoolean();
    }

    @Test public void retainsBestScoreAcrossRestart() throws Exception {
        assertTrue(save("玩家", 50));
        assertTrue(save("玩家", 100));
        assertFalse(save("玩家", 20));
        assertFalse(save("玩家", 100));
        stop();
        start();
        assertEquals("[]", send("?difficulty=HARD", null).body());
        var rows = JsonParser.parseString(send("?difficulty=NORMAL", null).body()).getAsJsonArray();
        assertEquals(1, rows.size());
        assertEquals("玩家", rows.get(0).getAsJsonObject().get("name").getAsString());
        assertEquals(100, rows.get(0).getAsJsonObject().get("score").getAsInt());
    }

    @Test public void listsTopTwenty() throws Exception {
        for (int i = 0; i < 22; i++) assertTrue(save("玩家" + i, i));
        var rows = JsonParser.parseString(send("?difficulty=NORMAL", null).body()).getAsJsonArray();
        assertEquals(20, rows.size());
        for (int i = 0; i < 20; i++) assertEquals(21 - i, rows.get(i).getAsJsonObject().get("score").getAsInt());
    }

    @Test public void rejectsInvalidInput() throws Exception {
        assertEquals(400, send("", null).statusCode());
        assertEquals(400, send("?difficulty=unknown", null).statusCode());
        for (String score : new String[]{"-1", "null", "[]", "1.5", "2147483648"}) {
            assertEquals(400, send("", """
                    {"name":"A","score":%s,"difficulty":"EASY"}
                    """.formatted(score)).statusCode());
        }
        assertEquals(400, send("", "{").statusCode());
        assertEquals(413, send("", "a".repeat(5000)).statusCode());
    }
}
