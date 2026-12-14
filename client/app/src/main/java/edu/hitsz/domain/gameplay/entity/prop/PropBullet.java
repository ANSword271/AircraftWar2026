package edu.hitsz.domain.gameplay.entity.prop;

import edu.hitsz.domain.gameplay.entity.HeroAircraft;

/**
 * 散射火力道具。
 */
public class PropBullet extends BaseProp {

    private static final int WIDTH = 35;
    private static final int HEIGHT = 33;

    public PropBullet(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
        setSize(WIDTH, HEIGHT);
    }

    @Override
    public void activate() {
        HeroAircraft.getSingleton().activateSpreadFire();
    }
}
