package edu.hitsz.domain.gameplay.entity.prop;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import edu.hitsz.domain.gameplay.Observer;
import edu.hitsz.domain.gameplay.GameConfig;
import edu.hitsz.domain.gameplay.entity.AbstractFlyingObject;

/**
 * 道具基类。
 */
public abstract class BaseProp extends AbstractFlyingObject {

    // 使用 CopyOnWriteArrayList 保证线程安全
    private static final List<Observer> OBSERVERS = new CopyOnWriteArrayList<>();

    protected BaseProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    public static void registerObserver(Observer observer) {
        if (!OBSERVERS.contains(observer)) {
            OBSERVERS.add(observer);
        }
    }

    public static void removeObserver(Observer observer) {
        OBSERVERS.remove(observer);
    }

    public static void clearObservers() {
        OBSERVERS.clear();
    }

    protected static List<Observer> getObservers() {
        return OBSERVERS;
    }

    /**
     * 道具生效。英雄机通过 HeroAircraft.getSingleton() 获取。
     */
    public abstract void activate();

    @Override
    public void forward() {
        super.forward();
        if (locationY >= GameConfig.WORLD_HEIGHT) {
            vanish();
        }
    }
}
