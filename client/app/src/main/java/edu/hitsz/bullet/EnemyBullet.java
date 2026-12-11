package edu.hitsz.bullet;

import edu.hitsz.Observer;
import edu.hitsz.prop.BaseProp;

/**
 * 敌机子弹。
 */
public class EnemyBullet extends BaseBullet implements Observer {

    public EnemyBullet(int locationX, int locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY, power);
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
