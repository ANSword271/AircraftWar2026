package edu.hitsz.presentation;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import edu.hitsz.application.game.GameDifficulty;

/**
 * 难度选择页的状态与导航控制器。
 */
public class DifficultyViewModel extends ViewModel {

    private final MutableLiveData<Event<DifficultyAction>> navigation =
            new MutableLiveData<>();

    public LiveData<Event<DifficultyAction>> getNavigation() {
        return navigation;
    }

    public void selectDifficulty(GameDifficulty difficulty) {
        navigation.setValue(new Event<>(DifficultyAction.startGame(difficulty)));
    }

    public void openOnlineLobby() {
        navigation.setValue(new Event<>(DifficultyAction.openOnlineLobby()));
    }
}