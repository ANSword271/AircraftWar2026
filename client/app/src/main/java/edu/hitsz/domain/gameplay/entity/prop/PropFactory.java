package edu.hitsz.domain.gameplay.entity.prop;

public class PropFactory {
    PropFactory(){};

    public static BaseProp createProp(String type, int locationX, int locationY, int speedX, int speedY) {
        switch (type) {
            case "Blood":
                return new PropBlood(locationX, locationY, speedX, speedY);
            case "Bomb":
                return new PropBomb(locationX, locationY, speedX, speedY);
            case "Bullet":
                return new PropBullet(locationX, locationY, speedX, speedY);
            case "BulletPlus":
                return new PropBulletPlus(locationX, locationY, speedX, speedY);
            case "Freeze":
                return new PropFreeze(locationX, locationY, speedX, speedY);
            default:
                throw new IllegalArgumentException("未知道具类型！");
        }
    }
}
