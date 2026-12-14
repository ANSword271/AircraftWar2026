package aircraftwar.server;

import aircraftwar.server.battle.BattleManager;
import aircraftwar.server.net.ClientMessageHandler;
import aircraftwar.server.net.ClientSession;
import aircraftwar.server.protocol.MessageCodec;
import aircraftwar.server.protocol.MessageType;
import aircraftwar.server.protocol.ProtocolMessages;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 双人联机对战 TCP 服务端。
 * 当前实现完成协议分发、连接管理和自动匹配；分数与结算由后续步骤接入。
 */
public final class BattleServer implements ClientMessageHandler, AutoCloseable {

    public static final int DEFAULT_PORT = 8888;
    public static final Duration HEARTBEAT_INTERVAL = Duration.ofSeconds(10);
    public static final Duration HEARTBEAT_TIMEOUT = Duration.ofSeconds(30);

    private static final Logger LOGGER = Logger.getLogger(BattleServer.class.getName());

    private final int requestedPort;
    // 多个客户端会话共享一个消息编解码器实例
    private final MessageCodec codec = new MessageCodec();
    private final BattleManager battleManager = new BattleManager();
    private final Set<ClientSession> sessions = ConcurrentHashMap.newKeySet();
    // start 方法在一开始就将 started 置为 true
    private final AtomicBoolean started = new AtomicBoolean(false);
    // 在 socket 成功绑定端口后才将 running 置为 true
    private final AtomicBoolean running = new AtomicBoolean(false);
    // 倒数同步，初始值为 1，数到 0 时代表服务器关闭，此时唤醒 awaitTermination 方法阻塞的线程
    private final CountDownLatch stopped = new CountDownLatch(1);
    private final ExecutorService clientReaderPool =
            Executors.newCachedThreadPool(new NamedDaemonThreadFactory("client-reader-"));
    // 使用单线程调度器定时执行心跳检查
    private final ScheduledExecutorService heartbeatScheduler =
            Executors.newSingleThreadScheduledExecutor(
                    new NamedDaemonThreadFactory("heartbeat-")
            );

    private volatile ServerSocket serverSocket;
    private volatile Thread acceptThread;

    public BattleServer(int port) {
        if (port < 0 || port > 65_535) {
            throw new IllegalArgumentException("端口必须位于 0 到 65535 之间");
        }
        this.requestedPort = port;
    }

    // region: 启动与关闭
    /**
     * 绑定端口并启动接收连接与心跳任务。
     */
    public synchronized void start() throws IOException {
        if (!started.compareAndSet(false, true)) {
            throw new IllegalStateException("服务器已经启动");
        }

        ServerSocket socket = new ServerSocket();
        socket.setReuseAddress(true); // 允许服务器重启后尽快重新绑定原来的端口
        try {
            socket.bind(new InetSocketAddress(InetAddress.getByName("0.0.0.0"), requestedPort));
        } catch (IOException exception) {
            socket.close();
            started.set(false);
            throw exception;
        }

        serverSocket = socket;
        running.set(true);
        heartbeatScheduler.scheduleAtFixedRate(
                this::checkHeartbeats,
                HEARTBEAT_INTERVAL.toMillis(),
                HEARTBEAT_INTERVAL.toMillis(),
                TimeUnit.MILLISECONDS
        );

        acceptThread = new Thread(this::acceptLoop, "battle-server-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();

        LOGGER.info(() -> "对战时服务端已启动，监听地址 0.0.0.0:" + getPort());
    }

    @Override
    public void close() {
        if (!running.compareAndSet(true, false)) {
            return;
        }

        LOGGER.info("正在关闭对战时服务端");
        closeServerSocket();
        heartbeatScheduler.shutdownNow();

        List<ClientSession> snapshot = List.copyOf(sessions);
        for (ClientSession session : snapshot) {
            session.close();
        }
        sessions.clear();
        clientReaderPool.shutdownNow();
        stopped.countDown(); // 主动关闭时倒数到 0
        LOGGER.info("对战时服务端已关闭");
    }

    private void closeServerSocket() {
        ServerSocket socket = serverSocket;
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException exception) {
                LOGGER.log(Level.FINE, "关闭监听端口时发生异常", exception);
            }
        }
    }
    // endregion

    /**
     * 阻塞当前线程，直到服务器关闭。
     * 目前只用于阻塞 ServerMain 类中启动服务器的 main 方法。
     */
    public void awaitTermination() throws InterruptedException {
        stopped.await();
    }

    // region: getter
    public int getPort() {
        ServerSocket socket = serverSocket;
        return socket == null ? requestedPort : socket.getLocalPort();
    }

    public int getActiveConnectionCount() {
        return sessions.size();
    }
    // endregion

    // region: ClientMessageHandler 接口实现
    @Override
    public void onMessage(ClientSession session, ProtocolMessages.ClientMessage message) {
        if (message instanceof ProtocolMessages.Pong) {
            return;
        }
        if (message instanceof ProtocolMessages.Join join) {
            battleManager.join(session, join.name(), join.difficulty());
            return;
        }
        if (message instanceof ProtocolMessages.Leave) {
            battleManager.leave(session);
            session.close();
            return;
        }
        if (message instanceof ProtocolMessages.Score score) {
            battleManager.updateScore(session, score.score());
            return;
        }
        if (message instanceof ProtocolMessages.Dead dead) {
            battleManager.markDead(session, dead.score());
        }
    }

    @Override
    public void onDisconnected(ClientSession session) {
        sessions.remove(session);
        if (running.get()) {
            battleManager.disconnect(session);
        } else {
            // 服务端主动关闭时不需要把对手判为断线获胜。
            battleManager.cancel(session);
        }
        LOGGER.info(() -> "客户端连接已移除: " + session.connectionId());
    }
    // endregion

    // region: 接收连接逻辑
    private void acceptLoop() {
        try {
            while (running.get()) {
                Socket socket = serverSocket.accept();
                socket.setTcpNoDelay(true); // 尽量立即发送小报文而不等待合并
                socket.setKeepAlive(true); // 允许操作系统在一段时间没有数据往来时，判断连接是否已经失效

                ClientSession session;
                try {
                    session = new ClientSession(socket, codec, this);
                } catch (IOException exception) {
                    LOGGER.log(Level.WARNING, "创建客户端会话失败", exception);
                    closeQuietly(socket);
                    continue;
                }

                sessions.add(session);
                // 使用 session::readLoop 传入方法本身，而不是用 session.readLoop 传入方法的返回对象
                clientReaderPool.execute(session::readLoop);
            }
        } catch (SocketException exception) {
            if (running.get()) {
                LOGGER.log(Level.SEVERE, "服务端监听异常", exception);
            }
        } catch (IOException exception) {
            if (running.get()) {
                LOGGER.log(Level.SEVERE, "服务端接收连接异常", exception);
            }
        } finally {
            stopped.countDown(); // 监听循环结束时也倒数到 0，二次保险
            // 由于 CountDownLatch 是一次性同步工具，重复操作无副作用
        }
    }

    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
            // 会话创建失败时只需尽力释放底层资源。
        }
    }
    // endregion

    /**
     * 心跳检查逻辑：定时检查已建立会话是否活跃
     */
    private void checkHeartbeats() {
        long now = System.currentTimeMillis();
        long timeoutMillis = HEARTBEAT_TIMEOUT.toMillis();
        for (ClientSession session : sessions) {
            long idleMillis = now - session.lastActivityAt();
            if (idleMillis >= timeoutMillis) {
                LOGGER.info(() -> "客户端心跳超时，关闭连接: " + session.connectionId());
                session.close();
            } else {
                session.sendPing(); // 主动探测对端是否存活，避免长期无业务消息导致误判死亡
            }
        }
    }

    /**
     * 创建以“指定名称前缀 + 编号”命名的守护线程的工厂
     */
    private static final class NamedDaemonThreadFactory implements java.util.concurrent.ThreadFactory {

        private final String prefix;
        private final AtomicInteger sequence = new AtomicInteger();

        private NamedDaemonThreadFactory(String prefix) {
            this.prefix = prefix;
        }

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, prefix + sequence.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    }
}
