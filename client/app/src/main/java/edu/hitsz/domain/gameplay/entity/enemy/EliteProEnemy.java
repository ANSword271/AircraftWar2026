package edu.hitsz.domain.gameplay.entity.enemy;

import edu.hitsz.domain.gameplay.GameConfig;
import edu.hitsz.domain.gameplay.fire.SpreadFire;

import java.util.Map;

/**
 * 顶级精英敌机，可发射散射子弹。
 */
public class EliteProEnemy extends EnemyAircraft {

    public static final int WIDTH = 100;
    public static final int HEIGHT = 83;

    public EliteProEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        setSize(WIDTH, HEIGHT);
        this.score = 40;
        setShootNum(3);
        setBulletPower(3);
        setFireMode(new SpreadFire());
        this.propProbabilities = Map.of(
                "Blood", 0.2,
                "Bullet", 0.3,
                "BulletPlus", 0.2,
                "Bomb", 0.2,
                "Freeze", 0.1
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
        int hp = getHp() - 10;
        if (hp <= 0) {
            vanish();
            isBombed = true;
        }
        setHp(Math.max(hp, 0));
    }

    @Override
    public void onFreezeActivate() {
        applyFreeze(125);
    }
}
