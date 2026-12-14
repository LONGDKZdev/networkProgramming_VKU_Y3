package org.vku.client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

// Đổi từ JDialog sang JFrame để cửa sổ hoạt động hoàn toàn độc lập trên thanh Taskbar
public class LoginDialog extends JFrame {
    private JTextField txtHost;
    private JTextField txtPort;
    private JTextField txtUser;
    private JPasswordField txtPass;
    private JToggleButton btnTogglePass;
    private JButton btnLogin;
    private JButton btnCancel;
    private JButton btnRegister;

    public LoginDialog() {
        super("Đăng Nhập Máy Khách - VKU FTP Client");
        initUI();
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // Tắt form này không làm tắt Server/Launcher
    }

    private void initUI() {
        JPanel contentPanel = new JPanel(new BorderLayout(10, 10));
        contentPanel.setBorder(new EmptyBorder(15, 20, 15, 20));

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        // 1. Host
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 1;
        formPanel.add(new JLabel("Địa chỉ Máy Chủ (Host):"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.gridwidth = 2;
        txtHost = new JTextField("127.0.0.1", 16);
        formPanel.add(txtHost, gbc);

        // 2. Port
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1;
        formPanel.add(new JLabel("Cổng Dịch Vụ (Port):"), gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.gridwidth = 2;
        txtPort = new JTextField("2121", 16);
        formPanel.add(txtPort, gbc);

        // 3. User
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 1;
        formPanel.add(new JLabel("Tên Tài Khoản:"), gbc);
        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 2;
        txtUser = new JTextField("long", 16);
        formPanel.add(txtUser, gbc);

        // 4. Password + Nút hiện mật khẩu 👁
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 1;
        formPanel.add(new JLabel("Mật Khẩu:"), gbc);

        gbc.gridx = 1; gbc.gridy = 3; gbc.gridwidth = 1;
        txtPass = new JPasswordField("123456", 13);
        formPanel.add(txtPass, gbc);

        gbc.gridx = 2; gbc.gridy = 3; gbc.gridwidth = 1;
        btnTogglePass = new JToggleButton("👁");
        btnTogglePass.setMargin(new Insets(2, 5, 2, 5));
        btnTogglePass.setFocusPainted(false);
        formPanel.add(btnTogglePass, gbc);

        contentPanel.add(formPanel, BorderLayout.CENTER);

        // Thanh nút bấm bên dưới
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRegister = new JButton("Đăng ký mới");
        btnLogin = new JButton("Đăng nhập");
        btnCancel = new JButton("Thoát");

        btnPanel.add(btnRegister);
        btnPanel.add(btnLogin);
        btnPanel.add(btnCancel);
        contentPanel.add(btnPanel, BorderLayout.SOUTH);

        add(contentPanel);
        getRootPane().setDefaultButton(btnLogin);

        // Logic ẩn/hiện mật khẩu
        char defaultEcho = txtPass.getEchoChar();
        btnTogglePass.addActionListener(e -> {
            if (btnTogglePass.isSelected()) {
                txtPass.setEchoChar((char) 0);
            } else {
                txtPass.setEchoChar(defaultEcho);
            }
        });

        btnCancel.addActionListener(e -> dispose());

        btnLogin.addActionListener(e -> {
            String host = txtHost.getText().trim();
            if (host.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập địa chỉ Máy chủ (Host)!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            int port;
            try {
                port = Integer.parseInt(txtPort.getText().trim());
                if (port < 1 || port > 65535) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Cổng phải nằm trong khoảng 1 - 65535!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            String user = txtUser.getText().trim();
            String pass = new String(txtPass.getPassword());

            btnLogin.setEnabled(false);
            btnLogin.setText("Đang kết nối...");

            new Thread(() -> {
                FTPClientCore core = new FTPClientCore();
                boolean ok = core.connect(host, port, user, pass);
                SwingUtilities.invokeLater(() -> {
                    if (ok) {
                        dispose(); // Đóng form đăng nhập khi đã vào thành công
                        FileZillaClientGUI clientGUI = new FileZillaClientGUI(core, host, port, user);
                        clientGUI.setVisible(true);
                    } else {
                        btnLogin.setEnabled(true);
                        btnLogin.setText("Đăng nhập");
                        String err = core.getLastError().isEmpty() ? "Không thể kết nối hoặc sai mật khẩu!" : core.getLastError();
                        JOptionPane.showMessageDialog(this, err, "Lỗi xác thực / Kết nối", JOptionPane.ERROR_MESSAGE);
                    }
                });
            }).start();
        });

        btnRegister.addActionListener(e -> {
            String host = txtHost.getText().trim();
            if (host.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập địa chỉ Máy chủ (Host)!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            int port;
            try {
                port = Integer.parseInt(txtPort.getText().trim());
                if (port < 1 || port > 65535) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Cổng phải nằm trong khoảng 1 - 65535!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String user = txtUser.getText().trim();
            String pass = new String(txtPass.getPassword());

            if (user.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập tài khoản và mật khẩu cần đăng ký!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (user.contains("|") || user.contains("/") || user.contains("\\") || user.contains("..") || user.matches(".*\\s+.*") || pass.contains("|")) {
                JOptionPane.showMessageDialog(this, "Tên tài khoản/mật khẩu chứa ký tự không hợp lệ (không dùng |, /, \\, .. hoặc khoảng trắng ở tên)!", "Lỗi định dạng", JOptionPane.WARNING_MESSAGE);
                return;
            }

            btnRegister.setEnabled(false);

            new Thread(() -> {
                FTPClientCore core = new FTPClientCore();
                boolean registered = core.registerAccount(host, port, user, pass);
                SwingUtilities.invokeLater(() -> {
                    btnRegister.setEnabled(true);
                    if (registered) {
                        JOptionPane.showMessageDialog(this, "Đăng ký thành công tài khoản: " + user);
                        txtUser.setText(user);
                        txtPass.setText(pass);
                    } else {
                        String err = core.getLastError().isEmpty() ? ("Đăng ký thất bại! Tài khoản [" + user + "] đã tồn tại trên Server hoặc không thể kết nối.") : core.getLastError();
                        JOptionPane.showMessageDialog(this, err, "Lỗi đăng ký", JOptionPane.ERROR_MESSAGE);
                        // Không gán tài khoản vào form nếu đăng ký thất bại
                        txtPass.setText("");
                        txtPass.requestFocus();
                    }
                });
            }).start();
        });
    }
}