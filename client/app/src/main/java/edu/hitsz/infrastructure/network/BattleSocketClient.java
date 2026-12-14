package edu.hitsz.infrastructure.network;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.infrastructure.network.protocol.BattleMessages;
import edu.hitsz.infrastructure.network.protocol.BattleMessageType;
import edu.hitsz.infrastructure.network.protocol.BattleProtocolCodec;
import edu.hitsz.infrastructure.network.protocol.BattleProtocolException;

/**
 * Android 联机对战 TCP 客户端。
 * 建连、读取和写入分别运行在网络线程中，调用方线程只负责提交消息。
 */
public final class BattleSocketClient implements OnlineBattleConnection {

    private static final Logger LOGGER = Logger.getLogger(BattleSocketClient.class.getName());
    private static final int CONNECT_TIMEOUT_MILLIS = 5_000;
    private static final int SEND_QUEUE_CAPACITY = 256;

    private final BattleProtocolCodec codec = new BattleProtocolCodec();
    private final BlockingQueue<BattleMessages.ClientMessage> sendQueue =
            new LinkedBlockingQueue<>(SEND_QUEUE_CAPACITY);
    private final AtomicBoolean connectStarted = new AtomicBoolean(false);
    private final AtomicBoolean connected = new AtomicBoolean(false);
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicBoolean failureNotified = new AtomicBoolean(false);

    private volatile Socket socket;
    private volatile Listener listener;
    private volatile Thread connectThread;
    private volatile Thread readerThread;
    private volatile Thread writerThread;

    // region: OnlineBattleConnection 接口实现
    @Override
    public void connect(
            String host,
            int port,
            String playerName,
            GameDifficulty difficulty,
            Listener listener
    ) {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("服务器地址不能为空");
        }
        if (port < 1 || port > 65_535) {
            throw new IllegalArgumentException("端口必须位于 1 到 65535 之间");
        }
        if (playerName == null || playerName.trim().isEmpty()) {
            throw new IllegalArgumentException("玩家昵称不能为空");
        }
        if (difficulty == null || listener == null) {
            throw new IllegalArgumentException("难度和监听器不能为空");
        }
        if (!connectStarted.compareAndSet(false, true)) {
            listener.onFailure("ALREADY_CONNECTED", "当前客户端已经发起过连接");
            return;
        }

        this.listener = listener;
        BattleMessages.Join join = new BattleMessages.Join(playerName.trim(), difficulty);
        connectThread = daemonThread(
                () -> connectAndStart(host.trim(), port, join),
                "battle-client-connect"
        );
        connectThread.start();
    }

    @Override
    public void send(BattleMessages.ClientMessage message) {
        if (message == null || closed.get() || !connected.get()) {
            return;
        }
        if (!sendQueue.offer(message)) {
            fail("SEND_QUEUE_FULL", "待发送消息过多，连接已关闭");
        }
    }

    @Override
    public void close() {
        closeInternal();
    }
    // endregion

    private void connectAndStart(String host, int port, BattleMessages.ClientMessage join) {
        Socket newSocket = new Socket();
        socket = newSocket;
        try {
            newSocket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MILLIS);
            newSocket.setTcpNoDelay(true);
            newSocket.setKeepAlive(true);

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8)
            );
            BufferedWriter newWriter = new BufferedWriter(
                    new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8)
            );

            if (closed.get()) {
                newSocket.close();
                return;
            }

            connected.set(true);
            sendQueue.offer(join);

            writerThread = daemonThread(
                    () -> writeLoop(newWriter),
                    "battle-client-writer"
            );
            readerThread = daemonThread(() -> readLoop(reader), "battle-client-reader");
            writerThread.start();
            readerThread.start();
        } catch (IOException | RuntimeException exception) {
            closeQuietly(newSocket);
            if (!closed.get()) {
                fail("CONNECTION_FAILED", "连接服务器失败: " + exception.getMessage());
            }
        }
    }

    private void readLoop(BufferedReader reader) {
        try {
            String line;
            while (!closed.get() && (line = reader.readLine()) != null) {
                BattleMessages.ServerMessage message = codec.decodeServer(line);
                if (message.type() == BattleMessageType.PING) {
                    send(new BattleMessages.Pong());
                    continue;
                }
                // 先将字段当前值存储为局部变量，避免前后两次访问之间被其他线程修改
                Listener current = listener;
                if (current != null) {
                    current.onMessage(message);
                }
            }
            if (!closed.get()) {
                fail("CONNECTION_LOST", "服务器关闭了连接");
            }
        } catch (BattleProtocolException exception) {
            fail(exception.getCode(), exception.getMessage());
        } catch (IOException exception) {
            if (!closed.get()) {
                fail("CONNECTION_LOST", "网络读取失败: " + exception.getMessage());
            }
        } finally {
            if (!closed.get()) {
                closeInternal();
            }
        }
    }

    private void writeLoop(BufferedWriter writer) {
        try {
            while (!closed.get()) {
                BattleMessages.ClientMessage message = sendQueue.poll(1, TimeUnit.SECONDS);
                if (message == null) {
                    continue;
                }
                writer.write(codec.encodeClient(message));
                writer.newLine();
                writer.flush();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException exception) {
            if (!closed.get()) {
                fail("WRITE_FAILED", "网络发送失败: " + exception.getMessage());
            }
        } finally {
            if (!closed.get()) {
                closeInternal();
            }
        }
    }

    // region: 细碎的辅助方法
    private void fail(String code, String message) {
        if (closed.get()) {
            return;
        }
        boolean shouldNotify = failureNotified.compareAndSet(false, true);
        closeInternal();
        if (shouldNotify) {
            Listener current = listener;
            if (current != null) {
                current.onFailure(code, message);
            }
        }
    }

    private void closeInternal() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        connected.set(false);
        Socket currentSocket = socket;
        if (currentSocket != null) {
            closeQuietly(currentSocket);
        }
        Thread currentWriter = writerThread;
        if (currentWriter != null) {
            currentWriter.interrupt();
        }
        Thread currentReader = readerThread;
        if (currentReader != null) {
            currentReader.interrupt();
        }
    }

    private static Thread daemonThread(Runnable task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        return thread;
    }

    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException exception) {
            LOGGER.log(Level.FINE, "关闭客户端 Socket 时发生异常", exception);
        }
    }
    // endregion
}
