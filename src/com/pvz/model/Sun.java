package com.pvz.model;

import javax.swing.ImageIcon;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Image;

/**
 * 阳光：向日葵产出（原版中天空也会掉落）。
 * 从植物头顶出现 -> 缓缓落到草坪 -> 停留一段时间后消失；
 * 点击后飞向左上角阳光计数器并折算成 25 点阳光。
 */
public class Sun {
    public static final int VALUE = 25;
    public static final int SIZE = 44;

    private static final double FALL_SPEED = 0.7;    // 每帧下落像素
    private static final long REST_LIFE_MS = 9000;    // 落地后 9 秒内没被点走就消失
    private static final double COLLECT_SPEED = 22;   // 被点击后飞向计数器的速度
    private static final int CLICK_PADDING = 8;       // 点击判定放宽，手感更接近原版

    private static Image sunImage;

    static {
        try {
            sunImage = new ImageIcon(Sun.class.getResource("/com/pvz/plant/SunFlower/sun.gif")).getImage();
        } catch (Exception e) {
            System.err.println("sun.gif 加载失败！");
            e.printStackTrace();
        }
    }

    private enum State { FALLING, RESTING, COLLECTING }

    private double x;
    private double y;
    private final double targetY; // 落地高度
    private final double fallSpeed; // 每帧下落像素
    private State state = State.FALLING;
    private long landTime = 0;
    private int collectTargetX, collectTargetY;
    private boolean collected = false;
    private boolean expired = false;

    /**
     * @param x       阳光左上角 X
     * @param spawnY  出现时的 Y（植物头顶）
     * @param targetY 落地时的 Y
     */
    public Sun(int x, int spawnY, int targetY) {
        this(x, spawnY, targetY, FALL_SPEED);
    }

    /**
     * @param fallSpeed 每帧下落像素。天空自然掉落的阳光从屏幕顶部落到草坪，
     *                  用比向日葵产出的稍快一点的速度，不然要飘十几秒。
     */
    public Sun(int x, int spawnY, int targetY, double fallSpeed) {
        this.x = x;
        this.y = spawnY;
        this.targetY = targetY;
        this.fallSpeed = fallSpeed;
    }

    public void update() {
        switch (state) {
            case FALLING:
                y += fallSpeed;
                if (y >= targetY) {
                    y = targetY;
                    state = State.RESTING;
                    landTime = System.currentTimeMillis();
                }
                break;

            case RESTING:
                if (System.currentTimeMillis() - landTime >= REST_LIFE_MS) {
                    expired = true;
                }
                break;

            case COLLECTING:
                moveToCounter();
                break;
        }
    }

    private void moveToCounter() {
        double dx = collectTargetX - x;
        double dy = collectTargetY - y;
        double distance = Math.sqrt(dx * dx + dy * dy);

        if (distance <= COLLECT_SPEED) {
            collected = true; // 飞到计数器，这一帧加上阳光
            return;
        }
        x += dx / distance * COLLECT_SPEED;
        y += dy / distance * COLLECT_SPEED;
    }

    /** 点击后开始飞向阳光计数器 */
    public void startCollect(int targetX, int targetY) {
        if (collected || expired || state == State.COLLECTING) return;
        this.state = State.COLLECTING;
        this.collectTargetX = targetX;
        this.collectTargetY = targetY;
    }

    /** 鼠标是否点在这颗阳光上（下落和停留阶段都可点） */
    public boolean contains(int mouseX, int mouseY) {
        if (collected || expired || state == State.COLLECTING) return false;
        return mouseX >= x - CLICK_PADDING && mouseX <= x + SIZE + CLICK_PADDING
                && mouseY >= y - CLICK_PADDING && mouseY <= y + SIZE + CLICK_PADDING;
    }

    public void draw(Graphics2D g2, Component observer) {
        if (sunImage != null) {
            g2.drawImage(sunImage, (int) x, (int) y, SIZE, SIZE, observer);
        }
    }

    public boolean isCollected() {
        return collected;
    }

    public boolean isExpired() {
        return expired;
    }
}
