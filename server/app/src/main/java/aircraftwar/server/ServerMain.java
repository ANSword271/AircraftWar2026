package aircraftwar.server;

import java.io.IOException;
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
