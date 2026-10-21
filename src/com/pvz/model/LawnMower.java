package com.pvz.model;

import com.pvz.base.GameObject;
import javax.swing.ImageIcon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;

/**
 * 小推车：停在草坪左侧。该行僵尸走到车前时自动启动，
 * 一路向右碾压，清空这条路上的所有僵尸。
 */
public class LawnMower extends GameObject {
    private static final int SPEED = 9; // 启动后每帧向右推进的像素

    private final int row;
    private final int finishX;   // 超过这个 X 就认为已经开到另一头
    private boolean launched = false;

    public LawnMower(int x, int y, int row, int finishX) {
        super(x, y, 70, 57, 1);
        this.row = row;
        this.finishX = finishX;
        try {
            this.currentImage = new ImageIcon(
                    getClass().getResource("/com/pvz/set_background/LawnCleaner.png")).getImage();
        } catch (Exception e) {
            System.err.println("LawnCleaner.png 加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        if (launched) {
            this.x += SPEED;
        }
    }

    public void launch() {
        this.launched = true;
    }

    public boolean isLaunched() {
        return launched;
    }

    public boolean isFinished() {
        return launched && x > finishX;
    }

    public int getRow() {
        return row;
    }

    /** 车头（右边缘）的 X 坐标，用于判断碾到了哪些僵尸 */
    public int getFrontX() {
        return x + width;
    }

    @Override
    public void draw(Graphics2D g2, Component observer) {
        if (launched) {
            // 车尾扬起的尘土特效
            g2.setColor(new Color(205, 195, 165, 140));
            for (int i = 1; i <= 3; i++) {
                int size = 10 + i * 5;
                g2.fillOval(x - i * 15, y + height - size - 2, size, size);
            }
        }
        super.draw(g2, observer);
    }
}
