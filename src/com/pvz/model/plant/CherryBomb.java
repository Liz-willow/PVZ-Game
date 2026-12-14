package com.pvz.model.plant;

import javax.swing.ImageIcon;
import java.awt.Image;
import java.util.List;

import com.pvz.model.Plant;
import com.pvz.model.Zombie;

/**
 * 樱桃炸弹：种下后引信烧约 1 秒，然后炸掉周围 3x3 格内的所有僵尸。
 * 一次性植物，炸完自己消失。
 */
public class CherryBomb extends Plant {

    public static final int COST = 150;

    private static final int HP = 200;
    private static final int FUSE_MS = 1000; // 引信时间
    private static final int BOOM_MS = 600;  // 爆炸动画停留时间

    // 樱桃素材 112x81，按原比例缩放
    private static final int BOMB_W = 70;
    private static final int BOMB_H = 51;
    // 爆炸素材 213x196，直接放大到比一个格子大一圈
    private static final int BOOM_W = 160;
    private static final int BOOM_H = 147;
    private static final int RADIUS_X = 125; // 横向杀伤半径（约 3 格）

    private final int centerX;
    private final int centerY;

    private Image bombGif;
    private Image boomGif;

    private long explodeTime;
    private long boomEndTime = 0;
    private boolean exploded = false;

    public CherryBomb(int x, int y, int row, int col) {
        super(x - (BOMB_W - DRAW_SIZE) / 2, y - (BOMB_H - DRAW_SIZE) / 2,
                BOMB_W, BOMB_H, HP, row, col);
        // 爆心就是格子中心，用传入的格子坐标算，不受上面绘制偏移影响
        this.centerX = x + DRAW_SIZE / 2;
        this.centerY = y + DRAW_SIZE / 2;
        this.explodeTime = System.currentTimeMillis() + FUSE_MS;
        try {
            String path = "/com/pvz/plant/CherryBomb/";
            this.bombGif = new ImageIcon(getClass().getResource(path + "CherryBomb.gif")).getImage();
            this.boomGif = new ImageIcon(getClass().getResource(path + "Boom.gif")).getImage();
            this.currentImage = bombGif;
        } catch (Exception e) {
            System.err.println("樱桃炸弹素材加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        // 引信和爆炸在 onTick 里处理
    }

    @Override
    public void onTick(List<Zombie> zombies) {
        long now = System.currentTimeMillis();

        if (!exploded && now >= explodeTime) {
            exploded = true;

            // 换成以爆心为中心的大爆炸图
            this.x = centerX - BOOM_W / 2;
            this.y = centerY - BOOM_H / 2;
            this.width = BOOM_W;
            this.height = BOOM_H;
            this.currentImage = boomGif;

            // 3 行 x 横向一圈内全部秒杀
            for (Zombie z : zombies) {
                if (!z.isTargetable()) continue;
                if (Math.abs(z.getRow() - row) > 1) continue;
                if (z.getHitRightX() < centerX - RADIUS_X) continue;
                if (z.getBodyX() > centerX + RADIUS_X) continue;
                z.takeBoomDamage();
            }

            boomEndTime = now + BOOM_MS;
            return;
        }

        if (exploded && now >= boomEndTime) {
            this.alive = false;
        }
    }
}
