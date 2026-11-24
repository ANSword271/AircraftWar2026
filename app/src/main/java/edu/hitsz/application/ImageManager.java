package edu.hitsz.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;

/**
 * Android 图片资源管理器。
 *
 * 所有图片均从 res/drawable 读取，并缓存为 Bitmap，避免每帧重复解码。
 */
public final class ImageManager {

    private static volatile ImageManager instance;

    private final Map<String, Bitmap> classNameImageMap = new HashMap<>();
    private final Map<String, Bitmap> namedImageMap = new HashMap<>();

    private final Bitmap easyBackgroundImage;
    private final Bitmap normalBackgroundImage;
    private final Bitmap hardBackgroundImage;
    private final Bitmap heroImage;
    private final Bitmap mobEnemyImage;
    private final Bitmap eliteEnemyImage;
    private final Bitmap elitePlusEnemyImage;
    private final Bitmap eliteProEnemyImage;
    private final Bitmap bossEnemyImage;
    private final Bitmap heroBulletImage;
    private final Bitmap enemyBulletImage;
    private final Bitmap propBloodImage;
    private final Bitmap propBulletImage;
    private final Bitmap propBulletPlusImage;
    private final Bitmap propBombImage;
    private final Bitmap propFreezeImage;

    private ImageManager(Context context) {
        Context appContext = context.getApplicationContext();

        BitmapFactory.Options options = new BitmapFactory.Options();
        // 保持图片原始像素尺寸，使游戏中的坐标和碰撞范围与 Windows 版一致。
        options.inScaled = false;

        easyBackgroundImage = loadBitmap(appContext, R.drawable.bg, "bg", options);
        normalBackgroundImage = loadBitmap(appContext, R.drawable.bg2, "bg2", options);
        hardBackgroundImage = loadBitmap(appContext, R.drawable.bg3, "bg3", options);

        namedImageMap.put("EasyBackground", easyBackgroundImage);
        namedImageMap.put("NormalBackground", normalBackgroundImage);
        namedImageMap.put("HardBackground", hardBackgroundImage);

        heroImage = loadBitmap(appContext, R.drawable.hero, "hero", options);
        mobEnemyImage = loadBitmap(appContext, R.drawable.mob, "mob", options);
        eliteEnemyImage = loadBitmap(appContext, R.drawable.elite, "elite", options);
        elitePlusEnemyImage = loadBitmap(appContext, R.drawable.elite_plus, "elite_plus", options);
        eliteProEnemyImage = loadBitmap(appContext, R.drawable.elite_pro, "elite_pro", options);
        bossEnemyImage = loadBitmap(appContext, R.drawable.boss, "boss", options);

        heroBulletImage = loadBitmap(appContext, R.drawable.bullet_hero, "bullet_hero", options);
        enemyBulletImage = loadBitmap(appContext, R.drawable.bullet_enemy, "bullet_enemy", options);

        propBloodImage = loadBitmap(appContext, R.drawable.prop_blood, "prop_blood", options);
        propBulletImage = loadBitmap(appContext, R.drawable.prop_bullet, "prop_bullet", options);
        propBulletPlusImage = loadBitmap(
                appContext,
                R.drawable.prop_bullet_plus,
                "prop_bullet_plus",
                options
        );
        propBombImage = loadBitmap(appContext, R.drawable.prop_bomb, "prop_bomb", options);
        propFreezeImage = loadBitmap(appContext, R.drawable.prop_freeze, "prop_freeze", options);

        registerImage("HeroAircraft", heroImage);
        registerImage("MobEnemy", mobEnemyImage);
        registerImage("EliteEnemy", eliteEnemyImage);
        registerImage("ElitePlusEnemy", elitePlusEnemyImage);
        registerImage("EliteProEnemy", eliteProEnemyImage);
        registerImage("BossEnemy", bossEnemyImage);
        registerImage("HeroBullet", heroBulletImage);
        registerImage("EnemyBullet", enemyBulletImage);
        registerImage("PropBlood", propBloodImage);
        registerImage("PropBullet", propBulletImage);
        registerImage("PropBulletPlus", propBulletPlusImage);
        registerImage("PropBomb", propBombImage);
        registerImage("PropFreeze", propFreezeImage);
    }

    /**
     * 初始化全局图片管理器。
     */
    public static void initialize(Context context) {
        if (instance == null) {
            synchronized (ImageManager.class) {
                if (instance == null) {
                    instance = new ImageManager(context);
                }
            }
        }
    }

    /**
     * 获取全局图片管理器。
     */
    public static ImageManager getInstance() {
        ImageManager manager = instance;
        if (manager == null) {
            throw new IllegalStateException("ImageManager 尚未初始化，请先调用 initialize(Context)");
        }
        return manager;
    }

    public static boolean isInitialized() {
        return instance != null;
    }

    private static Bitmap loadBitmap(
            Context context,
            int resourceId,
            String resourceName,
            BitmapFactory.Options options
    ) {
        Bitmap bitmap = BitmapFactory.decodeResource(context.getResources(), resourceId, options);
        if (bitmap == null) {
            throw new IllegalStateException("图片资源解码失败: " + resourceName);
        }
        return bitmap;
    }

    private void registerImage(String className, Bitmap bitmap) {
        classNameImageMap.put(className, bitmap);
        namedImageMap.put(className, bitmap);
    }

    /**
     * 按运行时类名获取图片。
     */
    public Bitmap get(String className) {
        return classNameImageMap.get(className);
    }

    /**
     * 按游戏对象类型获取图片。
     */
    public Bitmap get(Object object) {
        if (object == null) {
            return null;
        }
        return get(object.getClass().getSimpleName());
    }

    public int getLoadedImageCount() {
        return namedImageMap.size();
    }
}

