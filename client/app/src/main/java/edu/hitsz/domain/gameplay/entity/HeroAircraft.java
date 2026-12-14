package edu.hitsz.domain.gameplay.entity;

import edu.hitsz.domain.gameplay.GameConfig;
import edu.hitsz.domain.gameplay.fire.CircularFire;
import edu.hitsz.domain.gameplay.fire.DirectFire;
import edu.hitsz.domain.gameplay.fire.SpreadFire;

/**
 * 英雄飞机，由玩家触摸控制。
 *
 * 当前与原项目保持一致，使用单例。双人对战实验时再改为每个玩家一个实例。
 */
public class HeroAircraft extends AbstractAircraft {

    private static final int DEFAULT_SHOOT_NUM = 1;
    private static final int DEFAULT_BULLET_POWER = 10;
    private static final int POWER_UP_DURATION_FRAMES = 75;
    private static final int DEFAULT_HP = 100;
    private static final int WIDTH = 100;
    private static final int HEIGHT = 83;

    private static volatile HeroAircraft singleton;

    private int powerUpFramesRemaining = 0;

    private HeroAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        setSize(WIDTH, HEIGHT);
        setShootNum(DEFAULT_SHOOT_NUM);
        setBulletPower(DEFAULT_BULLET_POWER);
        setBulletDirection(-1);
        setFireMode(new DirectFire());
    }

    /**
     * 获取唯一英雄机实例。
     */
    public static HeroAircraft getSingleton() {
        if (singleton == null) {
            synchronized (HeroAircraft.class) {
                if (singleton == null) {
                    int heroX = GameConfig.WORLD_WIDTH / 2;
                    int heroY = GameConfig.WORLD_HEIGHT - HEIGHT;
                    singleton = new HeroAircraft(heroX, heroY, 0, 0, DEFAULT_HP);
                }
            }
        }
        return singleton;
    }

    /**
     * 重置英雄机状态，用于开始新一轮游戏。
     */
    public void resetForNewGame() {
        setHp(getMaxHp());
        isValid = true;
        freezeFrames = 0;
        powerUpFramesRemaining = 0;
        setShootNum(DEFAULT_SHOOT_NUM);
        setBulletPower(DEFAULT_BULLET_POWER);
        setBulletDirection(-1);
        setFireMode(new DirectFire());
        int heroX = GameConfig.WORLD_WIDTH / 2;
        int heroY = GameConfig.WORLD_HEIGHT - getHeight();
        setLocation(heroX, heroY);
    }

    @Override
    public void forward() {
        // 英雄机由触摸目标位置驱动，不通过 forward 移动。
    }

    /**
     * 将英雄机移动到指定位置，并限制在屏幕范围内。
     */
    public void moveTo(int targetX, int targetY) {
        int halfWidth = getWidth() / 2;
        int halfHeight = getHeight() / 2;
        int clampedX = Math.max(halfWidth, Math.min(targetX, GameConfig.WORLD_WIDTH - halfWidth));
        int clampedY = Math.max(halfHeight, Math.min(targetY, GameConfig.WORLD_HEIGHT - halfHeight));
        setLocation(clampedX, clampedY);
    }

    /**
     * 每帧更新限时火力状态。
     */
    public void updateStatus() {
        if (powerUpFramesRemaining <= 0) {
            return;
        }

        powerUpFramesRemaining--;
        if (powerUpFramesRemaining == 0) {
            setShootNum(DEFAULT_SHOOT_NUM);
            setFireMode(new DirectFire());
        }
    }

    public void activateSpreadFire() {
        setShootNum(3);
        setFireMode(new SpreadFire());
        powerUpFramesRemaining = POWER_UP_DURATION_FRAMES;
    }

    public void activateCircularFire() {
        setShootNum(20);
        setFireMode(new CircularFire());
        powerUpFramesRemaining = POWER_UP_DURATION_FRAMES;
    }

    /**
     * 回血，且不超过最大生命值。
     */
    public void increaseHp(int increase) {
        setHp(Math.min(getMaxHp(), getHp() + increase));
    }
}
