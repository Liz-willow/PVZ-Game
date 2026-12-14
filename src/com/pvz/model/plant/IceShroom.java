package com.pvz.model.plant;

import javax.swing.ImageIcon;
import java.awt.Image;
import java.util.List;

import com.pvz.model.Plant;
import com.pvz.model.Zombie;

/**
 * 寒冰菇：经典版里全场冰冻的救场植物。
 * 这里种下后约 0.8 秒炸开，把场上所有僵尸冻住约 5.5 秒，之后自己消失。
 */
public class IceShroom extends Plant {

    public static final int COST = 75;

    private static final int HP = 200;
    private static final int FUSE_MS = 800;    // 生效延迟
    private static final int EFFECT_MS = 600;  // 冰冻动画停留时间
    private static final int FREEZE_FRAMES = 330; // 60fps 下约 5.5 秒

    private static final int DRAW_W = 66;
    private static final int DRAW_H = 60;

    private Image idleGif;
    private Image burstGif;

    private long burstTime;
    private long endTime = 0;
    private boolean burst = false;

    public IceShroom(int x, int y, int row, int col) {
        super(x - (DRAW_W - DRAW_SIZE) / 2, y - (DRAW_H - DRAW_SIZE) / 2,
                DRAW_W, DRAW_H, HP, row, col);
        this.burstTime = System.currentTimeMillis() + FUSE_MS;
        try {
            String path = "/com/pvz/plant/IceShroom/";
            this.idleGif = new ImageIcon(getClass().getResource(path + "IceShroom.gif")).getImage();
            this.burstGif = new ImageIcon(getClass().getResource(path + "IceShroom1.gif")).getImage();
            this.currentImage = idleGif;
        } catch (Exception e) {
            System.err.println("寒冰菇素材加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        // 冰冻逻辑在 onTick 里处理
    }

    @Override
    public void onTick(List<Zombie> zombies) {
        long now = System.currentTimeMillis();

        if (!burst && now >= burstTime) {
            burst = true;
            currentImage = burstGif;

            for (Zombie z : zombies) {
                if (z.isTargetable()) {
                    z.freeze(FREEZE_FRAMES);
                }
            }

            endTime = now + EFFECT_MS;
            return;
        }

        if (burst && now >= endTime) {
            this.alive = false;
        }
    }
}
