package edu.hitsz.domain.gameplay.factory;

import edu.hitsz.domain.gameplay.entity.enemy.BossEnemy;
import edu.hitsz.domain.gameplay.entity.enemy.EnemyAircraft;
import edu.hitsz.domain.gameplay.GameConfig;

/**
 * Boss 敌机工厂。
 */
public class BossEnemyFactory implements EnemyAircraftFactory {

    @Override
    public EnemyAircraft createEnemy(double attributeRate) {
        int x = BossEnemy.WIDTH / 2
                + (int) (Math.random() * (GameConfig.WORLD_WIDTH - BossEnemy.WIDTH));
        int y = (int) (GameConfig.WORLD_HEIGHT * 0.2);
        return new BossEnemy(x, y, 10, 0, (int) (100 * attributeRate));
    }
}
