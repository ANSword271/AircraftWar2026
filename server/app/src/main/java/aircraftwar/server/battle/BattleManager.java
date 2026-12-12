package aircraftwar.server.battle;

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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 按难度维护等待队列，并管理对局中的分数、阵亡与结算状态。
 */
public final class BattleManager {

    public static final int START_DELAY_MILLIS = 3_000;
    public static final String REASON_BOTH_DEAD = "BOTH_DEAD";
    public static final String REASON_PLAYER_LEFT = "PLAYER_LEFT";
    public static final String REASON_OPPONENT_DISCONNECTED = "OPPONENT_DISCONNECTED";

    private final EnumMap<Difficulty, Deque<WaitingPlayer>> waitingPlayers =
            new EnumMap<>(Difficulty.class);
    // 记录客服端连接和匹配对局的映射，凭此由连接得到对局，再由对局得到双方信息
    private final Map<ClientConnection, ActiveMatch> activeMatches =
            new IdentityHashMap<>();
    // 加入匹配的客户端连接集合（包括等待中的和匹配成功的）
    private final Set<ClientConnection> joinedConnections =
            Collections.newSetFromMap(new IdentityHashMap<>());

    public BattleManager() {
        for (Difficulty difficulty : Difficulty.values()) {
            waitingPlayers.put(difficulty, new ArrayDeque<>());
        }
    }

    // region: 匹配与离开
    /**
     * 玩家加入指定难度的匹配队列。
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
            sendError(connection, "ALREADY_JOINED", "当前连接已经加入匹配");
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
     * 玩家主动退出。若正在对局中，则仍在线的对手获胜。
     */
    public synchronized void leave(ClientConnection connection) {
        removeConnection(connection, REASON_PLAYER_LEFT, true);
    }

    /**
     * 客户端连接异常断开。若正在对局中，则仍在线的对手获胜。
     */
    public synchronized void disconnect(ClientConnection connection) {
        removeConnection(connection, REASON_OPPONENT_DISCONNECTED, true);
    }

    /**
     * 服务端关闭时清理连接，不向对手发送胜负结果。
     */
    public synchronized void cancel(ClientConnection connection) {
        removeConnection(connection, null, false);
    }
    // endregion

    // region: 分数与阵亡
    /**
     * 更新玩家分数，并把新分数发送给对手。
     */
    public synchronized void updateScore(ClientConnection connection, int score) {
        ActiveMatch match = activeMatches.get(connection);
        if (match == null) {
            return;
        }

        PlayerState player = match.playerOf(connection);
        if (player == null || player.dead()) {
            return;
        }
        if (score < player.score()) {
            sendError(connection, "NON_MONOTONIC_SCORE", "分数不能降低");
            return;
        }
        if (score == player.score()) {
            return;
        }

        player.setScore(score);
        PlayerState opponent = match.opponentOf(connection);
        if (opponent.connection().isOpen()) {
            opponent.connection().send(new ProtocolMessages.OpponentScore(
                    MessageType.OPPONENT_SCORE,
                    score
            ));
        }
    }

    /**
     * 标记玩家阵亡。重复 DEAD 消息不会重复通知或重复结算。
     */
    public synchronized void markDead(ClientConnection connection, int score) {
        ActiveMatch match = activeMatches.get(connection);
        if (match == null) {
            return;
        }

        PlayerState player = match.playerOf(connection);
        if (player == null || player.dead()) {
            return;
        }
        if (score < player.score()) {
            sendError(connection, "NON_MONOTONIC_SCORE", "死亡分数不能低于已上报分数");
            return;
        }

        // 更新玩家状态
        player.setScore(score);
        player.markDead();

        // 通知对手
        PlayerState opponent = match.opponentOf(connection);
        if (opponent.connection().isOpen()) {
            opponent.connection().send(new ProtocolMessages.OpponentDead(
                    MessageType.OPPONENT_DEAD,
                    score
            ));
        }

        // 如果对手也已死亡，进行胜利结算并结束对局
        if (opponent.dead()) {
            String winnerId;
            if (player.score() == opponent.score()) winnerId = "";
            else winnerId = player.score() > opponent.score() ? player.playerId() : opponent.playerId();
            finishMatch(match, REASON_BOTH_DEAD, winnerId);
        }
    }
    // endregion

    // region: 对局创建与结束
    private void createMatch(WaitingPlayer first, WaitingPlayer second) {
        String matchId = UUID.randomUUID().toString();
        PlayerState firstPlayer = new PlayerState(
                first.connection(),
                "player-" + UUID.randomUUID(),
                first.name()
        );
        PlayerState secondPlayer = new PlayerState(
                second.connection(),
                "player-" + UUID.randomUUID(),
                second.name()
        );
        ActiveMatch match = new ActiveMatch(matchId, firstPlayer, secondPlayer);
        activeMatches.put(firstPlayer.connection(), match);
        activeMatches.put(secondPlayer.connection(), match);

        sendStart(firstPlayer, secondPlayer, matchId, first.difficulty());
        sendStart(secondPlayer, firstPlayer, matchId, first.difficulty());
    }

    private void sendStart(
            PlayerState player,
            PlayerState opponent,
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
     * 从 activeMatches 和 joinedConnections 中移除对局双方的会话
     */
    private void removeMatchState(ActiveMatch match) {
        activeMatches.remove(match.first().connection());
        activeMatches.remove(match.second().connection());
        joinedConnections.remove(match.first().connection());
        joinedConnections.remove(match.second().connection());
    }

    /**
     * 移除对局双方的会话并通知对局结果
     */
    private void finishMatch(ActiveMatch match, String reason, String winnerId) {
        removeMatchState(match);
        ProtocolMessages.Result result = new ProtocolMessages.Result(
                MessageType.RESULT,
                reason,
                winnerId,
                List.of(match.first().toResult(), match.second().toResult())
        );
        if (match.first().connection().isOpen()) {
            match.first().connection().send(result);
        }
        if (match.second().connection().isOpen()) {
            match.second().connection().send(result);
        }
    }
    // endregion

    // region: 断线清理
    private void removeConnection(
            ClientConnection connection,
            String reason,
            boolean settleOpponentWin
    ) {
        if (connection == null) {
            return;
        }

        // 将该连接从等待队列中清除（若存在）
        for (Deque<WaitingPlayer> queue : waitingPlayers.values()) {
            Iterator<WaitingPlayer> iterator = queue.iterator();
            while (iterator.hasNext()) {
                if (iterator.next().connection() == connection) {
                    iterator.remove();
                }
            }
        }

        ActiveMatch match = activeMatches.get(connection);
        // 断开连接的客户端未在匹配成功的对局中，直接从 joinedConnections 中清除即可
        if (match == null) {
            joinedConnections.remove(connection);
            return;
        }

        // 断开连接的客户端在匹配成功的对局中
        if (!settleOpponentWin) {
            removeMatchState(match);
            return;
        }

        PlayerState opponent = match.opponentOf(connection);
        finishMatch(match, reason, opponent.playerId());
    }

    /**
     * 清除等待列队中已关闭连接的玩家客户端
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

    private void sendError(ClientConnection connection, String code, String message) {
        connection.send(new ProtocolMessages.ErrorMessage(
                MessageType.ERROR,
                code,
                message
        ));
    }
    // endregion

    // region: 外部查询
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

    private static final class PlayerState {

        private final ClientConnection connection;
        private final String playerId;
        private final String name;
        private int score;
        private boolean dead;

        private PlayerState(ClientConnection connection, String playerId, String name) {
            this.connection = connection;
            this.playerId = playerId;
            this.name = name;
        }

        ClientConnection connection() {
            return connection;
        }

        String playerId() {
            return playerId;
        }

        String name() {
            return name;
        }

        int score() {
            return score;
        }

        void setScore(int score) {
            this.score = score;
        }

        boolean dead() {
            return dead;
        }

        void markDead() {
            dead = true;
        }

        ProtocolMessages.PlayerResult toResult() {
            return new ProtocolMessages.PlayerResult(playerId, name, score);
        }
    }

    private static final class ActiveMatch {

        private final String matchId;
        private final PlayerState first;
        private final PlayerState second;

        private ActiveMatch(String matchId, PlayerState first, PlayerState second) {
            this.matchId = matchId;
            this.first = first;
            this.second = second;
        }

        String matchId() {
            return matchId;
        }

        PlayerState first() {
            return first;
        }

        PlayerState second() {
            return second;
        }

        PlayerState playerOf(ClientConnection connection) {
            if (first.connection() == connection) {
                return first;
            }
            if (second.connection() == connection) {
                return second;
            }
            return null;
        }

        PlayerState opponentOf(ClientConnection connection) {
            return first.connection() == connection ? second : first;
        }
    }
}
