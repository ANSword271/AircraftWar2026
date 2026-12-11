package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;

/**
 * 回血道具。
 */
public class PropBlood extends BaseProp {

    private static final int INCREASE_HP = 30;

    public PropBlood(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        HeroAircraft.getSingleton().increaseHp(INCREASE_HP);
    }
}
