package edu.hitsz.domain.gameplay.entity.enemy;

import edu.hitsz.domain.gameplay.GameConfig;
import edu.hitsz.domain.gameplay.entity.bullet.BaseBullet;

import java.util.Collections;
import java.util.List;

/**
 * 普通敌机。
 */
public class MobEnemy extends EnemyAircraft {

    public static final int WIDTH = 75;
    public static final int HEIGHT = 50;

    public MobEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        setSize(WIDTH, HEIGHT);
        this.score = 10;
        setShootNum(0);
        setBulletPower(0);
        this.propProbabilities = Collections.emptyMap();
    }

    @Override
    public void forward() {
        super.forward();
        if (locationY >= GameConfig.WORLD_HEIGHT) {
            vanish();
        }
    }

    @Override
    public List<BaseBullet> shoot() {
        return Collections.emptyList();
    }

    @Override
    public void onBombActivate() {
        vanish();
        isBombed = true;
    }

    @Override
    public void onFreezeActivate() {
        applyFreeze(125);
    }
}
