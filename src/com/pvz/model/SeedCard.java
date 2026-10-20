package com.pvz.model;
import java.awt.Image;


public class SeedCard {
    
    private String name;        // 植物名称
    private int cost;          // 所需阳光 (如 50)
    private Image cardImg;     // 卡片上的植物静态图
    private int cdTotalTime;   // 总冷却时间 (毫秒, 如 7500)
    private long lastUsedTime = -100000; // 上次使用的时间戳

    public SeedCard(String name, int cost, Image cardImg, int cdTotalTimeMs) {
        this.name = name;
        this.cost = cost;
        this.cardImg = cardImg;
        this.cdTotalTime = cdTotalTimeMs;
    }

    // 检查是否还在冷却中
    public boolean isCoolingDown() {
        return System.currentTimeMillis() - lastUsedTime < cdTotalTime;
    }

    // 获取当前 CD 阴影覆盖比例 (0.0 表示无阴影，1.0 表示全黑)
    public double getCoolProgress() {
        long passed = System.currentTimeMillis() - lastUsedTime;
        if (passed >= cdTotalTime) return 0.0;
        return 1.0 - ((double) passed / cdTotalTime);
    }

    // 使用卡片，重置 CD
    public void startCD() {
        this.lastUsedTime = System.currentTimeMillis();
    }

    // Getters ...
    public String getName() { return name; }
    public int getCost() { return cost; }
    public Image getCardImg() { return cardImg; }

}
