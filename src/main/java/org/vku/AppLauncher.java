package org.vku;

import org.vku.client.FileZillaClientGUI;
import org.vku.server.FTPServerGUI;

import javax.swing.*;

public class AppLauncher {
    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale.enabled", "false");
        System.setProperty("sun.java2d.d3d", "false");
        System.setProperty("sun.java2d.noddraw", "true");

        String[] options = {
                "1. Chạy FTP Server (Máy chủ quản trị)",
                "2. Chạy FileZilla Client (Máy khách duyệt file)",
                "3. Chạy CẢ HAI (Thử nghiệm 1 máy)"
        };

        int choice = JOptionPane.showOptionDialog(
                null,
                "Chọn vai trò bạn muốn khởi chạy:",
                "VKU FileZilla Suite Launcher",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == 0) {
            SwingUtilities.invokeLater(() -> new FTPServerGUI().setVisible(true));
        } else if (choice == 1) {
            SwingUtilities.invokeLater(() -> new FileZillaClientGUI().setVisible(true));
        } else if (choice == 2) {
            SwingUtilities.invokeLater(() -> new FTPServerGUI().setVisible(true));
            SwingUtilities.invokeLater(() -> new FileZillaClientGUI().setVisible(true));
        }
    }
}