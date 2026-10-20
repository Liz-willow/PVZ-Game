package com.pvz;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        // 在Swing事件调度线程中启动 GUI
        SwingUtilities.invokeLater(() -> {
            GameFrame frame = new GameFrame();
            frame.setVisible(true);
        });
    }
}