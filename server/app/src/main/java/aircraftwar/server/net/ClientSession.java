package aircraftwar.server.net;

import aircraftwar.server.protocol.MessageCodec;
import aircraftwar.server.protocol.MessageType;
import aircraftwar.server.protocol.ProtocolException;
import aircraftwar.server.protocol.ProtocolMessages;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 单个客户端的 Socket 会话。
 * 读取任务在 BattleServer 类的 acceptLoop 方法中产生，因此在 BattleServer 类中统一由线程池管理多个会话的读取线程。
 * 写入任务在 ClientSession 类内部产生，因此由 ClientSession 类本身管理写入线程。
 */
public final class ClientSession implements ClientConnection {

    private static final Logger LOGGER = Logger.getLogger(ClientSession.class.getName());
    private static final int SEND_QUEUE_CAPACITY = 256;

    // 为每个客户端连接生成一个唯一标识
    private final String connectionId = "connection-" + UUID.randomUUID();
    private final Socket socket;
    private final BufferedReader reader;
    private final BufferedWriter writer;
    private final MessageCodec codec;
    private final ClientMessageHandler handler;
    // 使用阻塞队列，确保线程安全；设置容量上界，避免客户端消费过慢大量占用服务器资源
    private final BlockingQueue<ProtocolMessages.ServerMessage> sendQueue =
            new LinkedBlockingQueue<>(SEND_QUEUE_CAPACITY);
    // 被客户端读取线程和服务端写入线程访问，使用 AtomicBoolean 确保线程安全
    private final AtomicBoolean closed = new AtomicBoolean(false);

    private final Thread writerThread;
    private volatile long lastActivityAt = System.currentTimeMillis();

    public ClientSession(
            Socket socket,
            MessageCodec codec,
            ClientMessageHandler handler
    ) throws IOException {
        this.socket = socket;
        this.codec = codec;
        this.handler = handler;
        this.reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)
        );
        this.writer = new BufferedWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8)
        );
        this.writerThread = new Thread(this::writeLoop, "client-writer-" + connectionId);
        this.writerThread.setDaemon(true);
        this.writerThread.start();
    }

    // region: ClientConnection 接口实现
    @Override
    public String connectionId() {
        return connectionId;
    }

    @Override
    public boolean isOpen() {
        return !closed.get() && !socket.isClosed() && socket.isConnected();
    }

    @Override
    public void send(ProtocolMessages.ServerMessage message) {
        if (message == null || closed.get()) {
            return;
        }
        // offer 方法在队列已满时不阻塞线程，而是返回 false，此时关闭该连接，避免某客户端网络过慢占用资源
        if (!sendQueue.offer(message)) {
            LOGGER.warning("发送队列已满，关闭客户端连接: " + connectionId);
            close();
        }
    }

    @Override
    public void close() {
        // 使用 compareAndSet 确保只对连接执行一次关闭操作
        if (!closed.compareAndSet(false, true)) {
            return;
        }

        writerThread.interrupt();
        try {
            socket.close();
        } catch (IOException exception) {
            LOGGER.log(Level.FINE, "关闭客户端 Socket 时发生异常: " + connectionId, exception);
        }
        handler.onDisconnected(this);
    }
    // endregion

    /**
     * 在服务器读取任务池中循环接收并分发客户端消息。
     */
    public void readLoop() {
        try {
            String line;
            while (!closed.get() && (line = reader.readLine()) != null) {
                lastActivityAt = System.currentTimeMillis();
                try {
                    ProtocolMessages.ClientMessage message = codec.decodeClient(line);
                    handler.onMessage(this, message);
                } catch (ProtocolException exception) {
                    LOGGER.info(() -> "客户端协议错误 " + connectionId
                            + " [" + exception.getCode() + "]: " + exception.getMessage());
                    send(new ProtocolMessages.ErrorMessage(
                            MessageType.ERROR,
                            exception.getCode(),
                            exception.getMessage()
                    ));
                }
            }
        } catch (IOException exception) {
            if (!closed.get()) {
                LOGGER.log(Level.INFO, "客户端读取连接断开: " + connectionId, exception);
            }
        } finally {
            close();
        }
    }

    private void writeLoop() {
        try {
            while (!closed.get()) {
                // 在消息队列为空时最多等待 1 秒
                ProtocolMessages.ServerMessage message = sendQueue.poll(1, TimeUnit.SECONDS);
                if (message == null) {
                    continue;
                }
                writer.write(codec.encode(message));
                writer.newLine();
                writer.flush();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException exception) {
            if (!closed.get()) {
                LOGGER.log(Level.INFO, "客户端写入连接异常: " + connectionId, exception);
            }
        } finally {
            close();
        }
    }

    /**
     * 服务器心跳任务调用，向客户端发送 PING。
     */
    public void sendPing() {
        send(new ProtocolMessages.Ping(MessageType.PING));
    }

    public long lastActivityAt() {
        return lastActivityAt;
    }
}
