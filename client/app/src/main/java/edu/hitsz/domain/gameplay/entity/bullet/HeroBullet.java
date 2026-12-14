package edu.hitsz.domain.gameplay.entity.bullet;

/**
 * 英雄机子弹
 */
public class HeroBullet extends BaseBullet {

    private static final int WIDTH = 10;
    private static final int HEIGHT = 25;

    public HeroBullet(int locationX, int locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY, power);
        setSize(WIDTH, HEIGHT);
    }

}
