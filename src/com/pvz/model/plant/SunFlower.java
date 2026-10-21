package com.pvz.model.plant;

import javax.swing.ImageIcon;

import com.pvz.model.Plant;
import com.pvz.model.Sun;

public class SunFlower extends Plant {

    public static final int COST = 50; // 种植所需阳光

    //产生太阳的节奏，以及后续产出间隔
    private static final long FIRST_PRODUCE_MS = 5000;
    private static final long PRODUCE_INTERVAL_MS = 10250;

    private long nextProduceTime;

    public SunFlower(int x, int y, int row, int col) {
        // 向日葵血量设置为 300
        super(x, y, DRAW_SIZE, DRAW_SIZE, 300, row, col);
        try {
            // 草坪使用 SunFlower1.gif 动画
            this.currentImage = new ImageIcon(getClass().getResource("/com/pvz/plant/SunFlower/SunFlower1.gif")).getImage();
        } catch (Exception e) {
            System.err.println("SunFlower1.gif 加载失败！");
            e.printStackTrace();
        }
        this.nextProduceTime = System.currentTimeMillis() + FIRST_PRODUCE_MS;
    }

    @Override
    public void update() {
        // 产出节奏由 tryProduceSun() 控制
    }

    /**
     * 到时间就产出一颗阳光，否则返回 null。
     * 阳光从花头位置出现，缓缓落到植物脚下。
     */
    public Sun tryProduceSun() {
        long now = System.currentTimeMillis();
        if (now < nextProduceTime) {
            return null;
        }

        // 加一点随机浮动，避免多株向日葵同时吐阳光
        nextProduceTime = now + PRODUCE_INTERVAL_MS + (long) (Math.random() * 2000);

        int sunX = x + width / 2 - Sun.SIZE / 2;
        int spawnY = y - 6;
        int landY = y + height - Sun.SIZE + 4;
        return new Sun(sunX, spawnY, landY);
    }
}
