package aircraftwar.server.net;

import aircraftwar.server.protocol.ProtocolMessages;

/**
 * 客户端会话向服务器分发消息和断线事件的接口。
 */
public interface ClientMessageHandler {

    void onMessage(ClientSession session, ProtocolMessages.ClientMessage message);

    void onDisconnected(ClientSession session);
}
