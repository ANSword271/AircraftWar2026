package edu.hitsz.application.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.SystemClock;
import android.util.Log;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.ImageType;

/**
 * 迁移第三步的 SurfaceView 游戏循环。
 *
 * 当前只负责循环绘制背景和英雄机，不包含触摸、敌机、子弹、碰撞或计分逻辑。
 */
public class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final String TAG = "AircraftWarGame"; // 日志标记

    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Bitmap backgroundImage;
    private final Bitmap heroImage;

    private volatile boolean running;
    private Thread renderThread; // 渲染子线程
    private boolean canvasStateLogged;

    public BaseGame(Context context) {
        super(context);

        ImageManager imageManager = ImageManager.getInstance();
        backgroundImage = imageManager.get(ImageType.NORMAL_BACKGROUND);
        heroImage = imageManager.get(ImageType.HERO);

        getHolder().addCallback(this);
        getHolder().setFormat(PixelFormat.RGBA_8888);
        // 让 SurfaceView 位于应用窗口上层，避免全屏窗口背景遮挡游戏画面。
        setZOrderOnTop(true);
        setFocusable(true);
        setBackgroundColor(Color.BLACK);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        Log.d(TAG, "surface创建");
        startRenderThread();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        Log.d(TAG, "surface销毁");
        stopRenderThread();
    }

    @SuppressLint("ThreadConstraint")
    private synchronized void startRenderThread() {
        if (renderThread != null) {
            return;
        }
        running = true;
        renderThread = new Thread(this, "aircraft-game-loop");
        renderThread.start();
    }

    private synchronized void stopRenderThread() {
        running = false;
        Thread thread = renderThread;
        renderThread = null;
        if (thread == null) {
            return;
        }
        try {
            thread.join(1000);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    // 渲染线程的计时逻辑
    @Override
    public void run() {
        Log.d(TAG, "游戏循环启动");
        int frameCount = 0;
        while (running) {
            long frameStart = SystemClock.uptimeMillis();

            try {
                drawFrame();
                frameCount++;
            } catch (Throwable throwable) {
                Log.e(TAG, "游戏循环异常", throwable);
                running = false;
                break;
            }

            long elapsed = SystemClock.uptimeMillis() - frameStart;
            long sleepTime = GameConfig.FRAME_INTERVAL_MS - elapsed;
            if (sleepTime > 0) {
                try {
                    Thread.sleep(sleepTime);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        Log.d(TAG, "游戏循环结束, frames=" + frameCount);
    }

    // 渲染线程的绘图逻辑
    private void drawFrame() {
        SurfaceHolder holder = getHolder();
        Canvas canvas = null;
        try {
            canvas = holder.lockCanvas(); // 获取并锁定 canvas缓冲区
            if (canvas == null) {
                if (!canvasStateLogged) {
                    Log.w(TAG, "lockCanvas 返回 null");
                    canvasStateLogged = true;
                }
                return;
            }
            if (!canvasStateLogged) {
                Log.d(TAG, "lockCanvas 成功");
                canvasStateLogged = true;
            }

            float scaleX = getWidth() / (float) GameConfig.WORLD_WIDTH;
            float scaleY = getHeight() / (float) GameConfig.WORLD_HEIGHT;
            int saveCount = canvas.save(); // 保存 canvas 状态，并在绘制结束后恢复，避免缩放不断累加
            canvas.scale(scaleX, scaleY, 0, 0);

            canvas.drawBitmap(backgroundImage, 0, 0, bitmapPaint);

            float heroX = (GameConfig.WORLD_WIDTH - heroImage.getWidth()) / 2f;
            float heroY = GameConfig.WORLD_HEIGHT - heroImage.getHeight() - 8f;
            canvas.drawBitmap(heroImage, heroX, heroY, bitmapPaint);

            canvas.restoreToCount(saveCount);
        } catch (RuntimeException exception) {
            Log.e(TAG, "绘制失败", exception);
        } finally {
            if (canvas != null) {
                holder.unlockCanvasAndPost(canvas);
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopRenderThread();
        super.onDetachedFromWindow();
    }
}
