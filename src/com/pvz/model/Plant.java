package com.pvz.model;

import com.pvz.base.GameObject;

import java.util.List;

public abstract class Plant extends GameObject {
    public static final int DRAW_SIZE = 64; // 植物统一绘制尺寸

    protected int row; // 所在网格行 (0-4)
    protected int col; // 所在网格列 (0-8)

    public Plant(int x, int y, int width, int height, int hp, int row, int col) {
        super(x, y, width, height, hp);
        this.row = row;
        this.col = col;
    }

    public void takeDamage(int damage) {
        this.hp -= damage;
        if (this.hp <= 0) {
            this.hp = 0;
            this.alive = false;
        }
    }

    public int getRow() { return row; }
    public int getCol() { return col; }

    /**
     * 每帧和僵尸列表交互。
     * 豌豆射手、向日葵仍然走 GamePanel 里的专用逻辑；
     * 大嘴花、樱桃炸弹、寒冰菇、火爆辣椒这类需要“看到僵尸才能行动”的植物重写这里。
     */
    public void onTick(List<Zombie> zombies) {
    }

    /**
     * 被僵尸咬到时触发（大蒜靠这个把僵尸赶到相邻行）。
     */
    public void onBitten(Zombie zombie) {
    }
}