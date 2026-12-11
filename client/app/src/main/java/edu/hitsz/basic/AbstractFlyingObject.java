package edu.hitsz.basic;

import android.graphics.Bitmap;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;

/**
 * 可飞行对象基类。
 */
public abstract class AbstractFlyingObject {

    protected int locationX;
    protected int locationY;
    protected int speedX;
    protected int speedY;

    protected Bitmap image;
    protected int width = -1;
    protected int height = -1;
    protected boolean isValid = true;

    // 冰冻剩余帧数。大于 0 时对象暂停移动。
    protected int freezeFrames = 0;

    protected AbstractFlyingObject() {
    }

    protected AbstractFlyingObject(int locationX, int locationY, int speedX, int speedY) {
        this.locationX = locationX;
        this.locationY = locationY;
        this.speedX = speedX;
        this.speedY = speedY;
    }

    /**
     * 根据速度移动，碰到左右边界时反向。
     */
    public void forward() {
        if (freezeFrames > 0) {
            freezeFrames--;
            return;
        }

        locationX += speedX;
        locationY += speedY;

        if (locationX <= 0 || locationX >= GameConfig.WORLD_WIDTH) {
            speedX = -speedX;
            locationX = Math.max(0, Math.min(locationX, GameConfig.WORLD_WIDTH));
        }
    }

    /**
     * 碰撞检测。
     */
    public boolean crash(AbstractFlyingObject flyingObject) {
        int factor = this instanceof AbstractAircraft ? 2 : 1;
        int otherFactor = flyingObject instanceof AbstractAircraft ? 2 : 1;

        int otherX = flyingObject.getLocationX();
        int otherY = flyingObject.getLocationY();
        int otherWidth = flyingObject.getWidth();
        int otherHeight = flyingObject.getHeight();

        return otherX + (otherWidth + getWidth()) / 2 > locationX
                && otherX - (otherWidth + getWidth()) / 2 < locationX
                && otherY + (otherHeight / otherFactor + getHeight() / factor) / 2 > locationY
                && otherY - (otherHeight / otherFactor + getHeight() / factor) / 2 < locationY;
    }

    public void applyFreeze(int frames) {
        freezeFrames = Math.max(freezeFrames, frames);
    }

    public int getLocationX() {
        return locationX;
    }

    public int getLocationY() {
        return locationY;
    }

    public void setLocation(double locationX, double locationY) {
        this.locationX = (int) locationX;
        this.locationY = (int) locationY;
    }

    public int getSpeedX() {
        return speedX;
    }

    public int getSpeedY() {
        return speedY;
    }

    public Bitmap getImage() {
        if (image == null) {
            image = ImageManager.getInstance().get(this);
        }
        return image;
    }

    public int getWidth() {
        if (width == -1) {
            Bitmap currentImage = getImage();
            if (currentImage == null) {
                throw new IllegalStateException("对象没有配置图片: " + getClass().getSimpleName());
            }
            width = currentImage.getWidth();
        }
        return width;
    }

    public int getHeight() {
        if (height == -1) {
            Bitmap currentImage = getImage();
            if (currentImage == null) {
                throw new IllegalStateException("对象没有配置图片: " + getClass().getSimpleName());
            }
            height = currentImage.getHeight();
        }
        return height;
    }

    public void setSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public void vanish() {
        isValid = false;
    }

    public boolean notValid() {
        return !isValid;
    }
}
