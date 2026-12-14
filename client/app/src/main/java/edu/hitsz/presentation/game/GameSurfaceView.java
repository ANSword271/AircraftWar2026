package edu.hitsz.presentation.game;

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

import edu.hitsz.domain.gameplay.Game;
import edu.hitsz.domain.gameplay.GameConfig;
import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.domain.gameplay.GameEventListener;
import edu.hitsz.domain.gameplay.entity.AbstractFlyingObject;
import edu.hitsz.infrastructure.audio.GameAudioManager;
import edu.hitsz.infrastructure.graphics.ImageManager;
import edu.hitsz.infrastructure.graphics.ImageType;

/**
 * 单人和联机模式共用的 SurfaceView 游戏循环模板。
 * 模板负责线程、输入、更新顺序、缩放和基础对象绘制；
 * 具体模式只在钩子中实现分数上报、结算、HUD 和覆盖层。
 */
public abstract class GameSurfaceView extends SurfaceView
        implements SurfaceHolder.Callback, Runnable {

    private static final String TAG = "AircraftWarGameView";

    private final Game game;
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GameAudioManager audioManager;
    private final ImageManager imageManager;

    private volatile boolean running;
    private Thread renderThread;
    private boolean canvasStateLogged;

    private volatile boolean touchPending;
    private volatile int touchTargetX;
    private volatile int touchTargetY;

    private boolean musicStarted;
    private volatile boolean audioReleased;
    private volatile boolean terminated;

    protected GameSurfaceView(Context context, Game game) {
        super(context);
        if (game == null) {
            throw new IllegalArgumentException("游戏模型不能为空");
        }
        ImageManager.initialize(context);
        imageManager = ImageManager.getInstance();
        audioManager = GameAudioManager.acquire(context);
        this.game = game;
        installGameEventListener();
        this.game.start();

        getHolder().addCallback(this); // 注册回调
        getHolder().setFormat(PixelFormat.RGBA_8888); // 设置像素格式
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

    // region: SurfaceView 生命周期
    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        if (terminated) {
            return;
        }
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
        if (!audioReleased) {
            audioManager.pauseGameMusic();
        }
        stopRenderThread();
    }

    @Override
    protected void onDetachedFromWindow() {
        shutdownGame();
        super.onDetachedFromWindow();
    }

    /**
     * 停止游戏循环并释放音频资源，可重复调用。
     */
    public final void shutdownGame() {
        if (terminated) {
            return;
        }
        terminated = true;
        stopRenderThread();
        if (!audioReleased) {
            audioReleased = true;
            audioManager.stopGameMusic();
            audioManager.release();
        }
    }
    // endregion

    // region: 渲染线程
    @SuppressLint("ThreadConstraint")
    private synchronized void startRenderThread() {
        if (renderThread != null || terminated) {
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

    @Override
    public final void run() {
        Log.d(TAG, "游戏循环启动");
        int frameCount = 0;
        while (running) {
            long frameStart = SystemClock.uptimeMillis();
            try {
                applyPendingTouch();
                game.update();
                onFrameUpdated(game);
                drawFrame();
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

    private void applyPendingTouch() {
        if (!touchPending) {
            return;
        }
        game.getHeroAircraft().moveTo(touchTargetX, touchTargetY);
        touchPending = false;
    }
    // endregion

    // region: 通用绘制
    private void drawFrame() {
        SurfaceHolder holder = getHolder();
        Canvas canvas = null;
        try {
            canvas = holder.lockCanvas();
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
            int saveCount = canvas.save();
            try {
                canvas.scale(scaleX, scaleY, 0, 0);
                drawBackground(canvas);
                drawObjects(canvas, game.getEnemyBullets());
                drawObjects(canvas, game.getHeroBullets());
                drawObjects(canvas, game.getEnemyAircrafts());
                drawObjects(canvas, game.getProps());
                drawObject(canvas, game.getHeroAircraft());

                drawHud(canvas, game);
                drawOverlay(canvas, game);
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
        ImageType backgroundType;
        switch (game.getDifficulty()) {
            case EASY:
                backgroundType = ImageType.EASY_BACKGROUND;
                break;
            case NORMAL:
                backgroundType = ImageType.NORMAL_BACKGROUND;
                break;
            case HARD:
                backgroundType = ImageType.HARD_BACKGROUND;
                break;
            default:
                throw new IllegalStateException("未支持的背景类型: " + game.getDifficulty());
        }
        Bitmap background = imageManager.get(backgroundType);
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
            bitmap = imageManager.get(object);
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
    // endregion

    // region: 触摸输入
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                Log.d(TAG, "触摸按下: " + event.getX() + "," + event.getY());
            case MotionEvent.ACTION_MOVE:
                int width = getWidth();
                int height = getHeight();
                if (width <= 0 || height <= 0) {
                    return false;
                }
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

    // region: 钩子函数
    /**
     * 每帧 game.update() 完成后执行，单机在此通知结算，联机在此上报分数和阵亡。
     */
    protected abstract void onFrameUpdated(Game game);

    protected abstract void drawHud(Canvas canvas, Game game);

    protected void drawOverlay(Canvas canvas, Game game) {
    }
    // endregion

    // region: 提供给子类的辅助函数
    protected final Game getGame() {
        return game;
    }

    protected final void playGameOverSound() {
        if (!audioReleased) {
            audioManager.playGameOver();
        }
    }
    // endregion
}
