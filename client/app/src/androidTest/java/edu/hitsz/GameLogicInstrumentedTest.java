package edu.hitsz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import edu.hitsz.domain.gameplay.entity.HeroAircraft;
import edu.hitsz.domain.gameplay.entity.enemy.MobEnemy;
import edu.hitsz.domain.gameplay.GameConfig;
import edu.hitsz.infrastructure.graphics.ImageManager;
import edu.hitsz.infrastructure.graphics.ImageType;
import edu.hitsz.domain.gameplay.NormalGame;
import edu.hitsz.domain.gameplay.entity.prop.PropBomb;
import edu.hitsz.domain.gameplay.entity.prop.PropBlood;
import edu.hitsz.domain.gameplay.GameEventListener;
import edu.hitsz.domain.gameplay.entity.bullet.HeroBullet;

/**
 * 第四步游戏逻辑测试。
 */
@RunWith(AndroidJUnit4.class)
public class GameLogicInstrumentedTest {

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        ImageManager.initialize(context);
    }

    @Test
    public void gameLoopSpawnsEnemiesAndShoots() {
        NormalGame game = new NormalGame();
        game.start();

        for (int i = 0; i < 15; i++) {
            game.update();
        }

        assertEquals(15, game.getElapsedFrames());
        assertFalse(game.getEnemyAircrafts().isEmpty());
        assertFalse(game.getHeroBullets().isEmpty());
        assertEquals(15, game.getBackgroundTop());
        assertSame(
                ImageManager.getInstance().get(ImageType.HERO),
                ImageManager.getInstance().get(game.getHeroAircraft())
        );
    }

    @Test
    public void heroMovementIsClampedToWorldBounds() {
        HeroAircraft hero = HeroAircraft.getSingleton();
        assertSame(hero, HeroAircraft.getSingleton());

        hero.moveTo(-100, -100);
        assertEquals(hero.getWidth() / 2, hero.getLocationX());
        assertEquals(hero.getHeight() / 2, hero.getLocationY());

        hero.moveTo(10000, 10000);
        assertEquals(GameConfig.WORLD_WIDTH - hero.getWidth() / 2, hero.getLocationX());
        assertEquals(GameConfig.WORLD_HEIGHT - hero.getHeight() / 2, hero.getLocationY());
    }

    @Test
    public void gameEventsReportBulletHitAndSupplyPickup() {
        NormalGame game = new NormalGame();
        game.start();
        int[] bulletHits = {0};
        int[] supplies = {0};
        game.setEventListener(new GameEventListener() {
            @Override
            public void onBulletHit() {
                bulletHits[0]++;
            }

            @Override
            public void onPropCollected(boolean bomb) {
                if (!bomb) {
                    supplies[0]++;
                }
            }

            @Override
            public void onBossStateChanged(boolean active) {
                // 本用例不验证 Boss 音乐切换
            }
        });

        game.getEnemyAircrafts().clear();
        game.getHeroBullets().clear();
        game.getEnemyBullets().clear();
        game.getEnemyAircrafts().add(new MobEnemy(200, 200, 0, 0, 10));
        game.getHeroBullets().add(new HeroBullet(200, 200, 0, 0, 10));
        game.update();
        assertTrue(bulletHits[0] > 0);

        game.getProps().clear();
        HeroAircraft hero = game.getHeroAircraft();
        game.getProps().add(new PropBlood(
                hero.getLocationX(),
                hero.getLocationY(),
                0,
                0
        ));
        game.update();
        assertEquals(1, supplies[0]);
    }

    @Test
    public void gameEventsReportBombExplosion() {
        NormalGame game = new NormalGame();
        game.start();
        int[] bombs = {0};
        game.setEventListener(new GameEventListener() {
            @Override
            public void onBulletHit() {
            }

            @Override
            public void onPropCollected(boolean bomb) {
                if (bomb) {
                    bombs[0]++;
                }
            }

            @Override
            public void onBossStateChanged(boolean active) {
            }
        });

        HeroAircraft hero = game.getHeroAircraft();
        game.getProps().clear();
        game.getProps().add(new PropBomb(
                hero.getLocationX(),
                hero.getLocationY(),
                0,
                0
        ));
        game.update();
        assertEquals(1, bombs[0]);
    }
    @Test
    public void newGameRestoresHeroStateAfterGameOver() {
        NormalGame firstGame = new NormalGame();
        firstGame.start();
        HeroAircraft hero = firstGame.getHeroAircraft();
        hero.decreaseHp(Integer.MAX_VALUE);
        firstGame.update();
        assertTrue(firstGame.isGameOver());

        NormalGame nextGame = new NormalGame();
        nextGame.start();
        assertEquals(hero.getMaxHp(), hero.getHp());
        assertFalse(hero.notValid());
    }

    @Test
    public void bulletHitEnemyIncreasesScore() {
        NormalGame game = new NormalGame();
        game.start();

        game.getEnemyAircrafts().clear();
        game.getHeroBullets().clear();
        game.getEnemyBullets().clear();
        game.getEnemyAircrafts().add(new MobEnemy(200, 200, 0, 0, 10));
        game.getHeroBullets().add(new HeroBullet(200, 200, 0, 0, 10));

        game.update();

        assertTrue(game.getScoreValue() >= 10);
        assertTrue(game.getEnemyAircrafts().isEmpty());
    }
}


