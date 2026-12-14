package edu.hitsz.domain.gameplay.factory;

import edu.hitsz.domain.gameplay.entity.enemy.EliteProEnemy;
import edu.hitsz.domain.gameplay.entity.enemy.EnemyAircraft;
import edu.hitsz.domain.gameplay.GameConfig;

/**
 * 顶级精英敌机工厂。
 */
public class EliteProEnemyFactory implements EnemyAircraftFactory {

    @Override
    public EnemyAircraft createEnemy(double attributeRate) {
        int sign = Math.random() > 0.5 ? 1 : -1;
        int x = EliteProEnemy.WIDTH / 2
                + (int) (Math.random() * (GameConfig.WORLD_WIDTH - EliteProEnemy.WIDTH));
        int y = (int) (Math.random() * GameConfig.WORLD_HEIGHT * 0.05);
        return new EliteProEnemy(
                x,
                y,
                (int) (sign * 5 * attributeRate),
                (int) (8 * attributeRate),
                (int) (30 * attributeRate)
        );
    }
}
