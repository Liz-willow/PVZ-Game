package com.pvz.model.plant;

import javax.swing.ImageIcon;

import com.pvz.model.Pea;
import com.pvz.model.Plant;
import com.pvz.model.Zombie;

import java.util.List;

/**
 * 豌豆射手：种下后，只要同一行右侧有僵尸，就每隔 1.4 秒发射一颗豌豆
 */
public class PeaShooter extends Plant {
    public static final int COST = 100;              // 种植所需阳光
    private static final long SHOOT_INTERVAL_MS = 1400; // 射击间隔
    private static final int MUZZLE_OFFSET_X = 38;   // 枪口相对植物左上角的偏移
    private static final int MUZZLE_OFFSET_Y = 13;

    private long lastShootTime = 0; // 上次射击时间，0 表示还没开过火

    public PeaShooter(int x, int y, int row, int col) {
        // 血量 300
        super(x, y, DRAW_SIZE, DRAW_SIZE, 300, row, col);
        try {
            this.currentImage = new ImageIcon(
                    getClass().getResource("/com/pvz/plant/PeaShooter/Peashooter.gif")).getImage();
        } catch (Exception e) {
            System.err.println("Peashooter.gif 加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        // 射击节奏由 tryShoot() 控制，这里不需要逐帧处理
    }

    /**
     * 尝试发射一颗豌豆。
     * 返回 null 表示还在冷却中，或者这一行前方没有僵尸。
     */
    public Pea tryShoot(List<Zombie> zombies) {
        long now = System.currentTimeMillis();
        if (now - lastShootTime < SHOOT_INTERVAL_MS) {
            return null;
        }
        if (!hasZombieAhead(zombies)) {
            return null;
        }

        lastShootTime = now;
        return new Pea(x + MUZZLE_OFFSET_X, y + MUZZLE_OFFSET_Y, row);
    }

     /* 同一行、且判定框右边缘越过枪口的存活僵尸才算目标：
     * 这样正在晴咬自己（身体趴在植物上）的僵尸也会被算进去，被吃时不会停火
     */
    private boolean hasZombieAhead(List<Zombie> zombies) {
        for (Zombie z : zombies) {
            if (z.isTargetable() && z.getRow() == row && z.getHitRightX() > x + MUZZLE_OFFSET_X) {
                return true;
            }
        }
        return false;
    }
}
