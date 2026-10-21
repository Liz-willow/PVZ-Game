package com.pvz.model.zombie;

import javax.swing.ImageIcon;

import com.pvz.model.Zombie;

public class ScreenDoorZombie extends Zombie {
    private int armorHp = 200;             // 路障防具血量
    private boolean isArmorBroken = false; // 是否已破防

    public ScreenDoorZombie(int x, int y) {
        //防具200，本体200
        super(x, y,400);
        loadResources();
        this.currentImage = walkGif;
    }
    private void loadResources() {
        try{
            String basePath = "/com/pvz/zombie/ScreenDoorZombie/";
            this.waitGif = new ImageIcon(getClass().getResource(basePath + "ScreenDoorZombie_Wait.gif")).getImage();
            this.walkGif = new ImageIcon(getClass().getResource(basePath + "ScreenDoorZombie_Walking.gif")).getImage();
            this.attackGif = new ImageIcon(getClass().getResource(basePath + "ScreenDoorZombie_Attack.gif")).getImage();
            //掉头过程
            String usualPath = "/com/pvz/zombie/UsualZombie/";
            this.dieGif = new ImageIcon(getClass().getResource(usualPath + "ZombieDie.gif")).getImage();
            this.headDropFrames = loadGifFrames(usualPath + "ZombieHead_Drop.gif");
             this.lostHeadWalkGif = new ImageIcon(getClass().getResource( "/com/pvz/zombie/ScreenDoorZombie/SCZombieLostHeadWalk.gif")).getImage();
            this.lostHeadAttackGif = new ImageIcon(getClass().getResource("/com/pvz/zombie/ScreenDoorZombie/SCZombie_LostHeadAttack1.gif")).getImage();
        }catch (Exception e) {
            System.err.println("ScreenDoorZombie 资源加载失败！");
            e.printStackTrace();
        }
    }
    
    public void takeDamage(int damage){
        
            super.takeDamage(damage);
        }

    }




