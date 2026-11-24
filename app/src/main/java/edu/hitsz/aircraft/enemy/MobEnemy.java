package edu.hitsz.aircraft.enemy;

import edu.hitsz.application.GameConfig;
import edu.hitsz.bullet.BaseBullet;

import java.util.Collections;
import java.util.List;

/**
 * 普通敌机。
 */
public class MobEnemy extends EnemyAircraft {

    public MobEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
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
