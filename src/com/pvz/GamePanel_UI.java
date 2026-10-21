package com.pvz;

import com.pvz.model.LawnMower;
import com.pvz.model.Pea;
import com.pvz.model.Plant;
import com.pvz.model.Sun;
import com.pvz.model.Zombie;
import com.pvz.model.plant.PeaShooter;
import com.pvz.model.plant.SunFlower;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;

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

    private final GamePanel game;

    // --- 图片资源（全部由 UI 自己加载）---
    private Image menuBg;
    private Image menuTitle;
    private Image clickToPlayImg;
    private Image optionSlabImg;
    private Image bgSingleLane;
    private Image bgFullLawn;
    private Image bgUnsodded;
    private Image daveGif;
    private Image sodRollImg;
    private int sodRollW, sodRollH;
    private Image gameOverImg;
    private Image sunFlowerCardImg;
    private Image peaShooterCardImg;
    private Image largeWaveImg; // "一大波僵尸正在接近"警示 banner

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
            // 主菜单：院子底板 + 标题 + 开始按钮 + 两块石牌
            menuBg = new ImageIcon(getClass().getResource("/com/pvz/set_background/surface.png")).getImage();
            menuTitle = new ImageIcon(getClass().getResource("/com/pvz/set_background/Title.jpg")).getImage();
            clickToPlayImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/ClickToPlay.png")).getImage();
            optionSlabImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/OptionsButtonBlank.png")).getImage();
            // 戴夫（839x600 整图，左边人物 + 右边对话气泡）
            daveGif = new ImageIcon(getClass().getResource("/com/pvz/hint/Dave3.gif")).getImage();
            // 铺草坪用的草卷
            sodRollImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/SodRollCap.png")).getImage();
            sodRollW = sodRollImg.getWidth(null);
            sodRollH = sodRollImg.getHeight(null);
            // 失败画面
            gameOverImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/ZombiesWon.png")).getImage();
            // 卡片使用 GIF 的第一帧（静态）；种到草坪上的是动画
            sunFlowerCardImg = loadStaticFrame("/com/pvz/plant/SunFlower/SunFlower.gif");
            peaShooterCardImg = loadStaticFrame("/com/pvz/plant/PeaShooter/Peashooter.gif");
            // 一大波僵尸警示 banner
            largeWaveImg = new ImageIcon(getClass().getResource("/com/pvz/set_background/LargeWave.gif")).getImage();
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

        // 1. 背景地图（按剧情阶段切换）
        drawStage(g2, state);

        // 2. 顶部卡片槽与阳光提示（进入战斗后才出现）
        if (state == GamePanel.GameState.SINGLE_LANE
                || state == GamePanel.GameState.LARGE_WAVE
                || state == GamePanel.GameState.FULL_LAWN) {
            drawTopSeedBar(g2);
        }

        // 3~7. 实体
        drawEntities(g2);

        // 8. 一大波僵尸警示
        if (state == GamePanel.GameState.LARGE_WAVE) {
            drawLargeWaveWarning(g2);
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
        if (state == GamePanel.GameState.FULL_LAWN || state == GamePanel.GameState.LARGE_WAVE) {
            drawFull(g2, bgFullLawn);
        } else if (state == GamePanel.GameState.SINGLE_LANE) {
            drawFull(g2, bgSingleLane);
        } else if (state == GamePanel.GameState.SODDING) {
            drawSodding(g2);
        } else {
            drawFull(g2, bgUnsodded);
        }
    }

    private void drawFull(Graphics2D g2, Image img) {
        if (img != null) {
            g2.drawImage(img, 0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT, game);
        }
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
        if (daveGif != null) {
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
        g2.fillRoundRect(10, 5, 400, 80, 10, 10);
        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(2));
        g2.drawRoundRect(10, 5, 400, 80, 10, 10);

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
    }

    private void drawCard(Graphics2D g2, int x, Image img, int cost, boolean selected) {
        g2.setColor(selected ? Color.YELLOW : new Color(200, 200, 200));
        g2.fillRect(x, GamePanel.CARD_Y, GamePanel.CARD_W, GamePanel.CARD_H);
        g2.setColor(Color.BLACK);
        g2.drawRect(x, GamePanel.CARD_Y, GamePanel.CARD_W, GamePanel.CARD_H);

        if (img != null) {
            g2.drawImage(img, x + 5, GamePanel.CARD_Y + 3, 45, 45, game);
        }
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        g2.drawString(String.valueOf(cost), x + 16, GamePanel.CARD_Y + 60);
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
