package edu.hitsz.domain.online;

import java.util.List;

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
    private final List<PlayerResult> players;

    public OnlineBattleResult(
            String reason,
            String winnerId,
            List<PlayerResult> players
    ) {
        if (reason == null || winnerId == null || players == null) {
            throw new IllegalArgumentException("结算结果不完整");
        }
        this.reason = reason;
        this.winnerId = winnerId;
        this.players = List.copyOf(players);
    }

    public String getReason() {
        return reason;
    }

    public String getWinnerId() {
        return winnerId;
    }

    public List<PlayerResult> getPlayers() {
        return players;
    }

    public Outcome outcomeFor(String playerId) {
        if (winnerId.isEmpty()) {
            return Outcome.DRAW;
        }
        return winnerId.equals(playerId) ? Outcome.WIN : Outcome.LOSE;
    }
}
