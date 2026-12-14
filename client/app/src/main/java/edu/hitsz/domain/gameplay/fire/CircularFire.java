package edu.hitsz.domain.gameplay.fire;

import edu.hitsz.domain.gameplay.entity.AbstractAircraft;
import edu.hitsz.domain.gameplay.entity.HeroAircraft;
import edu.hitsz.domain.gameplay.entity.bullet.BaseBullet;
import edu.hitsz.domain.gameplay.entity.bullet.EnemyBullet;
import edu.hitsz.domain.gameplay.entity.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

public class CircularFire implements FireMode{

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft){
        List<BaseBullet> res = new LinkedList<>();
        int bulletLocationX;
        int bulletLocationY;
        int bulletSpeedX = 0;
        int bulletSpeedY = 0;
        BaseBullet bullet;

        final int R = 2;    // 子弹位置半径
        final int V = 10;   // 子弹速度大小
        double angle = 0;
        double rad = 0;

        for (int i=0; i<aircraft.getShootNum(); i++){
            angle += 360.0 / aircraft.getShootNum();
            rad = Math.toRadians(angle);
            bulletLocationX = aircraft.getLocationX() + (int)(R * Math.cos(rad));
            bulletLocationY = aircraft.getLocationY() + (int)(R * Math.sin(rad));
            bulletSpeedX = (int)(V * Math.cos(rad));
            bulletSpeedY = (int)(V * Math.sin(rad));

           if (aircraft instanceof HeroAircraft){
               bullet = new HeroBullet(bulletLocationX, bulletLocationY, bulletSpeedX, bulletSpeedY, aircraft.getBulletPower());
           }
           else {
               bullet = new EnemyBullet(bulletLocationX, bulletLocationY, bulletSpeedX, bulletSpeedY, aircraft.getBulletPower());
           }
            res.add(bullet);
        }
        return res;

    }
}
