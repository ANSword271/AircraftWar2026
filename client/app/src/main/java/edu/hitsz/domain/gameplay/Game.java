package edu.hitsz.domain.gameplay;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import edu.hitsz.domain.gameplay.entity.HeroAircraft;
import edu.hitsz.domain.gameplay.entity.enemy.BossEnemy;
import edu.hitsz.domain.gameplay.entity.enemy.EnemyAircraft;
import edu.hitsz.domain.gameplay.factory.BossEnemyFactory;
import edu.hitsz.domain.gameplay.factory.EliteEnemyFactory;
import edu.hitsz.domain.gameplay.factory.ElitePlusEnemyFactory;
import edu.hitsz.domain.gameplay.factory.EliteProEnemyFactory;
import edu.hitsz.domain.gameplay.factory.EnemyAircraftFactory;
import edu.hitsz.domain.gameplay.factory.MobEnemyFactory;
import edu.hitsz.domain.gameplay.entity.AbstractFlyingObject;
import edu.hitsz.domain.gameplay.entity.bullet.BaseBullet;
import edu.hitsz.domain.gameplay.entity.prop.BaseProp;
import edu.hitsz.domain.gameplay.entity.prop.PropBomb;

/**
 * 与平台无关的游戏规则实现。
 */
public abstract class Game {

    private static final Map<String, EnemyAircraftFactory> ENEMY_FACTORY_MAP = new HashMap<>();

    static {
        ENEMY_FACTORY_MAP.put(MobEnemyFactory.class.getName(), new MobEnemyFactory());
        ENEMY_FACTORY_MAP.put(EliteEnemyFactory.class.getName(), new EliteEnemyFactory());
        ENEMY_FACTORY_MAP.put(ElitePlusEnemyFactory.class.getName(), new ElitePlusEnemyFactory());
        ENEMY_FACTORY_MAP.put(EliteProEnemyFactory.class.getName(), new EliteProEnemyFactory());
        ENEMY_FACTORY_MAP.put(BossEnemyFactory.class.getName(), new BossEnemyFactory());
    }

    private final HeroAircraft heroAircraft;
    private final List<EnemyAircraft> enemyAircrafts = new LinkedList<>();
    private final List<BaseBullet> heroBullets = new LinkedList<>();
    private final List<BaseBullet> enemyBullets = new LinkedList<>();
    private final List<BaseProp> props = new LinkedList<>();

    private final GameDifficulty difficulty;
    private int backgroundTop;
    private int elapsedFrames;

    private int enemyMaxNumber;
    private double enemySpawnCycle;
    private int enemySpawnCounter;
    private double shootCycle;
    private int shootCounter;
    private Map<String, Double> enemyProbMap = new HashMap<>();

    private boolean bossFlag;   // 当前游戏是否存在 Boss
    private int bossThreshold;  // 当前游戏设置是否允许 Boss 出现
    private int score;
    private boolean gameOver;
    private boolean started;
    private GameEventListener eventListener;

    protected Game(GameDifficulty difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException("游戏难度不能为空");
        }
        this.difficulty = difficulty;
        heroAircraft = HeroAircraft.getSingleton();
    }

    // region 游戏启动函数以及各难度子类可修改的函数
    /**
     * 初始化本局参数。必须在对象构造完成后调用，避免父类构造期间执行子类逻辑。
     */
    public final void start() {
        if (started) {
            return;
        }
        started = true;
        heroAircraft.resetForNewGame();
        BaseProp.clearObservers();
        initConfig();
    }

    protected abstract void initConfig();

    protected abstract void raiseDifficulty();

    protected abstract void spawnEnemy();

    /**
     * 该游戏是否可能出现Boss，各难度的Game子类可修改设置
     */
    protected boolean hasBoss() {
        return true;
    }

    protected abstract void nextBossControl();
    // endregion

    // region 音乐音效相关 EventListener 注册及触发
    public void setEventListener(GameEventListener eventListener) {
        this.eventListener = eventListener;
    }

    private void notifyBulletHit() {
        if (eventListener != null) {
            eventListener.onBulletHit();
        }
    }

    private void notifyPropCollected(BaseProp prop) {
        if (eventListener != null) {
            eventListener.onPropCollected(prop instanceof PropBomb);
        }
    }

    protected void setBossFlag(boolean bossFlag) {
        if (this.bossFlag == bossFlag) {
            return;
        }
        this.bossFlag = bossFlag;
        if (eventListener != null) {
            eventListener.onBossStateChanged(bossFlag);
        }
    }
    // endregion

    // region 游戏逻辑推进
    /**
     * 推进一帧游戏逻辑。
     */
    public final void update() {
        if (!started || gameOver) {
            return;
        }

        elapsedFrames++;
        heroAircraft.updateStatus();

        enemySpawnCounter++;
        if (enemySpawnCounter >= enemySpawnCycle) {
            enemySpawnCounter = 0;
            spawnEnemy();
        }

        if (elapsedFrames % GameConfig.DIFFICULTY_INTERVAL_FRAMES == 0) {
            raiseDifficulty();
        }

        shootAction();
        bulletsMoveAction();
        propMoveAction();
        aircraftsMoveAction();
        crashCheckAction();
        postProcessAction();

        backgroundTop++;
        if (backgroundTop >= GameConfig.WORLD_HEIGHT) {
            backgroundTop = 0;
        }

        if (heroAircraft.getHp() <= 0) {
            gameOver = true;
        }
    }

    private void shootAction() {
        shootCounter++;
        if (shootCounter < shootCycle) {
            return;
        }

        shootCounter = 0;
        heroBullets.addAll(heroAircraft.shoot());
        for (EnemyAircraft enemyAircraft : enemyAircrafts) {
            enemyBullets.addAll(enemyAircraft.shoot());
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
        }
    }

    private void propMoveAction() {
        for (BaseProp prop : props) {
            prop.forward();
        }
    }

    private void aircraftsMoveAction() {
        for (EnemyAircraft enemyAircraft : enemyAircrafts) {
            enemyAircraft.forward();
        }
    }

    private void crashCheckAction() {
        for (BaseBullet bullet : enemyBullets) {
            if (!bullet.notValid() && heroAircraft.crash(bullet)) {
                heroAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
                notifyBulletHit();
            }
        }

        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (EnemyAircraft enemyAircraft : enemyAircrafts) {
                if (bullet.notValid()) {
                    break;
                }
                if (enemyAircraft.notValid() || !enemyAircraft.crash(bullet)) {
                    continue;
                }

                enemyAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
                notifyBulletHit();
                if (enemyAircraft.notValid()) {
                    score += enemyAircraft.getScore();
                    if (!enemyAircraft.getIsBombed()) {
                        props.addAll(enemyAircraft.dropProps());
                    }
                    if (hasBoss() && enemyAircraft instanceof BossEnemy) {
                        setBossFlag(false);
                        nextBossControl();
                    }
                }
            }
        }

        for (EnemyAircraft enemyAircraft : enemyAircrafts) {
            if (!enemyAircraft.notValid() && enemyAircraft.crash(heroAircraft)) {
                enemyAircraft.vanish();
                heroAircraft.decreaseHp(Integer.MAX_VALUE);
            }
        }

        for (BaseProp prop : props) {
            if (!prop.notValid() && heroAircraft.crash(prop)) {
                prop.activate();
                prop.vanish();
                notifyPropCollected(prop);
            }
        }
    }

    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        props.removeIf(AbstractFlyingObject::notValid);
    }
    // endregion

    // region setter & getter
    protected void setEnemyMaxNumber(int enemyMaxNumber) {
        this.enemyMaxNumber = enemyMaxNumber;
    }

    protected void setEnemySpawnCycle(double enemySpawnCycle) {
        this.enemySpawnCycle = enemySpawnCycle;
    }

    protected void setShootCycle(double shootCycle) {
        this.shootCycle = shootCycle;
    }

    protected void setEnemyProbMap(Map<String, Double> enemyProbMap) {
        this.enemyProbMap = enemyProbMap;
    }

    protected void setBossThreshold(int bossThreshold) {
        this.bossThreshold = bossThreshold;
    }

    protected void addBossThreshold(int increase) {
        bossThreshold += increase;
    }

    protected void addEnemyAircraft(EnemyAircraft enemyAircraft) {
        enemyAircrafts.add(enemyAircraft);
    }

    protected Map<String, EnemyAircraftFactory> getEnemyFactoryMap() {
        return ENEMY_FACTORY_MAP;
    }

    protected Map<String, Double> getEnemyProbMap() {
        return enemyProbMap;
    }

    protected int getEnemyMaxNumber() {
        return enemyMaxNumber;
    }

    protected int getScore() {
        return score;
    }

    protected boolean getBossFlag() {
        return bossFlag;
    }

    protected int getBossThreshold() {
        return bossThreshold;
    }

    public GameDifficulty getDifficulty() {
        return difficulty;
    }

    public int getBackgroundTop() {
        return backgroundTop;
    }

    public HeroAircraft getHeroAircraft() {
        return heroAircraft;
    }

    public List<EnemyAircraft> getEnemyAircrafts() {
        return enemyAircrafts;
    }

    public List<BaseBullet> getHeroBullets() {
        return heroBullets;
    }

    public List<BaseBullet> getEnemyBullets() {
        return enemyBullets;
    }

    public List<BaseProp> getProps() {
        return props;
    }

    public int getHeroHp() {
        return heroAircraft.getHp();
    }

    public int getScoreValue() {
        return score;
    }

    public int getElapsedFrames() {
        return elapsedFrames;
    }

    public boolean isBossActive() {
        return bossFlag;
    }

    public boolean isGameOver() {
        return gameOver;
    }
    // endregion
}



