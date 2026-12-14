package com.pvz.model.plant;

import javax.swing.ImageIcon;
import java.awt.Image;
import java.util.List;

import com.pvz.model.Plant;
import com.pvz.model.Zombie;

/**
 * 火爆辣椒：引信烧完瞬间点燃整条草坪，消灭同一行所有僵尸。
 * 一次性植物，火焰播完自己消失。
 */
public class Jalapeno extends Plant {

    public static final int COST = 125;

    private static final int HP = 200;
    private static final int FUSE_MS = 900; // 引信时间
    private static final int FIRE_MS = 800; // 火焰动画时长

    // JalapenoAttack.gif 是 755x131 的整行火焰，横向铺满草坪
    private static final int FIRE_X = 250;
    private static final int FIRE_W = 750;
    private static final int FIRE_H = 130;

    private Image idleGif;
    private Image fireGif;

    private final int baseY; // 种植时格子中心 Y，用来把火焰对齐到这一行地面
    private long fireTime;
    private long fireEndTime = 0;
    private boolean fired = false;

    public Jalapeno(int x, int y, int row, int col) {
        // 素材 68x89，按比例缩放并把底部对齐格子中心
        super(x - (62 - DRAW_SIZE) / 2, y - (81 - DRAW_SIZE) / 2, 62, 81, HP, row, col);
        this.baseY = y;
        this.fireTime = System.currentTimeMillis() + FUSE_MS;
        try {
            String path = "/com/pvz/plant/Jalapeno/";
            this.idleGif = new ImageIcon(getClass().getResource(path + "Jalapeno.gif")).getImage();
            this.fireGif = new ImageIcon(getClass().getResource(path + "JalapenoAttack.gif")).getImage();
            this.currentImage = idleGif;
        } catch (Exception e) {
            System.err.println("火爆辣椒素材加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        // 引信和火焰在 onTick 里处理
    }

    @Override
    public void onTick(List<Zombie> zombies) {
        long now = System.currentTimeMillis();

        if (!fired && now >= fireTime) {
            fired = true;

            // 换成铺满整行的火焰图
            this.x = FIRE_X;
            this.y = baseY - 48;
            this.width = FIRE_W;
            this.height = FIRE_H;
            this.currentImage = fireGif;

            for (Zombie z : zombies) {
                if (z.isTargetable() && z.getRow() == row) {
                    z.takeBoomDamage();
                }
            }

            fireEndTime = now + FIRE_MS;
            return;
        }

        if (fired && now >= fireEndTime) {
            this.alive = false;
        }
    }
}
