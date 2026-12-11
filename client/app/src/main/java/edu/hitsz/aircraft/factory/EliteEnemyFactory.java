package edu.hitsz.aircraft.factory;

import android.graphics.Bitmap;

import edu.hitsz.aircraft.enemy.EliteEnemy;
import edu.hitsz.aircraft.enemy.EnemyAircraft;
import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.ImageType;

/**
 * 精英敌机工厂。
 */
public class EliteEnemyFactory implements EnemyAircraftFactory {

    @Override
    public EnemyAircraft createEnemy(double attributeRate) {
        Bitmap image = ImageManager.getInstance().get(ImageType.ELITE_ENEMY);
        int x = image.getWidth() / 2
                + (int) (Math.random() * (GameConfig.WORLD_WIDTH - image.getWidth()));
        int y = (int) (Math.random() * GameConfig.WORLD_HEIGHT * 0.05);
        return new EliteEnemy(x, y, 0, (int) (8 * attributeRate), (int) (20 * attributeRate));
    }
}
