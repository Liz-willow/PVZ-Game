package com.pvz.model.zombie;

import javax.swing.ImageIcon;

import com.pvz.model.Zombie;

/**
 * 龟壳僵尸：背着龟壳的壮汉，总血量 440。
 * 待机、行走、啃咬、掉头后行走/啃咬、倒地死亡全部使用自己的素材，
 * 掉头特效是专属的"带头盔的头飞出去"动画（ZombieLostHead.gif）。
 * 它的素材画布是 216x164，比其他僵尸宽，掉头特效要按这张画布重新缩放。
 */
public class TurtleZombie extends Zombie {

    public TurtleZombie(int x, int y) {
        // 总血量 440
        super(x, y, 440);
        loadResources();
        this.currentImage = walkGif;

        // 掉头素材同样是 216 宽的画布，缩放比要和身体保持一致
        this.headDropScale = (double) width / 216.0;
        this.headDropOffsetX = -18;
        this.headDropOffsetY = -6;
    }

    private void loadResources() {
        try {
            String basePath = "/com/pvz/zombie/TurtleZombie/";
            this.waitGif = new ImageIcon(getClass().getResource(basePath + "TurtleZombie_Waiting.gif")).getImage();
            this.walkGif = new ImageIcon(getClass().getResource(basePath + "TurtleZombieWalking.gif")).getImage();
            this.attackGif = new ImageIcon(getClass().getResource(basePath + "TurtleZombieAttack.gif")).getImage();
            // 掉头后行走 / 啃咬
            this.lostHeadWalkGif = new ImageIcon(getClass().getResource(basePath + "ZombieLostHead_Walking.gif")).getImage();
            this.lostHeadAttackGif = new ImageIcon(getClass().getResource(basePath + "TurtleZombieLostHeadAttack.gif")).getImage();
            this.dieGif = new ImageIcon(getClass().getResource(basePath + "TurtleZombieDie.gif")).getImage();
            // 自己专属的掉头特效
            this.headDropFrames = loadGifFrames(basePath + "ZombieLostHead.gif");
        } catch (Exception e) {
            System.err.println("TurtleZombie 资源加载失败！");
            e.printStackTrace();
        }
    }
}
