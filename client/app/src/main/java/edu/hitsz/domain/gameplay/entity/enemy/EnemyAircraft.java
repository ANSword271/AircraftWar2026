package edu.hitsz.domain.gameplay.entity.enemy;

import edu.hitsz.domain.gameplay.Observer;
import edu.hitsz.domain.gameplay.entity.AbstractAircraft;
import edu.hitsz.domain.gameplay.entity.prop.BaseProp;
import edu.hitsz.domain.gameplay.entity.prop.PropFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public abstract class EnemyAircraft extends AbstractAircraft implements Observer {

    protected int score;
    protected Map<String, Double> propProbabilities;
    protected boolean isBombed = false;

    public EnemyAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        setBulletDirection(1);
        BaseProp.registerObserver(this);
    }

    public List<BaseProp> dropProps() {

        List<BaseProp> props = new ArrayList<>();
        int num = 1;
        int propLocationX = locationX;
        final int PROP_DISTANCE = 100;
        int propSpeedY = speedY;
        if (this instanceof  BossEnemy) {
            num = 3;
            propSpeedY = 10;
            propLocationX -= PROP_DISTANCE;
        }

        for (int i = 0; i < num; i++) {
            // 随机数
            double rand = Math.random();
            double current = 0.0;
            for (var entry : propProbabilities.entrySet()) {
                current +=  entry.getValue();
                if (rand < current) {
                    props.add(PropFactory.createProp(entry.getKey(), propLocationX + PROP_DISTANCE * i, locationY, 0, propSpeedY));
                    break;
                }
            }
        }

        return props;
    }

    public int getScore() {
        return this.score;
    }

    public boolean getIsBombed() {
        return this.isBombed;
    }

    @Override
    public void vanish() {
        isValid = false;
        BaseProp.removeObserver(this);
    }
}
