package edu.hitsz.presentation.online;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.domain.online.OnlineBattleResult;

/**
 * 双人联机中使用的不可变 UI 状态。
 */
public final class OnlineBattleUiState {

    public enum Status {
        IDLE,
        CONNECTING,
        WAITING,
        COUNTDOWN,
        PLAYING,
        LOCAL_DEAD,
        FINISHED,
        ERROR,
        DISCONNECTED
    }

    private final Status status;
    private final String serverHost;
    private final int serverPort;
    private final String playerName;
    private final GameDifficulty difficulty;
    private final String matchId;
    private final String playerId;
    private final String opponentName;
    private final int startsInMs;
    private final int ownScore;
    private final int opponentScore;
    private final boolean opponentDead;
    private final String errorCode;
    private final String errorMessage;
    private final OnlineBattleResult result;

    // 使用 Builder 创建对象，一方面使数量较多的参数语义明晰，
    // 另一方面辅助实现 OnlineBattleUiState 对象的不可变特性
    private OnlineBattleUiState(Builder builder) {
        status = builder.status;
        serverHost = builder.serverHost;
        serverPort = builder.serverPort;
        playerName = builder.playerName;
        difficulty = builder.difficulty;
        matchId = builder.matchId;
        playerId = builder.playerId;
        opponentName = builder.opponentName;
        startsInMs = builder.startsInMs;
        ownScore = builder.ownScore;
        opponentScore = builder.opponentScore;
        opponentDead = builder.opponentDead;
        errorCode = builder.errorCode;
        errorMessage = builder.errorMessage;
        result = builder.result;
    }

    public static OnlineBattleUiState idle() {
        return builder(Status.IDLE).build();
    }

    public static OnlineBattleUiState connecting(
            String serverHost,
            int serverPort,
            String playerName,
            GameDifficulty difficulty
    ) {
        return builder(Status.CONNECTING)
                .serverHost(serverHost)
                .serverPort(serverPort)
                .playerName(playerName)
                .difficulty(difficulty)
                .build();
    }

    // region: getter
    public Status getStatus() {
        return status;
    }

    public String getServerHost() {
        return serverHost;
    }

    public int getServerPort() {
        return serverPort;
    }

    public String getPlayerName() {
        return playerName;
    }

    public GameDifficulty getDifficulty() {
        return difficulty;
    }

    public String getMatchId() {
        return matchId;
    }

    public String getPlayerId() {
        return playerId;
    }

    public String getOpponentName() {
        return opponentName;
    }

    public int getStartsInMs() {
        return startsInMs;
    }

    public int getOwnScore() {
        return ownScore;
    }

    public int getOpponentScore() {
        return opponentScore;
    }

    public boolean isOpponentDead() {
        return opponentDead;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public OnlineBattleResult getResult() {
        return result;
    }

    public boolean isTerminal() {
        return status == Status.FINISHED
                || status == Status.ERROR
                || status == Status.DISCONNECTED;
    }
    // endregion

    Builder toBuilder() {
        return new Builder(status)
                .serverHost(serverHost)
                .serverPort(serverPort)
                .playerName(playerName)
                .difficulty(difficulty)
                .matchId(matchId)
                .playerId(playerId)
                .opponentName(opponentName)
                .startsInMs(startsInMs)
                .ownScore(ownScore)
                .opponentScore(opponentScore)
                .opponentDead(opponentDead)
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .result(result);
    }

    private static Builder builder(Status status) {
        return new Builder(status);
    }

    static final class Builder {

        private Status status;
        private String serverHost;
        private int serverPort;
        private String playerName;
        private GameDifficulty difficulty;
        private String matchId;
        private String playerId;
        private String opponentName;
        private int startsInMs;
        private int ownScore;
        private int opponentScore;
        private boolean opponentDead;
        private String errorCode;
        private String errorMessage;
        private OnlineBattleResult result;

        private Builder(Status status) {
            this.status = status;
        }

        // region: 参数配置方法
        Builder status(Status value) {
            status = value;
            return this;
        }

        Builder serverHost(String value) {
            serverHost = value;
            return this;
        }

        Builder serverPort(int value) {
            serverPort = value;
            return this;
        }

        Builder playerName(String value) {
            playerName = value;
            return this;
        }

        Builder difficulty(GameDifficulty value) {
            difficulty = value;
            return this;
        }

        Builder matchId(String value) {
            matchId = value;
            return this;
        }

        Builder playerId(String value) {
            playerId = value;
            return this;
        }

        Builder opponentName(String value) {
            opponentName = value;
            return this;
        }

        Builder startsInMs(int value) {
            startsInMs = value;
            return this;
        }

        Builder ownScore(int value) {
            ownScore = value;
            return this;
        }

        Builder opponentScore(int value) {
            opponentScore = value;
            return this;
        }

        Builder opponentDead(boolean value) {
            opponentDead = value;
            return this;
        }

        Builder errorCode(String value) {
            errorCode = value;
            return this;
        }

        Builder errorMessage(String value) {
            errorMessage = value;
            return this;
        }

        Builder result(OnlineBattleResult value) {
            result = value;
            return this;
        }
        // endregion

        OnlineBattleUiState build() {
            return new OnlineBattleUiState(this);
        }
    }
}
