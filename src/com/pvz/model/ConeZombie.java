package com.pvz.model;

import javax.swing.ImageIcon;

public class ConeZombie extends Zombie {
    private int armorHp = 370;             // 路障防具血量
    private boolean isArmorBroken = false; // 是否已破防

    public ConeZombie(int x, int y) {
        // 总血量 = 防具血量(370) + 本体血量(270)
        super(x, y, 120, 120, 640);
        loadResources();
        this.currentImage = walkGif;
    }

    private void loadResources() {
        try {
            String basePath = "/com/pvz/zombie/ConeZombie/";
            this.waitGif = new ImageIcon(getClass().getResource(basePath + "Conehead_Wait.gif")).getImage();
            this.walkGif = new ImageIcon(getClass().getResource(basePath + "ConeheadZombie_Walk.gif")).getImage();
            this.attackGif = new ImageIcon(getClass().getResource(basePath + "ConeheadZombieAttack.gif")).getImage();

            // 破防前的掉头使用普通僵尸素材
            String usualPath = "/com/pvz/zombie/UsualZombie/";
            this.dieGif = new ImageIcon(getClass().getResource(usualPath + "ZombieDie.gif")).getImage();
            this.lostHeadGif = new ImageIcon(getClass().getResource(usualPath + "ZombieHead_Drop.gif")).getImage();
            this.lostHeadWalkGif = new ImageIcon(getClass().getResource(usualPath + "ZombieLostHead_Moving.gif")).getImage();
            this.lostHeadAttackGif = new ImageIcon(getClass().getResource(usualPath + "ZombieLostHead_Attack.gif")).getImage();
        } catch (Exception e) {
            System.err.println("ConeZombie 资源加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void takeDamage(int damage) {
        if (!isArmorBroken) {
            armorHp -= damage;
            if (armorHp <= 0) {
                // 防具破碎，变身为普通僵尸！
                isArmorBroken = true;
                this.hp = 270;
                transformToUsualZombieResources();
            }
        } else {
            super.takeDamage(damage);
        }
    }

    private void transformToUsualZombieResources() {
        try {
            String usualPath = "/com/pvz/zombie/UsualZombie/";
            this.waitGif = new ImageIcon(getClass().getResource(usualPath + "wait.gif")).getImage();
            this.walkGif = new ImageIcon(getClass().getResource(usualPath + "Zombie.gif")).getImage();
            this.attackGif = new ImageIcon(getClass().getResource(usualPath + "ZombieAttack.gif")).getImage();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 注意：把之前自动生成的 @Override protected void setRow(...) 整块删除掉！
    // 因为父类 Zombie 已经有了 public 的 setRow/getRow，子类直接继承使用即可。
}