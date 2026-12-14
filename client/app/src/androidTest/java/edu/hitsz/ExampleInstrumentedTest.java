package edu.hitsz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import android.content.Context;
import android.graphics.Bitmap;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import edu.hitsz.infrastructure.graphics.ImageType;
import edu.hitsz.infrastructure.graphics.ImageManager;

/**
 * 设备端 Instrumented 测试。
 */
@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void useAppContext() {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("edu.hitsz", appContext.getPackageName());
    }

    @Test
    public void imageManagerLoadsAllGameImages() {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();

        ImageManager.initialize(appContext);
        ImageManager imageManager = ImageManager.getInstance();

        assertEquals(16, imageManager.getLoadedImageCount());
        assertBitmap(imageManager.get(ImageType.EASY_BACKGROUND), 512, 768);
        assertBitmap(imageManager.get(ImageType.NORMAL_BACKGROUND), 512, 768);
        assertBitmap(imageManager.get(ImageType.HARD_BACKGROUND), 512, 768);
        assertBitmap(imageManager.get(ImageType.HERO), 100, 83);
        assertBitmap(imageManager.get(ImageType.MOB_ENEMY), 75, 50);
        assertBitmap(imageManager.get(ImageType.ELITE_ENEMY), 105, 68);
        assertBitmap(imageManager.get(ImageType.ELITE_PLUS_ENEMY), 105, 68);
        assertBitmap(imageManager.get(ImageType.ELITE_PRO_ENEMY), 100, 83);
        assertBitmap(imageManager.get(ImageType.BOSS_ENEMY), 300, 200);
        assertBitmap(imageManager.get(ImageType.HERO_BULLET), 10, 25);
        assertBitmap(imageManager.get(ImageType.ENEMY_BULLET), 10, 18);
        assertBitmap(imageManager.get(ImageType.PROP_BLOOD), 33, 30);
        assertBitmap(imageManager.get(ImageType.PROP_BULLET), 35, 33);
        assertBitmap(imageManager.get(ImageType.PROP_BULLET_PLUS), 34, 34);
        assertBitmap(imageManager.get(ImageType.PROP_BOMB), 34, 34);
        assertBitmap(imageManager.get(ImageType.PROP_FREEZE), 35, 35);
    }

    private void assertBitmap(Bitmap bitmap, int expectedWidth, int expectedHeight) {
        assertNotNull(bitmap);
        assertFalse(bitmap.isRecycled());
        assertEquals(expectedWidth, bitmap.getWidth());
        assertEquals(expectedHeight, bitmap.getHeight());
    }
}
