package com.pvz.base;

import java.awt.Component;

import java.awt.Graphics2D;
import java.awt.Image;

public abstract class GameObject {
    protected int x, y;          // 屏幕坐标
    protected int width, height;  // 宽高
    protected int hp;             // 当前生命值
    protected int maxHp;          // 初始生命值（用于计算“被吃掉需要多久”）
    protected boolean alive = true;
    protected Image currentImage;        // 对应的渲染图片

    public GameObject(int x, int y, int width, int height, int hp) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.hp = hp;
        this.maxHp = hp;
    }

    // 每个游戏对象需要实现的每一帧数据更新逻辑
    public abstract void update();

   /**
     * 渲染方法：传入 observer (即 GamePanel) 是 GIF 自动播放的关键！
     */
    public void draw(Graphics2D g2, Component observer) {
        if (currentImage != null && alive) {
            g2.drawImage(currentImage, x, y, width, height, observer);
        }
    }

    public boolean isAlive() {
        return alive && hp > 0;
    }
    
// Getters & Setters
    public int getX() { return x; }
    public int getY() { return y; }
    public void setAlive(boolean alive) { this.alive = alive; }

  
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getHp() { return hp; }
    public int getMaxHp() { return maxHp; }
}
