package edu.hitsz.domain.gameplay.factory;

import edu.hitsz.domain.gameplay.entity.enemy.EliteEnemy;
import edu.hitsz.domain.gameplay.entity.enemy.EnemyAircraft;
import edu.hitsz.domain.gameplay.GameConfig;

/**
 * 精英敌机工厂。
 */
public class EliteEnemyFactory implements EnemyAircraftFactory {

    @Override
    public EnemyAircraft createEnemy(double attributeRate) {
        int x = EliteEnemy.WIDTH / 2
                + (int) (Math.random() * (GameConfig.WORLD_WIDTH - EliteEnemy.WIDTH));
        int y = (int) (Math.random() * GameConfig.WORLD_HEIGHT * 0.05);
        return new EliteEnemy(x, y, 0, (int) (8 * attributeRate), (int) (20 * attributeRate));
    }
}
