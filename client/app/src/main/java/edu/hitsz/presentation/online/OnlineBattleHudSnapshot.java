package edu.hitsz.presentation.online;

/**
 * 从主线程状态发布给游戏绘制线程的不可变 HUD 快照。
 */
final class OnlineBattleHudSnapshot {

    static final OnlineBattleHudSnapshot EMPTY =
            new OnlineBattleHudSnapshot(0, "对手", 0, false);

    final int ownScore;
    final String opponentName;
    final int opponentScore;
    final boolean opponentDead;

    private OnlineBattleHudSnapshot(
            int ownScore,
            String opponentName,
            int opponentScore,
            boolean opponentDead
    ) {
        this.ownScore = ownScore;
        this.opponentName = opponentName;
        this.opponentScore = opponentScore;
        this.opponentDead = opponentDead;
    }

    static OnlineBattleHudSnapshot from(OnlineBattleUiState state) {
        String opponentName = state.getOpponentName();
        if (opponentName == null || opponentName.isBlank()) {
            opponentName = "对手";
        }
        return new OnlineBattleHudSnapshot(
                state.getOwnScore(),
                opponentName,
                state.getOpponentScore(),
                state.isOpponentDead()
        );
    }
}
