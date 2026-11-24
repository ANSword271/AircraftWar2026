package edu.hitsz;

import android.app.Activity;
import android.os.Bundle;

/**
 * 应用入口页面。
 *
 * 当前仅显示迁移验证界面，后续可将游戏 SurfaceView 接入此布局。
 */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }
}
