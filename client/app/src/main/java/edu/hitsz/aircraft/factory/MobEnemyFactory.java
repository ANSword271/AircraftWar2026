package edu.hitsz.aircraft.factory;

import android.graphics.Bitmap;

import edu.hitsz.aircraft.enemy.EnemyAircraft;
import edu.hitsz.aircraft.enemy.MobEnemy;
import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.ImageType;

/**
 * 普通敌机工厂。
 */
public class MobEnemyFactory implements EnemyAircraftFactory {

    @Override
    public EnemyAircraft createEnemy(double attributeRate) {
        Bitmap image = ImageManager.getInstance().get(ImageType.MOB_ENEMY);
        int x = image.getWidth() / 2
                + (int) (Math.random() * (GameConfig.WORLD_WIDTH - image.getWidth()));
        int y = (int) (Math.random() * GameConfig.WORLD_HEIGHT * 0.05);
        return new MobEnemy(x, y, 0, (int) (8 * attributeRate), (int) (10 * attributeRate));
    }
}
