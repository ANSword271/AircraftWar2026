package edu.hitsz.domain.gameplay.entity.prop;

import edu.hitsz.domain.gameplay.entity.HeroAircraft;

/**
 * 环形火力道具。
 */
public class PropBulletPlus extends BaseProp {

    private static final int WIDTH = 34;
    private static final int HEIGHT = 34;

    public PropBulletPlus(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
        setSize(WIDTH, HEIGHT);
    }

    @Override
    public void activate() {
        HeroAircraft.getSingleton().activateCircularFire();
    }
}
