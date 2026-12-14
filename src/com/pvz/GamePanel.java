package com.pvz;

import com.pvz.model.LawnMower;
import com.pvz.model.Pea;
import com.pvz.model.Plant;
import com.pvz.model.Sun;
import com.pvz.model.Zombie;
import com.pvz.model.plant.CherryBomb;
import com.pvz.model.plant.Chomper;
import com.pvz.model.plant.Garlic;
import com.pvz.model.plant.IceShroom;
import com.pvz.model.plant.Jalapeno;
import com.pvz.model.plant.PeaShooter;
import com.pvz.model.plant.SunFlower;
import com.pvz.model.plant.TallNut;
import com.pvz.model.plant.WallNut;
import com.pvz.model.zombie.BalloonZombie;
import com.pvz.model.zombie.ConeZombie;
import com.pvz.model.zombie.FlagZombie;
import com.pvz.model.zombie.TurtleZombie;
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
    static final int CARD_STEP = 65;          // 卡片之间的横向间距
    static final int CARD_BAR_W = 690;        // 顶部种子槽总宽度（9 张卡片）
    static final int SUN_CARD_X = 100;
    static final int PEA_CARD_X = 165;
    static final int WALLNUT_CARD_X = 230;
    static final int CHOMPER_CARD_X = 295;
    static final int CHERRY_BOMB_CARD_X = 360;
    static final int JALAPENO_CARD_X = 425;
    static final int ICE_SHROOM_CARD_X = 490;
    static final int GARLIC_CARD_X = 555;
    static final int TALLNUT_CARD_X = 620;

    static final int CARD_NONE = -1;
    static final int CARD_SUNFLOWER = 0;
    static final int CARD_PEASHOOTER = 1;
    static final int CARD_WALLNUT = 2;
    static final int CARD_CHOMPER = 3;
    static final int CARD_CHERRYBOMB = 4;
    static final int CARD_JALAPENO = 5;
    static final int CARD_ICESHROOM = 6;
    static final int CARD_GARLIC = 7;
    static final int CARD_TALLNUT = 8;

    // 阳光计数器中心点
    private static final int SUN_COUNTER_X = 55;
    private static final int SUN_COUNTER_Y = 45;

    public enum GameState { MENU, DAVE_TALKING, SODDING, SINGLE_LANE, LARGE_WAVE, FULL_LAWN, LEVEL_SELECT, GAME_OVER }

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

    // 每局开局阳光
    static final int START_SUN = 150;
    int sunCount = START_SUN;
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

    // 进度条：本关累计刷出的僵尸数量（分母），剩余僵尸越少绿色进度越长
    int totalZombiesSpawned = 0;

    // --- 天空自然掉落的阳光（原版里不靠向日葵也会定时从天上落）---
    private static final long SKY_SUN_FIRST_MS = 5000;            // 开局第一颗
    private static final long SKY_SUN_INTERVAL_MS = 9500;         // 之后的平均间隔
    private static final long SKY_SUN_INTERVAL_JITTER_MS = 3000;  // 间隔随机浮动
    private static final double SKY_SUN_FALL_SPEED = 1.2;         // 下落速度（像素/帧）
    private long nextSkySunTime = 0;

    // ==================== 困难模式关卡与波次（参考原版节奏） ====================
    // 每一关都先给一段准备时间收阳光、种植物，然后一波一波放僵尸进来：
    // 越往后波间隔越短，当前波清光后下一波提前，最后一波是旗子打头的"一大波"。

    /** 一关的配置：背景、难度、波次节奏，以及这张背景对应的草坪网格 */
    static final class LevelConfig {
        final String bgPath;       // 草坪背景图
        final String name;         // 关卡名
        final String difficulty;   // 难度文字
        final int waves;           // 总波数（最后一波是一大波）
        final int finalWaveCount;  // 最后一波僵尸数量
        final long baseIntervalMs; // 前期两波的间隔
        final long minIntervalMs;  // 最短间隔
        final int maxBalloon;      // 每波气球僵尸上限
        final int gridStartX, gridStartY, cellW, cellH; // 这张背景的草坪网格
        final int startSun;        // 开局阳光

        LevelConfig(String bgPath, String name, String difficulty,
                    int waves, int finalWaveCount, long baseIntervalMs, long minIntervalMs,
                    int maxBalloon, int gridStartX, int gridStartY, int cellW, int cellH, int startSun) {
            this.bgPath = bgPath;
            this.name = name;
            this.difficulty = difficulty;
            this.waves = waves;
            this.finalWaveCount = finalWaveCount;
            this.baseIntervalMs = baseIntervalMs;
            this.minIntervalMs = minIntervalMs;
            this.maxBalloon = maxBalloon;
            this.gridStartX = gridStartX;
            this.gridStartY = gridStartY;
            this.cellW = cellW;
            this.cellH = cellH;
            this.startSun = startSun;
        }
    }

    /**
     * 困难模式的 5 个关卡：背景不同、僵尸组成和波次节奏逐关加码。
     * 整体难度比最初的设计提升了一档：现在的关卡1 = 原来的关卡2，依此类推，
     * 关卡5 是重新设计的最难关。
     */
    static final LevelConfig[] HARD_LEVELS = {
            // 关卡1：原关卡2的难度——白天前院，开始有龟壳僵尸
            new LevelConfig("/com/pvz/set_background/background1.jpg", "白天·前院", "普通",
                    8, 6, 21000, 14000, 0,
                    FULL_GRID_START_X, FULL_GRID_START_Y, FULL_CELL_WIDTH, FULL_CELL_HEIGHT, 150),
            // 关卡2：原关卡3的难度——铁门、气球开始登场
            new LevelConfig("/com/pvz/set_background/background1.jpg", "白天·前院 II", "困难",
                    9, 7, 20000, 13000, 1,
                    FULL_GRID_START_X, FULL_GRID_START_Y, FULL_CELL_WIDTH, FULL_CELL_HEIGHT, 150),
            // 关卡3：原关卡4的难度——夜晚前院，气球最多两只
            new LevelConfig("/com/pvz/set_background/background1_night.jpg", "夜晚·前院", "很难",
                    10, 8, 19000, 12000, 2,
                    FULL_GRID_START_X, FULL_GRID_START_Y, FULL_CELL_WIDTH, FULL_CELL_HEIGHT, 150),
            // 关卡4：原关卡5的难度——海底庭院，波数最多
            new LevelConfig("/com/pvz/set_background/background2.jpg", "海底·庭院", "噩梦",
                    12, 10, 18000, 11000, 2,
                    258, 75, 80, 105, 150),
            // 关卡5：新设计的最难关——雪夜屋顶，波次更密、硬僵尸比例更高、气球最多三只
            new LevelConfig("/com/pvz/set_background/background4.jpg", "雪夜·屋顶", "地狱",
                    14, 12, 17000, 10000, 3,
                    164, 84, 81, 103, 150)
    };

    /** 每关开局的准备时间：收阳光、种植物，五个关卡一样长 */
    private static final long HARD_FIRST_WAVE_MS = 25000;
    /** 普通模式草坪铺满后，距离第一波的时间（前面单条草坪已经算过了） */
    private static final long NORMAL_FULL_FIRST_WAVE_MS = 10000;
    private static final long HARD_WAVE_INTERVAL_STEP_MS = 900; // 每波缩短的间隔
    private static final long HARD_WAVE_RUSH_DELAY_MS = 4000;   // 当波清空后下一波提前到多久
    private static final int HARD_BANNER_FRAMES = 180;          // 大波警示约 3 秒

    private int hardWaveIndex = 0; // 本关已经刷出的波数
    private long nextHardWaveTime = 0;
    int giantWaveBannerTimer = 0;  // UI 用：困难模式"一大波僵尸"横幅剩余帧

    // 最后一波清空后先在草坪上停一会儿再回关卡页，给玩家看清"已经打完了"
    private static final int LEVEL_CLEAR_DELAY_FRAMES = 240; // 约 4 秒
    int levelClearDelayFrames = 0; // UI 用：>0 时显示"关卡完成"

    int currentLevelIndex = -1;          // 困难模式当前关卡下标（0 起）
    final boolean[] levelCleared = new boolean[HARD_LEVELS.length]; // 已通关的关卡
    int levelHover = GamePanel_UI.LEVEL_HIT_NONE; // 关卡选择页面里鼠标指向的关卡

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
                // 关卡选择页：指向关卡或返回按钮时变小手
                if (currentState == GameState.LEVEL_SELECT) {
                    levelHover = ui.levelSelectHitTest(e.getX(), e.getY());
                    setCursor(Cursor.getPredefinedCursor(
                            levelHover == GamePanel_UI.LEVEL_HIT_NONE ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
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
        resetSkySunTimer();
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
        totalZombiesSpawned += 2;
    }

    /** 戴夫讲完话：草卷从草坪左边开始铺 */
    private void startSodRoll() {
        currentState = GameState.SODDING;
        sodRollX = GRID_START_X;
    }

    /** 进入关卡选择页（开局选关 / 打完一关后回到这里） */
    private void enterLevelSelect() {
        currentState = GameState.LEVEL_SELECT;
        selectedCard = CARD_NONE;
        levelHover = GamePanel_UI.LEVEL_HIT_NONE;
        levelClearDelayFrames = 0;
    }

    /**
     * 开始困难模式的第 idx 关：清空上一关残留的植物、僵尸、阳光，
     * 直接把草坪铺满（不走戴夫对话），按这一关的背景网格摆好小推车，开始波次倒计时。
     */
    private void startHardLevel(int idx) {
        if (idx < 0 || idx >= HARD_LEVELS.length) return;
        currentLevelIndex = idx;
        LevelConfig cfg = HARD_LEVELS[idx];
        resetBattleWorld(cfg.startSun);

        currentState = GameState.FULL_LAWN;
        for (int row = 0; row < GRID_ROWS; row++) {
            mowers.add(new LawnMower(lawnLeftX() - 78, laneBottomFor(row) - 57,
                    row, SCREEN_WIDTH + 100));
        }
        resetSkySunTimer();
        startHardWaves();
    }

    /**
     * 开新一局前把上一局残留的东西全部清干净：
     * 植物、僵尸、豌豆、阳光、小推车、选中卡片、阳光数、各类计时器。
     * 困难模式选关和普通模式开局（戴夫讲话前）都会调用它。
     */
    private void resetBattleWorld(int startSun) {
        plants.clear();
        zombies.clear();
        peas.clear();
        suns.clear();
        mowers.clear();
        selectedCard = CARD_NONE;
        sunCount = startSun;
        totalZombiesSpawned = 0;
        gameOverFrame = 0;
        largeWaveTimer = 0;
        hardWaveIndex = 0;
        giantWaveBannerTimer = 0;
        levelClearDelayFrames = 0;
        nextHardWaveTime = 0;
        ui.resetProgressBar();
    }

    // ==================== 困难模式波次 ====================

    /** 当前关卡配置，非困难模式 / 还没选关时返回 null */
    private LevelConfig hardLevel() {
        if (selectedMode == GameMode.HARD
                && currentLevelIndex >= 0 && currentLevelIndex < HARD_LEVELS.length) {
            return HARD_LEVELS[currentLevelIndex];
        }
        return null;
    }

    /**
     * 当前生效的波次配置：
     * 困难模式用所选关卡；普通模式的满屏草坪保持原本"关卡2"的强度（即现在的关卡1）。
     */
    private LevelConfig waveConfig() {
        if (selectedMode == GameMode.HARD) return hardLevel();
        if (selectedMode == GameMode.NORMAL && currentState == GameState.FULL_LAWN) {
            return HARD_LEVELS[0];
        }
        return null;
    }

    /** 波次按哪一关的僵尸组成来刷（普通模式满屏草坪 = 现在的关卡1） */
    private int waveLevelIndex() {
        return selectedMode == GameMode.HARD ? currentLevelIndex : 0;
    }

    /** 大蒜要把僵尸推到相邻行，只有草坪铺满（多行）时才能用 */
    boolean isGarlicUsable() {
        return isFullLawnState();
    }

    /** 困难模式开局：先给一段准备时间再放第一波进来 */
    private void startHardWaves() {
        startWaves(HARD_FIRST_WAVE_MS);
    }

    /** 波次计时归零，firstDelayMs 之后开始第一波 */
    private void startWaves(long firstDelayMs) {
        hardWaveIndex = 0;
        giantWaveBannerTimer = 0;
        nextHardWaveTime = System.currentTimeMillis() + firstDelayMs;
    }

    /** 每帧推进波次计时，到点就刷下一波 */
    private void updateHardWaves() {
        if (giantWaveBannerTimer > 0) {
            giantWaveBannerTimer--;
        }
        LevelConfig cfg = waveConfig();
        if (cfg == null || hardWaveIndex >= cfg.waves) return;

        long now = System.currentTimeMillis();
        if (now < nextHardWaveTime) {
            // 这一波已经清干净：下一波提前杀到（原版里清得快，下一波来得也快）
            // 开局准备时间不参与加速，否则第一波会提前闯进来
            boolean cleared = hardWaveIndex > 0 && !hasTargetableZombie();
            if (cleared && now < nextHardWaveTime - HARD_WAVE_RUSH_DELAY_MS) {
                nextHardWaveTime = now + HARD_WAVE_RUSH_DELAY_MS;
            }
            return;
        }

        hardWaveIndex++;
        spawnHardWave(hardWaveIndex);
        nextHardWaveTime = now + hardWaveIntervalFor(hardWaveIndex);
    }

    /** 两波之间的间隔：越往后越短，再带一点随机 */
    private long hardWaveIntervalFor(int wave) {
        LevelConfig cfg = waveConfig();
        if (cfg == null) return HARD_FIRST_WAVE_MS;
        long base = cfg.baseIntervalMs - wave * HARD_WAVE_INTERVAL_STEP_MS;
        base = Math.max(cfg.minIntervalMs, base);
        return base + (long) (Math.random() * 3000);
    }

    /**
     * 刷出一波僵尸。
     * 前几波只有普通/路障僵尸，之后逐步加入龟壳、铁门、气球；
     * 最后一波是"一大波"：旗子僵尸打头，全行铺开，同时弹出警示横幅。
     */
    private void spawnHardWave(int wave) {
        LevelConfig cfg = waveConfig();
        if (cfg == null) return;

        boolean finalWave = wave >= cfg.waves;
        // 1、1、1、2、2、2、3、3、3……，最后一波按关卡配置来
        int count = finalWave ? cfg.finalWaveCount : 1 + (wave - 1) / 3;

        if (finalWave) {
            giantWaveBannerTimer = HARD_BANNER_FRAMES;
        }

        // 从草坪右缘外侧走进来
        int lawnRight = gridX() + GRID_COLS * gridCellW();
        int baseX = Math.max(lawnRight + 30, SCREEN_WIDTH - 380);
        int balloons = 0;

        for (int i = 0; i < count; i++) {
            int row = finalWave ? (i % GRID_ROWS) : (int) (Math.random() * GRID_ROWS);
            int spawnX = baseX + (i % 3) * 45;

            Zombie z;
            if (finalWave && i == 0) {
                z = new FlagZombie(spawnX, zombieSpawnYFor(row));
            } else if (wave >= 4 && balloons < cfg.maxBalloon && Math.random() < 0.18) {
                z = new BalloonZombie(spawnX, zombieSpawnYFor(row));
                balloons++;
            } else {
                z = groundZombieForWave(waveLevelIndex(), wave, spawnX, row);
            }

            z.setRow(row);
            // 同一波里依次隔开一点走进来，别齐刷刷叠成一坨
            z.startWaiting(i * 15 + (int) (Math.random() * 15));
            zombies.add(z);
        }
        totalZombiesSpawned += count;
    }

    /** 按关卡和波数挑地面僵尸：关卡越高、波数越靠后，出现的僵尸越硬 */
    private Zombie groundZombieForWave(int levelIdx, int wave, int spawnX, int row) {
        double r = Math.random();
        switch (levelIdx) {
            case 0: // 关卡1（原关卡2）：路障为主，偶尔龟壳
                if (wave >= 3 && r < 0.15) return new TurtleZombie(spawnX, zombieSpawnYFor(row));
                if (wave >= 2 && r < 0.55) return new ConeZombie(spawnX, zombieSpawnYFor(row));
                return new UsualZombie(spawnX, zombieSpawnYFor(row));
            case 1: // 关卡2（原关卡3）：铁门、龟壳、路障混编
                if (r < 0.15) return new ScreenDoorZombie(spawnX, zombieSpawnYFor(row));
                if (r < 0.35) return new TurtleZombie(spawnX, zombieSpawnYFor(row));
                if (r < 0.70) return new ConeZombie(spawnX, zombieSpawnYFor(row));
                return new UsualZombie(spawnX, zombieSpawnYFor(row));
            case 2: // 关卡3（原关卡4）：硬骨头更多
                if (r < 0.25) return new ScreenDoorZombie(spawnX, zombieSpawnYFor(row));
                if (r < 0.50) return new TurtleZombie(spawnX, zombieSpawnYFor(row));
                if (r < 0.80) return new ConeZombie(spawnX, zombieSpawnYFor(row));
                return new UsualZombie(spawnX, zombieSpawnYFor(row));
            case 3: // 关卡4（原关卡5）：几乎全是硬僵尸
                if (r < 0.20) return new ScreenDoorZombie(spawnX, zombieSpawnYFor(row));
                if (r < 0.45) return new TurtleZombie(spawnX, zombieSpawnYFor(row));
                if (r < 0.75) return new ConeZombie(spawnX, zombieSpawnYFor(row));
                return new UsualZombie(spawnX, zombieSpawnYFor(row));
            default: // 关卡5：铁门和龟壳过半，普通僵尸只是点缀
                if (r < 0.25) return new ScreenDoorZombie(spawnX, zombieSpawnYFor(row));
                if (r < 0.60) return new TurtleZombie(spawnX, zombieSpawnYFor(row));
                if (r < 0.90) return new ConeZombie(spawnX, zombieSpawnYFor(row));
                return new UsualZombie(spawnX, zombieSpawnYFor(row));
        }
    }

    /** 场上还有能被攻击的僵尸吗（死亡动画中的不算） */
    private boolean hasTargetableZombie() {
        for (Zombie z : zombies) {
            if (z.isTargetable()) return true;
        }
        return false;
    }

    /** 进度条进度 0~1：困难模式按波次推进，普通模式把单条草坪算作第一段 */
    double progressRatio() {
        LevelConfig cfg = hardLevel();
        if (cfg != null) {
            double p = (double) hardWaveIndex / cfg.waves;
            return Math.max(0.0, Math.min(1.0, p));
        }
        if (selectedMode == GameMode.NORMAL) {
            LevelConfig lv = HARD_LEVELS[0];
            double introPart;
            if (currentState == GameState.SINGLE_LANE || currentState == GameState.LARGE_WAVE) {
                // 单条草坪：按这两只僵尸清掉的比例算，清完正好是第一段
                int total = Math.max(1, totalZombiesSpawned);
                int remaining = 0;
                for (Zombie z : zombies) {
                    if (z.isTargetable()) remaining++;
                }
                introPart = 1.0 - (double) remaining / total;
            } else {
                introPart = 1.0;
            }
            double p = (introPart + hardWaveIndex) / (1.0 + lv.waves);
            return Math.max(0.0, Math.min(1.0, p));
        }
        if (totalZombiesSpawned <= 0) return 0;
        int remaining = 0;
        for (Zombie z : zombies) {
            if (z.isTargetable()) remaining++;
        }
        double p = 1.0 - (double) remaining / totalZombiesSpawned;
        return Math.max(0.0, Math.min(1.0, p));
    }

    // ==================== 天空自然掉落的阳光 ====================

    /** 进入战斗时重新开始计时 */
    private void resetSkySunTimer() {
        nextSkySunTime = System.currentTimeMillis() + SKY_SUN_FIRST_MS;
    }

    /**
     * 原版里草坪上方每隔十来秒就会自然飘下一颗阳光（和向日葵无关），
     * 这里按同样节奏做：x 落在草坪范围内随机，落点是草坪上随机的一片草地，
     * 从屏幕顶部慢慢飘下来，落地后停留几秒没被点掉就消失。
     */
    private void updateSkySun() {
        long now = System.currentTimeMillis();
        if (nextSkySunTime == 0) {
            resetSkySunTimer();
            return;
        }
        if (now < nextSkySunTime) return;

        // 下一颗的间隔带点随机，别让节奏太机械
        nextSkySunTime = now + SKY_SUN_INTERVAL_MS
                + (long) (Math.random() * SKY_SUN_INTERVAL_JITTER_MS);

        boolean fullLawn = isFullLawnState();
        int gridW = GRID_COLS * gridCellW();
        int sunX = gridX() + (int) (Math.random() * Math.max(1, gridW - Sun.SIZE));

        // 落点：满屏草坪在 5 行里随机；单条草坪只落在测试行那条草带上
        int landY;
        if (fullLawn) {
            int lawnTop = gridY();
            int lawnH = GRID_ROWS * gridCellH();
            landY = lawnTop + (int) (Math.random() * Math.max(1, lawnH - Sun.SIZE));
        } else {
            int laneTop = cellY(TEST_ROW);
            landY = laneTop + (int) (Math.random() * Math.max(1, CELL_HEIGHT - Sun.SIZE));
        }

        suns.add(new Sun(sunX, -Sun.SIZE, landY, SKY_SUN_FALL_SPEED));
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

    /**
     * 右上角进度条显示的关卡号：
     * 困难模式显示当前选的关卡（关卡1~5）；
     * 单条草坪 / 一大波警示 = 关卡 0；普通模式满屏草坪 = 关卡 1。
     */
    int currentLevel() {
        LevelConfig cfg = hardLevel();
        if (cfg != null && (currentState == GameState.FULL_LAWN || currentState == GameState.LEVEL_SELECT)) {
            return currentLevelIndex + 1;
        }
        if (currentState == GameState.SINGLE_LANE || currentState == GameState.LARGE_WAVE) {
            return 0;
        }
        return 1;
    }

    /** 当前应该用哪张草坪背景图（关卡选择页和结算页不画草坪） */
    String currentLawnBgPath() {
        LevelConfig cfg = hardLevel();
        if (cfg != null && currentState == GameState.FULL_LAWN) {
            return cfg.bgPath;
        }
        return "/com/pvz/set_background/background1.jpg";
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

    // ==================== 按当前模式/关卡取网格 ====================
    // 困难模式每关的背景草地位置不一样，网格参数跟着关卡配置走；
    // 普通模式仍然用 FULL_GRID_* 和单条草坪的常量。

    private boolean isFullLawnState() {
        return currentState == GameState.FULL_LAWN || currentState == GameState.LARGE_WAVE;
    }

    /** 当前网格左边界 X */
    private int gridX() {
        LevelConfig cfg = hardLevel();
        if (cfg != null && currentState == GameState.FULL_LAWN) return cfg.gridStartX;
        return isFullLawnState() ? FULL_GRID_START_X : GRID_START_X;
    }

    /** 当前网格上边界 Y */
    private int gridY() {
        LevelConfig cfg = hardLevel();
        if (cfg != null && currentState == GameState.FULL_LAWN) return cfg.gridStartY;
        return isFullLawnState() ? FULL_GRID_START_Y : GRID_START_Y;
    }

    /** 当前网格单格宽 */
    private int gridCellW() {
        LevelConfig cfg = hardLevel();
        if (cfg != null && currentState == GameState.FULL_LAWN) return cfg.cellW;
        return isFullLawnState() ? FULL_CELL_WIDTH : CELL_WIDTH;
    }

    /** 当前网格单格高 */
    private int gridCellH() {
        LevelConfig cfg = hardLevel();
        if (cfg != null && currentState == GameState.FULL_LAWN) return cfg.cellH;
        return isFullLawnState() ? FULL_CELL_HEIGHT : CELL_HEIGHT;
    }

    /** 草坪左边界 X，也是僵尸"到家门"的判定线 */
    private int lawnLeftX() {
        return gridX();
    }

    /** 第 row 行的下边界 Y */
    private int laneBottomFor(int row) {
        return gridY() + (row + 1) * gridCellH();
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
                    enterLevelSelect();
                } else {
                    startSodRoll();
                }
            }
            return;
        }
        if (currentState == GameState.SODDING) {
            return; // 铺草坪演出期间不响应点击
        }

        // --- 关卡选择页：点关卡开始 / 点返回回主菜单 ---
        if (currentState == GameState.LEVEL_SELECT) {
            int hit = ui.levelSelectHitTest(mouseX, mouseY);
            if (hit == GamePanel_UI.LEVEL_HIT_BACK) {
                currentState = GameState.MENU;
                menuHover = GamePanel_UI.HOVER_NONE;
            } else if (hit >= 0) {
                startHardLevel(hit);
            }
            return;
        }

        // --- 结算画面：点一下回关卡选择（困难模式）/ 留在原地（普通模式暂无） ---
        if (currentState == GameState.GAME_OVER) {
            if (selectedMode == GameMode.HARD) {
                enterLevelSelect();
            }
            return;
        }

        // 0. 优先收集阳光
        for (int i = suns.size() - 1; i >= 0; i--) {
            if (suns.get(i).contains(mouseX, mouseY)) {
                suns.get(i).startCollect(SUN_COUNTER_X, SUN_COUNTER_Y);
                return;
            }
        }

        // 1. 点击顶部卡片槽（卡片按等间距排列，直接算出第几张）
        if (mouseY >= CARD_Y && mouseY <= CARD_Y + CARD_H && mouseX >= SUN_CARD_X) {
            int offset = mouseX - SUN_CARD_X;
            if (offset % CARD_STEP <= CARD_W) {
                int card = offset / CARD_STEP;
                if (card >= 0 && card <= CARD_TALLNUT) {
                    toggleCard(card);
                }
            }
            return;
        }

        // 2. 如果已选中卡片，点击草坪网格进行种植
        if (selectedCard != CARD_NONE) {
            boolean fullLawn = isFullLawnState();
            int gx = gridX();
            int gy = gridY();
            int cw = gridCellW();
            int ch = gridCellH();

            int col = (mouseX - gx) / cw;
            int row = (mouseY - gy) / ch;

            // 单条草坪只开放测试行；草坪铺满后 5 行都能种
            boolean rowAllowed = fullLawn ? (row >= 0 && row < GRID_ROWS) : (row == TEST_ROW);
            if (rowAllowed && col >= 0 && col < GRID_COLS && !isCellOccupied(row, col)) {
                // 植物比格子略宽，居中摆放，左右各溢出一点
                int plantX = gx + col * cw + (cw - Plant.DRAW_SIZE) / 2;
                int plantY = gy + row * ch + (ch - Plant.DRAW_SIZE) / 2;

                int cost = costOf(selectedCard);
                Plant newPlant = createPlant(selectedCard, plantX, plantY, row, col);
                if (newPlant != null && sunCount >= cost) {
                    plants.add(newPlant);
                    sunCount -= cost;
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
            if (selectedMode == GameMode.HARD) {
                // 困难模式：先进关卡选择页，选好关直接满屏草坪开打
                enterLevelSelect();
            } else {
                // 普通模式：从头开始，先把上一局（可能是困难模式）的植物和阳光清掉，
                // 再让戴夫把开场白讲完、重新铺草坪
                currentLevelIndex = -1;
                resetBattleWorld(START_SUN);
                currentState = GameState.DAVE_TALKING;
                dialogueIndex = 0;
            }
        }
    }

    /** 点卡片：够阳光才能选中，再点一次取消选中 */
    private void toggleCard(int card) {
        // 大蒜靠把僵尸推到相邻行生效，单条草坪无处可推，直接不让选
        if (card == CARD_GARLIC && !isGarlicUsable()) {
            selectedCard = CARD_NONE;
            return;
        }
        if (sunCount < costOf(card)) {
            selectedCard = CARD_NONE;
            return;
        }
        selectedCard = (selectedCard == card) ? CARD_NONE : card;
    }

    /** 每种卡片的种植价格 */
    private int costOf(int card) {
        switch (card) {
            case CARD_SUNFLOWER: return SunFlower.COST;
            case CARD_PEASHOOTER: return PeaShooter.COST;
            case CARD_WALLNUT: return WallNut.COST;
            case CARD_CHOMPER: return Chomper.COST;
            case CARD_CHERRYBOMB: return CherryBomb.COST;
            case CARD_JALAPENO: return Jalapeno.COST;
            case CARD_ICESHROOM: return IceShroom.COST;
            case CARD_GARLIC: return Garlic.COST;
            case CARD_TALLNUT: return TallNut.COST;
            default: return Integer.MAX_VALUE;
        }
    }

    /** 按卡片编号创建对应植物 */
    private Plant createPlant(int card, int x, int y, int row, int col) {
        switch (card) {
            case CARD_SUNFLOWER: return new SunFlower(x, y, row, col);
            case CARD_PEASHOOTER: return new PeaShooter(x, y, row, col);
            case CARD_WALLNUT: return new WallNut(x, y, row, col);
            case CARD_CHOMPER: return new Chomper(x, y, row, col);
            case CARD_CHERRYBOMB: return new CherryBomb(x, y, row, col);
            case CARD_JALAPENO: return new Jalapeno(x, y, row, col);
            case CARD_ICESHROOM: return new IceShroom(x, y, row, col);
            case CARD_GARLIC: return new Garlic(x, y, row, col);
            case CARD_TALLNUT: return new TallNut(x, y, row, col);
            default: return null;
        }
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

        // --- 关卡选择页：世界停住，太阳不再生产、植物不再行动 ---
        if (currentState == GameState.LEVEL_SELECT) {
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
                // 草坪铺满后按"困难模式关卡2"的配置开始刷波次，给一小段准备时间
                startWaves(NORMAL_FULL_FIRST_WAVE_MS);
            }
            // 不 return：让向日葵继续产阳光，僵尸列表为空其余逻辑空转
        }

        // 天空自然掉落的阳光：和向日葵无关，按时间自己往下飘
        updateSkySun();

        // 满屏草坪：推进波次计时（困难模式按所选关卡，普通模式按关卡2）
        if (currentState == GameState.FULL_LAWN) {
            updateHardWaves();
        }

        // 1. 更新植物状态并清理死亡植物
        for (int i = plants.size() - 1; i >= 0; i--) {
            Plant p = plants.get(i);
            if (!p.isAlive()) {
                plants.remove(i);
                continue;
            }
            p.update();
            p.onTick(zombies); // 大嘴花、樱桃炸弹等需要看到僵尸的植物在这里行动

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

                // 大蒜：被咬后换到相邻的一行，Y 按僵尸自己的姿态贴到新草坪
                int laneShift = z.consumeLaneShift();
                if (laneShift != 0) {
                    int newRow = z.getRow() + laneShift;
                    if (newRow >= 0 && newRow < GRID_ROWS) {
                        z.setRow(newRow);
                        z.setLaneGroundY(laneBottomFor(newRow));
                    }
                }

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

        // 6. 满屏草坪：所有波次刷完且场上僵尸清空 → 等 4 秒再离开这一局
        LevelConfig cfg = waveConfig();
        if (cfg != null && currentState == GameState.FULL_LAWN
                && hardWaveIndex >= cfg.waves) {
            if (hasTargetableZombie()) {
                levelClearDelayFrames = 0;
            } else if (levelClearDelayFrames <= 0) {
                levelClearDelayFrames = LEVEL_CLEAR_DELAY_FRAMES;
            } else if (--levelClearDelayFrames <= 0) {
                levelClearDelayFrames = 0;
                if (selectedMode == GameMode.HARD) {
                    levelCleared[currentLevelIndex] = true;
                    enterLevelSelect();
                } else {
                    // 简单模式只有这一关，打完回主菜单
                    currentState = GameState.MENU;
                }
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
