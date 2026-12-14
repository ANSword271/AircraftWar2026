package edu.hitsz.presentation.online;

import androidx.arch.core.executor.ArchTaskExecutor;
import androidx.arch.core.executor.TaskExecutor;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.domain.online.OnlineBattleResult;
import edu.hitsz.infrastructure.network.protocol.BattleMessageType;
import edu.hitsz.infrastructure.network.protocol.BattleMessages;
import edu.hitsz.infrastructure.network.protocol.BattleProtocolCodec;
import edu.hitsz.infrastructure.network.OnlineBattleConnection;
import edu.hitsz.presentation.common.Event;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 联机对战 ViewModel 状态转换与一次性结果事件测试。
 */
public class OnlineBattleViewModelTest {

    private final BattleProtocolCodec codec = new BattleProtocolCodec();
    private FakeConnection connection;
    private OnlineBattleViewModel viewModel;

    @Before
    public void setUp() {
        ArchTaskExecutor.getInstance().setDelegate(new TaskExecutor() {
            @Override
            public void executeOnDiskIO(Runnable runnable) {
                runnable.run();
            }

            @Override
            public void postToMainThread(Runnable runnable) {
                runnable.run();
            }

            @Override
            public boolean isMainThread() {
                return true;
            }
        });
        connection = new FakeConnection();
        viewModel = new OnlineBattleViewModel(connection);
    }

    @After
    public void tearDown() {
        viewModel.onCleared();
        ArchTaskExecutor.getInstance().setDelegate(null);
    }

    @Test
    public void connectWaitingStartAndBeginBattle_followStateSequence() throws Exception {
        viewModel.connect("10.0.2.2", 8888, "玩家甲", GameDifficulty.NORMAL);

        assertEquals(OnlineBattleUiState.Status.CONNECTING, state().getStatus());
        assertTrue(connection.connectCalled);
        assertEquals("10.0.2.2", connection.host);
        assertEquals(8888, connection.port);

        connection.deliver(codec.decodeServer("{\"type\":\"WAITING\"}"));
        assertEquals(OnlineBattleUiState.Status.WAITING, state().getStatus());

        connection.deliver(codec.decodeServer(
                "{\"type\":\"START\",\"matchId\":\"m1\",\"playerId\":\"p1\","
                        + "\"opponentName\":\"乙\",\"difficulty\":\"NORMAL\","
                        + "\"startsInMs\":3000}"
        ));
        assertEquals(OnlineBattleUiState.Status.COUNTDOWN, state().getStatus());
        assertEquals("m1", state().getMatchId());
        assertEquals("p1", state().getPlayerId());
        assertEquals("乙", state().getOpponentName());
        assertEquals(3000, state().getStartsInMs());

        viewModel.beginBattle();
        assertEquals(OnlineBattleUiState.Status.PLAYING, state().getStatus());
        viewModel.beginBattle();
        assertEquals(OnlineBattleUiState.Status.PLAYING, state().getStatus());
    }

    @Test
    public void scoresOpponentEventsAndLocalDeath_updateStateAndSendMessages() throws Exception {
        preparePlaying();

        viewModel.sendScore(10);
        assertEquals(10, state().getOwnScore());
        assertTrue(connection.lastMessage() instanceof BattleMessages.Score);

        connection.deliver(codec.decodeServer(
                "{\"type\":\"OPPONENT_SCORE\",\"score\":20}"
        ));
        assertEquals(20, state().getOpponentScore());

        connection.deliver(codec.decodeServer(
                "{\"type\":\"OPPONENT_DEAD\",\"score\":30}"
        ));
        assertEquals(30, state().getOpponentScore());
        assertTrue(state().isOpponentDead());

        viewModel.sendScore(15);
        assertEquals(15, state().getOwnScore());

        viewModel.markLocalDead(5);
        assertEquals(OnlineBattleUiState.Status.LOCAL_DEAD, state().getStatus());
        assertEquals(15, state().getOwnScore());
        BattleMessages.Dead dead = (BattleMessages.Dead) connection.lastMessage();
        assertEquals(15, dead.score());
    }

    @Test
    public void duplicateResult_updatesStateOnceAndPublishesOneEvent() throws Exception {
        preparePlaying();
        BattleMessages.ServerMessage result = codec.decodeServer(
                "{\"type\":\"RESULT\",\"reason\":\"BOTH_DEAD\",\"winnerId\":\"p1\","
                        + "\"players\":["
                        + "{\"playerId\":\"p1\",\"name\":\"甲\",\"score\":300},"
                        + "{\"playerId\":\"p2\",\"name\":\"乙\",\"score\":200}]}"
        );

        connection.deliver(result);
        connection.deliver(result);

        assertEquals(OnlineBattleUiState.Status.FINISHED, state().getStatus());
        assertEquals(300, state().getOwnScore());
        assertEquals(200, state().getOpponentScore());
        assertEquals(OnlineBattleResult.Outcome.WIN,
                state().getResult().outcomeFor("p1"));

        Event<OnlineBattleResult> event = viewModel.getFinishedEvent().getValue();
        assertNotNull(event);
        assertNotNull(event.getContentIfNotHandled());
        assertNull(event.getContentIfNotHandled());
    }

    @Test
    public void ping_sendsPongWithoutChangingBattleState() throws Exception {
        preparePlaying();

        connection.deliver(codec.decodeServer("{\"type\":\"PING\"}"));

        assertEquals(OnlineBattleUiState.Status.PLAYING, state().getStatus());
        assertTrue(connection.lastMessage() instanceof BattleMessages.Pong);
    }

    @Test
    public void connectionFailure_entersDisconnectedStateAndOnClearedClosesConnection() {
        viewModel.connect("127.0.0.1", 8888, "玩家丙", GameDifficulty.EASY);

        connection.fail("CONNECTION_FAILED", "连接服务器失败");

        assertEquals(OnlineBattleUiState.Status.DISCONNECTED, state().getStatus());
        assertEquals("CONNECTION_FAILED", state().getErrorCode());
        assertFalse(connection.closed);

        viewModel.onCleared();
        assertTrue(connection.closed);
    }

    private void preparePlaying() throws Exception {
        viewModel.connect("127.0.0.1", 8888, "玩家甲", GameDifficulty.NORMAL);
        connection.deliver(codec.decodeServer("{\"type\":\"WAITING\"}"));
        connection.deliver(codec.decodeServer(
                "{\"type\":\"START\",\"matchId\":\"m1\",\"playerId\":\"p1\","
                        + "\"opponentName\":\"乙\",\"difficulty\":\"NORMAL\","
                        + "\"startsInMs\":3000}"
        ));
        viewModel.beginBattle();
    }

    private OnlineBattleUiState state() {
        return viewModel.getUiState().getValue();
    }

    private static final class FakeConnection implements OnlineBattleConnection {

        private final List<BattleMessages.ClientMessage> sentMessages = new ArrayList<>();
        private Listener listener;
        private boolean connectCalled;
        private boolean closed;
        private String host;
        private int port;

        @Override
        public void connect(
                String host,
                int port,
                String playerName,
                GameDifficulty difficulty,
                Listener listener
        ) {
            connectCalled = true;
            this.host = host;
            this.port = port;
            this.listener = listener;
        }

        @Override
        public void send(BattleMessages.ClientMessage message) {
            sentMessages.add(message);
        }

        @Override
        public void close() {
            closed = true;
        }

        private void deliver(BattleMessages.ServerMessage message) {
            listener.onMessage(message);
        }

        private void fail(String code, String message) {
            listener.onFailure(code, message);
        }

        private BattleMessages.ClientMessage lastMessage() {
            return sentMessages.isEmpty() ? null : sentMessages.get(sentMessages.size() - 1);
        }
    }
}
