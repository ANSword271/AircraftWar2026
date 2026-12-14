package edu.hitsz.domain.gameplay.entity.prop;

import edu.hitsz.domain.gameplay.Observer;

/**
 * 炸弹道具，使普通敌机和敌机子弹消失。
 */
public class PropBomb extends BaseProp {

    private static final int WIDTH = 34;
    private static final int HEIGHT = 34;

    public PropBomb(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
        setSize(WIDTH, HEIGHT);
    }

    @Override
    public void activate() {
        for (Observer observer : getObservers()) {
            observer.onBombActivate();
        }
    }
}
