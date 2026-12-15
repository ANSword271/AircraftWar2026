package aircraftwar.server.rank;

import aircraftwar.server.protocol.Difficulty;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/** 排行榜独立使用 HTTP 请求和响应，不占用对战连接。 */
public final class RankHttpServer implements AutoCloseable {
    private static final Logger LOGGER = Logger.getLogger(RankHttpServer.class.getName());
    private static final String ROUTE = "/api/ranks";
    private static final Gson GSON = new Gson();
    private final RankDao dao;
    private final HttpServer server;
    private final ExecutorService workers = Executors.newFixedThreadPool(4);

    public RankHttpServer(int port, Path database) throws IOException, SQLException {
        Files.createDirectories(database.toAbsolutePath().getParent());
        dao = new RankDao(database);
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext(ROUTE, this::handle);
        server.setExecutor(workers);
    }

    public void start() {
        server.start();
        LOGGER.info("云排行榜已启动，监听端口 " + port());
    }

    public int port() {
        return server.getAddress().getPort();
    }

    private void handle(HttpExchange request) throws IOException {
        try (request) {
            if (!ROUTE.equals(request.getRequestURI().getPath())) {
                reply(request, 404, Map.of("error", "接口不存在"));
                return;
            }
            try {
                switch (request.getRequestMethod()) {
                    case "POST" -> upload(request);
                    case "GET" -> {
                        String query = request.getRequestURI().getQuery();
                        if (query == null || !query.startsWith("difficulty=")) {
                            throw new IllegalArgumentException();
                        }
                        reply(request, 200, dao.top(difficulty(query.substring("difficulty=".length()))));
                    }
                    default -> {
                        request.getResponseHeaders().set("Allow", "GET, POST");
                        reply(request, 405, Map.of("error", "不支持的请求方式"));
                    }
                }
            } catch (IllegalArgumentException | JsonParseException e) {
                reply(request, 400, Map.of("error", "请检查昵称、分数和难度"));
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "排行榜读写失败", e);
                reply(request, 500, Map.of("error", "排行榜暂不可用"));
            }
        }
    }

    private void upload(HttpExchange request) throws IOException, SQLException {
        byte[] bytes = request.getRequestBody().readNBytes(4097);
        if (bytes.length > 4096) {
            reply(request, 413, Map.of("error", "请求过长"));
            return;
        }
        JsonObject body = GSON.fromJson(new String(bytes, StandardCharsets.UTF_8), JsonObject.class);
        if (body == null || !body.has("score") || !body.get("score").isJsonPrimitive()
                || !body.getAsJsonPrimitive("score").isNumber()) {
            throw new IllegalArgumentException();
        }
        int score = Integer.parseInt(body.get("score").getAsString());
        String name = field(body, "name");
        if (score < 0 || name.isBlank() || name.length() > 32 || name.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException();
        }
        boolean updated = dao.save(name, difficulty(field(body, "difficulty")), score);
        reply(request, 200, Map.of("code", 200, "updated", updated));
    }

    private static String field(JsonObject body, String key) {
        if (!body.has(key) || !body.get(key).isJsonPrimitive() || !body.getAsJsonPrimitive(key).isString()) {
            throw new IllegalArgumentException();
        }
        return body.get(key).getAsString().strip();
    }

    private static Difficulty difficulty(String value) {
        Difficulty difficulty = Difficulty.fromWireName(value);
        if (difficulty == null) throw new IllegalArgumentException();
        return difficulty;
    }

    private static void reply(HttpExchange request, int status, Object body) throws IOException {
        byte[] bytes = GSON.toJson(body).getBytes(StandardCharsets.UTF_8);
        request.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        request.getResponseHeaders().set("Cache-Control", "no-store");
        request.sendResponseHeaders(status, bytes.length);
        request.getResponseBody().write(bytes);
    }

    @Override
    public void close() {
        server.stop(0);
        workers.shutdownNow();
    }
}
