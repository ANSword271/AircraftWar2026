package edu.hitsz.domain.gameplay;

import java.util.Map;

import edu.hitsz.domain.gameplay.entity.enemy.EnemyAircraft;
import edu.hitsz.domain.gameplay.factory.BossEnemyFactory;
import edu.hitsz.domain.gameplay.factory.EliteEnemyFactory;
import edu.hitsz.domain.gameplay.factory.ElitePlusEnemyFactory;
import edu.hitsz.domain.gameplay.factory.EliteProEnemyFactory;
import edu.hitsz.domain.gameplay.factory.EnemyAircraftFactory;
import edu.hitsz.domain.gameplay.factory.MobEnemyFactory;

/**
 * 正常模式。
 */
public class NormalGame extends Game {

    private final int initialEnemySpawnCycle = 15;
    private final int initialShootCycle = 15;
    private double enemySpawnCycleRate = 1.0;
    private double enemyAttributeRate = 1.0;

    public NormalGame() {
        super(GameDifficulty.NORMAL);
    }

    @Override
    protected void initConfig() {
        setEnemyMaxNumber(7);
        setEnemySpawnCycle(initialEnemySpawnCycle);
        setShootCycle(initialShootCycle);
        setBossThreshold(500);
        setEnemyProbMap(Map.of(
                MobEnemyFactory.class.getName(), 0.4,
                EliteEnemyFactory.class.getName(), 0.3,
                ElitePlusEnemyFactory.class.getName(), 0.2,
                EliteProEnemyFactory.class.getName(), 0.1
        ));
    }

    @Override
    protected void raiseDifficulty() {
        enemySpawnCycleRate *= 0.9;
        setEnemySpawnCycle(initialEnemySpawnCycle * enemySpawnCycleRate);
        enemyAttributeRate *= 1.02;
    }

    @Override
    protected void spawnEnemy() {
        if (getEnemyAircrafts().size() >= getEnemyMaxNumber()) {
            return;
        }

        Map<String, EnemyAircraftFactory> factoryMap = getEnemyFactoryMap();
        if (getScore() >= getBossThreshold() && !getBossFlag()) {
            EnemyAircraft boss = factoryMap.get(BossEnemyFactory.class.getName()).createEnemy(1.0);
            addEnemyAircraft(boss);
            setBossFlag(true);
            return;
        }

        double random = Math.random();
        double current = 0.0;
        for (Map.Entry<String, Double> entry : getEnemyProbMap().entrySet()) {
            current += entry.getValue();
            if (random < current) {
                addEnemyAircraft(factoryMap.get(entry.getKey()).createEnemy(enemyAttributeRate));
                return;
            }
        }
    }

    @Override
    protected void nextBossControl() {
        addBossThreshold(1000);
    }
}
