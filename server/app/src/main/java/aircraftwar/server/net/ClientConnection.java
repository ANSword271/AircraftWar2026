package aircraftwar.server.net;

import aircraftwar.server.protocol.ProtocolMessages;

/**
 * 匹配器使用的最小客户端连接接口，便于单元测试替换真实 Socket。
 */
public interface ClientConnection {

    String connectionId();

    boolean isOpen();

    void send(ProtocolMessages.ServerMessage message);

    void close();
}
