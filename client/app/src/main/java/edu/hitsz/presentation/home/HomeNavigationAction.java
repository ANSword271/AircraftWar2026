package edu.hitsz.presentation.home;

import edu.hitsz.application.game.GameDifficulty;

/**
 * 主页产生的导航动作。
 */
public final class HomeNavigationAction {

    public enum Target {
        START_GAME,
        OPEN_ONLINE_LOBBY
    }

    private final Target target;
    private final GameDifficulty difficulty;

    private HomeNavigationAction(Target target, GameDifficulty difficulty) {
        this.target = target;
        this.difficulty = difficulty;
    }

    public static HomeNavigationAction startGame(GameDifficulty difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException("游戏难度不能为空");
        }
        return new HomeNavigationAction(Target.START_GAME, difficulty);
    }

    public static HomeNavigationAction openOnlineLobby() {
        return new HomeNavigationAction(Target.OPEN_ONLINE_LOBBY, null);
    }

    public Target getTarget() {
        return target;
    }

    public GameDifficulty getDifficulty() {
        return difficulty;
    }
}