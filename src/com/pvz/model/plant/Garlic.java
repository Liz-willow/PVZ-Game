package com.pvz.model.plant;

import javax.swing.ImageIcon;
import java.awt.Image;

import com.pvz.model.Plant;
import com.pvz.model.Zombie;

/**
 * 大蒜：不攻击，被僵尸咬到时把僵尸赶到相邻的一行，自己只掉一点血。
 * 血量 400，被咬三次左右换一次贴图，非常适合把僵尸从危险行支开。
 */
public class Garlic extends Plant {

    public static final int COST = 50;

    private static final int HP = 400;
    private static final int DRAW_W = 60;
    private static final int DRAW_H = 59;

    private Image fullGif;
    private Image hurt1Gif;
    private Image hurt2Gif;

    public Garlic(int x, int y, int row, int col) {
        super(x + (DRAW_SIZE - DRAW_W) / 2, y + (DRAW_SIZE - DRAW_H) / 2,
                DRAW_W, DRAW_H, HP, row, col);
        try {
            String path = "/com/pvz/plant/Garlic/";
            this.fullGif = new ImageIcon(getClass().getResource(path + "Garlic.gif")).getImage();
            this.hurt1Gif = new ImageIcon(getClass().getResource(path + "Garlic_body2.gif")).getImage();
            this.hurt2Gif = new ImageIcon(getClass().getResource(path + "Garlic_body3.gif")).getImage();
            this.currentImage = fullGif;
        } catch (Exception e) {
            System.err.println("大蒜素材加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        double ratio = (double) hp / maxHp;
        Image next = ratio > 2.0 / 3.0 ? fullGif : (ratio > 1.0 / 3.0 ? hurt1Gif : hurt2Gif);
        if (next != null) {
            currentImage = next;
        }
    }

    /**
     * 僵尸咬到大蒜：给它一个换行请求，GamePanel 下一帧会把僵尸挪到相邻行。
     * 最上面一行只能往下，最下面一行只能往上，中间随机。
     */
    @Override
    public void onBitten(Zombie zombie) {
        int direction;
        if (row <= 0) {
            direction = 1;
        } else if (row >= 4) {
            direction = -1;
        } else {
            direction = Math.random() < 0.5 ? -1 : 1;
        }
        zombie.requestLaneShift(direction);
    }
}
