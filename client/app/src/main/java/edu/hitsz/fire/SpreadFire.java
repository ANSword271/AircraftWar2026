package edu.hitsz.fire;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.bullet.*;

import java.util.LinkedList;
import java.util.List;

public class SpreadFire implements FireMode{

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> res = new LinkedList<>();
        int bulletLocationX = aircraft.getLocationX();
        int bulletLocationY = aircraft.getLocationY() + aircraft.getBulletDirection() * 5;
        int bulletSpeedX = 0;
        int bulletSpeedY = aircraft.getSpeedY() + aircraft.getBulletDirection() * 5;
        BaseBullet bullet;
        for (int i=0; i< aircraft.getShootNum(); i++){
            // 子弹发射位置相对飞机位置向前偏移
            if (aircraft instanceof HeroAircraft) {
                bullet = new HeroBullet(bulletLocationX + (i*2 - aircraft.getShootNum() + 1)*10, bulletLocationY,
                        bulletSpeedX + (i*2 - aircraft.getShootNum() + 1)*2, bulletSpeedY, aircraft.getBulletPower());
            }
            else {
                bullet = new EnemyBullet(bulletLocationX + (i*2 - aircraft.getShootNum() + 1)*10, bulletLocationY,
                        bulletSpeedX + (i*2 - aircraft.getShootNum() + 1)*2, bulletSpeedY, aircraft.getBulletPower());
            }
            res.add(bullet);
        }
        return res;
    }
}
