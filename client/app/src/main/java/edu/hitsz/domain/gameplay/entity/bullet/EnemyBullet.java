package edu.hitsz.domain.gameplay.entity.bullet;

import edu.hitsz.domain.gameplay.Observer;
import edu.hitsz.domain.gameplay.entity.prop.BaseProp;

/**
 * 敌机子弹。
 */
public class EnemyBullet extends BaseBullet implements Observer {

    private static final int WIDTH = 10;
    private static final int HEIGHT = 18;

    public EnemyBullet(int locationX, int locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY, power);
        setSize(WIDTH, HEIGHT);
        BaseProp.registerObserver(this);
    }

    @Override
    public void vanish() {
        super.vanish();
        BaseProp.removeObserver(this);
    }

    @Override
    public void onBombActivate() {
        vanish();
    }

    @Override
    public void onFreezeActivate() {
        applyFreeze(125);
    }
}
