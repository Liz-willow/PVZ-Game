package com.pvz.model.zombie;

import javax.swing.ImageIcon;

import com.pvz.model.Zombie;

/**
 * 旗子僵尸：举旗走在队伍最前面的领队，总血量 240。
 * 它有自己带旗子的待机/行走/攻击/掉头后动作素材，
 * 但没有独立的"掉落的头"和"倒地死亡"素材，这两样直接借用普通僵尸。
 */
public class FlagZombie extends Zombie {

    public FlagZombie(int x, int y) {
        // 总血量 240
        super(x, y, 240);
        loadResources();
        this.currentImage = walkGif;
    }

    private void loadResources() {
        try {
            String basePath = "/com/pvz/zombie/FlagZombie/";
            this.waitGif = new ImageIcon(getClass().getResource(basePath + "FlagZombie_Wait.gif")).getImage();
            this.walkGif = new ImageIcon(getClass().getResource(basePath + "FlagZombieWalk.gif")).getImage();
            this.attackGif = new ImageIcon(getClass().getResource(basePath + "FlagZombieAttack.gif")).getImage();
            // 掉头之后仍然举着旗子走路/啃咬
            this.lostHeadWalkGif = new ImageIcon(getClass().getResource(basePath + "FlagZombieLostHeadWalk.gif")).getImage();
            this.lostHeadAttackGif = new ImageIcon(getClass().getResource(basePath + "FlagZombieLostHeadAttack.gif")).getImage();

            // 掉落的头 + 倒地死亡：借用普通僵尸素材
            String usualPath = "/com/pvz/zombie/UsualZombie/";
            this.headDropFrames = loadGifFrames(usualPath + "ZombieHead_Drop.gif");
            this.dieGif = new ImageIcon(getClass().getResource(usualPath + "ZombieDie.gif")).getImage();
        } catch (Exception e) {
            System.err.println("FlagZombie 资源加载失败！");
            e.printStackTrace();
        }
    }
}
