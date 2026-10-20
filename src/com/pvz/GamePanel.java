package com.pvz;

import com.pvz.model.Plant;
import com.pvz.model.SunFlower;
import com.pvz.model.Zombie;
import com.pvz.model.UsualZombie;
import com.pvz.model.SeedCard;
import javax.swing.ImageIcon;
import javax.swing.JPanel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

public class GamePanel extends JPanel implements Runnable {
    public static final int SCREEN_WIDTH = 1000;
    public static final int SCREEN_HEIGHT = 600;

    // 草坪网格起始与单元格大小参数
    public static final int GRID_START_X = 250;
    public static final int GRID_START_Y = 80;
    public static final int CELL_WIDTH = 80;
    public static final int CELL_HEIGHT = 100;

    public enum GameState { UNSODDED, DAVE_TALKING, SINGLE_LANE, FULL_LAWN }
    private GameState currentState = GameState.SINGLE_LANE; // 可直接切到 SINGLE_LANE 进行战斗测试

    private Image bgSingleLane;
    private int sunCount = 100; // 初始阳光值
    private boolean isSelectingSunFlower = false; // 是否选中了向日葵卡片准备种植

    private Image sunFlowerCardImg; // 顶栏卡片静态图 (对应你目录下的 SunFlower1.gif 或 SunFlower.gif)[cite: 20]

    private final List<Plant> plants = new ArrayList<>();
    private final List<Zombie> zombies = new ArrayList<>();

    private final int FPS = 60;
    private Thread gameThread;
    private boolean isRunning = false;


    public GamePanel() {
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setBackground(Color.DARK_GRAY);
        setDoubleBuffered(true);
        setFocusable(true);

        loadResources();
        loadTopBarResources();

        // 监听鼠标事件：点击卡片 & 种植植物
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleMouseClick(e.getX(), e.getY());
            }
        });

        // 初始化测试数据：单条草坪 (第2行, row=2) 刷出僵尸
        Zombie usual = new UsualZombie(850, GRID_START_Y + 2 * CELL_HEIGHT + 10);
        usual.setRow(2);
        zombies.add(usual);
    }



    //设置顶部栏卡片图片
    private Image imgSunBack;    // SunBack.png[cite: 26]
    private Image imgShovelBack; // ShovelBack.png[cite: 25]
    private Image imgShovel;     // Shovel.png[cite: 24]
    // 选卡槽里的卡片列表
    private List<SeedCard> cards = new ArrayList<>();
    private int selectedCardIndex = -1; // 当前选中的卡片 (-1 代表未选中)
    private boolean isShovelSelected = false; // 是否选中了铲子

    //加载顶部栏卡片图片
    private void loadTopBarResources() {
        try {
            // 1.加载素材 [cite: 24, 25, 26]
            imgSunBack = new ImageIcon(getClass().getResource("/com/pvz/set_background/SunBack.png")).getImage();
            imgShovelBack = new ImageIcon(getClass().getResource("/com/pvz/set_background/ShovelBack.png")).getImage();
            imgShovel = new ImageIcon(getClass().getResource("/com/pvz/set_background/Shovel.png")).getImage();

            // 2.初始化卡片槽数据 (示例：向日葵 50, 豌豆射手 100, 寒冰射手 175, 壁果 50, 樱桃炸弹 150)
            Image sunFlowerImg = new ImageIcon(getClass().getResource("/com/pvz/plant/SunFlower/SunFlower1.gif")).getImage();
            Image peaShooterImg = new ImageIcon(getClass().getResource("/com/pvz/plant/PeaShooter/Peashooter.gif")).getImage();

            cards.add(new SeedCard("SunFlower", 50, sunFlowerImg, 7500));  // 7.5秒 CD
            cards.add(new SeedCard("PeaShooter", 100, peaShooterImg, 7500));
            // 继续添加其他卡片...
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    //加载植物僵尸资源
    private void loadResources() {
        try {
            bgSingleLane = new ImageIcon(getClass().getResource("/com/pvz/set_background/background1sodded_midle.jpg")).getImage();
            // 使用 SunFlower.gif 
            sunFlowerCardImg = new ImageIcon(getClass().getResource("/com/pvz/plant/SunFlower/SunFlower.gif")).getImage();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleMouseClick(int mouseX, int mouseY) {
        // 1. 点击顶部向日葵卡片槽 (卡片位置设定在 X: 110-160, Y: 10-80)
        if (mouseX >= 110 && mouseX <= 160 && mouseY >= 10 && mouseY <= 80) {
            if (sunCount >= 50) {
                isSelectingSunFlower = !isSelectingSunFlower; // 切换选中状态
            }
            return;
        }

        // 2. 如果已选中向日葵，点击草坪网格进行种植
        if (isSelectingSunFlower) {
            int col = (mouseX - GRID_START_X) / CELL_WIDTH;
            int row = (mouseY - GRID_START_Y) / CELL_HEIGHT;

            // 第一关单条草坪限制只能种在第 2 行 (row == 2)
            if (row == 2 && col >= 0 && col < 9) {
                int plantX = GRID_START_X + col * CELL_WIDTH + 10;
                int plantY = GRID_START_Y + row * CELL_HEIGHT + 10;

                // 实例化向日葵并扣除 50 阳光
                plants.add(new SunFlower(plantX, plantY, row, col));
                sunCount -= 50;
                isSelectingSunFlower = false;
            }
        }
    }

    private void update() {
        // 1. 更新植物状态并清理死亡植物
        for (int i = plants.size() - 1; i >= 0; i--) {
            Plant p = plants.get(i);
            if (p.isAlive()) {
                p.update();
            } else {
                plants.remove(i);
            }
        }

        // 2. 更新僵尸状态、检测面前植物并执行停滞啃咬逻辑
        for (int i = zombies.size() - 1; i >= 0; i--) {
            Zombie z = zombies.get(i);
            if (z.isAlive()) {
                z.checkPlantCollision(plants); // 检测与植物碰撞
                z.update();
            } else {
                zombies.remove(i);
            }
        }
    }
/**
     * 纯代码绘制原汁原味顶栏 (包含太阳背景、卡片槽、冷却 CD 阴影、铲子)[cite: 24, 25, 26]
     */
    private void drawTopChooserBar(Graphics2D g2) {
        int startX = 10;
        int startY = 0;

        // --- 1. 绘制左侧太阳数面板 (使用 SunBack.png)[cite: 26] ---
        int sunBackW = 120;
        int sunBackH = 42;
        if (imgSunBack != null) {
            g2.drawImage(imgSunBack, startX, startY, sunBackW, sunBackH, this);
        }
        // 绘制阳光数值 (居中黑粗体)
        g2.setFont(new Font("Comic Sans MS", Font.BOLD, 18));
        g2.setColor(Color.BLACK);
        g2.drawString(String.valueOf(sunCount), startX + 55, startY + 28);

        // --- 2. 代码生成木质主卡槽底座框 ---
        int cardSlotCount = 6; // 卡槽容量 (6 个位置)
        int cardW = 50, cardH = 70;
        int slotPadding = 4;
        int barW = cardSlotCount * (cardW + slotPadding) + 10;
        int barH = 78;
        int barX = startX + sunBackW - 10; // 紧贴太阳面板右侧

        // 绘制主木质圆角框 (棕色背景 + 棕黑外边框)
        g2.setColor(new Color(120, 65, 20)); // 棕色木质
        g2.fillRoundRect(barX, startY, barW, barH, 12, 12);
        g2.setColor(new Color(60, 30, 10));  // 深色边框
        g2.setStroke(new BasicStroke(3));
        g2.drawRoundRect(barX, startY, barW, barH, 12, 12);

        // --- 3. 循环绘制每个凹陷卡槽与卡片 ---
        for (int i = 0; i < cardSlotCount; i++) {
            int slotX = barX + 8 + i * (cardW + slotPadding);
            int slotY = startY + 4;

            // 绘制凹陷背景 (黑色半透明，营造凹槽立体感)
            g2.setColor(new Color(0, 0, 0, 180));
            g2.fillRect(slotX, slotY, cardW, cardH);

            // 如果该槽位有卡片，进行卡片渲染
            if (i < cards.size()) {
                SeedCard card = cards.get(i);

                // A. 绘制卡片底色 (米黄色)
                g2.setColor(new Color(240, 235, 200));
                g2.fillRect(slotX, slotY, cardW, cardH);
                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(1));
                g2.drawRect(slotX, slotY, cardW, cardH);

                // B. 绘制植物静态图标
                if (card.getCardImg() != null) {
                    g2.drawImage(card.getCardImg(), slotX + 5, slotY + 5, 40, 40, this);
                }

                // C. 绘制底部所需阳光数
                g2.setFont(new Font("Arial", Font.BOLD, 12));
                g2.drawString(String.valueOf(card.getCost()), slotX + 12, slotY + 62);

                // D. 阳光不足判定：若阳光不够，盖一层黑色半透明遮罩
                if (sunCount < card.getCost()) {
                    g2.setColor(new Color(0, 0, 0, 140));
                    g2.fillRect(slotX, slotY, cardW, cardH);
                }

                // E. 冷却 CD 阴影渲染 (原汁原味的向下扫描阴影)
                if (card.isCoolingDown()) {
                    double progress = card.getCoolProgress(); // 1.0 -> 0.0
                    int shadowH = (int) (cardH * progress);   // 阴影高度随 CD 减少

                    g2.setColor(new Color(0, 0, 0, 170)); // 70% 透明度的黑影
                    g2.fillRect(slotX, slotY, cardW, shadowH);
                }

                // F. 选中状态高亮外框
                if (selectedCardIndex == i) {
                    g2.setColor(Color.GREEN);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawRect(slotX - 1, slotY - 1, cardW + 2, cardH + 2);
                }
            }
        }

        // --- 4. 绘制右侧铲子槽 (使用 ShovelBack.png 与 Shovel.png)[cite: 24, 25] ---
        int shovelBackX = barX + barW + 5;
        int shovelBackW = 70;
        int shovelBackH = 78;

        if (imgShovelBack != null) {
            g2.drawImage(imgShovelBack, shovelBackX, startY, shovelBackW, shovelBackH, this);
        }

        if (imgShovel != null) {
            // 如果选中了铲子，绘制高亮边框
            if (isShovelSelected) {
                g2.setColor(Color.GREEN);
                g2.drawRect(shovelBackX + 5, startY + 5, shovelBackW - 10, shovelBackH - 10);
            }
            g2.drawImage(imgShovel, shovelBackX + 10, startY + 12, 50, 50, this);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        // 1. 绘制背景地图
        if (bgSingleLane != null) {
            g2.drawImage(bgSingleLane, 0, 0, SCREEN_WIDTH, SCREEN_HEIGHT, this);
        }

        // 2. 绘制顶部卡片槽与阳光提示
        drawTopSeedBar(g2);

        // 3. 绘制植物
        for (Plant p : plants) {
            if (p.isAlive()) p.draw(g2, this);
        }

        // 4. 绘制僵尸
        for (Zombie z : zombies) {
            if (z.isAlive()) z.draw(g2, this);
        }

        g2.dispose();
    }

    /**
     * 纯代码绘制原汁原味的顶部植物卡片槽与阳光提示
     */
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
        g2.drawString(String.valueOf(sunCount), 32, 52);

        // 向日葵卡片槽 (50 阳光)
        g2.setColor(isSelectingSunFlower ? Color.YELLOW : new Color(200, 200, 200));
        g2.fillRect(100, 12, 55, 66);
        g2.setColor(Color.BLACK);
        g2.drawRect(100, 12, 55, 66);

        if (sunFlowerCardImg != null) {
            g2.drawImage(sunFlowerCardImg, 105, 15, 45, 45, this);
        }
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        g2.drawString("50", 118, 72);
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