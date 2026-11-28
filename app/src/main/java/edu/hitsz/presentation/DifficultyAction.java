package edu.hitsz.presentation;

import edu.hitsz.application.game.GameDifficulty;

/**
 * 难度选择页产生的导航动作。
 */
public final class DifficultyAction {

    public enum Target {
        START_GAME,
        OPEN_ONLINE_LOBBY
    }

    private final Target target;
    private final GameDifficulty difficulty;

    private DifficultyAction(Target target, GameDifficulty difficulty) {
        this.target = target;
        this.difficulty = difficulty;
    }

    public static DifficultyAction startGame(GameDifficulty difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException("游戏难度不能为空");
        }
        return new DifficultyAction(Target.START_GAME, difficulty);
    }

    public static DifficultyAction openOnlineLobby() {
        return new DifficultyAction(Target.OPEN_ONLINE_LOBBY, null);
    }

    public Target getTarget() {
        return target;
    }

    public GameDifficulty getDifficulty() {
        return difficulty;
    }
}