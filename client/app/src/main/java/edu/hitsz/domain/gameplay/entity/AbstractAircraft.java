package edu.hitsz.domain.gameplay.entity;

import edu.hitsz.domain.gameplay.entity.bullet.BaseBullet;
import edu.hitsz.domain.gameplay.fire.FireMode;

import java.util.List;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public abstract class AbstractAircraft extends AbstractFlyingObject {

    private int maxHp;
    private int hp;

    private int shootNum;
    private int bulletPower;
    private int bulletDirection; // 子弹射击方向，(向上发射：-1，向下发射：1)
    private FireMode fireMode;

    public AbstractAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY);
        this.hp = hp;
        this.maxHp = hp;
    }

    public void decreaseHp(int decrease){
        hp -= decrease;
        if(hp <= 0){
            hp=0;
            vanish();
        }
    }

    public int getHp() {
        return hp;
    }

    public void setHp(int hp) {
        this.hp = hp;
    }


    /**
     * 飞机射击方法
     * @return
     *  可射击对象需实现，返回子弹列表
     *  非可射击对象空实现，返回空列表
     */
    public List<BaseBullet> shoot() {
        return fireMode.shoot(this);
    }

    public int getMaxHp() {
        return maxHp;
    }

    public void setShootNum(int num) {
        shootNum = num;
    }

    public int getShootNum() {
        return this.shootNum;
    }

    public int getBulletPower() {
        return this.bulletPower;
    }

    public void setBulletPower(int power) {
        this.bulletPower = power;
    }

    public int getBulletDirection() {
        return this.bulletDirection;
    }

    public void setBulletDirection(int direction) {
        this.bulletDirection = direction;
    }

    public void setFireMode(FireMode fireMode) {
        this.fireMode = fireMode;
    }
}


