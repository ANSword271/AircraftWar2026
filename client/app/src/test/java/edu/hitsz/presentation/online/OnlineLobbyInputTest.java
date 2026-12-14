package edu.hitsz.presentation.online;

import org.junit.Test;

import edu.hitsz.application.game.GameDifficulty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

/**
 * 联网大厅输入校验测试。
 */
public class OnlineLobbyInputTest {

    @Test
    public void parse_normalizesAndReturnsValidInput() {
        OnlineLobbyInput input = OnlineLobbyInput.parse(
                "  玩家甲  ",
                " 10.0.2.2 ",
                " 8888 ",
                GameDifficulty.HARD
        );

        assertEquals("玩家甲", input.getPlayerName());
        assertEquals("10.0.2.2", input.getServerHost());
        assertEquals(8888, input.getServerPort());
        assertEquals(GameDifficulty.HARD, input.getDifficulty());
    }

    @Test
    public void parse_rejectsInvalidNameHostAndPort() {
        assertThrows(
                IllegalArgumentException.class,
                () -> OnlineLobbyInput.parse(" ", "10.0.2.2", "8888", GameDifficulty.EASY)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> OnlineLobbyInput.parse(
                        "12345678901234567",
                        "10.0.2.2",
                        "8888",
                        GameDifficulty.EASY
                )
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> OnlineLobbyInput.parse("玩家", "", "8888", GameDifficulty.EASY)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> OnlineLobbyInput.parse("玩家", "10.0.2.2", "0", GameDifficulty.EASY)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> OnlineLobbyInput.parse("玩家", "10.0.2.2", "abc", GameDifficulty.EASY)
        );
    }
}
