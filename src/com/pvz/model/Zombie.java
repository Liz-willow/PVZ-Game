package com.pvz.model;

import com.pvz.base.GameObject;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import javax.swing.ImageIcon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public abstract class Zombie extends GameObject {
    // --- 僵尸状态枚举 ---
    public enum ZombieState {
        WAIT,               // 右侧待机
        WALK,               // 正常行走
        ATTACK,             // 啃咬攻击
        LOST_HEAD_WALK,     // 掉头后行走
        LOST_HEAD_ATTACK,   // 掉头后啃咬
        DIE,                // 正常倒地死亡
        BOOM_DIE            // 樱桃炸弹爆炸死亡
    }

    // --- 统一绘制尺寸（素材原图 166x144，按比例缩放到 120x104）---
    public static final int DRAW_WIDTH = 120;
    public static final int DRAW_HEIGHT = 104;
    public static final int FEET_OFFSET_Y = 103; // 可见脚底距图片顶部的距离
    public static final int BODY_OFFSET_X = 53;  // 可见身体距图片左边缘的偏移

    // --- 啃咬节奏：每 0.5 秒咬一口，每口固定 25 点伤害 ---
    // 300 血量的向日葵 / 豌豆射手正好 12 口、约 6 秒被吃完；
    // 坚果墙 1100 血要咬 22 秒，大蒜 400 血约 8 秒，血量终于有意义了。
    public static final int BITE_INTERVAL_MS = 500;
    public static final int BITE_DAMAGE = 25;
    public static final int EAT_DURATION_MS = 6000;
    public static final int DEATH_ANIM_FRAMES = 45; // 死亡动画约 0.75 秒

    // --- 掉头特效 ---
    private static final int HEAD_DROP_FRAMES = 60; // 掉落动画播放约 1 秒
    // 掉头素材和身体素材是同一套像素比例（普通僵尸素材原宽 166）。
    // 气球（207）、龟壳（216）素材画布更宽，子类可以改成 width / 素材原宽。
    protected double headDropScale = DRAW_WIDTH / 166.0;
    // 掉头特效相对僵尸左上角的摆放偏移（气球、龟壳素材头部位置不同，子类可调）
    protected int headDropOffsetX = 30;
    protected int headDropOffsetY = 0;

    /**
     * 素材可见区域裁剪，null 表示整张画布。
     * 例如气球僵尸素材上方有大片留给气球的空白，裁剪后绘制才不会变成半截大小。
     */
    protected Rectangle srcCrop;

    protected ZombieState state = ZombieState.WALK;




    protected int row; // 僵尸所在的草坪行数 (0 - 4)

    // --- 图像资源 ---
    protected Image waitGif;
    protected Image walkGif;
    protected Image attackGif;
    protected Image[] headDropFrames;  // 掉落的头（逐帧手动播放，避免 GIF 灰底残影）
    protected Image lostHeadWalkGif;   // 掉头后的行走GIF
    protected Image lostHeadAttackGif; // 掉头后的攻击GIF
    protected Image dieGif;            // 倒地死亡GIF
    protected Image boomDieGif;        // 樱桃炸弹统一爆炸死亡GIF

    // --- 掉头动画控制参数 ---
    protected boolean isHeadDropped = false; // 是否已经掉过头
    protected int headDropX, headDropY;     // 头部掉落的坐标
    protected int headDropTimer = 0;         // 掉头特效显示倒计时 (毫秒/帧数)

    // --- 移动与啃咬控制参数 ---
    protected double speed = 0.4;    // 每帧移动像素（0.4 * 60 ≈ 24 像素/秒）
    protected int attackPower = 10;  // 基础攻击力（保留字段，伤害由植物血量换算）
    private double moveBuffer = 0;   // 小数位移累积器，保证低速也能平滑移动
    private long biteTimer = 0;      // 上一次啃咬的时间戳（0 表示还没咬过）
    private int waitFrames = 0;      // 右侧待机剩余帧数
    private int deathFrames = 0;     // 死亡动画剩余帧数
    private int freezeFrames = 0;    // 被寒冰菇冰冻的剩余帧数
    private int pendingLaneShift = 0; // 大蒜要求的换行方向（-1 上 / +1 下），由 GamePanel 消费

    public Zombie(int x, int y, int hp) {
        super(x, y, DRAW_WIDTH, DRAW_HEIGHT, hp);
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
        if (!isAlive()) return;

        // 处理单独掉落的头的显示倒计时
        if (headDropTimer > 0) {
            headDropTimer--;
        }

        // 右侧待机：先播放 wait 动图，倒计时结束后才开始走
        if (state == ZombieState.WAIT) {
            if (waitFrames > 0) {
                waitFrames--;
            }
            if (waitFrames <= 0) {
                state = ZombieState.WALK;
            }
            updateCurrentImage();
            return;
        }

        // 死亡动画播放期间不再移动，播放完由 GamePanel 移除
        if (state == ZombieState.DIE || state == ZombieState.BOOM_DIE) {
            if (deathFrames > 0) {
                deathFrames--;
            }
            updateCurrentImage();
            return;
        }

        // 被寒冰菇冻住：停止移动和啃咬，倒计时结束自动解冻
        if (freezeFrames > 0) {
            freezeFrames--;
            updateCurrentImage();
            return;
        }

        // 根据当前状态执行相应逻辑
        switch (state) {
            case WALK:
            case LOST_HEAD_WALK:
                moveLeft(); // 向左移动
                break;

            case ATTACK:
            case LOST_HEAD_ATTACK:
                // 停止移动，执行攻击植物逻辑（扣植物HP）
                break;
        }

        // 刷新当前需要渲染的图片指针
        updateCurrentImage();
    }

    /**
     * 向左移动。用小数累积器，避免低速时每帧取整导致完全不动
     */
    private void moveLeft() {
        moveBuffer += speed;
        int step = (int) moveBuffer;
        if (step != 0) {
            this.x -= step;
            moveBuffer -= step;
        }
    }

    /**
     * 进入右侧待机状态，frames 帧后自动开始行走
     */
    public void startWaiting(int frames) {
        this.state = ZombieState.WAIT;
        this.waitFrames = frames;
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

    /**
     * 检查僵尸前方是否有植物（碰撞检测与进食逻辑）
     */
    public void checkPlantCollision(java.util.List<Plant> plants) {
        if (!isTargetable() || isFrozen()) return;
        if (state == ZombieState.WAIT) return; // 待机时不吃东西

        boolean eatingNow = false;

        for (Plant plant : plants) {
            if (!plant.isAlive()) continue;

            // 判定条件：同一行，且植物确实挡在僵尸身前
            if (this.row != plant.getRow()) continue;

            boolean overlap = isPlantInFront(plant);

            if (overlap) {
                eatingNow = true;

            // 1. 切换状态为啃咬进食 (ATTACK / LOST_HEAD_ATTACK)
            if (isHeadDropped) {
                this.state = ZombieState.LOST_HEAD_ATTACK;
            } else {
                this.state = ZombieState.ATTACK;
            }

                // 2. 按固定节奏对植物造成伤害
                bite(plant);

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
     * 植物是不是真的挡在僵尸"身前"。
     * 僵尸朝左走，可见身体的前端就是左边缘 getBodyX()：
     * 只有右边缘已经越过前端（没被走过）、左边缘又还在前端右边或正好在前端（没被甩到身后）
     * 的植物才算挡住。之前用"身体矩形和植物矩形有交集"，大蒜把僵尸换到新行后，
     * 新行里落在僵尸身体侧面/身后的大蒜也会被判成碰撞，于是一路被推到最边上的行。
     */
    protected boolean isPlantInFront(Plant plant) {
        int frontX = getBodyX();
        return plant.getX() + plant.getWidth() >= frontX
                && plant.getX() <= frontX;
    }

    /**
     * 咬一口：每 BITE_INTERVAL_MS 毫秒咬一次，每口固定 BITE_DAMAGE 点伤害。
     * 这样血量高的植物（坚果墙）才真的更耐啃。
     */
    private void bite(Plant plant) {
        long now = System.currentTimeMillis();
        if (biteTimer != 0 && now - biteTimer < BITE_INTERVAL_MS) {
            return; // 还没到下一口
        }

        plant.takeDamage(BITE_DAMAGE);
        plant.onBitten(this); // 大蒜会在这里要求僵尸换到相邻行
        biteTimer = now;
    }

    /**
     * 僵尸受到伤害逻辑
     */
    public void takeDamage(int damage) {
        if (!isTargetable()) return;

        this.hp -= damage;

        // 临界血量判断：触发掉头逻辑 (例如 HP <= 90 时掉头)
        if (this.hp <= 90 && !isHeadDropped && headDropFrames != null) {
            isHeadDropped = true;
            headDropX = this.x + headDropOffsetX; // 记录掉头位置
            headDropY = this.y + headDropOffsetY;
            headDropTimer = HEAD_DROP_FRAMES; // 掉落的头显示约 1 秒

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
            this.deathFrames = DEATH_ANIM_FRAMES;
        }
    }

    /**
     * 被樱桃炸弹等大招击中：直接触发统一的爆炸死亡特效
     */
    public void takeBoomDamage() {
        if (!isTargetable()) return;
        this.hp = 0;
        this.state = ZombieState.BOOM_DIE;
        this.deathFrames = DEATH_ANIM_FRAMES;
    }

    /**
     * 被小推车碾过：立即清场
     */
    public void killByLawnMower() {
        if (!isTargetable()) return;
        this.hp = 0;
        this.alive = false;
    }

    /**
     * 是否还能被攻击 / 会被小推车触发（死亡动画期间不算）
     */
    public boolean isTargetable() {
        return alive && hp > 0 && state != ZombieState.DIE && state != ZombieState.BOOM_DIE;
    }

    /**
     * 死亡动画期间仍然需要绘制，所以重写存活判断
     */
    @Override
    public boolean isAlive() {
        if (state == ZombieState.DIE || state == ZombieState.BOOM_DIE) {
            return deathFrames > 0;
        }
        return alive && hp > 0;
    }

    /**
     * 可见身体左边缘的 X 坐标（素材左侧有大量透明留白）
     */
    public int getBodyX() {
        return x + BODY_OFFSET_X;
    }

    /**
     * 豌豆可命中范围的右边界。
     * 啃咬植物时僵尸身体趴在植物上，判定框向右扩 40px 盖住植物，
     * 否则豌豆从枪口（植物左上角 +38）出生时已经在僵尸身后，永远打不中
     */
    public int getHitRightX() {
        boolean eating = state == ZombieState.ATTACK || state == ZombieState.LOST_HEAD_ATTACK;
        return getBodyX() + 45 + (eating ? 40 : 0);
    }

    /**
     * 重写绘制逻辑：除了绘制身体外，若处于掉头状态，同时绘制掉落的头
     */
    @Override
    public void draw(Graphics2D g2, Component observer) {
        // 1. 绘制僵尸身体（有裁剪区域时只画素材里真正有内容的这一块）
        if (currentImage != null) {
            if (srcCrop != null) {
                g2.drawImage(currentImage, x, y, x + width, y + height,
                        srcCrop.x, srcCrop.y, srcCrop.x + srcCrop.width, srcCrop.y + srcCrop.height,
                        observer);
            } else {
                g2.drawImage(currentImage, x, y, width, height, observer);
            }
        }

        // 2. 掉头时手动逐帧播放掉落的头（直接画动图 GIF 会出现灰色残影）
        if (isHeadDropped && headDropTimer > 0 && headDropFrames != null && headDropFrames.length > 0) {
            int elapsed = HEAD_DROP_FRAMES - headDropTimer; // 已经播放了多少帧
            int index = Math.min(headDropFrames.length - 1,
                    elapsed * headDropFrames.length / HEAD_DROP_FRAMES);

            // 每一帧的"画布"尺寸不同（头会边转边飞），统一按素材原始比例缩放，
            // 这样掉落的头和长在身体上的头是一样大的
            Image head = headDropFrames[index];
            int headW = (int) Math.round(head.getWidth(null) * headDropScale);
            int headH = (int) Math.round(head.getHeight(null) * headDropScale);
            g2.drawImage(head, headDropX, headDropY, headW, headH, observer);
        }

        // 3. 被寒冰菇冻住时盖一层淡蓝色，给玩家明确的视觉反馈
        if (isFrozen() && isTargetable()) {
            g2.setColor(new Color(120, 200, 255, 90));
            g2.fillRect(getBodyX(), y, 70, height);
        }
    }

    /**
     * 逐帧读取 GIF，并按帧偏移画到统一大小的透明画布上。
     * 直接 drawImage 一个动图 GIF 时，Java 会把帧与帧之间的背景填成灰色，
     * 于是僵尸旁边就出现一块"还没消除的灰色阴影"。手动取帧即可彻底避免。
     */
    protected Image[] loadGifFrames(String path) {
        try (InputStream is = getClass().getResourceAsStream(path);
             ImageInputStream iis = ImageIO.createImageInputStream(is)) {

            ImageReader reader = ImageIO.getImageReaders(iis).next();
            reader.setInput(iis, false, false);

            int count = reader.getNumImages(true);
            BufferedImage[] raw = new BufferedImage[count];
            int[] left = new int[count];
            int[] top = new int[count];
            int canvasW = 0, canvasH = 0;

            // 第 1 步：读取每一帧原图，并记录它在 GIF 画布中的偏移
            for (int i = 0; i < count; i++) {
                raw[i] = reader.read(i);
                IIOMetadataNode root = (IIOMetadataNode) reader.getImageMetadata(i)
                        .getAsTree("javax_imageio_gif_image_1.0");
                NodeList list = root.getElementsByTagName("ImageDescriptor");
                if (list.getLength() > 0) {
                    Element d = (Element) list.item(0);
                    left[i] = Integer.parseInt(d.getAttribute("imageLeftPosition"));
                    top[i] = Integer.parseInt(d.getAttribute("imageTopPosition"));
                }
                canvasW = Math.max(canvasW, left[i] + raw[i].getWidth());
                canvasH = Math.max(canvasH, top[i] + raw[i].getHeight());
            }

            // 第 2 步：把每帧画到同样大小的透明画布上，保证播放时不跳动
            Image[] frames = new Image[count];
            for (int i = 0; i < count; i++) {
                BufferedImage canvas = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = canvas.createGraphics();
                g.drawImage(raw[i], left[i], top[i], null);
                g.dispose();
                frames[i] = canvas;
            }

            reader.dispose();
            return frames;
        } catch (Exception e) {
            System.err.println(path + " 逐帧读取失败！");
            e.printStackTrace();
            return null;
        }
    }

    // Getters & Setters ...
    public ZombieState getState() { return state; }
    public void setState(ZombieState state) { this.state = state; }

    public void setRow(int i) {
        this.row = i;
    }

    public int getRow() {
        return row;
    }

    /** 换行时同步脚底高度，由 GamePanel 按当前模式的网格算出 y */
    public void setY(int y) {
        this.y = y;
    }

    /**
     * 换行：传入目标行的"草坪底边 Y"。
     * 普通僵尸就是"底边 - 脚底偏移"；气球僵尸会按自己当前的姿态（飘着/下落/落地）换算。
     */
    public void setLaneGroundY(int laneBottomY) {
        setY(laneBottomY - FEET_OFFSET_Y);
    }

    /** 被寒冰菇冰冻 frames 帧 */
    public void freeze(int frames) {
        this.freezeFrames = Math.max(this.freezeFrames, frames);
    }

    public boolean isFrozen() {
        return freezeFrames > 0;
    }

    /** 大蒜咬到时，请求把僵尸推到相邻行（-1 上 / +1 下） */
    public void requestLaneShift(int direction) {
        this.pendingLaneShift = direction;
    }

    /** GamePanel 取走换行请求，返回 0 表示没有请求 */
    public int consumeLaneShift() {
        int d = pendingLaneShift;
        pendingLaneShift = 0;
        return d;
    }
}
