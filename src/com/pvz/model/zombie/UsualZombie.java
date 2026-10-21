package com.pvz.model.zombie;

import javax.swing.ImageIcon;

import com.pvz.model.Zombie;

public class UsualZombie extends Zombie {

    public UsualZombie(int x, int y) {
        // x, y, 基础血量(200)，尺寸由 Zombie 基类统一控制
        super(x, y, 200);
        loadResources();
        this.currentImage = walkGif;
    }

    private void loadResources() {
        try {
            String basePath = "/com/pvz/zombie/UsualZombie/";
            this.waitGif = new ImageIcon(getClass().getResource(basePath + "wait.gif")).getImage();
            this.walkGif = new ImageIcon(getClass().getResource(basePath + "Zombie.gif")).getImage();
            this.attackGif = new ImageIcon(getClass().getResource(basePath + "ZombieAttack.gif")).getImage();
            this.dieGif = new ImageIcon(getClass().getResource(basePath + "ZombieDie.gif")).getImage();
            
            // 掉头单独的头（逐帧读取，避免 GIF 灰色残影）与掉头后的行走/攻击GIF
            this.headDropFrames = loadGifFrames(basePath + "ZombieHead_Drop.gif");
            this.lostHeadWalkGif = new ImageIcon(getClass().getResource(basePath + "ZombieLostHead_Moving.gif")).getImage();
            this.lostHeadAttackGif = new ImageIcon(getClass().getResource(basePath + "ZombieLostHead_Attack.gif")).getImage();
        } catch (Exception e) {
            System.err.println("UsualZombie 资源加载失败！");
            e.printStackTrace();
        }
    }

}