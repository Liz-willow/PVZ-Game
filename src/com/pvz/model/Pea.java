package com.pvz.model;

import javax.swing.ImageIcon;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Image;

/**
 * 豌豆子弹：从豌豆射手口中发出，向右飞行，命中同排僵尸后造成伤害
 */
public class Pea {
    public static final int WIDTH = 26;   // 绘制到屏幕上的宽
    public static final int HEIGHT = 26;  // 绘制到屏幕上的高
    public static final int DAMAGE = 20;  // 单发伤害（普通僵尸 270 血 ≈ 14 发）
    private static final int SPEED = 7;   // 每帧向右移动像素
    private static final int FRAME_TICKS = 6; // 每 6 帧切换一次子弹帧

    // 两张子弹图只加载一次，所有豌豆共享
    private static Image frame0;
    private static Image frame1;

    static {
        try {
            frame0 = new ImageIcon(Pea.class.getResource("/com/pvz/plant/PeaShooter/PB00.gif")).getImage();
            frame1 = new ImageIcon(Pea.class.getResource("/com/pvz/plant/PeaShooter/PB01.gif")).getImage();
        } catch (Exception e) {
            System.err.println("豌豆子弹资源加载失败！");
            e.printStackTrace();
        }
    }

    private int x;
    private int y;
    private final int row;
    private int tick = 0;
    private boolean alive = true;

    public Pea(int x, int y, int row) {
        this.x = x;
        this.y = y;
        this.row = row;
    }

    public void update() {
        this.x += SPEED;
        this.tick++;
    }

    public void draw(Graphics2D g2, Component observer) {
        if (!alive) return;

        boolean firstFrame = (tick / FRAME_TICKS) % 2 == 0;
        Image img = firstFrame ? frame0 : frame1;
        if (img == null) return;

        // PB00 / PB01 的豌豆分别画在画布的两侧，这里裁剪出实际内容再绘制，
        // 否则两张图交替时豌豆会左右跳动。
        if (firstFrame) {
            g2.drawImage(img, x, y, x + WIDTH, y + HEIGHT, 28, 5, 52, 29, observer);
        } else {
            g2.drawImage(img, x, y, x + WIDTH, y + HEIGHT, 4, 4, 28, 28, observer);
        }
    }

    public void kill() {
        this.alive = false;
    }

    public boolean isAlive() {
        return alive;
    }

    public int getX() {
        return x;
    }

    public int getRow() {
        return row;
    }

    public int getDamage() {
        return DAMAGE;
    }
}
