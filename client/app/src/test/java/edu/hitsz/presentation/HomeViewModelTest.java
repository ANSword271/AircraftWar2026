package edu.hitsz.presentation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import androidx.arch.core.executor.ArchTaskExecutor;
import androidx.arch.core.executor.TaskExecutor;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import edu.hitsz.application.game.GameDifficulty;
import edu.hitsz.presentation.home.HomeNavigationAction;
import edu.hitsz.presentation.home.HomeViewModel;

/**
 * 主页 ViewModel 与一次性事件测试。
 */
public class HomeViewModelTest {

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
    public void selectDifficulty_publishesConsumableStartGameAction() {
        HomeViewModel viewModel = new HomeViewModel();

        viewModel.selectDifficulty(GameDifficulty.HARD);

        Event<HomeNavigationAction> event = viewModel.getNavigation().getValue();
        assertNotNull(event);
        HomeNavigationAction action = event.getContentIfNotHandled();
        assertNotNull(action);
        assertEquals(HomeNavigationAction.Target.START_GAME, action.getTarget());
        assertEquals(GameDifficulty.HARD, action.getDifficulty());
        assertNull(event.getContentIfNotHandled());
    }

    @Test
    public void selectAllDifficulties_publishesMatchingDifficulty() {
        HomeViewModel viewModel = new HomeViewModel();

        for (GameDifficulty difficulty : GameDifficulty.values()) {
            viewModel.selectDifficulty(difficulty);
            Event<HomeNavigationAction> event = viewModel.getNavigation().getValue();
            assertNotNull(event);
            HomeNavigationAction action = event.getContentIfNotHandled();
            assertNotNull(action);
            assertEquals(difficulty, action.getDifficulty());
        }
    }

    @Test
    public void openOnlineLobby_publishesOnlineNavigationAction() {
        HomeViewModel viewModel = new HomeViewModel();

        viewModel.openOnlineLobby();

        Event<HomeNavigationAction> event = viewModel.getNavigation().getValue();
        assertNotNull(event);
        HomeNavigationAction action = event.getContentIfNotHandled();
        assertNotNull(action);
        assertEquals(HomeNavigationAction.Target.OPEN_ONLINE_LOBBY, action.getTarget());
        assertNull(action.getDifficulty());
    }
}