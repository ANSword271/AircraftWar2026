package edu.hitsz.aircraft.factory;

import android.graphics.Bitmap;

import edu.hitsz.aircraft.enemy.BossEnemy;
import edu.hitsz.aircraft.enemy.EnemyAircraft;
import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.ImageType;

/**
 * Boss 敌机工厂。
 */
public class BossEnemyFactory implements EnemyAircraftFactory {

    @Override
    public EnemyAircraft createEnemy(double attributeRate) {
        Bitmap image = ImageManager.getInstance().get(ImageType.BOSS_ENEMY);
        int x = image.getWidth() / 2
                + (int) (Math.random() * (GameConfig.WORLD_WIDTH - image.getWidth()));
        int y = (int) (GameConfig.WORLD_HEIGHT * 0.2);
        return new BossEnemy(x, y, 10, 0, (int) (100 * attributeRate));
    }
}
