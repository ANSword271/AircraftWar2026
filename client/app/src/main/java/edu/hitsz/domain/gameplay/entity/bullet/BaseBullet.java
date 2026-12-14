package edu.hitsz.domain.gameplay.entity.bullet;

import edu.hitsz.domain.gameplay.GameConfig;
import edu.hitsz.domain.gameplay.entity.AbstractFlyingObject;

/**
 * 子弹基类。
 */
public abstract class BaseBullet extends AbstractFlyingObject {

    private final int power;

    protected BaseBullet(int locationX, int locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY);
        this.power = power;
    }

    @Override
    public void forward() {
        super.forward();

        if (locationX <= 0 || locationX >= GameConfig.WORLD_WIDTH) {
            vanish();
        }
        if ((speedY > 0 && locationY >= GameConfig.WORLD_HEIGHT) || locationY <= 0) {
            vanish();
        }
    }

    public int getPower() {
        return power;
    }
}
