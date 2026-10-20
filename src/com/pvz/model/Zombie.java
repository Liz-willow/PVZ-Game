package com.pvz.model;

import com.pvz.base.GameObject;
import javax.swing.ImageIcon;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Image;

public abstract class Zombie extends GameObject {
    // --- 僵尸状态枚举 ---
    public enum ZombieState {
        WAIT,               // 等待
        WALK,               // 正常行走
        ATTACK,             // 啃咬攻击
        LOST_HEAD_WALK,     // 掉头后行走
        LOST_HEAD_ATTACK,   // 掉头后啃咬
        DIE,                // 正常倒地死亡
        BOOM_DIE            // 樱桃炸弹爆炸死亡
    }

    protected ZombieState state = ZombieState.WALK;

    
   

    // --- 图像资源 ---
    protected Image waitGif;
    protected Image walkGif;
    protected Image attackGif;
    protected Image lostHeadGif;       // 单独的掉头特效 (掉落的头)
    protected Image lostHeadWalkGif;   // 掉头后的行走GIF
    protected Image lostHeadAttackGif; // 掉头后的攻击GIF
    protected Image dieGif;            // 倒地死亡GIF
    protected Image boomDieGif;        // 樱桃炸弹统一爆炸死亡GIF

    // --- 掉头动画控制参数 ---
    protected boolean isHeadDropped = false; // 是否已经掉过头
    protected int headDropX, headDropY;     // 头部掉落的坐标
    protected int headDropTimer = 0;         // 掉头特效显示倒计时 (毫秒/帧数)

    protected int speed = 1;     // 移动速度
    protected int attackPower = 10; // 攻击力

    public Zombie(int x, int y, int width, int height, int hp) {
        super(x, y, width, height, hp);
        // 加载通用的樱桃炸弹死亡特效 (来自 UsualZombie)
        try {
            this.boomDieGif = new ImageIcon(getClass().getResource("/com/pvz/zombie/UsualZombie/BoomDie.gif")).getImage();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 每一帧数据逻辑更新
     */
    @Override
    public void update() {
        if (!alive) return;

        // 处理单独掉落的头的显示倒计时
        if (headDropTimer > 0) {
            headDropTimer--;
        }

        // 根据当前状态执行相应逻辑
        switch (state) {
            case WALK:
            case LOST_HEAD_WALK:
                this.x -= speed; // 向左移动
                break;

            case ATTACK:
            case LOST_HEAD_ATTACK:
                // 停止移动，执行攻击植物逻辑（扣植物HP）
                break;

            case DIE:
            case BOOM_DIE:
                // 死亡动画播放完毕后标记为不存活
                break;
        }

        // 刷新当前需要渲染的图片指针
        updateCurrentImage();
    }

    /**
     * 状态驱动：更新当前需要绘制的 GIF 图像
     */
    protected void updateCurrentImage() {
        switch (state) {
            case WAIT:
                currentImage = waitGif;
                break;
            case WALK:
                currentImage = walkGif;
                break;
            case ATTACK:
                currentImage = attackGif;
                break;
            case LOST_HEAD_WALK:
                currentImage = lostHeadWalkGif;
                break;
            case LOST_HEAD_ATTACK:
                currentImage = lostHeadAttackGif;
                break;
            case DIE:
                currentImage = dieGif;
                break;
            case BOOM_DIE:
                currentImage = boomDieGif;
                break;
        }
    }
    // 在 Zombie.java 中补充/更新以下方法：

/**
 * 检查僵尸前方是否有植物（碰撞检测与进食逻辑）
 */
public void checkPlantCollision(java.util.List<Plant> plants) {
    if (!alive || state == ZombieState.DIE || state == ZombieState.BOOM_DIE) return;

    boolean eatingNow = false;

    for (Plant plant : plants) {
        if (!plant.isAlive()) continue;

        // 判定条件：僵尸与植物在同一行，且僵尸的 X 坐标与植物重叠 (进入啃咬范围)
        if (this.row == plant.getRow() && this.x >= plant.getX() - 30 && this.x <= plant.getX() + 40) {
            eatingNow = true;

            // 1. 切换状态为啃咬进食 (ATTACK / LOST_HEAD_ATTACK)
            if (isHeadDropped) {
                this.state = ZombieState.LOST_HEAD_ATTACK;
            } else {
                this.state = ZombieState.ATTACK;
            }

            // 2. 对植物造成持续伤害 (扣血)
            plant.takeDamage(this.attackPower);

            // 遇到第一个相撞的植物后即停止寻找
            break;
        }
    }

    // 如果面前没有植物，恢复行走状态
    if (!eatingNow) {
        if (state == ZombieState.ATTACK) {
            this.state = ZombieState.WALK;
        } else if (state == ZombieState.LOST_HEAD_ATTACK) {
            this.state = ZombieState.LOST_HEAD_WALK;
        }
    }
}

    /**
     * 僵尸受到伤害逻辑
     */
    public void takeDamage(int damage) {
        if (!alive || state == ZombieState.DIE || state == ZombieState.BOOM_DIE) return;

        this.hp -= damage;

        // 临界血量判断：触发掉头逻辑 (例如 HP <= 90 时掉头)
        if (this.hp <= 90 && !isHeadDropped && lostHeadGif != null) {
            isHeadDropped = true;
            headDropX = this.x + 30; // 记录掉头位置
            headDropY = this.y;
            headDropTimer = 60;      // 掉落的头显示约 1 秒

            // 切换状态为无头状态
            if (state == ZombieState.ATTACK) {
                state = ZombieState.LOST_HEAD_ATTACK;
            } else {
                state = ZombieState.LOST_HEAD_WALK;
            }
        }

        // 血量扣光倒地死亡
        if (this.hp <= 0) {
            this.hp = 0;
            this.state = ZombieState.DIE;
        }
    }

    /**
     * 被樱桃炸弹等大招击中：直接触发统一的爆炸死亡特效
     */
    public void takeBoomDamage() {
        this.hp = 0;
        this.state = ZombieState.BOOM_DIE;
    }

    /**
     * 重写绘制逻辑：除了绘制身体外，若处于掉头状态，同时绘制掉落的头
     */
    @Override
    public void draw(Graphics2D g2, Component observer) {
        // 1. 绘制僵尸身体
        super.draw(g2, observer);

        // 2. 如果刚才触发了掉头，并且掉落的头还在倒计时内，单独绘制掉落的头特效
        if (isHeadDropped && headDropTimer > 0 && lostHeadGif != null) {
            g2.drawImage(lostHeadGif, headDropX, headDropY, 80, 80, observer);
        }
    }
protected int row; // 僵尸所在的草坪行数 (0 - 4)

    // Getters & Setters ...
    public ZombieState getState() { return state; }
    public void setState(ZombieState state) { this.state = state; }

   public void setRow(int row) {
    this.row = row;
}
    
    // --- 补上缺失的 Getter 和 Setter 方法 ---
    public int getRow() {
        return row;
    }
   
}