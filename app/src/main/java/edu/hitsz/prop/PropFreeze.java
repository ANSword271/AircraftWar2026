package edu.hitsz.prop;

import edu.hitsz.Observer;

/**
 * 冰冻道具。
 */
public class PropFreeze extends BaseProp {

    public PropFreeze(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        for (Observer observer : getObservers()) {
            observer.onFreezeActivate();
        }
    }
}
