package com.pvz.model;

import javax.swing.ImageIcon;

public class SunFlower extends Plant {

    public SunFlower(int x, int y, int row, int col) {
        // 向日葵血量设置为 300，占用网格宽高约为 80x80
        super(x, y, 80, 80, 300, row, col);
        try {
            // 加载你目录下的 SunFlower.gif
            this.currentImage = new ImageIcon(getClass().getResource("/com/pvz/plant/SunFlower/SunFlower.gif")).getImage();
        } catch (Exception e) {
            System.err.println("SunFlower.gif 加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        // 可以在这里拓展生产阳光的 Timer 逻辑
    }
}