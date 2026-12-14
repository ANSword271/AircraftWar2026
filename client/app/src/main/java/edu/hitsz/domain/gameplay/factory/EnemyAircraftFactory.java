package edu.hitsz.domain.gameplay.factory;

import edu.hitsz.domain.gameplay.entity.enemy.EnemyAircraft;

public interface EnemyAircraftFactory {
    EnemyAircraft createEnemy(double attributeRate);
}
