package com.pvz.model;

import com.pvz.base.GameObject;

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
}