package edu.hitsz.aircraft.factory;

import edu.hitsz.aircraft.enemy.EnemyAircraft;

public interface EnemyAircraftFactory {
    EnemyAircraft createEnemy(double attributeRate);
}
