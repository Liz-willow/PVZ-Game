package com.pvz.base;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * 把 GIF 逐帧解码成一整组透明画布图片，供代码自己按时间播放。
 * <p>
 * Java 直接 drawImage 播放动图时，遇到"帧间处置方式=恢复背景"的 GIF，
 * 会用素材里的背景色去填整帧矩形，于是僵尸/植物旁边会冒出灰块、褐色竖条、
 * 边框之类的残影；帧率也会受解码和重绘干扰变得一卡一卡。
 * 自己把每帧按偏移贴到透明画布上，再按固定节奏换帧，就干净又稳定。
 */
public final class GifFrames {

    private GifFrames() {
    }

    /**
     * @param path 以 / 开头的 classpath 资源路径
     * @return 每帧一张同尺寸的透明图片；读取失败返回 null
     */
    public static Image[] load(String path) {
        try (InputStream is = GifFrames.class.getResourceAsStream(path)) {
            if (is == null) {
                System.err.println(path + " 找不到！");
                return null;
            }
            try (ImageInputStream iis = ImageIO.createImageInputStream(is)) {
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

                // 第 2 步：把每帧画到同样大小的透明画布上，播放时画面才不会跳动、带残影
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
            }
        } catch (Exception e) {
            System.err.println(path + " 逐帧解码失败！");
            e.printStackTrace();
            return null;
        }
    }
}
