package aircraftwar.server.battle;

import aircraftwar.server.net.ClientConnection;
import aircraftwar.server.protocol.Difficulty;
import aircraftwar.server.protocol.MessageType;
import aircraftwar.server.protocol.ProtocolMessages;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 自动匹配、分数同步、阵亡与结算行为测试。
 */
public class BattleManagerTest {

    @Test
    public void firstPlayer_waitsInSelectedDifficultyQueue() {
        BattleManager battleManager = new BattleManager();
        FakeConnection player = new FakeConnection("one");

        battleManager.join(player, "玩家一", Difficulty.EASY);

        assertEquals(1, battleManager.waitingCount(Difficulty.EASY));
        assertEquals(0, battleManager.waitingCount(Difficulty.NORMAL));
        assertEquals(1, player.messages.size());
        assertTrue(player.messages.get(0) instanceof ProtocolMessages.Waiting);
    }

    @Test
    public void secondPlayerOfSameDifficulty_startsMatchForBothPlayers() {
        BattleManager battleManager = new BattleManager();
        FakeConnection first = new FakeConnection("first");
        FakeConnection second = new FakeConnection("second");

        battleManager.join(first, "甲", Difficulty.NORMAL);
        battleManager.join(second, "乙", Difficulty.NORMAL);

        ProtocolMessages.Start firstStart = first.last(ProtocolMessages.Start.class);
        ProtocolMessages.Start secondStart = second.last(ProtocolMessages.Start.class);
        assertEquals(0, battleManager.waitingCount(Difficulty.NORMAL));
        assertEquals(1, battleManager.activeMatchCount());
        assertEquals(firstStart.matchId(), secondStart.matchId());
        assertNotEquals(firstStart.playerId(), secondStart.playerId());
        assertEquals("乙", firstStart.opponentName());
        assertEquals("甲", secondStart.opponentName());
        assertEquals(Difficulty.NORMAL, firstStart.difficulty());
        assertEquals(BattleManager.START_DELAY_MILLIS, firstStart.startsInMs());
    }

    @Test
    public void differentDifficulties_areNeverMatchedTogether() {
        BattleManager battleManager = new BattleManager();
        FakeConnection easyPlayer = new FakeConnection("easy");
        FakeConnection hardPlayer = new FakeConnection("hard");

        battleManager.join(easyPlayer, "简单玩家", Difficulty.EASY);
        battleManager.join(hardPlayer, "困难玩家", Difficulty.HARD);

        assertEquals(1, battleManager.waitingCount(Difficulty.EASY));
        assertEquals(1, battleManager.waitingCount(Difficulty.HARD));
        assertNull(easyPlayer.last(ProtocolMessages.Start.class));
        assertNull(hardPlayer.last(ProtocolMessages.Start.class));
    }

    @Test
    public void leaveWhileWaiting_removesPlayerFromQueue() {
        BattleManager battleManager = new BattleManager();
        FakeConnection player = new FakeConnection("leaving");

        battleManager.join(player, "离开玩家", Difficulty.HARD);
        battleManager.leave(player);

        assertEquals(0, battleManager.waitingCount(Difficulty.HARD));
    }

    @Test
    public void scoreChange_isForwardedOnlyToOpponent() {
        Pair pair = createMatchedPair();
        pair.first.clearMessages();
        pair.second.clearMessages();

        pair.battleManager.updateScore(pair.first, 120);

        assertEquals(0, pair.first.count(ProtocolMessages.OpponentScore.class));
        ProtocolMessages.OpponentScore forwarded =
                pair.second.last(ProtocolMessages.OpponentScore.class);
        assertNotNull(forwarded);
        assertEquals(120, forwarded.score());
    }

    @Test
    public void duplicateScore_isNotForwardedAgainAndLowerScoreReturnsError() {
        Pair pair = createMatchedPair();
        pair.first.clearMessages();
        pair.second.clearMessages();

        pair.battleManager.updateScore(pair.first, 120);
        pair.battleManager.updateScore(pair.first, 120);
        pair.battleManager.updateScore(pair.first, 100);

        assertEquals(1, pair.second.count(ProtocolMessages.OpponentScore.class));
        ProtocolMessages.ErrorMessage error =
                pair.first.last(ProtocolMessages.ErrorMessage.class);
        assertNotNull(error);
        assertEquals("NON_MONOTONIC_SCORE", error.code());
    }

    @Test
    public void firstDeath_notifiesOpponentButDoesNotEndMatch() {
        Pair pair = createMatchedPair();
        pair.battleManager.updateScore(pair.first, 300);
        pair.battleManager.updateScore(pair.second, 200);
        pair.first.clearMessages();
        pair.second.clearMessages();

        pair.battleManager.markDead(pair.first, 300);

        ProtocolMessages.OpponentDead opponentDead =
                pair.second.last(ProtocolMessages.OpponentDead.class);
        assertNotNull(opponentDead);
        assertEquals(300, opponentDead.score());
        assertNull(pair.first.last(ProtocolMessages.Result.class));
        assertNull(pair.second.last(ProtocolMessages.Result.class));
        assertEquals(1, pair.battleManager.activeMatchCount());

        pair.battleManager.updateScore(pair.second, 250);
        ProtocolMessages.OpponentScore continuedScore =
                pair.first.last(ProtocolMessages.OpponentScore.class);
        assertNotNull(continuedScore);
        assertEquals(250, continuedScore.score());
    }

    @Test
    public void bothDead_higherScoreWinsAndBothReceiveSameResult() {
        Pair pair = createMatchedPair();
        ProtocolMessages.Start firstStart = pair.first.start();
        pair.battleManager.updateScore(pair.first, 300);
        pair.battleManager.updateScore(pair.second, 250);
        pair.first.clearMessages();
        pair.second.clearMessages();

        pair.battleManager.markDead(pair.first, 300);
        pair.battleManager.markDead(pair.second, 250);

        ProtocolMessages.Result firstResult = pair.first.last(ProtocolMessages.Result.class);
        ProtocolMessages.Result secondResult = pair.second.last(ProtocolMessages.Result.class);
        assertNotNull(firstResult);
        assertNotNull(secondResult);
        assertEquals(BattleManager.REASON_BOTH_DEAD, firstResult.reason());
        assertEquals(firstStart.playerId(), firstResult.winnerId());
        assertEquals(firstResult, secondResult);
        assertEquals(300, findPlayer(firstResult, firstStart.playerId()).score());
        assertEquals(0, pair.battleManager.activeMatchCount());
    }

    @Test
    public void bothDeadWithEqualScores_producesDraw() {
        Pair pair = createMatchedPair();
        pair.battleManager.updateScore(pair.first, 200);
        pair.battleManager.updateScore(pair.second, 200);
        pair.first.clearMessages();
        pair.second.clearMessages();

        pair.battleManager.markDead(pair.first, 200);
        pair.battleManager.markDead(pair.second, 200);

        ProtocolMessages.Result result = pair.second.last(ProtocolMessages.Result.class);
        assertNotNull(result);
        assertEquals("", result.winnerId());
    }

    @Test
    public void duplicateDead_isIdempotent() {
        Pair pair = createMatchedPair();
        pair.battleManager.updateScore(pair.first, 100);
        pair.second.clearMessages();

        pair.battleManager.markDead(pair.first, 100);
        pair.battleManager.markDead(pair.first, 100);

        assertEquals(1, pair.second.count(ProtocolMessages.OpponentDead.class));
        assertNull(pair.second.last(ProtocolMessages.Result.class));
    }

    @Test
    public void leaveDuringMatch_awardsWinToRemainingPlayer() {
        Pair pair = createMatchedPair();
        ProtocolMessages.Start secondStart = pair.second.start();
        pair.second.clearMessages();

        pair.battleManager.leave(pair.first);

        ProtocolMessages.Result result = pair.second.last(ProtocolMessages.Result.class);
        assertNotNull(result);
        assertEquals(BattleManager.REASON_PLAYER_LEFT, result.reason());
        assertEquals(secondStart.playerId(), result.winnerId());
        assertEquals(0, pair.battleManager.activeMatchCount());
    }

    @Test
    public void disconnectDuringMatch_awardsWinToRemainingPlayer() {
        Pair pair = createMatchedPair();
        ProtocolMessages.Start secondStart = pair.second.start();
        pair.battleManager.updateScore(pair.first, 500);
        pair.battleManager.updateScore(pair.second, 100);
        pair.second.clearMessages();
        pair.first.close();

        pair.battleManager.disconnect(pair.first);

        ProtocolMessages.Result result = pair.second.last(ProtocolMessages.Result.class);
        assertNotNull(result);
        assertEquals(BattleManager.REASON_OPPONENT_DISCONNECTED, result.reason());
        assertEquals(secondStart.playerId(), result.winnerId());
        assertEquals(0, pair.battleManager.activeMatchCount());
    }

    @Test
    public void messagesAfterSettlement_areIgnoredAndResultIsNotDuplicated() {
        Pair pair = createMatchedPair();
        pair.battleManager.markDead(pair.first, 0);
        pair.battleManager.markDead(pair.second, 0);
        pair.first.clearMessages();
        pair.second.clearMessages();

        pair.battleManager.updateScore(pair.first, 999);
        pair.battleManager.markDead(pair.first, 999);

        assertTrue(pair.first.messages.isEmpty());
        assertTrue(pair.second.messages.isEmpty());
    }

    private Pair createMatchedPair() {
        BattleManager battleManager = new BattleManager();
        FakeConnection first = new FakeConnection("first");
        FakeConnection second = new FakeConnection("second");
        battleManager.join(first, "甲", Difficulty.NORMAL);
        battleManager.join(second, "乙", Difficulty.NORMAL);
        return new Pair(battleManager, first, second);
    }

    private ProtocolMessages.PlayerResult findPlayer(
            ProtocolMessages.Result result,
            String playerId
    ) {
        return result.players().stream()
                .filter(player -> player.playerId().equals(playerId))
                .findFirst()
                .orElseThrow();
    }

    private record Pair(
            BattleManager battleManager,
            FakeConnection first,
            FakeConnection second
    ) {
    }

    private static final class FakeConnection implements ClientConnection {

        private final String id;
        private final List<ProtocolMessages.ServerMessage> messages = new ArrayList<>();
        private boolean open = true;

        private FakeConnection(String id) {
            this.id = id;
        }

        @Override
        public String connectionId() {
            return id;
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public void send(ProtocolMessages.ServerMessage message) {
            if (open) {
                messages.add(message);
            }
        }

        @Override
        public void close() {
            open = false;
        }

        private void clearMessages() {
            messages.clear();
        }

        private ProtocolMessages.Start start() {
            ProtocolMessages.Start start = last(ProtocolMessages.Start.class);
            assertNotNull(start);
            return start;
        }

        private <T extends ProtocolMessages.ServerMessage> int count(Class<T> type) {
            int count = 0;
            for (ProtocolMessages.ServerMessage message : messages) {
                if (type.isInstance(message)) {
                    count++;
                }
            }
            return count;
        }

        private <T extends ProtocolMessages.ServerMessage> T last(Class<T> type) {
            for (int index = messages.size() - 1; index >= 0; index--) {
                ProtocolMessages.ServerMessage message = messages.get(index);
                if (type.isInstance(message)) {
                    return type.cast(message);
                }
            }
            return null;
        }
    }
}
