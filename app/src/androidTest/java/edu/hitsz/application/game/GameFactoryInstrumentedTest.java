package edu.hitsz.application.game;

import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;

import edu.hitsz.application.ImageManager;

/**
 * 验证难度与具体游戏模型的工厂映射。
 */
@RunWith(AndroidJUnit4.class)
public class GameFactoryInstrumentedTest {

    @BeforeClass
    public static void initializeImages() {
        ImageManager.initialize(
                InstrumentationRegistry.getInstrumentation().getTargetContext()
        );
    }

    @Test
    public void create_mapsEasyDifficulty() {
        assertTrue(GameFactory.create(GameDifficulty.EASY) instanceof EasyGame);
    }

    @Test
    public void create_mapsNormalDifficulty() {
        assertTrue(GameFactory.create(GameDifficulty.NORMAL) instanceof NormalGame);
    }

    @Test
    public void create_mapsHardDifficulty() {
        assertTrue(GameFactory.create(GameDifficulty.HARD) instanceof HardGame);
    }
}