package edu.hitsz.presentation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import androidx.arch.core.executor.ArchTaskExecutor;
import androidx.arch.core.executor.TaskExecutor;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import edu.hitsz.presentation.gameover.GameOverAction;
import edu.hitsz.presentation.gameover.GameOverViewModel;

/**
 * 游戏结束页 ViewModel 测试。
 */
public class GameOverViewModelTest {

    @Before
    public void setUpMainThreadExecutor() {
        ArchTaskExecutor.getInstance().setDelegate(new TaskExecutor() {
            @Override
            public void executeOnDiskIO(Runnable runnable) {
                runnable.run();
            }

            @Override
            public void postToMainThread(Runnable runnable) {
                runnable.run();
            }

            @Override
            public boolean isMainThread() {
                return true;
            }
        });
    }

    @After
    public void resetMainThreadExecutor() {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }

    @Test
    public void actions_arePublishedAsOneShotEvents() {
        GameOverViewModel viewModel = new GameOverViewModel();

        viewModel.playAgain();
        assertAction(viewModel, GameOverAction.PLAY_AGAIN);

        viewModel.openLeaderboard();
        assertAction(viewModel, GameOverAction.OPEN_LEADERBOARD);

        viewModel.backToMenu();
        assertAction(viewModel, GameOverAction.BACK_TO_MENU);
    }

    private void assertAction(GameOverViewModel viewModel, GameOverAction expectedAction) {
        Event<GameOverAction> event = viewModel.getNavigation().getValue();
        assertNotNull(event);
        assertEquals(expectedAction, event.getContentIfNotHandled());
        assertNull(event.getContentIfNotHandled());
    }
}