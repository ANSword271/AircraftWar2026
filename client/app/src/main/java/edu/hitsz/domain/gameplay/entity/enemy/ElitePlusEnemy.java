package edu.hitsz.domain.gameplay.entity.enemy;

import edu.hitsz.domain.gameplay.GameConfig;
import edu.hitsz.domain.gameplay.fire.DirectFire;

import java.util.Map;

/**
 * 高级精英敌机，可发射两枚直射子弹。
 */
public class ElitePlusEnemy extends EnemyAircraft {

    public static final int WIDTH = 105;
    public static final int HEIGHT = 68;

    public ElitePlusEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        setSize(WIDTH, HEIGHT);
        this.score = 30;
        setShootNum(2);
        setBulletPower(1);
        setFireMode(new DirectFire());
        this.propProbabilities = Map.of(
                "Blood", 0.3,
                "Bullet", 0.3,
                "BulletPlus", 0.2,
                "Bomb", 0.2,
                "Freeze", 0.0
        );
    }

    @Override
    public void forward() {
        super.forward();
        if (locationY >= GameConfig.WORLD_HEIGHT) {
            vanish();
        }
    }

    @Override
    public void onBombActivate() {
        vanish();
        isBombed = true;
    }

    @Override
    public void onFreezeActivate() {
        applyFreeze(75);
    }
}
