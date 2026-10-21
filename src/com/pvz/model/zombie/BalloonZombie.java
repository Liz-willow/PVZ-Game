package com.pvz.model.zombie;

import java.awt.Rectangle;

import javax.swing.ImageIcon;

import com.pvz.model.Zombie;

/**
 * 气球僵尸：气球血量 140 + 本体血量 220 = 总血量 360。
 * 气球相当于防具，没打爆之前本体不掉血；气球爆掉后按普通僵尸的伤害逻辑处理。
 * 它的素材画布是 207x197，比普通僵尸大很多，上方还留了气球的位置，
 * 所以绘制时只裁剪出下方真正的身体，掉头特效也要按这张画布重新缩放。
 */
public class BalloonZombie extends Zombie {
    private int balloonHp = 140;           // 气球（防具）血量
    private boolean isBalloonBroken = false; // 气球是否已经被打爆

    public BalloonZombie(int x, int y) {
        // 总血量 = 气球 140 + 本体 220
        super(x, y, 360);
        loadResources();
        this.currentImage = walkGif;

        // 素材 207x197，可见身体大概在 y=76~192、x=14~114；
        // 只画这一块，避免整张画布缩放到 120x104 后僵尸变成半截大小
        this.srcCrop = new Rectangle(14, 74, 100, 118);
        // 掉头特效（207 画布）和身体用同一个缩放比，头的大小才和身体一致
        this.headDropScale = (double) width / srcCrop.width;
        this.headDropOffsetX = -19;
        this.headDropOffsetY = -65;
    }

    private void loadResources() {
        try {
            String basePath = "/com/pvz/zombie/BalloonZombie/";
            this.waitGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombie_Waiting.gif")).getImage();
            this.walkGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombieWalk.gif")).getImage();
            // 这套素材没有单独的啃咬 GIF，暂时用行走动画顶替
            this.attackGif = this.walkGif;
            // 掉头后仍然带着气球的行走 / 啃咬
            this.lostHeadWalkGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombie_LostHeadWalk.gif")).getImage();
            this.lostHeadAttackGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombieLostHeadAttack.gif")).getImage();
            // 倒地死亡（这套素材只有掉头后的死亡动画）
            this.dieGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombieLostHeadDie.gif")).getImage();
            // 自己专属的掉头特效：带头盔的头飞出去
            this.headDropFrames = loadGifFrames(basePath + "BalloonZombieHead.gif");
        } catch (Exception e) {
            System.err.println("BalloonZombie 资源加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void takeDamage(int damage) {
        if (!isBalloonBroken) {
            balloonHp -= damage;
            if (balloonHp <= 0) {
                // 气球被打爆，开始扣本体的血
                isBalloonBroken = true;
                this.hp = 220;
            }
        } else {
            super.takeDamage(damage);
        }
    }
}
