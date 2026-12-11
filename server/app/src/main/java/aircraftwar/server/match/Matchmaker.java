package aircraftwar.server.match;

import aircraftwar.server.net.ClientConnection;
import aircraftwar.server.protocol.Difficulty;
import aircraftwar.server.protocol.MessageType;
import aircraftwar.server.protocol.ProtocolMessages;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 按难度维护等待队列，并为两名玩家创建对局。
 */
public final class Matchmaker {

    public static final int START_DELAY_MILLIS = 3_000;

    private final EnumMap<Difficulty, Deque<WaitingPlayer>> waitingPlayers =
            new EnumMap<>(Difficulty.class);
    // 记录客服端连接和匹配的映射
    private final Map<ClientConnection, ActiveMatch> activeMatches =
            new IdentityHashMap<>();
    // 加入匹配的客户端连接集合（包括等待中的和匹配成功的）
    private final Set<ClientConnection> joinedConnections =
            Collections.newSetFromMap(new IdentityHashMap<>());

    public Matchmaker() {
        for (Difficulty difficulty : Difficulty.values()) {
            waitingPlayers.put(difficulty, new ArrayDeque<>());
        }
    }

    // region:客户端操作
    /**
     * 玩家加入指定难度的匹配队列，并进行等待匹配或匹配成功的处理
     */
    public synchronized void join(
            ClientConnection connection,
            String playerName,
            Difficulty difficulty
    ) {
        if (connection == null || playerName == null || difficulty == null
                || !connection.isOpen()) {
            return;
        }
        if (!joinedConnections.add(connection)) {
            connection.send(new ProtocolMessages.ErrorMessage(
                    MessageType.ERROR,
                    "ALREADY_JOINED",
                    "当前连接已经加入匹配"
            ));
            return;
        }

        Deque<WaitingPlayer> queue = waitingPlayers.get(difficulty);
        removeClosedPlayers(queue);

        WaitingPlayer opponent = queue.pollFirst();
        if (opponent == null) {
            queue.addLast(new WaitingPlayer(connection, playerName, difficulty));
            connection.send(new ProtocolMessages.Waiting(MessageType.WAITING));
            return;
        }

        createMatch(opponent, new WaitingPlayer(connection, playerName, difficulty));
    }

    /**
     * 玩家主动退出时清理等待队列或通知当前对手。
     */
    public synchronized void leave(ClientConnection connection) {
        removeConnection(connection, "PLAYER_LEFT");
    }

    /**
     * 连接异常断开时清理等待队列或通知当前对手。
     */
    public synchronized void disconnect(ClientConnection connection) {
        removeConnection(connection, "OPPONENT_DISCONNECTED");
    }
    // endregion

    // region:内部辅助函数
    private void createMatch(WaitingPlayer first, WaitingPlayer second) {
        String matchId = UUID.randomUUID().toString();
        PlayerSlot firstSlot = new PlayerSlot(
                first.connection(),
                "player-" + UUID.randomUUID(),
                first.name()
        );
        PlayerSlot secondSlot = new PlayerSlot(
                second.connection(),
                "player-" + UUID.randomUUID(),
                second.name()
        );
        ActiveMatch match = new ActiveMatch(matchId, firstSlot, secondSlot);
        activeMatches.put(firstSlot.connection(), match);
        activeMatches.put(secondSlot.connection(), match);

        sendStart(firstSlot, secondSlot, matchId, first.difficulty());
        sendStart(secondSlot, firstSlot, matchId, first.difficulty());
    }

    private void sendStart(
            PlayerSlot player,
            PlayerSlot opponent,
            String matchId,
            Difficulty difficulty
    ) {
        player.connection().send(new ProtocolMessages.Start(
                MessageType.START,
                matchId,
                player.playerId(),
                opponent.name(),
                difficulty,
                START_DELAY_MILLIS
        ));
    }

    /**
     * 从匹配等待队列中移除连接已关闭的玩家
     */
    private void removeClosedPlayers(Deque<WaitingPlayer> queue) {
        Iterator<WaitingPlayer> iterator = queue.iterator();
        while (iterator.hasNext()) {
            WaitingPlayer player = iterator.next();
            if (!player.connection().isOpen()) {
                iterator.remove();
                joinedConnections.remove(player.connection());
            }
        }
    }

    private void removeConnection(ClientConnection connection, String abortReason) {
        if (connection == null) {
            return;
        }

        for (Deque<WaitingPlayer> queue : waitingPlayers.values()) {
            removeFromQueue(queue, connection);
        }

        ActiveMatch match = activeMatches.remove(connection);
        // 断开连接的客户端未在匹配成功的对局中，直接从 joinedConnections 中清除即可
        if (match == null) {
            joinedConnections.remove(connection);
            return;
        }

        // 断开连接的客户端在匹配成功的对局中，移除该对局和双方连接
        PlayerSlot opponent = match.opponentOf(connection);
        activeMatches.remove(opponent.connection());
        joinedConnections.remove(connection);
        joinedConnections.remove(opponent.connection());

        if (opponent.connection().isOpen()) {
            opponent.connection().send(new ProtocolMessages.MatchAborted(
                    MessageType.MATCH_ABORTED,
                    abortReason
            ));
        }
    }

    private void removeFromQueue(Deque<WaitingPlayer> queue, ClientConnection connection) {
        Iterator<WaitingPlayer> iterator = queue.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().connection() == connection) {
                iterator.remove();
            }
        }
    }
    // endregion

    // region:为外部提供信息的方法
    public synchronized int waitingCount() {
        int count = 0;
        for (Deque<WaitingPlayer> queue : waitingPlayers.values()) {
            removeClosedPlayers(queue);
            count += queue.size();
        }
        return count;
    }

    public synchronized int waitingCount(Difficulty difficulty) {
        Deque<WaitingPlayer> queue = waitingPlayers.get(difficulty);
        if (queue == null) {
            return 0;
        }
        removeClosedPlayers(queue);
        return queue.size();
    }

    public synchronized int activeMatchCount() {
        return activeMatches.size() / 2;
    }
    // endregion

    private record WaitingPlayer(
            ClientConnection connection,
            String name,
            Difficulty difficulty
    ) {
    }

    private record PlayerSlot(
            ClientConnection connection,
            String playerId,
            String name
    ) {
    }

    private record ActiveMatch(
            String matchId,
            PlayerSlot first,
            PlayerSlot second
    ) {
        PlayerSlot opponentOf(ClientConnection connection) {
            return first.connection() == connection ? second : first;
        }
    }
}
