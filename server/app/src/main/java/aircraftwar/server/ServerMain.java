package aircraftwar.server;

import aircraftwar.server.rank.RankHttpServer;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 服务端程序入口。
 */
public final class ServerMain {

    private static final Logger LOGGER = Logger.getLogger(ServerMain.class.getName());

    private ServerMain() {
    }

    public static void main(String[] args) {
        int port;
        try {
            port = parsePort(args);
        } catch (IllegalArgumentException exception) {
            LOGGER.severe(exception.getMessage());
            return;
        }

        BattleServer server = new BattleServer(port);
        // 注册 ShutdownHook，在 JVM 正常终止时自动执行服务关闭线程
        Runtime.getRuntime().addShutdownHook(
                new Thread(server::close, "battle-server-shutdown")
        );

        try {
            server.start();
            // 排行榜端口被占用时，仍允许联机对战独立运行。
            try {
                RankHttpServer ranks = new RankHttpServer(8080, Path.of("data", "leaderboard.db"));
                ranks.start();
                Runtime.getRuntime().addShutdownHook(new Thread(ranks::close, "rank-server-shutdown"));
            } catch (IOException | SQLException exception) {
                LOGGER.log(Level.SEVERE, "云排行榜启动失败，请检查 8080 端口及数据库", exception);
            }
            server.awaitTermination();
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "服务端启动失败", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            LOGGER.info("服务端主线程被中断");
        } finally {
            server.close(); // 二次保险
        }
    }

    private static int parsePort(String[] args) {
        if (args.length > 1) {
            throw new IllegalArgumentException("最多只能指定一个端口参数");
        }
        if (args.length == 0) {
            return BattleServer.DEFAULT_PORT;
        }
        try {
            int port = Integer.parseInt(args[0]);
            if (port < 1 || port > 65_535) {
                throw new NumberFormatException();
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("端口必须是 1 到 65535 之间的整数");
        }
    }
}
