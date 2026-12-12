package edu.hitsz.presentation.online;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import edu.hitsz.network.BattleMessages;

/**
 * 一次联机对战的不可变结算结果。
 */
public final class OnlineBattleResult {

    public enum Outcome {
        WIN,
        LOSE,
        DRAW
    }

    private final String reason;
    private final String winnerId;
    private final List<BattleMessages.PlayerResult> players;

    public OnlineBattleResult(BattleMessages.Result message) {
        if (message == null || message.reason() == null || message.winnerId() == null) {
            throw new IllegalArgumentException("结算消息不完整");
        }
        this.reason = message.reason();
        this.winnerId = message.winnerId();
        this.players = Collections.unmodifiableList(new ArrayList<>(message.players()));
    }

    public String getReason() {
        return reason;
    }

    public String getWinnerId() {
        return winnerId;
    }

    public List<BattleMessages.PlayerResult> getPlayers() {
        return players;
    }

    public Outcome outcomeFor(String playerId) {
        if (winnerId.isEmpty()) {
            return Outcome.DRAW;
        }
        return winnerId.equals(playerId) ? Outcome.WIN : Outcome.LOSE;
    }
}
