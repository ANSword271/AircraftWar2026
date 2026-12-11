package edu.hitsz;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Activity;
import android.app.Instrumentation;
import android.app.Instrumentation.ActivityMonitor;
import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import edu.hitsz.application.game.GameDifficulty;
import edu.hitsz.presentation.game.GameActivity;
import edu.hitsz.presentation.gameover.GameOverActivity;

/**
 * 游戏结束页展示和按钮导航测试。
 */
@RunWith(AndroidJUnit4.class)
public class GameOverActivityInstrumentedTest {

    private Instrumentation instrumentation;
    private ActivityMonitor gameMonitor;

    @Before
    public void setUp() {
        instrumentation = InstrumentationRegistry.getInstrumentation();
        gameMonitor = instrumentation.addMonitor(GameActivity.class.getName(), null, false);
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
    public void resultValues_areDisplayed() {
        try (ActivityScenario<GameOverActivity> ignored = launchResult()) {
            onView(withId(R.id.text_game_over_score)).check(matches(withText("1234")));
            onView(withId(R.id.text_game_over_difficulty)).check(matches(withText("难度：正常")));
        }
    }

    @Test
    public void playAgain_startsGameWithSameDifficulty() {
        try (ActivityScenario<GameOverActivity> ignored = launchResult()) {
            onView(withId(R.id.button_play_again)).perform(click());

            Activity gameActivity = gameMonitor.waitForActivityWithTimeout(5000);
            assertNotNull(gameActivity);
            assertEquals(
                    GameDifficulty.NORMAL.name(),
                    gameActivity.getIntent().getStringExtra(GameActivity.EXTRA_DIFFICULTY)
            );
            gameActivity.finish();
        }
    }

    @Test
    public void leaderboardButton_showsPlaceholderWithoutLeavingPage() {
        try (ActivityScenario<GameOverActivity> ignored = launchResult()) {
            onView(withId(R.id.button_leaderboard)).perform(click());
            onView(withId(R.id.button_leaderboard)).check(matches(isDisplayed()));
        }
    }

    private ActivityScenario<GameOverActivity> launchResult() {
        Intent intent = GameOverActivity.createIntent(
                InstrumentationRegistry.getInstrumentation().getTargetContext(),
                GameDifficulty.NORMAL,
                1234
        );
        return ActivityScenario.launch(intent);
    }
}