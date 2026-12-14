package edu.hitsz;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.AssetFileDescriptor;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;

import edu.hitsz.infrastructure.audio.GameAudioManager;

/**
 * 音频资源与音频管理器基础测试。
 */
@RunWith(AndroidJUnit4.class)
public class GameAudioInstrumentedTest {

    @Test
    public void audioResources_arePackagedAndReadable() throws IOException {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        int[] resourceIds = {
                R.raw.bgm,
                R.raw.bgm_boss,
                R.raw.bullet_hit,
                R.raw.bomb_explosion,
                R.raw.get_supply,
                R.raw.game_over
        };

        for (int resourceId : resourceIds) {
            try (AssetFileDescriptor descriptor =
                         context.getResources().openRawResourceFd(resourceId)) {
                assertNotNull(descriptor);
                assertTrue(descriptor.getLength() > 0);
            }
        }
    }

    @Test
    public void audioManager_reusesSingletonAndPersistsToggle() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        GameAudioManager first = GameAudioManager.acquire(context);
        GameAudioManager second = GameAudioManager.acquire(context);
        assertSame(first, second);

        boolean originalEnabled = first.isAudioEnabled();
        first.setAudioEnabled(false);
        assertFalse(second.isAudioEnabled());
        first.setAudioEnabled(originalEnabled);

        second.release();
        first.release();
    }
}