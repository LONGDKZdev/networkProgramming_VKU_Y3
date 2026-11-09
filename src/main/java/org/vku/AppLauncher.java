package org.vku;

import org.vku.client.LoginDialog;
import org.vku.server.FTPServerGUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class AppLauncher extends JFrame {
    private FTPServerGUI serverGUIInstance = null;

    public AppLauncher() {
        super("VKU FileZilla & Drive Suite - Trung Tâm Khởi Chạy");
        initUI();
        setSize(480, 360);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    private void initUI() {
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(241, 245, 249));

        JPanel headerPanel = new JPanel(new GridLayout(2, 1, 4, 4));
        headerPanel.setBackground(new Color(30, 41, 59));
        headerPanel.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel lblTitle = new JLabel("HỆ THỐNG TRUYỀN NHẬN TẬP TIN FTP", SwingConstants.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitle.setForeground(new Color(56, 189, 248));

        JLabel lblSub = new JLabel("Khoa Khoa Học Máy Tính - VKU", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(new Color(203, 213, 225));

        headerPanel.add(lblTitle);
        headerPanel.add(lblSub);
        add(headerPanel, BorderLayout.NORTH);

        JPanel btnPanel = new JPanel(new GridLayout(3, 1, 10, 12));
        btnPanel.setOpaque(false);
        btnPanel.setBorder(new EmptyBorder(20, 35, 20, 35));

        // Dùng mã màu HTML nội tuyến để đảm bảo chữ luôn hiển thị màu đen rõ ràng trên mọi Theme
        JButton btnOpenServer = new JButton("<html><center><font color='#0f172a' size='4'><b>1. Khởi Chạy FTP Server (Quản trị)</b></font></center></html>");
        JButton btnOpenClient = new JButton("<html><center><font color='#0f172a' size='4'><b>2. Khởi Chạy Client (Máy khách)</b></font></center></html>");
        JButton btnOpenBoth   = new JButton("<html><center><font color='#0f172a' size='4'><b>3. Mở CẢ HAI (Thử nghiệm 1 máy)</b></font></center></html>");

        btnOpenServer.setFocusPainted(false);
        btnOpenClient.setFocusPainted(false);
        btnOpenBoth.setFocusPainted(false);

        btnOpenServer.addActionListener(e -> openServer());
        btnOpenClient.addActionListener(e -> openClient());
        btnOpenBoth.addActionListener(e -> {
            openServer();
            openClient();
        });

        btnPanel.add(btnOpenServer);
        btnPanel.add(btnOpenClient);
        btnPanel.add(btnOpenBoth);
        add(btnPanel, BorderLayout.CENTER);

        JLabel lblFooter = new JLabel("Launcher giữ mở để tiện mở nhiều Client kiểm thử.", SwingConstants.CENTER);
        lblFooter.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblFooter.setForeground(new Color(100, 116, 139));
        lblFooter.setBorder(new EmptyBorder(0, 0, 12, 0));
        add(lblFooter, BorderLayout.SOUTH);
    }

    private void openServer() {
        if (serverGUIInstance == null || !serverGUIInstance.isDisplayable()) {
            serverGUIInstance = new FTPServerGUI();
            serverGUIInstance.setVisible(true);
        } else {
            serverGUIInstance.toFront();
            serverGUIInstance.requestFocus();
        }
    }

    private void openClient() {
        SwingUtilities.invokeLater(() -> {
            LoginDialog loginDlg = new LoginDialog();
            loginDlg.setVisible(true);
        });
    }

    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale.enabled", "false");
        System.setProperty("sun.java2d.d3d", "false");
        System.setProperty("sun.java2d.noddraw", "true");

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new AppLauncher().setVisible(true);
        });
    }
}