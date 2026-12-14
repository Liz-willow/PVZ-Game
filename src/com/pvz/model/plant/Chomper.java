package com.pvz.model.plant;

import javax.swing.ImageIcon;
import java.awt.Image;
import java.util.List;

import com.pvz.model.Plant;
import com.pvz.model.Zombie;

/**
 * 大嘴花（Chomper）：经典版里一口吞掉面前的一只僵尸，然后要消化很久。
 * 这里一次吞一只，消化 12 秒，消化期间不能再次攻击。
 */
public class Chomper extends Plant {

    public static final int COST = 150;

    private static final int HP = 300;
    private static final int DRAW_W = 88; // 素材 130x114，按比例放大到比普通植物略大
    private static final int DRAW_H = 77;
    private static final int REACH = 95;      // 嘴能咬到的前方距离
    private static final int ATTACK_MS = 700;  // 吞咽动作时长
    private static final int DIGEST_MS = 12000; // 消化时长

    private enum Phase { IDLE, ATTACK, DIGEST }

    private Phase phase = Phase.IDLE;
    private long phaseEndTime = 0;

    private Image idleGif;
    private Image attackGif;
    private Image digestGif;

    public Chomper(int x, int y, int row, int col) {
        // 素材比 64x64 宽，向左上偏移保持格子居中
        super(x - (DRAW_W - DRAW_SIZE) / 2, y - (DRAW_H - DRAW_SIZE) / 2,
                DRAW_W, DRAW_H, HP, row, col);
        try {
            String path = "/com/pvz/plant/Chomper/";
            this.idleGif = new ImageIcon(getClass().getResource(path + "Chomper.gif")).getImage();
            this.attackGif = new ImageIcon(getClass().getResource(path + "ChomperAttack.gif")).getImage();
            this.digestGif = new ImageIcon(getClass().getResource(path + "ChomperDigest.gif")).getImage();
            this.currentImage = idleGif;
        } catch (Exception e) {
            System.err.println("大嘴花素材加载失败！");
            e.printStackTrace();
        }
    }

    @Override
    public void update() {
        // 状态切换在 onTick 里处理
    }

    @Override
    public void onTick(List<Zombie> zombies) {
        long now = System.currentTimeMillis();

        if (phase == Phase.ATTACK) {
            currentImage = attackGif;
            if (now >= phaseEndTime) {
                phase = Phase.DIGEST;
                phaseEndTime = now + DIGEST_MS;
                currentImage = digestGif;
            }
            return;
        }

        if (phase == Phase.DIGEST) {
            currentImage = digestGif;
            if (now >= phaseEndTime) {
                phase = Phase.IDLE;
            }
            return;
        }

        currentImage = idleGif;

        Zombie target = findTarget(zombies);
        if (target != null) {
            // 一口吞掉：直接移除僵尸，不播放倒地动画
            target.killByLawnMower();
            phase = Phase.ATTACK;
            phaseEndTime = now + ATTACK_MS;
            currentImage = attackGif;
        }
    }

    /** 找同一行、在嘴前方最近的一只僵尸 */
    private Zombie findTarget(List<Zombie> zombies) {
        Zombie best = null;
        int bestX = Integer.MAX_VALUE;
        for (Zombie z : zombies) {
            if (!z.isTargetable() || z.getRow() != row) continue;

            int zombieLeft = z.getBodyX();
            // 僵尸必须在嘴的前方，且没有超出咬合距离
            if (z.getHitRightX() < x + 20) continue;
            if (zombieLeft > x + width + REACH) continue;

            if (zombieLeft < bestX) {
                bestX = zombieLeft;
                best = z;
            }
        }
        return best;
    }
}
