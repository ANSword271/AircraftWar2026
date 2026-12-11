package edu.hitsz.application.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * 难度名称解析测试。
 */
public class GameDifficultyTest {

    @Test
    public void fromName_parsesAllSupportedDifficulties() {
        assertEquals(GameDifficulty.EASY, GameDifficulty.fromName("EASY"));
        assertEquals(GameDifficulty.NORMAL, GameDifficulty.fromName("NORMAL"));
        assertEquals(GameDifficulty.HARD, GameDifficulty.fromName("HARD"));
    }

    @Test
    public void fromName_returnsNullForMissingOrInvalidValue() {
        assertNull(GameDifficulty.fromName(null));
        assertNull(GameDifficulty.fromName(""));
        assertNull(GameDifficulty.fromName("EXPERT"));
    }
}