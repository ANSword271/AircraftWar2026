package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;

/**
 * 散射火力道具。
 */
public class PropBullet extends BaseProp {

    public PropBullet(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        HeroAircraft.getSingleton().activateSpreadFire();
    }
}
