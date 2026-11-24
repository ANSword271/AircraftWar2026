package edu.hitsz;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

import edu.hitsz.application.ImageManager;

/**
 * 应用入口页面。
 *
 * 当前用于验证 Android 图片资源能够通过 BitmapFactory 正常加载。
 */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ImageManager.initialize(this);
        ImageManager imageManager = ImageManager.getInstance();

        TextView imageStatusText = findViewById(R.id.imageStatusText);
        imageStatusText.setText(
                getString(R.string.image_assets_loaded, imageManager.getLoadedImageCount())
        );
    }
}
