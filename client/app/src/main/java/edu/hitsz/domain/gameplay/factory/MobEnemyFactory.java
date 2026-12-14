package edu.hitsz.domain.gameplay.factory;

import edu.hitsz.domain.gameplay.entity.enemy.EnemyAircraft;
import edu.hitsz.domain.gameplay.entity.enemy.MobEnemy;
import edu.hitsz.domain.gameplay.GameConfig;

/**
 * 普通敌机工厂。
 */
public class MobEnemyFactory implements EnemyAircraftFactory {

    @Override
    public EnemyAircraft createEnemy(double attributeRate) {
        int x = MobEnemy.WIDTH / 2
                + (int) (Math.random() * (GameConfig.WORLD_WIDTH - MobEnemy.WIDTH));
        int y = (int) (Math.random() * GameConfig.WORLD_HEIGHT * 0.05);
        return new MobEnemy(x, y, 0, (int) (8 * attributeRate), (int) (10 * attributeRate));
    }
}
