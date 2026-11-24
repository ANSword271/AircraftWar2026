package edu.hitsz.application.game;

import java.util.Map;

import edu.hitsz.aircraft.enemy.EnemyAircraft;
import edu.hitsz.aircraft.factory.BossEnemyFactory;
import edu.hitsz.aircraft.factory.EliteEnemyFactory;
import edu.hitsz.aircraft.factory.ElitePlusEnemyFactory;
import edu.hitsz.aircraft.factory.EliteProEnemyFactory;
import edu.hitsz.aircraft.factory.EnemyAircraftFactory;
import edu.hitsz.aircraft.factory.MobEnemyFactory;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.ImageType;

/**
 * 困难模式。
 */
public class HardGame extends Game {

    private final int initialEnemySpawnCycle = 10;
    private final int initialShootCycle = 15;
    private double enemySpawnCycleRate = 1.0;
    private double shootCycleRate = 1.0;
    private double enemyAttributeRate = 1.0;
    private double bossHpRate = 1.0;

    public HardGame() {
        setBackground(ImageManager.getInstance().get(ImageType.HARD_BACKGROUND));
    }

    @Override
    protected void initConfig() {
        setEnemyMaxNumber(10);
        setEnemySpawnCycle(initialEnemySpawnCycle);
        setShootCycle(initialShootCycle);
        setBossThreshold(400);
        setEnemyProbMap(Map.of(
                MobEnemyFactory.class.getName(), 0.3,
                EliteEnemyFactory.class.getName(), 0.3,
                ElitePlusEnemyFactory.class.getName(), 0.25,
                EliteProEnemyFactory.class.getName(), 0.15
        ));
    }

    @Override
    protected void raiseDifficulty() {
        enemySpawnCycleRate *= 0.9;
        setEnemySpawnCycle(initialEnemySpawnCycle * enemySpawnCycleRate);

        shootCycleRate *= 0.95;
        setShootCycle(initialShootCycle * shootCycleRate);

        enemyAttributeRate *= 1.02;
    }

    @Override
    protected void spawnEnemy() {
        if (getEnemyAircrafts().size() >= getEnemyMaxNumber()) {
            return;
        }

        Map<String, EnemyAircraftFactory> factoryMap = getEnemyFactoryMap();
        if (getScore() >= getBossThreshold() && !getBossFlag()) {
            EnemyAircraft boss = factoryMap
                    .get(BossEnemyFactory.class.getName())
                    .createEnemy(bossHpRate);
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
        addBossThreshold(800);
        bossHpRate += 0.5;
    }
}
