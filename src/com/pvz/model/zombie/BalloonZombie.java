package com.pvz.model.zombie;

import java.awt.Image;
import java.awt.Rectangle;
import java.util.List;

import javax.swing.ImageIcon;

import com.pvz.model.Plant;
import com.pvz.model.Zombie;
import com.pvz.model.plant.TallNut;

/**
 * 气球僵尸：气球血量 140 + 本体血量 220 = 总血量 360。
 * 气球没破时挂着氢气球飘着走（Walking 图）；气球被打爆后，
 * 先播放下落（Drop）动画，落地再换成地面行走素材（Walk 图），
 * 之后按普通僵尸逻辑处理，掉头特效用自己素材里的 BalloonZombieHead。
 *
 * 素材画布是 207x197，比普通僵尸宽很多，所以统一用"裁剪 138 宽 → 绘制 120 宽"
 * 的比例换算（约 0.87），三种姿态只改裁剪区域和绘制框高度，脚底始终对齐 groundY。
 */
public class BalloonZombie extends Zombie {
    private static final int BALLOON_HP = 140; // 气球（防具）血量
    private static final int BODY_HP = 220;    // 本体血量

    // 缩放比：裁剪宽 138 映射到绘制宽 120
    private static final double SCALE = DRAW_WIDTH / 138.0;

    // 三种姿态的可见区域
    private static final Rectangle FLOAT_CROP = new Rectangle(0, 2, 138, 128);   // 挂气球飘着
    private static final Rectangle DROP_CROP = new Rectangle(0, 0, 138, 197);    // 整张画布，动画自带下落
    private static final Rectangle GROUND_CROP = new Rectangle(0, 69, 138, 119);  // 落地后

    private static final int FLOAT_DRAW_H = (int) Math.round(FLOAT_CROP.height * SCALE);
    private static final int DROP_DRAW_H = (int) Math.round(DROP_CROP.height * SCALE);
    private static final int GROUND_DRAW_H = (int) Math.round(GROUND_CROP.height * SCALE);

    // 脚底在各自裁剪区域里的位置（等比换算到绘制高度）
    private static final int FLOAT_FEET = (int) Math.round((128 - FLOAT_CROP.y) * SCALE);
    private static final int DROP_FEET = (int) Math.round(188 * SCALE);
    private static final int GROUND_FEET = (int) Math.round((188 - GROUND_CROP.y) * SCALE);

    private static final int FLOAT_LIFT = 30;    // 飘着时脚离地的高度
    private static final int FALL_FRAMES = 60;   // 下落动画播放约 1 秒

    private Image floatWalkGif;  // 挂着气球飘着走
    private Image groundWalkGif; // 落地后走
    private Image dropGif;       // 气球爆掉后的下落动画

    private int balloonHp = BALLOON_HP;
    private boolean isBalloonBroken = false;
    private int fallFrames = 0;

    /** 落地时脚底所在的屏幕 Y，构造时根据出生位置定好，换行时会跟着更新 */
    private int groundY;

    public BalloonZombie(int x, int y) {
        // 总血量 = 气球 140 + 本体 220
        super(x, y, BALLOON_HP + BODY_HP);
        this.groundY = y + FEET_OFFSET_Y;
        loadResources();

        // 掉头特效（207 宽画布）和身体用同一个缩放比，头的大小才协调
        this.headDropScale = SCALE;
        this.headDropOffsetX = -10;
        this.headDropOffsetY = -30;

        applyFloatPose();
        this.currentImage = walkGif;
    }

    private void loadResources() {
        try {
            String basePath = "/com/pvz/zombie/BalloonZombie/";
            // 等待 / 行走：挂着氢气球飘在空中
            this.waitGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombie_Waiting.gif")).getImage();
            this.floatWalkGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombie_Walking.gif")).getImage();
            this.walkGif = floatWalkGif;
            // 没有专用啃咬素材，飘着时先用飘着的行走图顶替
            this.attackGif = floatWalkGif;
            // 地面行走（气球破了之后用）
            this.groundWalkGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombieWalk.gif")).getImage();
            // 下落动画
            this.dropGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombieDrop.gif")).getImage();
            // 掉头后仍然带着气球的行走 / 啃咬
            this.lostHeadWalkGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombie_LostHeadWalk.gif")).getImage();
            this.lostHeadAttackGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombieLostHeadAttack.gif")).getImage();
            // 倒地死亡（这套素材只有掉头后的死亡动画）
            this.dieGif = new ImageIcon(getClass().getResource(basePath + "BalloonZombieLostHeadDie.gif")).getImage();
            // 自己专属的掉头特效
            this.headDropFrames = loadGifFrames(basePath + "BalloonZombieHead.gif");
        } catch (Exception e) {
            System.err.println("BalloonZombie 资源加载失败！");
            e.printStackTrace();
        }
    }

    /** 挂着气球飘在草坪上方 */
    private void applyFloatPose() {
        this.srcCrop = FLOAT_CROP;
        this.height = FLOAT_DRAW_H;
        this.y = groundY - FLOAT_FEET - FLOAT_LIFT;
    }

    /** 气球爆掉，播放整张画布（动画自带从空中落到地面的过程） */
    private void startFall() {
        fallFrames = FALL_FRAMES;
        this.srcCrop = DROP_CROP;
        this.height = DROP_DRAW_H;
        this.y = groundY - DROP_FEET;
        this.currentImage = dropGif;
    }

    /** 落地：恢复地面尺寸，换成地面行走素材 */
    private void applyGroundPose() {
        this.srcCrop = GROUND_CROP;
        this.height = GROUND_DRAW_H;
        this.y = groundY - GROUND_FEET;
        this.waitGif = groundWalkGif; // 没有地面等待图，用行走图代替
        this.walkGif = groundWalkGif;
        this.attackGif = groundWalkGif; // 仍然缺专用啃咬素材
        updateCurrentImage();
    }

    @Override
    public void update() {
        if (fallFrames > 0) {
            // 落地过程中如果已经被打死，交回父类播放死亡动画
            if (state == ZombieState.DIE || state == ZombieState.BOOM_DIE) {
                fallFrames = 0;
            } else {
                fallFrames--;
                this.currentImage = dropGif;
                if (fallFrames == 0) {
                    applyGroundPose();
                }
                return;
            }
        }
        super.update();
    }

    @Override
    public void takeDamage(int damage) {
        if (!isBalloonBroken) {
            balloonHp -= damage;
            if (balloonHp <= 0) {
                // 气球被打爆：本体开始掉血，先播放落下动画
                isBalloonBroken = true;
                this.hp = BODY_HP;
                startFall();
            }
        } else {
            super.takeDamage(damage);
        }
    }

    /** 还挂在气球上飘着（气球没破、也不在下落过程中） */
    public boolean isFlying() {
        return !isBalloonBroken && fallFrames == 0;
    }

    /**
     * 飞行阶段的气球僵尸会直接飘过所有植物，只有高坚果（TallNut）能拦住它。
     * 撞到高坚果时它自己放掉气球、落下来开始啃；落地后完全用普通僵尸的碰撞逻辑。
     */
    @Override
    public void checkPlantCollision(List<Plant> plants) {
        if (!isFlying()) {
            super.checkPlantCollision(plants);
            return;
        }
        if (!isTargetable() || isFrozen()) return;

        for (Plant plant : plants) {
            if (!plant.isAlive() || plant.getRow() != row) continue;
            if (!(plant instanceof TallNut)) continue;

            if (isPlantInFront(plant)) {
                popBalloon();
                break;
            }
        }
    }

    /**
     * 主动放掉气球（撞到坚果墙时）：
     * 气球剩余的那部分血量当场扣掉，本体回到 220 血，再落地啃坚果。
     */
    public void popBalloon() {
        if (isBalloonBroken) return;
        isBalloonBroken = true;
        this.hp -= balloonHp;
        if (this.hp < 1) this.hp = 1;
        balloonHp = 0;
        startFall();
    }

    /** 大蒜换行：按僵尸当前姿态（飘着 / 下落中 / 已落地）重新贴到新草坪 */
    @Override
    public void setLaneGroundY(int laneBottomY) {
        this.groundY = laneBottomY;
        if (fallFrames > 0) {
            this.y = groundY - DROP_FEET;
        } else if (isBalloonBroken) {
            this.y = groundY - GROUND_FEET;
        } else {
            this.y = groundY - FLOAT_FEET - FLOAT_LIFT;
        }
    }
}
