package com.pvz;

import com.pvz.model.LawnMower;
import com.pvz.model.Pea;
import com.pvz.model.Plant;
import com.pvz.model.Sun;
import com.pvz.model.Zombie;
import com.pvz.model.plant.PeaShooter;
import com.pvz.model.plant.SunFlower;
import com.pvz.model.zombie.ConeZombie;
import com.pvz.model.zombie.UsualZombie;
import com.pvz.model.zombie.ScreenDoorZombie;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 游戏逻辑与输入：状态机、种植、僵尸、阳光、小推车。
 * 所有画面绘制都交给 GamePanel_UI。
 */
public class GamePanel extends JPanel implements Runnable {
    // 背景原图就是 1400x600
    public static final int SCREEN_WIDTH = 1400;
    public static final int SCREEN_HEIGHT = 600;

    // 草坪网格参数（按 background1sodded_midle.jpg 原始像素标定）
    public static final int GRID_START_X = 252;  // 草坪左边界
    public static final int GRID_START_Y = 80;   // 第 0 行上边界
    public static final int CELL_WIDTH = 83;     // 每列宽度（9 列铺满 252 ~ 999）
    public static final int CELL_HEIGHT = 99;    // 每行高度
    public static final int GRID_COLS = 9;       // 每行 9 个格子
    public static final int GRID_ROWS = 5;       // 草坪共 5 行
    static final int TEST_ROW = 2;               // 单条草坪测试行

    // 顶部卡片槽（命中和绘制共用这套尺寸）
    static final int CARD_Y = 12;
    static final int CARD_W = 55;
    static final int CARD_H = 66;
    static final int SUN_CARD_X = 100;
    static final int PEA_CARD_X = 165;

    static final int CARD_NONE = -1;
    static final int CARD_SUNFLOWER = 0;
    static final int CARD_PEASHOOTER = 1;

    // 阳光计数器中心点
    private static final int SUN_COUNTER_X = 55;
    private static final int SUN_COUNTER_Y = 45;

    public enum GameState { MENU, DAVE_TALKING, SODDING, SINGLE_LANE, LARGE_WAVE, FULL_LAWN, GAME_OVER }

    /** 主菜单里可选的难度 */
    public enum GameMode { NORMAL, HARD }

    // 游戏从主菜单开始
    GameState currentState = GameState.MENU;
    GameMode selectedMode = null;   // 必须先选模式才能点开始

    // 未选模式时点"开始"弹出的居中提示
    private static final int MODE_TOAST_FRAMES = 120;
    int modeToastTimer = 0;

    // 主菜单里鼠标指向的对象（画面上高亮用）
    int menuHover = GamePanel_UI.HOVER_NONE;

    // --- 困难模式：草坪铺满时的网格（按 background1.jpg 标定）---
    // 草地实际范围 x 256~994、y 100~573，5 行等分后每行约 95px
    private static final int FULL_GRID_START_X = 256;
    private static final int FULL_GRID_START_Y = 100;
    private static final int FULL_CELL_WIDTH = 82;
    private static final int FULL_CELL_HEIGHT = 95;

    int sunCount = 150;
    int selectedCard = CARD_NONE; // 当前选中的卡片，-1 表示没有选中

    // --- 开场剧情 ---
    String[] daveDialogues = {
        "邻居你好！我是疯狂戴夫！",
         "世界线有变，僵尸要来吃你的脑子了！",
         "请守护好家门！",
        "不过别担心，我先给你一条草坪和几株植物！",
        "迎战第一波僵尸吧！"
    };
    int dialogueIndex = 0;   // 当前对话序号

    // --- 铺草坪动画 ---
    private static final int SOD_ROLL_SPEED = 6; // 草卷每帧向前推进的像素
    int sodRollX = GRID_START_X;                 // 草卷当前所在的 X

    final List<Plant> plants = new ArrayList<>();
    final List<Zombie> zombies = new ArrayList<>();
    final List<Pea> peas = new ArrayList<>();
    final List<Sun> suns = new ArrayList<>();
    final List<LawnMower> mowers = new ArrayList<>();

    // 失败画面震动的帧计数
    int gameOverFrame = 0;

    // 一大波僵尸警示的剩余帧（约 3 秒）
    int largeWaveTimer = 0;

    private final GamePanel_UI ui;
    private Thread gameThread;
    private boolean isRunning = false;

    public GamePanel() {
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setBackground(Color.DARK_GRAY);
        setDoubleBuffered(true);
        setFocusable(true);

        // 画面相关全部交给 UI（图片也由它加载）
        ui = new GamePanel_UI(this);

        // 监听鼠标事件：点击卡片 & 种植植物 & 收集阳光
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleMouseClick(e.getX(), e.getY());
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                // 主菜单：悬停在按钮/石牌上时变小手，并记下悬停对象用于高亮
                if (currentState == GameState.MENU) {
                    menuHover = ui.menuHitTest(e.getX(), e.getY());
                    setCursor(Cursor.getPredefinedCursor(
                            menuHover == GamePanel_UI.HOVER_NONE ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
                    return;
                }
                // 鼠标悬停在阳光上时变成小手
                setCursor(Cursor.getPredefinedCursor(
                        isOverSun(e.getX(), e.getY()) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    /** 草坪铺好后，进入单条草坪战斗：放小推车 + 刷第一批僵尸 */
    private void setupSingleLane() {
        // 小推车：停在测试行左侧、草坪边缘
        mowers.add(new LawnMower(lawnLeftX() - 78, laneBottomFor(TEST_ROW) - 57,
                TEST_ROW, SCREEN_WIDTH + 100));
        spawnFirstWaveZombies();
    }
    //简单模式：第一批僵尸
    /** 第一批僵尸：出场 X 随机落在右边缘一带，等待时间错开形成排队进场 */
    private void spawnFirstWaveZombies() {
        Random rand = new Random();
        int spawnMinX = SCREEN_WIDTH - 390;
        int spawnMaxX = SCREEN_WIDTH - 215;
        int slot = (spawnMaxX - spawnMinX) / 3; // 每只僵尸占一段随机区间，避免出生就重叠
        for (int i = 0; i < 2; i++) {
            int spawnX = spawnMinX + i * slot + rand.nextInt(slot);
            int waitFrames = 150 + i * 70 + rand.nextInt(40);

            Zombie z;
            if (i == 1) {
                z = new ConeZombie(spawnX, zombieSpawnYFor(TEST_ROW));
            } else {
                z = new UsualZombie(spawnX, zombieSpawnYFor(TEST_ROW));
            }
            z.setRow(TEST_ROW);
            z.startWaiting(waitFrames);
            zombies.add(z);
        }
    }

    /** 戴夫讲完话：草卷从草坪左边开始铺 */
    private void startSodRoll() {
        currentState = GameState.SODDING;
        sodRollX = GRID_START_X;
    }

    /** 困难模式：跳过铺草坪演出，直接草坪铺满开始（波次内容后续再写） */
    private void startFullLawn() {
        currentState = GameState.FULL_LAWN;
        for (int row = 0; row < GRID_ROWS; row++) {
            mowers.add(new LawnMower(lawnLeftX() - 78, laneBottomFor(row) - 57,
                    row, SCREEN_WIDTH + 100));
        }
    }

    /**
     * 第一波僵尸全部清空：切到"一大波"警示，同时补齐另外 4 行的小推车。
     * 单条草坪只放了 TEST_ROW 那一辆，其余 4 行此时补上，进入满屏草坪后 5 行都有防护。
     */
    private void enterLargeWave() {
        currentState = GameState.LARGE_WAVE;
        largeWaveTimer = 180; // 约 3 秒（60fps × 3）
        for (int row = 0; row < GRID_ROWS; row++) {
            if (row == TEST_ROW) continue; // 第 2 行已经放过
            boolean hasMower = false;
            for (LawnMower m : mowers) {
                if (m.getRow() == row) { hasMower = true; break; }
            }
            if (!hasMower) {
                mowers.add(new LawnMower(lawnLeftX() - 78, laneBottomFor(row) - 57,
                        row, SCREEN_WIDTH + 100));
            }
        }
    }

/*设置行数和列数的间距
 */
    /** 第 col 列的左边界 X */
    public static int cellX(int col) {
        return GRID_START_X + col * CELL_WIDTH;
    }

    /** 第 row 行的上边界 Y */
    public static int cellY(int row) {
        return GRID_START_Y + row * CELL_HEIGHT;
    }

    /** 第 row 行的下边界 Y（脚底应该踩在这条线上） */
    public static int laneBottom(int row) {
        return cellY(row) + CELL_HEIGHT;
    }

    // ==================== 按当前模式取网格（困难模式用 FULL_ 这套） ====================

    /** 草坪左边界 X，也是僵尸"到家门"的判定线 */
    private int lawnLeftX() {
        return (currentState == GameState.FULL_LAWN || currentState == GameState.LARGE_WAVE)
                ? FULL_GRID_START_X : GRID_START_X;
    }

    /** 第 row 行的下边界 Y */
    private int laneBottomFor(int row) {
        if (currentState == GameState.FULL_LAWN || currentState == GameState.LARGE_WAVE) {
            return FULL_GRID_START_Y + (row + 1) * FULL_CELL_HEIGHT;
        }
        return laneBottom(row);
    }

    /** 让僵尸的脚踩在当前模式这条行的底边上 */
    private int zombieSpawnYFor(int row) {
        return laneBottomFor(row) - Zombie.FEET_OFFSET_Y;
    }

    private void handleMouseClick(int mouseX, int mouseY) {
        // --- 主菜单：选择模式 / 点击开始 ---
        if (currentState == GameState.MENU) {
            handleMenuClick(mouseX, mouseY);
            return;
        }
        // --- 戴夫说话：讲完按所选模式进入不同开局 ---
        if (currentState == GameState.DAVE_TALKING) {
            dialogueIndex++;
            if (dialogueIndex >= daveDialogues.length) {
                if (selectedMode == GameMode.HARD) {
                    startFullLawn();
                } else {
                    startSodRoll();
                }
            }
            return;
        }
        if (currentState == GameState.SODDING) {
            return; // 铺草坪演出期间不响应点击
        }

        // 0. 优先收集阳光
        for (int i = suns.size() - 1; i >= 0; i--) {
            if (suns.get(i).contains(mouseX, mouseY)) {
                suns.get(i).startCollect(SUN_COUNTER_X, SUN_COUNTER_Y);
                return;
            }
        }

        // 1. 点击顶部卡片槽
        if (mouseY >= CARD_Y && mouseY <= CARD_Y + CARD_H) {
            if (mouseX >= SUN_CARD_X && mouseX <= SUN_CARD_X + CARD_W) {
                toggleCard(CARD_SUNFLOWER, SunFlower.COST);
                return;
            }
            if (mouseX >= PEA_CARD_X && mouseX <= PEA_CARD_X + CARD_W) {
                toggleCard(CARD_PEASHOOTER, PeaShooter.COST);
                return;
            }
        }

        // 2. 如果已选中卡片，点击草坪网格进行种植
        if (selectedCard != CARD_NONE) {
            boolean fullLawn = (currentState == GameState.FULL_LAWN || currentState == GameState.LARGE_WAVE);
            int gridX = fullLawn ? FULL_GRID_START_X : GRID_START_X;
            int gridY = fullLawn ? FULL_GRID_START_Y : GRID_START_Y;
            int cellW = fullLawn ? FULL_CELL_WIDTH : CELL_WIDTH;
            int cellH = fullLawn ? FULL_CELL_HEIGHT : CELL_HEIGHT;

            int col = (mouseX - gridX) / cellW;
            int row = (mouseY - gridY) / cellH;

            // 单条草坪只开放测试行；草坪铺满后 5 行都能种
            boolean rowAllowed = fullLawn ? (row >= 0 && row < GRID_ROWS) : (row == TEST_ROW);
            if (rowAllowed && col >= 0 && col < GRID_COLS && !isCellOccupied(row, col)) {
                // 植物比格子略宽，居中摆放，左右各溢出一点
                int plantX = gridX + col * cellW + (cellW - Plant.DRAW_SIZE) / 2;
                int plantY = gridY + row * cellH + (cellH - Plant.DRAW_SIZE) / 2;

                if (selectedCard == CARD_SUNFLOWER && sunCount >= SunFlower.COST) {
                    plants.add(new SunFlower(plantX, plantY, row, col));
                    sunCount -= SunFlower.COST;
                    selectedCard = CARD_NONE;
                } else if (selectedCard == CARD_PEASHOOTER && sunCount >= PeaShooter.COST) {
                    plants.add(new PeaShooter(plantX, plantY, row, col));
                    sunCount -= PeaShooter.COST;
                    selectedCard = CARD_NONE;
                }
            }
        }
    }

    /**
     * 主菜单点击：
     * 石牌选模式；点"开始"时如果还没选模式，就弹居中提示，不进入游戏。
     */
    private void handleMenuClick(int mouseX, int mouseY) {
        int hit = ui.menuHitTest(mouseX, mouseY);
        if (hit == GamePanel_UI.HOVER_NORMAL) {
            selectedMode = GameMode.NORMAL;
            modeToastTimer = 0;
        } else if (hit == GamePanel_UI.HOVER_HARD) {
            selectedMode = GameMode.HARD;
            modeToastTimer = 0;
        } else if (hit == GamePanel_UI.HOVER_PLAY) {
            if (selectedMode == null) {
                modeToastTimer = MODE_TOAST_FRAMES; // 请先选择一种模式
                return;
            }
            currentState = GameState.DAVE_TALKING;
            dialogueIndex = 0;
        }
    }

    /** 点卡片：够阳光才能选中，再点一次取消选中 */
    private void toggleCard(int card, int cost) {
        if (sunCount < cost) {
            selectedCard = CARD_NONE;
            return;
        }
        selectedCard = (selectedCard == card) ? CARD_NONE : card;
    }

    private boolean isCellOccupied(int row, int col) {
        for (Plant p : plants) {
            if (p.isAlive() && p.getRow() == row && p.getCol() == col) {
                return true;
            }
        }
        return false;
    }

    private boolean isOverSun(int mouseX, int mouseY) {
        for (Sun s : suns) {
            if (s.contains(mouseX, mouseY)) {
                return true;
            }
        }
        return false;
    }

    /** 这一行是否有僵尸进入豌豆射手的开火距离 */
    private boolean hasZombieInFireRange(int row) {
        for (Zombie z : zombies) {
            if (z.isTargetable() && z.getRow() == row
                    && z.getBodyX() < SCREEN_WIDTH - 410) {
                return true;
            }
        }
        return false;
    }

    /**
     * 启动该行还没用过的小推车。
     * @return true 表示成功启动（这一行还有推车可用，僵尸不该算进屋）；false 表示该行推车已经用掉
     */
    private boolean launchMowerForRow(int row) {
        for (LawnMower m : mowers) {
            if (m.getRow() == row && !m.isLaunched()) {
                m.launch();
                return true;
            }
        }
        return false;
    }

    private void update() {
        // --- 游戏结束：世界冻结，只让帧计数前进给震动效果 ---
        if (currentState == GameState.GAME_OVER) {
            gameOverFrame++;
            return;
        }

        // --- 主菜单：只跑居中提示的倒计时 ---
        if (currentState == GameState.MENU) {
            if (modeToastTimer > 0) {
                modeToastTimer--;
            }
            return;
        }

        // --- 戴夫讲话期间游戏世界暂停 ---
        if (currentState == GameState.DAVE_TALKING) {
            return;
        }

        // --- 铺草坪：草卷从左向右推进，铺完整条草坪后进入战斗 ---
        if (currentState == GameState.SODDING) {
            sodRollX += SOD_ROLL_SPEED;
            if (sodRollX >= cellX(GRID_COLS)) {
                currentState = GameState.SINGLE_LANE;
                setupSingleLane();
            }
            return;
        }

        // --- 一大波僵尸警示：倒计时结束后进入满屏草坪战斗 ---
        if (currentState == GameState.LARGE_WAVE) {
            if (largeWaveTimer > 0) {
                largeWaveTimer--;
            } else {
                currentState = GameState.FULL_LAWN;
            }
            // 不 return：让向日葵继续产阳光，僵尸列表为空其余逻辑空转
        }

        // 1. 更新植物状态并清理死亡植物
        for (int i = plants.size() - 1; i >= 0; i--) {
            Plant p = plants.get(i);
            if (!p.isAlive()) {
                plants.remove(i);
                continue;
            }
            p.update();

            // 豌豆射手：同一行有僵尸走进 SCREEN_WIDTH - 400 以内才开火
            if (p instanceof PeaShooter && hasZombieInFireRange(p.getRow())) {
                Pea pea = ((PeaShooter) p).tryShoot(zombies);
                if (pea != null) {
                    peas.add(pea);
                }
            }

            // 向日葵到时间产出一颗阳光
            if (p instanceof SunFlower) {
                Sun sun = ((SunFlower) p).tryProduceSun();
                if (sun != null) {
                    suns.add(sun);
                }
            }
        }

        // 2. 更新僵尸状态、检测面前植物并执行停滞啃咬逻辑
        for (int i = zombies.size() - 1; i >= 0; i--) {
            Zombie z = zombies.get(i);
            if (z.isAlive()) {
                z.checkPlantCollision(plants); // 检测与植物碰撞
                z.update();
                // 僵尸越过草坪左边界（家门）：
                // 先看这一行的小推车还能不能用 —— 能用就启动推车把它碾了，
                // 只有该行推车已经用掉（或本就没有）时，才算僵尸进屋、游戏结束。
                if (z.getBodyX() < lawnLeftX() && !launchMowerForRow(z.getRow())) {
                    currentState = GameState.GAME_OVER;
                }
            } else {
                zombies.remove(i);
            }
        }

        // 单条草坪：第一波僵尸全部清空后，弹出"一大波"警示并切到满屏草坪
        if (currentState == GameState.SINGLE_LANE && zombies.isEmpty()) {
            enterLargeWave();
        }

        // 3. 更新豌豆并检测命中
        for (int i = peas.size() - 1; i >= 0; i--) {
            Pea pea = peas.get(i);
            pea.update();

            boolean hit = false;
            for (Zombie z : zombies) {
                if (!z.isTargetable() || z.getRow() != pea.getRow()) continue;

                int zombieLeft = z.getBodyX();
                int zombieRight = z.getHitRightX();
                if (pea.getX() + Pea.WIDTH >= zombieLeft && pea.getX() <= zombieRight) {
                    z.takeDamage(pea.getDamage());
                    hit = true;
                    break;
                }
            }

            if (hit || pea.getX() > SCREEN_WIDTH) {
                peas.remove(i);
            }
        }

        // 4. 更新阳光：下落、停留、被收集后飞向计数器
        for (int i = suns.size() - 1; i >= 0; i--) {
            Sun s = suns.get(i);
            s.update();

            if (s.isCollected()) {
                sunCount += Sun.VALUE; // 飞到计数器才加阳光
                suns.remove(i);
            } else if (s.isExpired()) {
                suns.remove(i);
            }
        }

        // 5. 小推车：僵尸走到车前就启动，一路碾
        for (int i = mowers.size() - 1; i >= 0; i--) {
            LawnMower m = mowers.get(i);

            if (!m.isLaunched()) {
                for (Zombie z : zombies) {
                    if (z.isTargetable() && z.getRow() == m.getRow()
                            && z.getBodyX() <= m.getX() + m.getWidth()) {
                        m.launch();
                        break;
                    }
                }
            }

            if (m.isLaunched()) {
                m.update();
                for (Zombie z : zombies) {
                    if (z.isTargetable() && z.getRow() == m.getRow()
                            && z.getBodyX() <= m.getFrontX()) {
                        z.killByLawnMower();
                    }
                }
            }

            if (m.isFinished()) {
                mowers.remove(i);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        ui.paint((Graphics2D) g);
    }

    // 线程控制代码 ...
    public void startGameThread() { isRunning = true; gameThread = new Thread(this); gameThread.start(); }
    @Override public void run() {
        while (isRunning) {
            update(); repaint();
            try { Thread.sleep(16); } catch (Exception e) {}
        }
    }
}
