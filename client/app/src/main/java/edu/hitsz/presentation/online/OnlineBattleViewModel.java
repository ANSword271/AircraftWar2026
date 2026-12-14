package edu.hitsz.presentation.online;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.domain.online.OnlineBattleResult;
import edu.hitsz.domain.online.PlayerResult;
import edu.hitsz.infrastructure.network.protocol.BattleMessages;
import edu.hitsz.infrastructure.network.BattleSocketClient;
import edu.hitsz.infrastructure.network.OnlineBattleConnection;
import edu.hitsz.presentation.common.Event;

/**
 * 联机大厅与对战页面的状态协调器。
 * 网络回调线程只更新不可变状态并投递 LiveData，不直接操作页面控件。
 */
public final class OnlineBattleViewModel extends ViewModel implements OnlineGameEventSink {

    private final OnlineBattleConnection connection;
    private final MutableLiveData<OnlineBattleUiState> uiState;
    // 对局结束事件
    private final MutableLiveData<Event<OnlineBattleResult>> finishedEvent =
            new MutableLiveData<>();
    private final Object stateLock = new Object();
    private final OnlineBattleConnection.Listener connectionListener =
            new OnlineBattleConnection.Listener() {
                @Override
                public void onMessage(BattleMessages.ServerMessage message) {
                    handleServerMessage(message);
                }

                @Override
                public void onFailure(String code, String message) {
                    handleConnectionFailure(code, message);
                }
            };

    private OnlineBattleUiState state = OnlineBattleUiState.idle();

    public OnlineBattleViewModel() {
        this(new BattleSocketClient());
    }

    OnlineBattleViewModel(OnlineBattleConnection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("网络连接不能为空");
        }
        this.connection = connection;
        uiState = new MutableLiveData<>(state);
    }

    public LiveData<OnlineBattleUiState> getUiState() {
        return uiState;
    }

    public LiveData<Event<OnlineBattleResult>> getFinishedEvent() {
        return finishedEvent;
    }

    // region: 主动状态更新
    public void connect(
            String host,
            int port,
            String playerName,
            GameDifficulty difficulty
    ) {
        synchronized (stateLock) {
            if (state.getStatus() != OnlineBattleUiState.Status.IDLE) {
                throw new IllegalStateException("当前已经发起过联机连接");
            }
            state = OnlineBattleUiState.connecting(host, port, playerName, difficulty);
            // 在主线程之外的线程修改 LiveData 的值需要使用 postValue 方法
            uiState.postValue(state);
        }
        try {
            connection.connect(host, port, playerName, difficulty, connectionListener);
        } catch (RuntimeException exception) {
            handleFailure(
                    OnlineBattleUiState.Status.ERROR,
                    "INVALID_CONNECTION",
                    exception.getMessage()
            );
        }
    }

    /**
     * COUNTDOWN 结束后由页面调用，进入正式战斗状态。
     */
    public void beginBattle() {
        synchronized (stateLock) {
            if (state.getStatus() != OnlineBattleUiState.Status.COUNTDOWN) {
                return;
            }
            publish(state.toBuilder()
                    .status(OnlineBattleUiState.Status.PLAYING)
                    .build());
        }
    }

    public void sendScore(int score) {
        if (score < 0) {
            throw new IllegalArgumentException("分数不能为负数");
        }
        synchronized (stateLock) {
            if (state.getStatus() != OnlineBattleUiState.Status.PLAYING
                    || score <= state.getOwnScore()) {
                return;
            }
            publish(state.toBuilder()
                    .ownScore(score)
                    .build());
        }
        connection.send(new BattleMessages.Score(score));
    }

    public void markLocalDead(int score) {
        if (score < 0) {
            throw new IllegalArgumentException("分数不能为负数");
        }
        int finalScore;
        synchronized (stateLock) {
            if (state.getStatus() != OnlineBattleUiState.Status.PLAYING) {
                return;
            }
            finalScore = Math.max(state.getOwnScore(), score);
            publish(state.toBuilder()
                    .status(OnlineBattleUiState.Status.LOCAL_DEAD)
                    .ownScore(finalScore)
                    .build());
        }
        connection.send(new BattleMessages.Dead(finalScore));
    }

    public void sendLeave() {
        synchronized (stateLock) {
            if (state.isTerminal()) {
                return;
            }
        }
        connection.send(new BattleMessages.Leave());
    }
    // endregion

    // region: OnlineBattleConnection.Listener 接口的具体实现
    private void handleServerMessage(BattleMessages.ServerMessage message) {
        if (message == null || message.type() == null) {
            return;
        }
        if (message instanceof BattleMessages.Waiting) {
            handleWaiting();
        } else if (message instanceof BattleMessages.Start start) {
            handleStart(start);
        } else if (message instanceof BattleMessages.OpponentScore opponentScore) {
            handleOpponentScore(opponentScore.score());
        } else if (message instanceof BattleMessages.OpponentDead opponentDead) {
            handleOpponentDead(opponentDead.score());
        } else if (message instanceof BattleMessages.Result result) {
            handleResult(result);
        } else if (message instanceof BattleMessages.MatchAborted aborted) {
            handleFailure(
                    OnlineBattleUiState.Status.DISCONNECTED,
                    "MATCH_ABORTED",
                    aborted.reason()
            );
        } else if (message instanceof BattleMessages.ErrorMessage error) {
            handleFailure(
                    OnlineBattleUiState.Status.ERROR,
                    error.code(),
                    error.message()
            );
        } else if (message instanceof BattleMessages.Ping) {
            connection.send(new BattleMessages.Pong());
        }
    }

    private void handleWaiting() {
        synchronized (stateLock) {
            // 只在 CONNECTING/WAITING 状态下处理 WAITING 消息，
            // 避免延迟到达的 WAITING 消息将客户端状态拉回 WAITING
            if (state.getStatus() != OnlineBattleUiState.Status.CONNECTING
                    && state.getStatus() != OnlineBattleUiState.Status.WAITING) {
                return;
            }
            publish(state.toBuilder()
                    .status(OnlineBattleUiState.Status.WAITING)
                    .build());
        }
    }

    private void handleStart(BattleMessages.Start message) {
        synchronized (stateLock) {
            if (state.isTerminal()) {
                return;
            }
            publish(state.toBuilder()
                    .status(OnlineBattleUiState.Status.COUNTDOWN)
                    .matchId(message.matchId())
                    .playerId(message.playerId())
                    .opponentName(message.opponentName())
                    .difficulty(message.difficulty())
                    .startsInMs(message.startsInMs())
                    .ownScore(0)
                    .opponentScore(0)
                    .opponentDead(false)
                    .build());
        }
    }

    private void handleOpponentScore(int score) {
        synchronized (stateLock) {
            if (state.isTerminal()) {
                return;
            }
            publish(state.toBuilder()
                    .opponentScore(score)
                    .build());
        }
    }

    private void handleOpponentDead(int score) {
        synchronized (stateLock) {
            if (state.isTerminal()) {
                return;
            }
            publish(state.toBuilder()
                    .opponentScore(score)
                    .opponentDead(true)
                    .build());
        }
    }

    private void handleResult(BattleMessages.Result message) {
        synchronized (stateLock) {
            if (state.getStatus() == OnlineBattleUiState.Status.FINISHED) {
                return;
            }
            List<PlayerResult> players = new ArrayList<>();
            // 将 infrastructe 层的 BattleMessages 对象转换为 domain 层的
            // PlayerResult 和 OnlineBattleResult对象，避免 domain 层和网络协议的耦合
            for (BattleMessages.PlayerResult player : message.players()) {
                players.add(new PlayerResult(
                        player.playerId(),
                        player.name(),
                        player.score()
                ));
            }
            OnlineBattleResult result = new OnlineBattleResult(
                    message.reason(),
                    message.winnerId(),
                    players
            );
            publish(state.toBuilder()
                    .status(OnlineBattleUiState.Status.FINISHED)
                    .opponentScore(findOpponentScore(result, state.getPlayerId()))
                    .ownScore(findOwnScore(result, state.getPlayerId()))
                    .result(result)
                    .build());
            finishedEvent.postValue(new Event<>(result));
        }
    }

    private void handleConnectionFailure(String code, String message) {
        handleFailure(OnlineBattleUiState.Status.DISCONNECTED, code, message);
    }

    private void handleFailure(
            OnlineBattleUiState.Status status,
            String code,
            String message
    ) {
        synchronized (stateLock) {
            if (state.isTerminal()) {
                return;
            }
            publish(state.toBuilder()
                    .status(status)
                    .errorCode(code)
                    .errorMessage(message)
                    .build());
        }
    }
    // endregion

    // region: 辅助方法
    private int findOwnScore(OnlineBattleResult result, String playerId) {
        for (PlayerResult player : result.getPlayers()) {
            if (player.playerId().equals(playerId)) {
                return player.score();
            }
        }
        return state.getOwnScore();
    }

    private int findOpponentScore(OnlineBattleResult result, String playerId) {
        for (PlayerResult player : result.getPlayers()) {
            if (!player.playerId().equals(playerId)) {
                return player.score();
            }
        }
        return state.getOpponentScore();
    }

    private void publish(OnlineBattleUiState nextState) {
        state = nextState;
        uiState.postValue(nextState);
    }
    // endregion

    /**
     * 关联的 Activity 被永久销毁时所执行的回调
     */
    @Override
    protected void onCleared() {
        connection.close();
        super.onCleared();
    }
}
