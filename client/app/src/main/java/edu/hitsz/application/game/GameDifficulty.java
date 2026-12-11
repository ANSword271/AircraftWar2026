package edu.hitsz.application.game;

/**
 * 单人模式难度。
 */
public enum GameDifficulty {
    EASY,
    NORMAL,
    HARD;

    /**
     * 根据 Intent 中保存的名称解析难度，非法名称返回 null。
     */
    public static GameDifficulty fromName(String name) {
        if (name == null) {
            return null;
        }
        try {
            return GameDifficulty.valueOf(name);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}