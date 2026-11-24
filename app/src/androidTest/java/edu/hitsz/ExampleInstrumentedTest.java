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

import edu.hitsz.application.ImageManager;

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
        assertBitmap(imageManager.getEasyBackgroundImage(), 512, 768);
        assertBitmap(imageManager.getNormalBackgroundImage(), 512, 768);
        assertBitmap(imageManager.getHardBackgroundImage(), 512, 768);
        assertBitmap(imageManager.getHeroImage(), 100, 83);
        assertBitmap(imageManager.getMobEnemyImage(), 75, 50);
        assertBitmap(imageManager.getEliteEnemyImage(), 105, 68);
        assertBitmap(imageManager.getElitePlusEnemyImage(), 105, 68);
        assertBitmap(imageManager.getEliteProEnemyImage(), 100, 83);
        assertBitmap(imageManager.getBossEnemyImage(), 300, 200);
        assertBitmap(imageManager.getHeroBulletImage(), 10, 25);
        assertBitmap(imageManager.getEnemyBulletImage(), 10, 18);
        assertBitmap(imageManager.getPropBloodImage(), 33, 30);
        assertBitmap(imageManager.getPropBulletImage(), 35, 33);
        assertBitmap(imageManager.getPropBulletPlusImage(), 34, 34);
        assertBitmap(imageManager.getPropBombImage(), 34, 34);
        assertBitmap(imageManager.getPropFreezeImage(), 35, 35);
    }

    private void assertBitmap(Bitmap bitmap, int expectedWidth, int expectedHeight) {
        assertNotNull(bitmap);
        assertFalse(bitmap.isRecycled());
        assertEquals(expectedWidth, bitmap.getWidth());
        assertEquals(expectedHeight, bitmap.getHeight());
    }
}
