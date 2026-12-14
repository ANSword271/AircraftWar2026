package edu.hitsz.domain.gameplay.entity.prop;

import edu.hitsz.domain.gameplay.entity.HeroAircraft;

/**
 * 回血道具。
 */
public class PropBlood extends BaseProp {

    private static final int INCREASE_HP = 30;
    private static final int WIDTH = 33;
    private static final int HEIGHT = 30;

    public PropBlood(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
        setSize(WIDTH, HEIGHT);
    }

    @Override
    public void activate() {
        HeroAircraft.getSingleton().increaseHp(INCREASE_HP);
    }
}
