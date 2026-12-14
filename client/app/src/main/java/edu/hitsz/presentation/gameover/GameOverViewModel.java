package edu.hitsz.presentation.gameover;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import edu.hitsz.presentation.common.Event;

/**
 * 游戏结束页的导航控制器。
 */
public class GameOverViewModel extends ViewModel {

    private final MutableLiveData<Event<GameOverAction>> navigation =
            new MutableLiveData<>();

    public LiveData<Event<GameOverAction>> getNavigation() {
        return navigation;
    }

    public void playAgain() {
        navigation.setValue(new Event<>(GameOverAction.PLAY_AGAIN));
    }

    public void openLeaderboard() {
        navigation.setValue(new Event<>(GameOverAction.OPEN_LEADERBOARD));
    }

    public void backToMenu() {
        navigation.setValue(new Event<>(GameOverAction.BACK_TO_MENU));
    }
}