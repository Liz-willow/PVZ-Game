package com.pvz.model.zombie;

import java.awt.Image;

import javax.swing.ImageIcon;

import com.pvz.base.GifFrames;
import com.pvz.model.Zombie;

/**
 * 旗子僵尸：举旗走在队伍最前面的领队，总血量 240。
 * 它有自己带旗子的待机/行走/攻击/掉头后动作素材，
 * 但没有独立的"掉落的头"和"倒地死亡"素材，这两样直接借用普通僵尸。
 * <p>
 * 它的这套 GIF 是"帧间恢复背景"格式，用 Java 自带动图播放会在角色周围
 * 糊上一块底色（等待时那圈边框就是这么来的），所以这几套动作改成
 * 预解码帧 + 手动按时间播放。
 */
public class FlagZombie extends Zombie {

    private static final long WAIT_FRAME_MS = 100; // 等待素材是 10fps
    private static final long MOVE_FRAME_MS = 40;  // 行走/啃咬素材是 25fps

    private Image[] waitFrames;
    private Image[] walkFrames;
    private Image[] attackFrames;
    private Image[] lostHeadWalkFrames;
    private Image[] lostHeadAttackFrames;
    private final long animStart = System.currentTimeMillis();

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

            // 手动播放用的逐帧图（透明画布，不会出现底色块和残留边框）
            this.waitFrames = GifFrames.load(basePath + "FlagZombie_Wait.gif");
            this.walkFrames = GifFrames.load(basePath + "FlagZombieWalk.gif");
            this.attackFrames = GifFrames.load(basePath + "FlagZombieAttack.gif");
            this.lostHeadWalkFrames = GifFrames.load(basePath + "FlagZombieLostHeadWalk.gif");
            this.lostHeadAttackFrames = GifFrames.load(basePath + "FlagZombieLostHeadAttack.gif");

            // 掉落的头 + 倒地死亡：借用普通僵尸素材
            String usualPath = "/com/pvz/zombie/UsualZombie/";
            this.headDropFrames = loadGifFrames(usualPath + "ZombieHead_Drop.gif");
            this.dieGif = new ImageIcon(getClass().getResource(usualPath + "ZombieDie.gif")).getImage();
        } catch (Exception e) {
            System.err.println("FlagZombie 资源加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        super.update();
        // 父类已经按状态选好了要画的图，这里再按时间换成对应的那一帧
        ZombieState current = getState();
        Image[] frames = framesForState(current);
        if (frames != null && frames.length > 0) {
            long frameMs = current == ZombieState.WAIT ? WAIT_FRAME_MS : MOVE_FRAME_MS;
            int index = (int) ((System.currentTimeMillis() - animStart) / frameMs % frames.length);
            this.currentImage = frames[index];
        }
    }

    private Image[] framesForState(ZombieState state) {
        switch (state) {
            case WAIT: return waitFrames;
            case WALK: return walkFrames;
            case ATTACK: return attackFrames;
            case LOST_HEAD_WALK: return lostHeadWalkFrames;
            case LOST_HEAD_ATTACK: return lostHeadAttackFrames;
            default: return null; // 死亡动画仍用父类的 GIF
        }
    }
}
