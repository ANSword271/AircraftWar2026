package edu.hitsz.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.util.EnumMap;
import java.util.Map;

import edu.hitsz.R;

/**
 * Android 图片资源管理器。
 *
 * 所有图片均从 res/drawable 读取，通过 ImageType 枚举统一访问。
 */
public final class ImageManager {

    private static volatile ImageManager instance;

    private final Map<ImageType, Bitmap> images = new EnumMap<>(ImageType.class);

    private ImageManager(Context context) {
        Context appContext = context.getApplicationContext();

        BitmapFactory.Options options = new BitmapFactory.Options();
        // 保持图片原始像素尺寸，使后续游戏坐标和碰撞范围与 Windows 版一致。
        options.inScaled = false;

        load(appContext, ImageType.EASY_BACKGROUND, R.drawable.bg, options);
        load(appContext, ImageType.NORMAL_BACKGROUND, R.drawable.bg2, options);
        load(appContext, ImageType.HARD_BACKGROUND, R.drawable.bg3, options);
        load(appContext, ImageType.HERO, R.drawable.hero, options);
        load(appContext, ImageType.MOB_ENEMY, R.drawable.mob, options);
        load(appContext, ImageType.ELITE_ENEMY, R.drawable.elite, options);
        load(appContext, ImageType.ELITE_PLUS_ENEMY, R.drawable.elite_plus, options);
        load(appContext, ImageType.ELITE_PRO_ENEMY, R.drawable.elite_pro, options);
        load(appContext, ImageType.BOSS_ENEMY, R.drawable.boss, options);
        load(appContext, ImageType.HERO_BULLET, R.drawable.bullet_hero, options);
        load(appContext, ImageType.ENEMY_BULLET, R.drawable.bullet_enemy, options);
        load(appContext, ImageType.PROP_BLOOD, R.drawable.prop_blood, options);
        load(appContext, ImageType.PROP_BULLET, R.drawable.prop_bullet, options);
        load(appContext, ImageType.PROP_BULLET_PLUS, R.drawable.prop_bullet_plus, options);
        load(appContext, ImageType.PROP_BOMB, R.drawable.prop_bomb, options);
        load(appContext, ImageType.PROP_FREEZE, R.drawable.prop_freeze, options);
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

    private void load(
            Context context,
            ImageType imageType,
            int resourceId,
            BitmapFactory.Options options
    ) {
        Bitmap bitmap = BitmapFactory.decodeResource(context.getResources(), resourceId, options);
        if (bitmap == null) {
            throw new IllegalStateException("图片资源解码失败: " + imageType);
        }
        images.put(imageType, bitmap);
    }

    /**
     * 按枚举获取图片。
     */
    public Bitmap get(ImageType imageType) {
        if (imageType == null) {
            throw new IllegalArgumentException("图片类型不能为空");
        }
        Bitmap bitmap = images.get(imageType);
        if (bitmap == null) {
            throw new IllegalArgumentException("图片未加载: " + imageType);
        }
        return bitmap;
    }

    public int getLoadedImageCount() {
        return images.size();
    }
}
