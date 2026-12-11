package aircraftwar.server.match;

import aircraftwar.server.net.ClientConnection;
import aircraftwar.server.protocol.Difficulty;
import aircraftwar.server.protocol.MessageType;
import aircraftwar.server.protocol.ProtocolMessages;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * 自动匹配行为测试。
 */
public class MatchmakerTest {

    @Test
    public void firstPlayer_waitsInSelectedDifficultyQueue() {
        Matchmaker matchmaker = new Matchmaker();
        FakeConnection player = new FakeConnection("one");

        matchmaker.join(player, "玩家一", Difficulty.EASY);

        assertEquals(1, matchmaker.waitingCount(Difficulty.EASY));
        assertEquals(0, matchmaker.waitingCount(Difficulty.NORMAL));
        assertEquals(1, player.messages.size());
        assertTrue(player.messages.get(0) instanceof ProtocolMessages.Waiting);
    }

    @Test
    public void secondPlayerOfSameDifficulty_startsMatchForBothPlayers() {
        Matchmaker matchmaker = new Matchmaker();
        FakeConnection first = new FakeConnection("first");
        FakeConnection second = new FakeConnection("second");

        matchmaker.join(first, "甲", Difficulty.NORMAL);
        matchmaker.join(second, "乙", Difficulty.NORMAL);

        ProtocolMessages.Start firstStart = first.last(ProtocolMessages.Start.class);
        ProtocolMessages.Start secondStart = second.last(ProtocolMessages.Start.class);
        assertEquals(0, matchmaker.waitingCount(Difficulty.NORMAL));
        assertEquals(1, matchmaker.activeMatchCount());
        assertEquals(firstStart.matchId(), secondStart.matchId());
        assertNotEquals(firstStart.playerId(), secondStart.playerId());
        assertEquals("乙", firstStart.opponentName());
        assertEquals("甲", secondStart.opponentName());
        assertEquals(Difficulty.NORMAL, firstStart.difficulty());
        assertEquals(Matchmaker.START_DELAY_MILLIS, firstStart.startsInMs());
    }

    @Test
    public void differentDifficulties_areNeverMatchedTogether() {
        Matchmaker matchmaker = new Matchmaker();
        FakeConnection easyPlayer = new FakeConnection("easy");
        FakeConnection hardPlayer = new FakeConnection("hard");

        matchmaker.join(easyPlayer, "简单玩家", Difficulty.EASY);
        matchmaker.join(hardPlayer, "困难玩家", Difficulty.HARD);

        assertEquals(1, matchmaker.waitingCount(Difficulty.EASY));
        assertEquals(1, matchmaker.waitingCount(Difficulty.HARD));
        assertTrue(easyPlayer.last(ProtocolMessages.Start.class) == null);
        assertTrue(hardPlayer.last(ProtocolMessages.Start.class) == null);
    }

    @Test
    public void leaveWhileWaiting_removesPlayerFromQueue() {
        Matchmaker matchmaker = new Matchmaker();
        FakeConnection player = new FakeConnection("leaving");

        matchmaker.join(player, "离开玩家", Difficulty.HARD);
        matchmaker.leave(player);

        assertEquals(0, matchmaker.waitingCount(Difficulty.HARD));
    }

    @Test
    public void disconnectDuringMatch_notifiesOpponentAndClearsMatch() {
        Matchmaker matchmaker = new Matchmaker();
        FakeConnection first = new FakeConnection("first");
        FakeConnection second = new FakeConnection("second");
        matchmaker.join(first, "甲", Difficulty.EASY);
        matchmaker.join(second, "乙", Difficulty.EASY);

        matchmaker.disconnect(first);

        ProtocolMessages.MatchAborted aborted =
                second.last(ProtocolMessages.MatchAborted.class);
        assertTrue(aborted != null);
        assertEquals("OPPONENT_DISCONNECTED", aborted.reason());
        assertEquals(0, matchmaker.activeMatchCount());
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
            messages.add(message);
        }

        @Override
        public void close() {
            open = false;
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
