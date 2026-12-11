package edu.hitsz.application.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.List;

import edu.hitsz.application.GameConfig;
import edu.hitsz.music.GameAudioManager;
import edu.hitsz.basic.AbstractFlyingObject;

/**
 * SurfaceView 游戏循环和输入处理。
 * 子线程负责游戏更新与 Canvas 绘制，不直接操作 Activity 控件。
 */
public class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    /**
     * 游戏结束通知回调，保证只触发一次。
     */
    public interface OnGameOverListener {
        void onGameOver(int score);
    }


    private static final String TAG = "AircraftWarGame"; // 日志标记

    private final Game game;
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /**
     * 游戏结束时的暗色遮盖Paint
     */
    private final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private volatile boolean running;
    private Thread renderThread; // SurfaceView子线程
    private boolean canvasStateLogged;

    private volatile boolean touchPending;
    private volatile int touchTargetX;
    private volatile int touchTargetY;
    private final GameAudioManager audioManager;
    private OnGameOverListener onGameOverListener;
    private boolean gameOverNotified;
    private boolean musicStarted;
    private volatile boolean audioReleased;


    // 默认启动正常难度对局
    public BaseGame(Context context) {
        this(context, new NormalGame());
    }

    public BaseGame(Context context, Game game) {
        super(context);
        audioManager = GameAudioManager.acquire(context);
        this.game = game;
        installGameEventListener();
        this.game.start();

        getHolder().addCallback(this);
        getHolder().setFormat(PixelFormat.RGBA_8888);
        // 让 SurfaceView 位于应用窗口上层，避免全屏窗口背景遮挡游戏画面。
        setZOrderOnTop(true);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setBackgroundColor(Color.BLACK);

        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(22);
        textPaint.setShadowLayer(3, 0, 0, Color.BLACK);

        overlayPaint.setColor(Color.argb(170, 0, 0, 0));
    }

    private void installGameEventListener() {
        game.setEventListener(new GameEventListener() {
            @Override
            public void onBulletHit() {
                audioManager.playBulletHit();
            }

            @Override
            public void onPropCollected(boolean bomb) {
                if (bomb) {
                    audioManager.playBombExplosion();
                } else {
                    audioManager.playGetSupply();
                }
            }

            @Override
            public void onBossStateChanged(boolean active) {
                post(() -> {
                    if (audioReleased) {
                        return;
                    }
                    if (active) {
                        audioManager.startBossMusic();
                    } else {
                        audioManager.startNormalMusic();
                    }
                });
            }
        });
    }

    // region: SurfaceView回调函数
    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        Log.d(TAG, "surface创建");
        boolean restart = !musicStarted;
        musicStarted = true;
        if (game.isBossActive()) {
            audioManager.startBossMusic(restart);
        } else {
            audioManager.startNormalMusic(restart);
        }
        startRenderThread();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        Log.d(TAG, "surface改变: format=" + format + ", size=" + width + "x" + height);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        Log.d(TAG, "surface销毁");
        audioManager.pauseGameMusic();
        stopRenderThread();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopRenderThread();
        audioManager.stopGameMusic();
        if (!audioReleased) {
            audioReleased = true;
            audioManager.release();
        }
        super.onDetachedFromWindow();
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
    // endregion

    // region: SurfaceView子线程具体运行逻辑
    @Override
    public void run() {
        Log.d(TAG, "游戏循环启动");
        int frameCount = 0;
        while (running) {
            long frameStart = SystemClock.uptimeMillis();

            try {
                applyPendingTouch();
                game.update();
                drawFrame();
                notifyGameOverIfNeeded();
                frameCount++;
                if (frameCount == 1) {
                    Log.d(TAG, "首帧绘制完成, surface=" + getWidth() + "x" + getHeight());
                }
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

    /**
     * 应用暂存的HeroAircraft位置变动，统一在帧开头执行
     */
    private void applyPendingTouch() {
        if (!touchPending) {
            return;
        }
        game.getHeroAircraft().moveTo(touchTargetX, touchTargetY);
        touchPending = false;
    }

    /* 页面绘制逻辑 */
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
            try {
                // 将游戏虚拟坐标转换为设备真实坐标
                canvas.scale(scaleX, scaleY, 0, 0);

                drawBackground(canvas);
                drawObjects(canvas, game.getEnemyBullets());
                drawObjects(canvas, game.getHeroBullets());
                drawObjects(canvas, game.getEnemyAircrafts());
                drawObjects(canvas, game.getProps());
                drawObject(canvas, game.getHeroAircraft());

                drawHud(canvas);
                if (game.isGameOver()) {
                    drawGameOver(canvas);
                }
            } finally {
                canvas.restoreToCount(saveCount);
            }
        } catch (RuntimeException exception) {
            Log.e(TAG, "绘制失败", exception);
        } finally {
            if (canvas != null) {
                holder.unlockCanvasAndPost(canvas);
            }
        }
    }

    private void drawBackground(Canvas canvas) {
        Bitmap background = game.getBackground();
        if (background == null) {
            Log.e(TAG, "获取游戏背景失败");
            return;
        }
        int top = game.getBackgroundTop();
        canvas.drawBitmap(background, 0, top - GameConfig.WORLD_HEIGHT, bitmapPaint);
        canvas.drawBitmap(background, 0, top, bitmapPaint);
    }

    private void drawObjects(Canvas canvas, List<? extends AbstractFlyingObject> objects) {
        for (AbstractFlyingObject object : objects) {
            drawObject(canvas, object);
        }
    }

    private void drawObject(Canvas canvas, AbstractFlyingObject object) {
        Bitmap bitmap;
        try {
            bitmap = object.getImage();
        } catch (RuntimeException exception) {
            Log.e(TAG, "获取对象图片异常: " + object.getClass().getName(), exception);
            return;
        }

        if (bitmap == null) {
            Log.w(TAG, "对象图片为空: " + object.getClass().getName());
            return;
        }

        canvas.drawBitmap(
                bitmap,
                object.getLocationX() - bitmap.getWidth() / 2f,
                object.getLocationY() - bitmap.getHeight() / 2f,
                bitmapPaint
        );
    }

    private void drawHud(Canvas canvas) {
        canvas.drawText("SCORE: " + game.getScoreValue(), 10, 25, textPaint);
        canvas.drawText("LIFE: " + game.getHeroHp(), 10, 50, textPaint);
    }

    private void drawGameOver(Canvas canvas) {
        canvas.drawRect(0, 0, GameConfig.WORLD_WIDTH, GameConfig.WORLD_HEIGHT, overlayPaint);
        textPaint.setTextSize(48);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(
                "GAME OVER",
                GameConfig.WORLD_WIDTH / 2f,
                GameConfig.WORLD_HEIGHT / 2f,
                textPaint
        );
        textPaint.setTextSize(22);
        canvas.drawText(
                "SCORE: " + game.getScoreValue(),
                GameConfig.WORLD_WIDTH / 2f,
                GameConfig.WORLD_HEIGHT / 2f + 45,
                textPaint
        );
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(22);
    }

    /* 游戏结束逻辑 */
    public void setOnGameOverListener(OnGameOverListener listener) {
        this.onGameOverListener = listener;
    }

    private void notifyGameOverIfNeeded() {
        if (gameOverNotified || !game.isGameOver()) {
            return;
        }
        gameOverNotified = true;
        OnGameOverListener listener = onGameOverListener;
        if (listener == null) {
            return;
        }
        int score = game.getScoreValue();
        post(() -> {
            audioManager.playGameOver();
            listener.onGameOver(score);
        });
    }
    // endregion

    // region: 触摸输入处理相关逻辑
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            // 按下后与移动事件使用同一套坐标更新逻辑
            case MotionEvent.ACTION_DOWN:
                Log.d(TAG, "触摸按下: " + event.getX() + "," + event.getY());
            // 触发移动事件时不直接修改HeroAircraft位置，而是先暂存目标位置再统一在帧开头修改。
            // 确保HeroAircraft的坐标更新与其他对象一起在SurfaceView子线程中进行。
            case MotionEvent.ACTION_MOVE:
                int width = getWidth();
                int height = getHeight();
                if (width <= 0 || height <= 0) {
                    return false;
                }
                // 将触摸真实坐标转换为游戏虚拟坐标
                touchTargetX = (int) (event.getX() / width * GameConfig.WORLD_WIDTH);
                touchTargetY = (int) (event.getY() / height * GameConfig.WORLD_HEIGHT);
                touchPending = true;
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }
    // endregion
}

