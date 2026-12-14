package com.pvz.model.plant;

import java.awt.Image;

import com.pvz.base.GifFrames;
import com.pvz.model.Plant;

/**
 * 高坚果：比坚果墙更高更硬的肉盾，也是气球僵尸唯一飞不过去的植物。
 * 1600 点血，僵尸每口 25 点，能扛大约 32 秒。
 * 素材 83x119，按宽度 64 等比缩放成 64x92，上下居中后正好占满一个格子。
 * 血量降到 2/3、1/3 以下时换成带裂纹的吃咬贴图。
 * <p>
 * 这套 GIF 同样是"帧间恢复背景"格式，直接播动图会在右侧留下一细条棕色边框，
 * 所以改成预解码帧 + 手动按时间播放。
 */
public class TallNut extends Plant {

    public static final int COST = 125;

    private static final int DRAW_W = 64;
    private static final int DRAW_H = 92;
    private static final int HP = 1600;
    private static final long FRAME_MS = 90; // 素材约 11fps

    private Image[] fullFrames;
    private Image[] cracked1Frames;
    private Image[] cracked2Frames;
    private final long animStart = System.currentTimeMillis();

    public TallNut(int x, int y, int row, int col) {
        // 高坚果比 64x64 高出近 30px，上下居中后刚好填满一格
        super(x + (DRAW_SIZE - DRAW_W) / 2, y + (DRAW_SIZE - DRAW_H) / 2,
                DRAW_W, DRAW_H, HP, row, col);
        String path = "/com/pvz/plant/TallNut/";
        this.fullFrames = GifFrames.load(path + "TallNut.gif");
        this.cracked1Frames = GifFrames.load(path + "TallnutCracked1.gif");
        this.cracked2Frames = GifFrames.load(path + "TallnutCracked2.gif");
        if (fullFrames != null && fullFrames.length > 0) {
            this.currentImage = fullFrames[0];
        }
    }

    @Override
    public void update() {
        double ratio = (double) hp / maxHp;
        Image[] frames = ratio > 2.0 / 3.0 ? fullFrames : (ratio > 1.0 / 3.0 ? cracked1Frames : cracked2Frames);
        if (frames != null && frames.length > 0) {
            int index = (int) ((System.currentTimeMillis() - animStart) / FRAME_MS % frames.length);
            currentImage = frames[index];
        }
    }
}
