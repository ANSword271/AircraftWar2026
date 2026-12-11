package edu.hitsz.prop;

import edu.hitsz.Observer;

/**
 * 炸弹道具，使普通敌机和敌机子弹消失。
 */
public class PropBomb extends BaseProp {

    public PropBomb(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        for (Observer observer : getObservers()) {
            observer.onBombActivate();
        }
    }
}
