package edu.hitsz.presentation.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.presentation.common.Event;

/**
 * 主页状态与导航控制器。
 */
public class HomeViewModel extends ViewModel {

    private final MutableLiveData<Event<HomeNavigationAction>> navigation =
            new MutableLiveData<>();

    public LiveData<Event<HomeNavigationAction>> getNavigation() {
        return navigation;
    }

    public void selectDifficulty(GameDifficulty difficulty) {
        navigation.setValue(new Event<>(HomeNavigationAction.startGame(difficulty)));
    }

    public void openOnlineLobby() {
        navigation.setValue(new Event<>(HomeNavigationAction.openOnlineLobby()));
    }
}