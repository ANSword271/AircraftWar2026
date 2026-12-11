package edu.hitsz.application.game;

import java.util.Map;

import edu.hitsz.aircraft.factory.EliteEnemyFactory;
import edu.hitsz.aircraft.factory.ElitePlusEnemyFactory;
import edu.hitsz.aircraft.factory.EliteProEnemyFactory;
import edu.hitsz.aircraft.factory.EnemyAircraftFactory;
import edu.hitsz.aircraft.factory.MobEnemyFactory;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.ImageType;

/**
 * 简单模式。
 */
public class EasyGame extends Game {

    public EasyGame() {
        setBackground(ImageManager.getInstance().get(ImageType.EASY_BACKGROUND));
    }

    @Override
    protected void initConfig() {
        setEnemyMaxNumber(5);
        setEnemySpawnCycle(20);
        setShootCycle(20);
        setEnemyProbMap(Map.of(
                MobEnemyFactory.class.getName(), 0.5,
                EliteEnemyFactory.class.getName(), 0.3,
                ElitePlusEnemyFactory.class.getName(), 0.1,
                EliteProEnemyFactory.class.getName(), 0.1
        ));
    }

    @Override
    protected void raiseDifficulty() {
    }

    @Override
    protected void spawnEnemy() {
        if (getEnemyAircrafts().size() >= getEnemyMaxNumber()) {
            return;
        }
        Map<String, EnemyAircraftFactory> factoryMap = getEnemyFactoryMap();
        double random = Math.random();
        double current = 0.0;
        for (Map.Entry<String, Double> entry : getEnemyProbMap().entrySet()) {
            current += entry.getValue();
            if (random < current) {
                addEnemyAircraft(factoryMap.get(entry.getKey()).createEnemy(1.0));
                return;
            }
        }
    }

    @Override
    protected boolean hasBoss() {
        return false;
    }

    @Override
    protected void nextBossControl() {
    }
}
