package edu.hitsz.presentation.online;

import android.content.Context;
import android.os.SystemClock;
import android.widget.EditText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.List;

import edu.hitsz.R;
import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.domain.online.OnlineBattleResult;
import edu.hitsz.domain.online.PlayerResult;
import edu.hitsz.domain.record.Record;
import edu.hitsz.infrastructure.network.ServerSettings;
import edu.hitsz.infrastructure.persistence.RecordDaoImpl;
import edu.hitsz.presentation.gameover.GameOverActivity;
import edu.hitsz.presentation.record.RecordActivity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assume.assumeTrue;

/** 仅在显式指定独立测试库时执行，避免向正式榜单写入测试数据。 */
public class CloudRankInstrumentedTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test public void timeoutShowsErrorAndAllowsSwitchingBack() throws Exception {
        String original = ServerSettings.host(context);
        // 本机仅监听不返回响应，稳定触发 OkHttp 的调用超时。
        try (ServerSocket stalled = new ServerSocket(8080, 1, InetAddress.getByName("127.0.0.1"))) {
            ServerSettings.saveHost(context, "127.0.0.1");
            try (ActivityScenario<RecordActivity> scenario = ActivityScenario.launch(RecordActivity.class)) {
                onView(withId(R.id.tab_cloud)).perform(click());
                long end = SystemClock.elapsedRealtime() + 12000;
                while (true) {
                    try {
                        onView(withId(R.id.text_empty_records)).check(matches(withSubstring("加载失败")));
                        break;
                    } catch (AssertionError error) {
                        if (SystemClock.elapsedRealtime() >= end) throw error;
                        SystemClock.sleep(300);
                    }
                }
                onView(withId(R.id.rank_host)).check(matches(isDisplayed()));
                onView(withId(R.id.tab_local)).perform(click());
                onView(withId(R.id.delete_header)).check(matches(isDisplayed()));
            }
        } finally {
            // 测试进程退出前同步恢复地址，避免异步写入尚未完成。
            org.junit.Assert.assertTrue(context.getSharedPreferences(ServerSettings.PREFS, Context.MODE_PRIVATE)
                    .edit().putString(ServerSettings.HOST, original).commit());
        }
    }

    @Test public void soloSavesOnlyToLocalBoard() {
        String name = "测试" + SystemClock.elapsedRealtime();
        RecordDaoImpl dao = new RecordDaoImpl(context);
        try (ActivityScenario<GameOverActivity> scenario = ActivityScenario.launch(
                GameOverActivity.createIntent(context, GameDifficulty.NORMAL, 100))) {
            onView(isAssignableFrom(android.widget.CheckBox.class)).check(
                    androidx.test.espresso.assertion.ViewAssertions.doesNotExist());
            onView(isAssignableFrom(EditText.class)).perform(replaceText(name));
            onView(withText("保存并查看排行榜")).perform(click());
            awaitScore(name, "100");
            onView(withId(R.id.rank_refresh)).check(matches(withEffectiveVisibility(Visibility.GONE)));
            onView(allOf(withId(R.id.button_delete_record), hasSibling(withText(name)))).check(matches(isDisplayed()));
            androidx.test.espresso.Espresso.pressBack();
        } finally {
            Record row = dao.getRecordByNameAndMode(name, "正常");
            if (row != null) dao.deleteRecord(row.getId());
        }
    }

    @Test public void battleUploadsOnlyToCloudBoard() {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("rankTestServer")));
        assumeTrue("10.0.2.2".equals(ServerSettings.host(context)));
        String name = "测试" + SystemClock.elapsedRealtime();
        OnlineBattleUiState state = OnlineBattleUiState.connecting("10.0.2.2", 8888, name, GameDifficulty.NORMAL)
                .toBuilder().playerId("one").build();
        OnlineBattleResult result = new OnlineBattleResult("BOTH_DEAD", "two", List.of(
                new PlayerResult("one", name, 200), new PlayerResult("two", "对手", 500)));
        try (ActivityScenario<OnlineResultActivity> scenario = ActivityScenario.launch(
                OnlineResultActivity.createIntent(context, state, result))) {
            onView(withId(R.id.button_upload_rank)).perform(click());
            awaitScore(name, "200");
            onView(withId(R.id.delete_header)).check(matches(withEffectiveVisibility(Visibility.GONE)));
            onView(withId(R.id.rank_host)).check(matches(withEffectiveVisibility(Visibility.GONE)));
            onView(withId(R.id.tab_mode_hard)).perform(click());
            onView(withId(R.id.tab_mode_normal)).perform(click());
            onView(withId(R.id.rank_refresh)).perform(click());
            awaitScore(name, "200");
            org.junit.Assert.assertNull(new RecordDaoImpl(context).getRecordByNameAndMode(name, "正常"));
            androidx.test.espresso.Espresso.pressBack();
        }
    }

    private void awaitScore(String name, String score) {
        long end = SystemClock.elapsedRealtime() + 12000;
        while (true) {
            try {
                onView(allOf(withId(R.id.text_record_score), hasSibling(withText(name)))).check(matches(withText(score)));
                return;
            } catch (androidx.test.espresso.NoMatchingViewException | AssertionError error) {
                if (SystemClock.elapsedRealtime() >= end) throw error;
                SystemClock.sleep(200);
            }
        }
    }
}
