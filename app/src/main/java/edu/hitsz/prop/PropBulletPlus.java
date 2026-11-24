package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;

/**
 * 环形火力道具。
 */
public class PropBulletPlus extends BaseProp {

    public PropBulletPlus(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        HeroAircraft.getSingleton().activateCircularFire();
    }
}
