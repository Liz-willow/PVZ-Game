package com.pvz.model.plant;

import javax.swing.ImageIcon;
import java.awt.Image;

import com.pvz.model.Plant;

/**
 * 坚果墙：经典版里最纯粹的肉盾，不攻击，只负责挡在僵尸面前拖时间。
 * 这里给它 1100 点血，僵尸每口 25 点，能扛大约 22 秒。
 * 血量降到 2/3、1/3 以下时换成带裂纹的贴图。
 */
public class WallNut extends Plant {

    public static final int COST = 50;

    private static final int DRAW_W = 64;
    private static final int DRAW_H = 72;
    private static final int HP = 1100;

    private Image fullGif;
    private Image cracked1Gif;
    private Image cracked2Gif;

    public WallNut(int x, int y, int row, int col) {
        // 坚果墙比 64x64 略高，向上偏移让它仍然在格子里居中
        super(x, y - (DRAW_H - DRAW_SIZE) / 2, DRAW_W, DRAW_H, HP, row, col);
        try {
            String path = "/com/pvz/plant/WallNut/";
            this.fullGif = new ImageIcon(getClass().getResource(path + "WallNutWait.gif")).getImage();
            this.cracked1Gif = new ImageIcon(getClass().getResource(path + "Wallnut_cracked1.gif")).getImage();
            this.cracked2Gif = new ImageIcon(getClass().getResource(path + "Wallnut_cracked2.gif")).getImage();
            this.currentImage = fullGif;
        } catch (Exception e) {
            System.err.println("坚果墙素材加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        double ratio = (double) hp / maxHp;
        Image next = ratio > 2.0 / 3.0 ? fullGif : (ratio > 1.0 / 3.0 ? cracked1Gif : cracked2Gif);
        if (next != null) {
            currentImage = next;
        }
    }
}
