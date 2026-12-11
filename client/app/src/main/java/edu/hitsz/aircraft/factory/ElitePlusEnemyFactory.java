package edu.hitsz.aircraft.factory;

import android.graphics.Bitmap;

import edu.hitsz.aircraft.enemy.ElitePlusEnemy;
import edu.hitsz.aircraft.enemy.EnemyAircraft;
import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.ImageType;

/**
 * 高级精英敌机工厂。
 */
public class ElitePlusEnemyFactory implements EnemyAircraftFactory {

    @Override
    public EnemyAircraft createEnemy(double attributeRate) {
        Bitmap image = ImageManager.getInstance().get(ImageType.ELITE_PLUS_ENEMY);
        int sign = Math.random() > 0.5 ? 1 : -1;
        int x = image.getWidth() / 2
                + (int) (Math.random() * (GameConfig.WORLD_WIDTH - image.getWidth()));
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
