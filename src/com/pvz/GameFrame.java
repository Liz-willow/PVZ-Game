package com.pvz;

import javax.swing.JFrame;

public class GameFrame extends JFrame {
    public GameFrame() {
        setTitle("植物大战僵尸 ");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        // 添加主游戏画板
        GamePanel panel = new GamePanel();
        add(panel);

        // 自动调整窗口大小匹配Panel首选尺寸
        pack();
        setLocationRelativeTo(null); // 居中显示

        // 启动游戏主循环
        panel.startGameThread();
    }
}