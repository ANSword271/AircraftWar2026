package edu.hitsz.domain.gameplay.factory;

import edu.hitsz.domain.gameplay.entity.enemy.ElitePlusEnemy;
import edu.hitsz.domain.gameplay.entity.enemy.EnemyAircraft;
import edu.hitsz.domain.gameplay.GameConfig;

/**
 * 高级精英敌机工厂。
 */
public class ElitePlusEnemyFactory implements EnemyAircraftFactory {

    @Override
    public EnemyAircraft createEnemy(double attributeRate) {
        int sign = Math.random() > 0.5 ? 1 : -1;
        int x = ElitePlusEnemy.WIDTH / 2
                + (int) (Math.random() * (GameConfig.WORLD_WIDTH - ElitePlusEnemy.WIDTH));
        int y = (int) (Math.random() * GameConfig.WORLD_HEIGHT * 0.05);
        return new ElitePlusEnemy(
                x,
                y,
                (int) (sign * 5 * attributeRate),
                (int) (8 * attributeRate),
                (int) (20 * attributeRate)
        );
    }
}
