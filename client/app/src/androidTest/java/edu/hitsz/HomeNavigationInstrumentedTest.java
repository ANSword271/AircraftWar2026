package edu.hitsz;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Activity;
import android.app.Instrumentation;
import android.app.Instrumentation.ActivityMonitor;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import edu.hitsz.application.game.GameDifficulty;
import edu.hitsz.presentation.game.GameActivity;
import edu.hitsz.presentation.home.HomeActivity;
import edu.hitsz.presentation.online.OnlineLobbyActivity;

/**
 * 验证主页难度入口通过 ViewModel 导航到游戏页面。
 */
@RunWith(AndroidJUnit4.class)
public class HomeNavigationInstrumentedTest {

    private Instrumentation instrumentation;
    private ActivityMonitor gameMonitor;
    private ActivityMonitor onlineMonitor;

    @Before
    public void setUp() {
        instrumentation = InstrumentationRegistry.getInstrumentation();
        gameMonitor = instrumentation.addMonitor(
                GameActivity.class.getName(),
                null,
                false
        );
        onlineMonitor = instrumentation.addMonitor(
                OnlineLobbyActivity.class.getName(),
                null,
                false
        );
    }

    @After
    public void tearDown() {
        instrumentation.removeMonitor(gameMonitor);
        instrumentation.removeMonitor(onlineMonitor);
        Activity gameActivity = gameMonitor.getLastActivity();
        if (gameActivity != null) {
            gameActivity.finish();
        }
        Activity onlineActivity = onlineMonitor.getLastActivity();
        if (onlineActivity != null) {
            onlineActivity.finish();
        }
    }

    @Test
    public void easyButton_startsGameWithEasyDifficultyAndCanReturn() {
        assertStartsGame(R.id.button_easy, GameDifficulty.EASY);
    }

    @Test
    public void normalButton_startsGameWithNormalDifficulty() {
        assertStartsGame(R.id.button_normal, GameDifficulty.NORMAL);
    }

    @Test
    public void hardButton_startsGameWithHardDifficulty() {
        assertStartsGame(R.id.button_hard, GameDifficulty.HARD);
    }

    @Test
    public void onlineButton_opensLobbyActivity() {
        try (ActivityScenario<HomeActivity> ignored = ActivityScenario.launch(HomeActivity.class)) {
            onView(withId(R.id.button_two_player)).perform(click());

            Activity onlineActivity = onlineMonitor.waitForActivityWithTimeout(5000);
            assertNotNull(onlineActivity);
            onView(withId(R.id.lobby_scroll)).check(matches(isDisplayed()));
            onlineActivity.finish();
            instrumentation.waitForIdleSync();
            onView(withId(R.id.button_two_player)).check(matches(isDisplayed()));
        }
    }

    private void assertStartsGame(int buttonId, GameDifficulty expectedDifficulty) {
        try (ActivityScenario<HomeActivity> ignored = ActivityScenario.launch(HomeActivity.class)) {
            onView(withId(buttonId)).perform(click());

            Activity gameActivity = gameMonitor.waitForActivityWithTimeout(5000);
            assertNotNull(gameActivity);
            assertEquals(
                    expectedDifficulty.name(),
                    gameActivity.getIntent().getStringExtra(GameActivity.EXTRA_DIFFICULTY)
            );
            gameActivity.finish();
            instrumentation.waitForIdleSync();
            onView(withId(buttonId)).check(matches(isDisplayed()));
        }
    }
}