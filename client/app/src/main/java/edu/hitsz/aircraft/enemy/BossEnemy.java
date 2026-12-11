package edu.hitsz.aircraft.enemy;

import edu.hitsz.fire.CircularFire;

import java.util.Map;

public class BossEnemy extends EnemyAircraft{

    public BossEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.score = 100;
        setShootNum(20);
        setBulletPower(3);
        setFireMode(new CircularFire());
        this.propProbabilities = Map.of(
                "Blood", 0.1,
                "Bullet", 0.1,
                "BulletPlus", 0.2,
                "Bomb", 0.3,
                "Freeze", 0.3
        );
    }

    // Boss敌机不受炸弹和冰冻道具影响
    @Override
    public void onBombActivate() {}

    @Override
    public void onFreezeActivate() {}
}
