package edu.hitsz.domain.gameplay;

/**
 * 游戏参数配置类。
 * Android 端继续使用原 Windows 版的 512×768 虚拟坐标，绘制时缩放到真实屏幕。
 */
public final class GameConfig {

    public static final int WORLD_WIDTH = 512;
    public static final int WORLD_HEIGHT = 768;
    public static final int FRAME_INTERVAL_MS = 40;
    public static final int DIFFICULTY_INTERVAL_FRAMES = 250;

    private GameConfig() {
    }
}
