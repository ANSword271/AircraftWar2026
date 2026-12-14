package edu.hitsz.domain.gameplay.entity.prop;

import edu.hitsz.domain.gameplay.Observer;

/**
 * 冰冻道具。
 */
public class PropFreeze extends BaseProp {

    private static final int WIDTH = 35;
    private static final int HEIGHT = 35;

    public PropFreeze(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
        setSize(WIDTH, HEIGHT);
    }

    @Override
    public void activate() {
        for (Observer observer : getObservers()) {
            observer.onFreezeActivate();
        }
    }
}
