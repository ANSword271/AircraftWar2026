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

/**
 * 验证主页难度入口通过 ViewModel 导航到游戏页面。
 */
@RunWith(AndroidJUnit4.class)
public class HomeNavigationInstrumentedTest {

    private Instrumentation instrumentation;
    private ActivityMonitor gameMonitor;

    @Before
    public void setUp() {
        instrumentation = InstrumentationRegistry.getInstrumentation();
        gameMonitor = instrumentation.addMonitor(
                GameActivity.class.getName(),
                null,
                false
        );
    }

    @After
    public void tearDown() {
        instrumentation.removeMonitor(gameMonitor);
        Activity lastActivity = gameMonitor.getLastActivity();
        if (lastActivity != null) {
            lastActivity.finish();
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
    public void onlineButton_showsPlaceholderWithoutLeavingPage() {
        try (ActivityScenario<HomeActivity> ignored = ActivityScenario.launch(HomeActivity.class)) {
            onView(withId(R.id.button_two_player)).perform(click());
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