package edu.hitsz.infrastructure.network;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.infrastructure.network.protocol.BattleMessages;

/**
 * 联机战斗网络连接接口，便于 ViewModel 单元测试替换真实 Socket。
 */
public interface OnlineBattleConnection {

    void connect(
            String host,
            int port,
            String playerName,
            GameDifficulty difficulty,
            Listener listener
    );

    void send(BattleMessages.ClientMessage message);

    void close();

    interface Listener {

        void onMessage(BattleMessages.ServerMessage message);

        void onFailure(String code, String message);
    }
}
