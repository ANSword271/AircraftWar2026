package edu.hitsz.application.game;

/**
 * 根据所选难度创建对应的游戏模型。
 * Activity 无需依赖具体游戏子类，便于后续调整难度配置。
 */
public final class GameFactory {

    private GameFactory() {
    }

    public static Game create(GameDifficulty difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException("游戏难度不能为空");
        }

        switch (difficulty) {
            case EASY:
                return new EasyGame();
            case NORMAL:
                return new NormalGame();
            case HARD:
                return new HardGame();
            default:
                throw new IllegalArgumentException("未支持的难度: " + difficulty);
        }
    }
}