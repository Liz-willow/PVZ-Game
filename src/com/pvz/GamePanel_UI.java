package com.pvz;

import com.pvz.base.GifFrames;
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

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.Shape;
import java.awt.Toolkit;

/**
 * 只负责画面：主菜单、草坪与铺草演出、顶部卡片槽、戴夫对话、失败结算。
 * 游戏逻辑（状态机、种植、僵尸、阳光）仍然留在 GamePanel。
 */
public class GamePanel_UI {
    // 主菜单里鼠标指向的对象
    public static final int HOVER_NONE = 0;
    public static final int HOVER_PLAY = 1;
    public static final int HOVER_NORMAL = 2;
    public static final int HOVER_HARD = 3;

    // 关卡选择页命中测试的返回值
    public static final int LEVEL_HIT_NONE = -1;
    public static final int LEVEL_HIT_BACK = -2;

    private final GamePanel game;

    // --- 图片资源（全部由 UI 自己加载）---
    private Image menuBg;
    private Image menuTitle;
    private Image clickToPlayImg;
    private Image optionSlabImg;
    private Image bgSingleLane;
    private Image bgFullLawn;
    private Image bgUnsodded;
    private Image bgNight;      // 关卡3：夜晚前院
    private Image bgUnderwater; // 关卡4：海底庭院
    private Image bgSnow;       // 关卡5：雪夜屋顶
    private Image daveGif;
    private Image[] daveFrames;      // 戴夫对话动画的逐帧图（手动播放，比直接放 GIF 稳）
    private final long daveAnimStart = System.currentTimeMillis();
    private static final long DAVE_FRAME_MS = 100; // 素材是 10fps
    private Image sodRollImg;
    private int sodRollW, sodRollH;
    private Image gameOverImg;
    private Image sunFlowerCardImg;
    private Image peaShooterCardImg;
    private Image wallNutCardImg;
    private Image chomperCardImg;
    private Image cherryBombCardImg;
    private Image jalapenoCardImg;
    private Image iceShroomCardImg;
    private Image garlicCardImg;
    private Image tallNutCardImg;
    private Image largeWaveImg; // "一大波僵尸正在接近"警示 banner
    private Image progressBarBaseImg; // 右上角进度条底板（已抹掉僵尸头和绿条，只剩轨道）
    private Image progressHeadImg;    // 单独抠出来的僵尸头，沿进度条从左往右走
    private Image lastLawnBg;         // 当前这一帧该用的草坪底图（结算时沿用它）
    private double barProgress = 0;   // 平滑跟随的进度值，让绿条和僵尸头动起来不跳

    // --- 主菜单布局（按 1338x619 的参考合成图换算到 1400x600）---
    private static final int TITLE_X = 12, TITLE_Y = 2, TITLE_W = 1046, TITLE_H = 217;
    private static final int PLAY_X = 104, PLAY_Y = 448, PLAY_W = 440, PLAY_H = 125;
    private static final int SLAB_X = 743, SLAB_Y = 240, SLAB_W = 424, SLAB_H = 235;
    private static final int SLAB_HIT_X = SLAB_X + 7;
    private static final int SLAB_HIT_W = SLAB_W - 14;
    private static final int NORMAL_HIT_Y = SLAB_Y + 10;   // 上石牌：普通模式
    private static final int HARD_HIT_Y = SLAB_Y + 126;    // 下石牌：困难模式
    private static final int SLAB_HIT_H = 100;
    private static final int SLAB_TEXT_X = SLAB_X + SLAB_W / 2;

    // --- 右上角关卡进度条 ---
    private static final int PROGRESS_BAR_W = 280;
    private static final int PROGRESS_BAR_H = 48;
    private static final int PROGRESS_BAR_Y = 12;
    private static final int PROGRESS_BAR_RIGHT_MARGIN = 18;
    private static final int LEVEL_TEXT_GAP = 10; // 关卡文字和进度条之间的空隙

    // 进度条素材（progressBarBase.png 233x40）里的关键坐标，按比例换算到屏幕上
    private static final double SRC_BAR_W = 233.0;
    private static final double SRC_BAR_H = 40.0;
    private static final double SRC_TRACK_LEFT = 47.0;    // 轨道左端（大脑图标右边）
    private static final double SRC_TRACK_RIGHT = 222.0;  // 轨道右端（右端圆帽开始处）
    private static final double SRC_TRACK_TOP = 14.0;     // 绿色条上沿
    private static final double SRC_TRACK_BOTTOM = 27.0;  // 绿色条下沿
    private static final double SRC_HEAD_W = 33.0;        // 僵尸头素材尺寸
    private static final double SRC_HEAD_H = 36.0;
    private static final double SRC_HEAD_TOP = 2.0;       // 僵尸头相对条体的上偏移

    // --- 关卡选择页布局（困难模式 5 关，沿一条虚线小路排开）---
    private static final int[] LEVEL_NODE_X = {215, 405, 595, 790, 985};
    private static final int[] LEVEL_NODE_Y = {450, 345, 455, 340, 445};
    private static final int LEVEL_NODE_R = 44;
    private static final int LS_BACK_X = 30, LS_BACK_Y = 26, LS_BACK_W = 178, LS_BACK_H = 44;
    private static final Color[] LEVEL_COLORS = {
            new Color(126, 200, 82),
            new Color(158, 196, 66),
            new Color(232, 190, 70),
            new Color(232, 136, 60),
            new Color(214, 78, 66)
    };

    public GamePanel_UI(GamePanel game) {
        this.game = game;
        loadResources();
    }

    //加载资源
    private void loadResources() {
        try {
            bgSingleLane = new ImageIcon(getClass().getResource("/com/pvz/set_background/background1sodded_midle.jpg")).getImage();
            // 草坪铺满（困难模式）时的草地
            bgFullLawn = new ImageIcon(getClass().getResource("/com/pvz/set_background/background1.jpg")).getImage();
            // 还没铺草坪时的院子
            bgUnsodded = new ImageIcon(getClass().getResource("/com/pvz/set_background/background1unsodded.jpg")).getImage();
            // 困难模式后三关的草坪
            bgNight = new ImageIcon(getClass().getResource("/com/pvz/set_background/background1_night.jpg")).getImage();
            bgUnderwater = new ImageIcon(getClass().getResource("/com/pvz/set_background/background2.jpg")).getImage();
            bgSnow = new ImageIcon(getClass().getResource("/com/pvz/set_background/background4.jpg")).getImage();
            // 主菜单：院子底板 + 标题 + 开始按钮 + 两块石牌
            menuBg = new ImageIcon(getClass().getResource("/com/pvz/set_background/surface.png")).getImage();
            menuTitle = new ImageIcon(getClass().getResource("/com/pvz/set_background/Title.jpg")).getImage();
            clickToPlayImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/ClickToPlay.png")).getImage();
            optionSlabImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/OptionsButtonBlank.png")).getImage();
            // 戴夫（839x600 整图，左边人物 + 右边对话气泡）
            daveGif = new ImageIcon(getClass().getResource("/com/pvz/hint/Dave3.gif")).getImage();
            daveFrames = GifFrames.load("/com/pvz/hint/Dave3.gif");
            // 铺草坪用的草卷
            sodRollImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/SodRollCap.png")).getImage();
            sodRollW = sodRollImg.getWidth(null);
            sodRollH = sodRollImg.getHeight(null);
            // 失败画面
            gameOverImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/ZombiesWon.png")).getImage();
            // 卡片使用 GIF 的第一帧（静态）；种到草坪上的是动画
            sunFlowerCardImg = loadStaticFrame("/com/pvz/plant/SunFlower/SunFlower.gif");
            peaShooterCardImg = loadStaticFrame("/com/pvz/plant/PeaShooter/Peashooter.gif");
            wallNutCardImg = loadStaticFrame("/com/pvz/plant/WallNut/WallNut.gif");
            chomperCardImg = loadStaticFrame("/com/pvz/plant/Chomper/Chomper.gif");
            cherryBombCardImg = loadStaticFrame("/com/pvz/plant/CherryBomb/CherryBomb.gif");
            jalapenoCardImg = loadStaticFrame("/com/pvz/plant/Jalapeno/Jalapeno.gif");
            iceShroomCardImg = loadStaticFrame("/com/pvz/plant/IceShroom/IceShroom.gif");
            garlicCardImg = loadStaticFrame("/com/pvz/plant/Garlic/Garlic.gif");
            // 高坚果卡片用专门的静态图
            tallNutCardImg = loadStaticFrame("/com/pvz/plant/TallNut/TallNut_static.gif");
            // 一大波僵尸警示 banner
            largeWaveImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/LargeWave.gif")).getImage();
            // 右上角进度条：底板（空轨道）+ 单独抠出的僵尸头，绿条和僵尸头由代码动态绘制
            progressBarBaseImg = loadStaticFrame("/com/pvz/hint/progressBarBase.png");
            progressHeadImg = loadStaticFrame("/com/pvz/hint/progressHead.png");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** 读取 GIF 的第一帧为静态图片 */
    private Image loadStaticFrame(String path) {
        try {
            return ImageIO.read(getClass().getResource(path));
        } catch (Exception e) {
            System.err.println(path + " 读取首帧失败！");
            e.printStackTrace();
            return null;
        }
    }

    /** 主菜单命中测试：返回鼠标指向的对象 */
    public int menuHitTest(int mouseX, int mouseY) {
        if (isInRect(mouseX, mouseY, SLAB_HIT_X, NORMAL_HIT_Y, SLAB_HIT_W, SLAB_HIT_H)) {
            return HOVER_NORMAL;
        }
        if (isInRect(mouseX, mouseY, SLAB_HIT_X, HARD_HIT_Y, SLAB_HIT_W, SLAB_HIT_H)) {
            return HOVER_HARD;
        }
        if (isInRect(mouseX, mouseY, PLAY_X, PLAY_Y, PLAY_W, PLAY_H)) {
            return HOVER_PLAY;
        }
        return HOVER_NONE;
    }

    private boolean isInRect(int x, int y, int rx, int ry, int rw, int rh) {
        return x >= rx && x < rx + rw && y >= ry && y < ry + rh;
    }

    // ==================== 整帧绘制 ====================

    /** 整帧绘制入口，由 GamePanel.paintComponent 调用 */
    public void paint(Graphics2D g2) {
        GamePanel.GameState state = game.currentState;

        // 0. 主菜单：整屏独立绘制
        if (state == GamePanel.GameState.MENU) {
            drawMenu(g2);
            return;
        }

        // 0.5 关卡选择页：整屏独立绘制
        if (state == GamePanel.GameState.LEVEL_SELECT) {
            drawLevelSelect(g2);
            return;
        }

        // 1. 背景地图（按剧情阶段切换）
        drawStage(g2, state);

        // 2. 顶部卡片槽与阳光提示（进入战斗后才出现）
        if (state == GamePanel.GameState.SINGLE_LANE
                || state == GamePanel.GameState.LARGE_WAVE
                || state == GamePanel.GameState.FULL_LAWN) {
            drawTopSeedBar(g2);
            drawProgressBar(g2);
        }

        // 3~7. 实体
        drawEntities(g2);

        // 8. 一大波僵尸警示（普通模式切满屏草坪时 / 困难模式最后一波）
        if (state == GamePanel.GameState.LARGE_WAVE
                || (state == GamePanel.GameState.FULL_LAWN && game.giantWaveBannerTimer > 0)) {
            drawLargeWaveWarning(g2);
        }

        // 8.5 最后一波清空：先亮出"关卡完成"，过几秒再切到关卡选择页
        if (state == GamePanel.GameState.FULL_LAWN && game.levelClearDelayFrames > 0) {
            drawLevelClearBanner(g2);
        }

        // 9. 戴夫讲话
        if (state == GamePanel.GameState.DAVE_TALKING) {
            drawDaveDialogue(g2);
        }

        // 10. 失败结算
        if (state == GamePanel.GameState.GAME_OVER) {
            drawGameOver(g2);
        }
    }

    private void drawStage(Graphics2D g2, GamePanel.GameState state) {
        boolean hardMode = game.selectedMode == GamePanel.GameMode.HARD;

        // 铺草坪演出只有普通模式才有
        if (state == GamePanel.GameState.SODDING) {
            drawSodding(g2);
            return;
        }

        if (state == GamePanel.GameState.SINGLE_LANE) {
            lastLawnBg = bgSingleLane;
        } else if (state == GamePanel.GameState.FULL_LAWN || state == GamePanel.GameState.LARGE_WAVE) {
            // 困难模式每关的草坪不一样，按当前关卡取图
            lastLawnBg = lawnBackground(game.currentLawnBgPath());
        } else if (state == GamePanel.GameState.GAME_OVER) {
            // 结算：沿用结束前那一帧的草坪，别把已经铺好的草又变回裸露的土
        } else {
            // 戴夫说话等未开打的阶段：困难模式一开局就是满屏草坪，普通模式还是裸露院子
            lastLawnBg = hardMode ? bgFullLawn : bgUnsodded;
        }

        if (lastLawnBg == null) {
            lastLawnBg = hardMode ? bgFullLawn : bgUnsodded;
        }
        drawFull(g2, lastLawnBg);
    }

    private void drawFull(Graphics2D g2, Image img) {
        if (img != null) {
            g2.drawImage(img, 0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT, game);
        }
    }

    /** 按关卡配置里的路径取对应的草坪背景 */
    private Image lawnBackground(String path) {
        if (path == null) return bgFullLawn;
        if (path.endsWith("background1_night.jpg")) return bgNight;
        if (path.endsWith("background2.jpg")) return bgUnderwater;
        if (path.endsWith("background4.jpg")) return bgSnow;
        return bgFullLawn;
    }

    /** 换关时把进度条的平滑值清零，新关卡从 0 重新长 */
    void resetProgressBar() {
        barProgress = 0;
    }

    private void drawEntities(Graphics2D g2) {
        for (LawnMower m : game.mowers) {
            m.draw(g2, game);
        }
        for (Plant p : game.plants) {
            if (p.isAlive()) p.draw(g2, game);
        }
        for (Zombie z : game.zombies) {
            if (z.isAlive()) z.draw(g2, game);
        }
        for (Pea p : game.peas) {
            p.draw(g2, game);
        }
        // 阳光最上层，飞行时不会被遮挡
        for (Sun s : game.suns) {
            s.draw(g2, game);
        }
    }

    // ==================== 主菜单 ====================

    /** 主菜单：院子底板 + 标题 + 开始按钮 + 两块模式石牌 */
    private void drawMenu(Graphics2D g2) {
        drawFull(g2, menuBg);
        if (menuTitle != null) {
            g2.drawImage(menuTitle, TITLE_X, TITLE_Y, TITLE_W, TITLE_H, game);
        }
        // 两张石牌在一张图里（上、下各一块）
        if (optionSlabImg != null) {
            g2.drawImage(optionSlabImg, SLAB_X, SLAB_Y, SLAB_W, SLAB_H, game);
        }
        drawModeLabel(g2, "普通模式", NORMAL_HIT_Y + SLAB_HIT_H / 2,
                game.selectedMode == GamePanel.GameMode.NORMAL, game.menuHover == HOVER_NORMAL);
        drawModeLabel(g2, "困难模式", HARD_HIT_Y + SLAB_HIT_H / 2,
                game.selectedMode == GamePanel.GameMode.HARD, game.menuHover == HOVER_HARD);

        // 开始按钮：悬停时微微放大，给出可点的反馈
        if (clickToPlayImg != null) {
            int x = PLAY_X, y = PLAY_Y, w = PLAY_W, h = PLAY_H;
            if (game.menuHover == HOVER_PLAY) {
                x -= 5;
                y -= 2;
                w += 10;
                h += 4;
            }
            g2.drawImage(clickToPlayImg, x, y, w, h, game);
        }

        // 还没选模式就点开始：屏幕正中间弹提示
        if (game.modeToastTimer > 0) {
            drawModeToast(g2);
        }
    }

    /** 石牌上的模式文字：选中金色、悬停白色、平时深色 */
    private void drawModeLabel(Graphics2D g2, String text, int centerY, boolean selected, boolean hovered) {
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 34));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(text);
        int x = SLAB_TEXT_X - textW / 2;
        int y = centerY + (fm.getAscent() - fm.getDescent()) / 2;

        if (selected) {
            // 选中的石牌打一层金光
            g2.setColor(new Color(255, 214, 80, 90));
            g2.fillRoundRect(SLAB_TEXT_X - textW / 2 - 30, centerY - 30, textW + 60, 60, 24, 24);
        } else if (hovered) {
            g2.setColor(new Color(255, 255, 255, 55));
            g2.fillRoundRect(SLAB_TEXT_X - textW / 2 - 30, centerY - 30, textW + 60, 60, 24, 24);
        }

        // 阴影 + 正文，保证压在石牌纹理上也看得清
        g2.setColor(new Color(0, 0, 0, 120));
        g2.drawString(text, x + 2, y + 3);
        g2.setColor(selected ? new Color(255, 240, 160)
                : (hovered ? Color.WHITE : new Color(48, 44, 62)));
        g2.drawString(text, x, y);
    }

    /** 未选模式时的居中提示弹窗 */
    private void drawModeToast(Graphics2D g2) {
        String msg = "请先选择一种模式";
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 30));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(msg);
        int w = textW + 96;
        int h = 92;
        int x = (GamePanel.SCREEN_WIDTH - w) / 2;
        int y = (GamePanel.SCREEN_HEIGHT - h) / 2;

        g2.setColor(new Color(0, 0, 0, 200));
        g2.fillRoundRect(x, y, w, h, 24, 24);
        g2.setColor(new Color(255, 226, 120));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawRoundRect(x, y, w, h, 24, 24);
        g2.setColor(Color.WHITE);
        g2.drawString(msg, x + (w - textW) / 2,
                y + (h + fm.getAscent() - fm.getDescent()) / 2);
    }

    // ==================== 关卡选择 ====================

    /**
     * 困难模式的关卡选择页：参考原版冒险模式的关卡地图，
     * 一条虚线小路串起 5 个关卡圆点，圆点里是关卡号，
     * 下面写着关卡名、难度，打通后标一个"已通关"。
     */
    private void drawLevelSelect(Graphics2D g2) {
        drawFull(g2, menuBg);
        g2.setColor(new Color(8, 12, 24, 130));
        g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);

        // 标题
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 46));
        drawCenteredShadowText(g2, "关卡选择", GamePanel.SCREEN_WIDTH / 2, 92, new Color(255, 232, 120));
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        drawCenteredShadowText(g2, "困难模式 · 每关开局有 25 秒准备时间",
                GamePanel.SCREEN_WIDTH / 2, 128, new Color(228, 238, 255));

        // 关卡之间的小路：虚线 + 微微上拱的曲线
        g2.setColor(new Color(255, 244, 190, 120));
        g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{14f, 12f}, 0f));
        java.awt.geom.Path2D path = new java.awt.geom.Path2D.Float();
        path.moveTo(LEVEL_NODE_X[0], LEVEL_NODE_Y[0]);
        for (int i = 1; i < LEVEL_NODE_X.length; i++) {
            int px = LEVEL_NODE_X[i - 1], py = LEVEL_NODE_Y[i - 1];
            int cx = LEVEL_NODE_X[i], cy = LEVEL_NODE_Y[i];
            path.quadTo((px + cx) / 2f, (py + cy) / 2f - 26f, cx, cy);
        }
        g2.draw(path);
        g2.setStroke(new BasicStroke(1f));

        for (int i = 0; i < GamePanel.HARD_LEVELS.length; i++) {
            drawLevelNode(g2, i);
        }

        drawLevelBackButton(g2);
    }

    /** 画一个关卡圆点：关卡号 + 关卡名 + 难度 + 通关标记 */
    private void drawLevelNode(Graphics2D g2, int i) {
        GamePanel.LevelConfig cfg = GamePanel.HARD_LEVELS[i];
        int cx = LEVEL_NODE_X[i];
        int cy = LEVEL_NODE_Y[i];
        boolean hover = game.levelHover == i;
        int r = LEVEL_NODE_R + (hover ? 4 : 0);
        Color base = LEVEL_COLORS[i];

        // 投影 + 外圈
        g2.setColor(new Color(0, 0, 0, 90));
        g2.fillOval(cx - r, cy - r + 7, r * 2, r * 2);
        g2.setColor(new Color(48, 34, 20, 235));
        g2.fillOval(cx - r - 7, cy - r - 7, (r + 7) * 2, (r + 7) * 2);

        // 内圆渐变
        g2.setPaint(new GradientPaint(cx, cy - r, base.brighter(), cx, cy + r, base.darker()));
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);

        // 高光边
        g2.setColor(new Color(255, 255, 255, hover ? 180 : 90));
        g2.setStroke(new BasicStroke(hover ? 4f : 2.5f));
        g2.drawOval(cx - r + 4, cy - r + 4, (r - 4) * 2, (r - 4) * 2);
        g2.setStroke(new BasicStroke(1f));

        // 关卡号
        g2.setFont(new Font("Arial", Font.BOLD, 42));
        FontMetrics fm = g2.getFontMetrics();
        String num = String.valueOf(i + 1);
        int tx = cx - fm.stringWidth(num) / 2;
        int ty = cy + (fm.getAscent() - fm.getDescent()) / 2;
        g2.setColor(new Color(0, 0, 0, 160));
        g2.drawString(num, tx + 2, ty + 3);
        g2.setColor(Color.WHITE);
        g2.drawString(num, tx, ty);

        // 下面的说明文字
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        drawCenteredShadowText(g2, "关卡" + (i + 1), cx, cy + r + 26, Color.WHITE);
        g2.setFont(new Font("Microsoft YaHei", Font.PLAIN, 15));
        drawCenteredShadowText(g2, cfg.name, cx, cy + r + 48, new Color(214, 226, 242));
        drawCenteredShadowText(g2, cfg.difficulty, cx, cy + r + 68, base.brighter());

        if (game.levelCleared[i]) {
            g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
            drawCenteredShadowText(g2, "已通关", cx, cy + r + 88, new Color(140, 255, 150));
        }
    }

    /** 左上角的返回主菜单按钮 */
    private void drawLevelBackButton(Graphics2D g2) {
        boolean hover = game.levelHover == GamePanel_UI.LEVEL_HIT_BACK;
        g2.setColor(new Color(0, 0, 0, hover ? 175 : 120));
        g2.fillRoundRect(LS_BACK_X, LS_BACK_Y, LS_BACK_W, LS_BACK_H, 16, 16);
        g2.setColor(hover ? new Color(255, 232, 120) : new Color(220, 226, 240, 200));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(LS_BACK_X, LS_BACK_Y, LS_BACK_W, LS_BACK_H, 16, 16);
        g2.setStroke(new BasicStroke(1f));

        String text = "← 返回主菜单";
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        FontMetrics fm = g2.getFontMetrics();
        int tx = LS_BACK_X + (LS_BACK_W - fm.stringWidth(text)) / 2;
        int ty = LS_BACK_Y + (LS_BACK_H + fm.getAscent() - fm.getDescent()) / 2;
        g2.setColor(hover ? new Color(255, 240, 170) : Color.WHITE);
        g2.drawString(text, tx, ty);
    }

    /** 关卡选择页的命中测试：返回关卡下标 / LEVEL_HIT_BACK / LEVEL_HIT_NONE */
    public int levelSelectHitTest(int mouseX, int mouseY) {
        if (isInRect(mouseX, mouseY, LS_BACK_X, LS_BACK_Y, LS_BACK_W, LS_BACK_H)) {
            return LEVEL_HIT_BACK;
        }
        for (int i = 0; i < LEVEL_NODE_X.length; i++) {
            int dx = mouseX - LEVEL_NODE_X[i];
            int dy = mouseY - LEVEL_NODE_Y[i];
            int hitR = LEVEL_NODE_R + 8;
            if (dx * dx + dy * dy <= hitR * hitR) return i;
        }
        return LEVEL_HIT_NONE;
    }

    private void drawCenteredShadowText(Graphics2D g2, String text, int cx, int baselineY, Color color) {
        FontMetrics fm = g2.getFontMetrics();
        int x = cx - fm.stringWidth(text) / 2;
        g2.setColor(new Color(0, 0, 0, 170));
        g2.drawString(text, x + 2, baselineY + 2);
        g2.setColor(color);
        g2.drawString(text, x, baselineY);
    }

    // ==================== 草坪与剧情 ====================

    /** 铺草坪演出：空院子 + 已经铺过的草地 + 正在滚动的草卷 */
    private void drawSodding(Graphics2D g2) {
        drawFull(g2, bgUnsodded);
        // 草卷滚过的地方：把"已铺草"背景的这一条裁出来盖上去
        if (bgSingleLane != null) {
            Shape oldClip = g2.getClip();
            g2.clipRect(GamePanel.GRID_START_X, GamePanel.cellY(GamePanel.TEST_ROW),
                    Math.max(0, game.sodRollX - GamePanel.GRID_START_X), GamePanel.CELL_HEIGHT);
            g2.drawImage(bgSingleLane, 0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT, game);
            g2.setClip(oldClip);
        }
        // 草卷本体：压在行底线上往前滚
        if (sodRollImg != null) {
            g2.drawImage(sodRollImg, game.sodRollX - sodRollW / 2,
                    GamePanel.laneBottom(GamePanel.TEST_ROW) - sodRollH, sodRollW, sodRollH, game);
        }
    }

    /** 戴夫 + 气泡里的当前台词 */
    private void drawDaveDialogue(Graphics2D g2) {
        // 戴夫的 GIF 也改成手动播放预解码帧：直接让 Java 播动图会一卡一卡的
        if (daveFrames != null && daveFrames.length > 0) {
            int index = (int) ((System.currentTimeMillis() - daveAnimStart) / DAVE_FRAME_MS % daveFrames.length);
            g2.drawImage(daveFrames[index], 0, 0, 839, 550, game);
        } else if (daveGif != null) {
            g2.drawImage(daveGif, 0, 0, 839, 550, game);
        }
        // 气泡内区域，避开发言图自带的"单击继续"提示
        g2.setColor(new Color(60, 60, 60));
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 30));
        drawWrappedText(g2, game.daveDialogues[game.dialogueIndex], 305, 110, 470, 30);
    }

    /** 按像素宽度自动换行（中文没有空格，逐字量宽） */
    private void drawWrappedText(Graphics2D g2, String text, int x, int y, int maxWidth, int lineHeight) {
        FontMetrics fm = g2.getFontMetrics();
        StringBuilder line = new StringBuilder();
        int drawY = y;
        for (char c : text.toCharArray()) {
            if (fm.stringWidth(line.toString() + c) > maxWidth) {
                g2.drawString(line.toString(), x, drawY);
                line.setLength(0);
                drawY += lineHeight;
            }
            line.append(c);
        }
        if (line.length() > 0) {
            g2.drawString(line.toString(), x, drawY);
        }
    }

    // ==================== 顶部卡片槽 ====================

    /** 纯代码绘制顶部植物卡片槽与阳光提示 */
    private void drawTopSeedBar(Graphics2D g2) {
        // 槽位主外框 (木质底色)
        g2.setColor(new Color(112, 66, 20));
        g2.fillRoundRect(10, 5, GamePanel.CARD_BAR_W, 80, 10, 10);
        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(2));
        g2.drawRoundRect(10, 5, GamePanel.CARD_BAR_W, 80, 10, 10);

        // 阳光面板 (左侧小方块)
        g2.setColor(new Color(240, 230, 140));
        g2.fillRect(20, 12, 70, 66);
        g2.setColor(Color.BLACK);
        g2.drawRect(20, 12, 70, 66);

        // 显示阳光数值
        g2.setFont(new Font("Arial", Font.BOLD, 20));
        g2.drawString(String.valueOf(game.sunCount), 32, 52);

        // 向日葵卡片 (50 阳光)
        drawCard(g2, GamePanel.SUN_CARD_X, sunFlowerCardImg,
                SunFlower.COST, game.selectedCard == GamePanel.CARD_SUNFLOWER);
        // 豌豆射手卡片 (100 阳光)
        drawCard(g2, GamePanel.PEA_CARD_X, peaShooterCardImg,
                PeaShooter.COST, game.selectedCard == GamePanel.CARD_PEASHOOTER);
        // 坚果墙 (50)
        drawCard(g2, GamePanel.WALLNUT_CARD_X, wallNutCardImg,
                WallNut.COST, game.selectedCard == GamePanel.CARD_WALLNUT);
        // 大嘴花 (150)
        drawCard(g2, GamePanel.CHOMPER_CARD_X, chomperCardImg,
                Chomper.COST, game.selectedCard == GamePanel.CARD_CHOMPER);
        // 樱桃炸弹 (150)
        drawCard(g2, GamePanel.CHERRY_BOMB_CARD_X, cherryBombCardImg,
                CherryBomb.COST, game.selectedCard == GamePanel.CARD_CHERRYBOMB);
        // 火爆辣椒 (125)
        drawCard(g2, GamePanel.JALAPENO_CARD_X, jalapenoCardImg,
                Jalapeno.COST, game.selectedCard == GamePanel.CARD_JALAPENO);
        // 寒冰菇 (75)
        drawCard(g2, GamePanel.ICE_SHROOM_CARD_X, iceShroomCardImg,
                IceShroom.COST, game.selectedCard == GamePanel.CARD_ICESHROOM);
        // 大蒜 (50)：单条草坪时用不了，压暗表示不可选
        drawCard(g2, GamePanel.GARLIC_CARD_X, garlicCardImg,
                Garlic.COST, game.selectedCard == GamePanel.CARD_GARLIC);
        if (!game.isGarlicUsable()) {
            g2.setColor(new Color(20, 20, 20, 150));
            g2.fillRect(GamePanel.GARLIC_CARD_X, GamePanel.CARD_Y,
                    GamePanel.CARD_W, GamePanel.CARD_H);
        }
        // 高坚果 (125)
        drawCard(g2, GamePanel.TALLNUT_CARD_X, tallNutCardImg,
                TallNut.COST, game.selectedCard == GamePanel.CARD_TALLNUT);
    }

    private void drawCard(Graphics2D g2, int x, Image img, int cost, boolean selected) {
        g2.setColor(selected ? Color.YELLOW : new Color(200, 200, 200));
        g2.fillRect(x, GamePanel.CARD_Y, GamePanel.CARD_W, GamePanel.CARD_H);
        g2.setColor(Color.BLACK);
        g2.drawRect(x, GamePanel.CARD_Y, GamePanel.CARD_W, GamePanel.CARD_H);

        // 卡片图按原比例缩放到 45x45 的框里，避免大嘴花这种宽图被压扁
        if (img != null) {
            int srcW = img.getWidth(null);
            int srcH = img.getHeight(null);
            double scale = Math.min(45.0 / srcW, 45.0 / srcH);
            int drawW = Math.max(1, (int) Math.round(srcW * scale));
            int drawH = Math.max(1, (int) Math.round(srcH * scale));
            g2.drawImage(img, x + (GamePanel.CARD_W - drawW) / 2, GamePanel.CARD_Y + 3 + (45 - drawH) / 2,
                    drawW, drawH, game);
        }
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        g2.drawString(String.valueOf(cost), x + 16, GamePanel.CARD_Y + 60);
    }

    // ==================== 右上角关卡进度条 ====================

    /**
     * 进度条贴在屏幕右上角，前面用和原图同款的黑色粗体字显示当前关卡号。
     * 关卡号由 GamePanel.currentLevel() 给出：
     * 单条草坪 / 一大波警示 = 关卡 0，满屏草坪 = 关卡 1。
     *
     * 动图部分：僵尸头从左往右走，身后的绿色进度按剩余僵尸数量增长，
     * 进度值用 barProgress 平滑跟随，看起来是连续推进而不是一下跳过去。
     */
    private void drawProgressBar(Graphics2D g2) {
        // 面板固定 1400 宽，但窗口在小屏幕上放不下时会被居中摆放、两侧被裁，
        // 所以贴的是"实际看得见的右边界"，进度条才能完整落在屏幕里。
        int barX = visibleRightEdge() - PROGRESS_BAR_RIGHT_MARGIN - PROGRESS_BAR_W;
        int barY = PROGRESS_BAR_Y;
        double s = PROGRESS_BAR_W / SRC_BAR_W;     // 素材 → 屏幕的缩放比（约 1.2）

        if (progressBarBaseImg != null) {
            g2.drawImage(progressBarBaseImg, barX, barY, PROGRESS_BAR_W, PROGRESS_BAR_H, game);
        }

        // 进度：按剩余僵尸数算，平滑追上去
        double target = game.progressRatio();
        barProgress += (target - barProgress) * 0.12;
        if (Math.abs(target - barProgress) < 0.002) {
            barProgress = target;
        }

        int trackLeft = barX + (int) Math.round(SRC_TRACK_LEFT * s);
        int trackRight = barX + (int) Math.round(SRC_TRACK_RIGHT * s);
        int trackTop = barY + (int) Math.round(SRC_TRACK_TOP * s);
        int trackBottom = barY + (int) Math.round(SRC_TRACK_BOTTOM * s);

        int headW = (int) Math.round(SRC_HEAD_W * s);
        int headH = (int) Math.round(SRC_HEAD_H * s);
        int headTravel = trackRight - headW - trackLeft;     // 僵尸头能走的距离
        if (headTravel < 1) headTravel = 1;
        int headX = trackLeft + (int) Math.round(barProgress * headTravel);

        // 1. 绿色进度：从轨道左端填到僵尸头中心
        int greenEnd = headX + headW / 2;
        if (greenEnd > trackLeft) {
            drawProgressFill(g2, trackLeft, trackTop, greenEnd, trackBottom);
        }

        // 2. 僵尸头（原图里僵尸头是压在绿条左边的，这里按进度移动）
        if (progressHeadImg != null) {
            int headY = barY + (int) Math.round(SRC_HEAD_TOP * s);
            g2.drawImage(progressHeadImg, headX, headY, headW, headH, game);
        }

        String levelText = "关卡" + game.currentLevel();
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 30));
        FontMetrics fm = g2.getFontMetrics();
        int textX = barX - LEVEL_TEXT_GAP - fm.stringWidth(levelText);
        int textY = PROGRESS_BAR_Y + PROGRESS_BAR_H / 2 + (fm.getAscent() - fm.getDescent()) / 2;

        // 淡色描边，压在浅色天空或房顶上也看得清
        g2.setColor(new Color(255, 250, 220, 170));
        g2.drawString(levelText, textX + 1, textY + 1);
        g2.setColor(Color.BLACK);
        g2.drawString(levelText, textX, textY);
    }

    /**
     * 进度条右端允许贴的 x（面板坐标系）。
     * 用"屏幕宽度 - 面板在屏幕上的 x"得到真正看得见的右边界，
     * 这样 1280 屏幕跑 1400 宽窗口时进度条也不会被屏幕右边缘切掉。
     */
    private int visibleRightEdge() {
        int right = GamePanel.SCREEN_WIDTH;
        try {
            int screenW = Toolkit.getDefaultToolkit().getScreenSize().width;
            Point panelOnScreen = game.getLocationOnScreen();
            right = Math.min(right, screenW - panelOnScreen.x);
        } catch (Exception ignore) {
            // 还没显示到屏幕上时，按面板宽度算
        }
        return Math.max(PROGRESS_BAR_W + 40, right);
    }

    /** 轨道里的绿色进度条：上亮下暗的竖向渐变 + 深绿描边，和原图的绿条一个样子 */
    private void drawProgressFill(Graphics2D g2, int x1, int y1, int x2, int y2) {
        int w = x2 - x1;
        int h = y2 - y1;
        if (w <= 0 || h <= 0) return;

        java.awt.geom.RoundRectangle2D rect =
                new java.awt.geom.RoundRectangle2D.Float(x1, y1, w, h, 8, 8);
        Shape oldClip = g2.getClip();
        g2.setClip(rect);
        g2.setPaint(new java.awt.GradientPaint(0, y1, new Color(238, 251, 140),
                0, y2, new Color(78, 160, 32)));
        g2.fill(rect);
        g2.setClip(oldClip);

        g2.setColor(new Color(36, 92, 16));
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(rect);
    }

    // ==================== 关卡完成 ====================

    /** 最后一波清空后盖在草坪上的"关卡完成！"提示，停留几秒再回关卡选择页 */
    private void drawLevelClearBanner(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 80));
        g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);

        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 56));
        drawCenteredShadowText(g2, "关卡完成！", GamePanel.SCREEN_WIDTH / 2, 250,
                new Color(255, 226, 90));

        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        String tip = game.selectedMode == GamePanel.GameMode.HARD
                ? "即将返回关卡选择" : "即将返回主菜单";
        drawCenteredShadowText(g2, tip, GamePanel.SCREEN_WIDTH / 2, 302,
                new Color(235, 240, 250));
    }

    // ==================== 结算 ====================

    /** 失败结算：冻结的战场 + ZombiesWon 图轻微震动 */
    private void drawGameOver(Graphics2D g2) {
        // 半透明遮罩
        g2.setColor(new Color(0, 0, 0, 120));
        g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);
        // 震动偏移：sin/cos 组合，幅度 ±4px，频率错开看起来更自然
        int shakeX = (int) (Math.sin(game.gameOverFrame * 0.45) * 4);
        int shakeY = (int) (Math.cos(game.gameOverFrame * 0.67) * 3);
        if (gameOverImg != null) {
            int w = gameOverImg.getWidth(null);
            int h = gameOverImg.getHeight(null);
            int cx = (GamePanel.SCREEN_WIDTH - w) / 2 + shakeX;
            int cy = (GamePanel.SCREEN_HEIGHT - h) / 2 + shakeY;
            g2.drawImage(gameOverImg, cx, cy, w, h, game);
        }
        // 困难模式：点一下就能回关卡选择重开
        if (game.selectedMode == GamePanel.GameMode.HARD) {
            g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 22));
            drawCenteredShadowText(g2, "点击任意位置返回关卡选择",
                    GamePanel.SCREEN_WIDTH / 2, GamePanel.SCREEN_HEIGHT - 42, new Color(255, 235, 150));
        }
    }

    // ==================== 一大波僵尸警示 ====================

    /**
     * 屏幕中上显示 "一大波僵尸正在接近"。
     * LargeWave.gif 是 286x34 的横条 banner，放大 2 倍居中；
     * 文字字号与戴夫对话框一致（30pt 粗体），加阴影保证压在草坪上也清晰。
     */
    private void drawLargeWaveWarning(Graphics2D g2) {
        // banner 图（居中，屏幕上半部）
        if (largeWaveImg != null) {
            int w = largeWaveImg.getWidth(null) * 2;
            int h = largeWaveImg.getHeight(null) * 2;
            int x = (GamePanel.SCREEN_WIDTH - w) / 2;
            int y = 110;
            g2.drawImage(largeWaveImg, x, y, w, h, game);
        }

        // 警示文字
        //String msg = "一大波僵尸正在接近";
        g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 30));
        FontMetrics fm = g2.getFontMetrics();
        //int textW = fm.stringWidth(msg);
       // int textX = (GamePanel.SCREEN_WIDTH - textW) / 2;
        //int textY = 200;
       // g2.setColor(new Color(0, 0, 0, 150));
        //g2.drawString(msg, textX + 2, textY + 3);
        //g2.setColor(new Color(255, 226, 120));
        //g2.drawString(msg, textX, textY);
    }
}
