package com.pvz.model;

import javax.swing.ImageIcon;

public class UsualZombie extends Zombie {

    public UsualZombie(int x, int y) {
        // x, y, width(120), height(120), 基础血量(270)
        super(x, y, 120, 120, 270);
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
            
            // 掉头单独的头与掉头后的行走/攻击GIF
            this.lostHeadGif = new ImageIcon(getClass().getResource(basePath + "ZombieHead_Drop.gif")).getImage();
            this.lostHeadWalkGif = new ImageIcon(getClass().getResource(basePath + "ZombieLostHead_Moving.gif")).getImage();
            this.lostHeadAttackGif = new ImageIcon(getClass().getResource(basePath + "ZombieLostHead_Attack.gif")).getImage();
        } catch (Exception e) {
            System.err.println("UsualZombie 资源加载失败！");
            e.printStackTrace();
        }
    }

}