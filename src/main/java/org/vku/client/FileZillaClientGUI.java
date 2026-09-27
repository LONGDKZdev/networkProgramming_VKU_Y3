package org.vku.client;

import org.vku.auth.UserManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class FileZillaClientGUI extends JFrame {
    private final FTPClientCore ftpCore = new FTPClientCore();

    // Top Controls
    private JTextField txtHost, txtPort;
    private JComboBox<String> cbUser;
    private JPasswordField txtPass;
    private JToggleButton btnTogglePass;
    private JButton btnConnect, btnDisconnect, btnRegister;
    private JComboBox<String> cbThemes;

    // Log Console
    private JTextArea logArea;

    // SplitPanes
    private JSplitPane mainSplit;
    private JSplitPane dualPane;

    // Local Site (Trái)
    private JTextField txtLocalPath;
    private JTable tblLocal;
    private DefaultTableModel modelLocal;
    private File currentLocalDir;

    // Remote Site (Phải)
    private JTextField txtRemotePath;
    private JTable tblRemote;
    private DefaultTableModel modelRemote;

    private final String[][] THEMES = {
            {"Aluminium", "com.jtattoo.plaf.aluminium.AluminiumLookAndFeel"},
            {"McWin", "com.jtattoo.plaf.mcwin.McWinLookAndFeel"},
            {"Aero", "com.jtattoo.plaf.aero.AeroLookAndFeel"},
            {"Acryl", "com.jtattoo.plaf.acryl.AcrylLookAndFeel"},
            {"HiFi (Dark)", "com.jtattoo.plaf.hifi.HiFiLookAndFeel"},
            {"Mint", "com.jtattoo.plaf.mint.MintLookAndFeel"}
    };

    public FileZillaClientGUI() {
        super("FileZilla Client - VKU FTP Edition (RFC 959)");
        applyTheme(THEMES[0][1]);
        initComponents();
        setupEvents();

        File publicFolder = new File("./ftp_storage_client/public");
        if (!publicFolder.exists()) {
            publicFolder.mkdirs();
        }
        loadLocalDirectory(publicFolder);

        setSize(1200, 750);
        setMinimumSize(new Dimension(850, 500));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        SwingUtilities.invokeLater(() -> {
            mainSplit.setDividerLocation(140);
            dualPane.setDividerLocation(0.5);
        });

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                dualPane.setDividerLocation(0.5);
            }
        });
    }

    private void applyTheme(String lafClassName) {
        try {
            UIManager.setLookAndFeel(lafClassName);
            if (isDisplayable()) {
                SwingUtilities.updateComponentTreeUI(this);
                if (dualPane != null) dualPane.setDividerLocation(0.5);
            }
        } catch (Exception ignored) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored2) {}
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout(0, 0));

        // 1. THANH QUICKCONNECT
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        topPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(203, 213, 225)),
                BorderFactory.createEmptyBorder(2, 4, 2, 4)
        ));

        txtHost = new JTextField(getPreferredLanIP(), 11);

        // NÂNG CẤP: ComboBox có thể vừa chọn vừa tự gõ
        String[] defaultUsers = {"long", "loc", "vhl", "anonymous", "admin", "user1"};
        cbUser = new JComboBox<>(defaultUsers);
        cbUser.setEditable(true); // Cho phép tự gõ tên mới
        cbUser.setPreferredSize(new Dimension(105, 25));

        txtPass = new JPasswordField("123456", 7);
        txtPort = new JTextField("2121", 4);

        btnTogglePass = new JToggleButton("👁");
        btnTogglePass.setMargin(new Insets(2, 4, 2, 4));
        btnTogglePass.setFocusPainted(false);

        btnConnect = new JButton("Kết nối nhanh");
        btnConnect.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnConnect.setFocusPainted(false);

        btnDisconnect = new JButton("Ngắt kết nối");
        btnDisconnect.setEnabled(false);

        btnRegister = new JButton("➕ Đăng ký");
        btnRegister.setFocusPainted(false);

        String[] themeNames = new String[THEMES.length];
        for (int i = 0; i < THEMES.length; i++) themeNames[i] = THEMES[i][0];
        cbThemes = new JComboBox<>(themeNames);

        topPanel.add(new JLabel("Host:")); topPanel.add(txtHost);
        topPanel.add(new JLabel("User:")); topPanel.add(cbUser);
        topPanel.add(new JLabel("Pass:")); topPanel.add(txtPass);
        topPanel.add(btnTogglePass);
        topPanel.add(new JLabel("Port:")); topPanel.add(txtPort);
        topPanel.add(btnConnect);
        topPanel.add(btnDisconnect);
        topPanel.add(btnRegister);
        topPanel.add(new JLabel(" | Theme:")); topPanel.add(cbThemes);

        add(topPanel, BorderLayout.NORTH);

        // 2. KHU VỰC TRUNG TÂM
        mainSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        mainSplit.setDividerSize(4);
        mainSplit.setContinuousLayout(true);

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setBackground(new Color(15, 23, 42));
        logArea.setForeground(new Color(56, 189, 248));
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Nhật ký thông điệp (Message Log)"));
        logScroll.setPreferredSize(new Dimension(0, 140));
        mainSplit.setTopComponent(logScroll);

        dualPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        dualPane.setDividerSize(5);
        dualPane.setContinuousLayout(true);
        dualPane.setResizeWeight(0.5);

        // BẢNG TRÁI: LOCAL PC
        JPanel pnlLocal = new JPanel(new BorderLayout(4, 4));
        pnlLocal.setBorder(BorderFactory.createTitledBorder("Máy cục bộ (Local Site)"));
        pnlLocal.setMinimumSize(new Dimension(300, 200));

        JPanel pnlLocalTop = new JPanel(new BorderLayout(4, 4));
        txtLocalPath = new JTextField();
        txtLocalPath.setEditable(false);

        JPanel pnlLocalBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        JButton btnLocalUpload = new JButton("⬆ Tải lên");
        JButton btnLocalNewFolder = new JButton("📁 Tạo mục");
        JButton btnLocalDel = new JButton("🗑 Xóa");
        JButton btnLocalChoose = new JButton("📂 Đổi thư mục");
        JButton btnLocalUp = new JButton("⬆ Lên");

        pnlLocalBtns.add(btnLocalUpload);
        pnlLocalBtns.add(btnLocalNewFolder);
        pnlLocalBtns.add(btnLocalDel);
        pnlLocalBtns.add(btnLocalChoose);
        pnlLocalBtns.add(btnLocalUp);

        pnlLocalTop.add(txtLocalPath, BorderLayout.CENTER);
        pnlLocalTop.add(pnlLocalBtns, BorderLayout.EAST);
        pnlLocal.add(pnlLocalTop, BorderLayout.NORTH);

        modelLocal = new DefaultTableModel(new String[]{"Tên tập tin", "Kích thước (Bytes)", "Ngày sửa đổi"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblLocal = new JTable(modelLocal);
        tblLocal.setRowHeight(22);
        pnlLocal.add(new JScrollPane(tblLocal), BorderLayout.CENTER);
        dualPane.setLeftComponent(pnlLocal);

        // BẢNG PHẢI: REMOTE FTP SERVER
        JPanel pnlRemote = new JPanel(new BorderLayout(4, 4));
        pnlRemote.setBorder(BorderFactory.createTitledBorder("Máy chủ FTP từ xa (Remote Site)"));
        pnlRemote.setMinimumSize(new Dimension(300, 200));

        JPanel pnlRemoteTop = new JPanel(new BorderLayout(4, 4));
        txtRemotePath = new JTextField("/");
        txtRemotePath.setEditable(false);

        JPanel pnlRemoteBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        JButton btnRemoteDownload = new JButton("⬇ Tải về");
        JButton btnRemoteNewFolder = new JButton("📁 Tạo mục");
        JButton btnRemoteDel = new JButton("🗑 Xóa");
        JButton btnRemoteRefresh = new JButton("🔄 Làm mới");
        JButton btnRemoteUp = new JButton("⬆ Lên");

        pnlRemoteBtns.add(btnRemoteDownload);
        pnlRemoteBtns.add(btnRemoteNewFolder);
        pnlRemoteBtns.add(btnRemoteDel);
        pnlRemoteBtns.add(btnRemoteRefresh);
        pnlRemoteBtns.add(btnRemoteUp);

        pnlRemoteTop.add(txtRemotePath, BorderLayout.CENTER);
        pnlRemoteTop.add(pnlRemoteBtns, BorderLayout.EAST);
        pnlRemote.add(pnlRemoteTop, BorderLayout.NORTH);

        modelRemote = new DefaultTableModel(new String[]{"Tên tập tin", "Kích thước (Bytes)", "Ngày sửa đổi"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblRemote = new JTable(modelRemote);
        tblRemote.setRowHeight(22);
        pnlRemote.add(new JScrollPane(tblRemote), BorderLayout.CENTER);
        dualPane.setRightComponent(pnlRemote);

        mainSplit.setBottomComponent(dualPane);
        add(mainSplit, BorderLayout.CENTER);

        ftpCore.setLogger(msg -> SwingUtilities.invokeLater(() -> {
            logArea.append(msg + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        }));

        btnLocalUpload.addActionListener(e -> uploadSelectedLocalFile());
        btnLocalNewFolder.addActionListener(e -> createLocalFolder());
        btnLocalDel.addActionListener(e -> deleteSelectedLocalFile());
        btnLocalChoose.addActionListener(e -> chooseLocalFolder());
        btnLocalUp.addActionListener(e -> {
            if (currentLocalDir != null && currentLocalDir.getParentFile() != null) {
                loadLocalDirectory(currentLocalDir.getParentFile());
            }
        });

        btnRemoteDownload.addActionListener(e -> downloadSelectedRemoteFile());
        btnRemoteNewFolder.addActionListener(e -> createRemoteFolder());
        btnRemoteDel.addActionListener(e -> deleteSelectedRemoteFile());
        btnRemoteRefresh.addActionListener(e -> {
            if (ftpCore.isConnected()) new Thread(this::refreshRemote).start();
        });
        btnRemoteUp.addActionListener(e -> {
            if (!ftpCore.isConnected()) return;
            new Thread(() -> {
                if (ftpCore.changeToParentDirectory()) {
                    refreshRemote();
                }
            }).start();
        });

        cbThemes.addActionListener(e -> {
            int idx = cbThemes.getSelectedIndex();
            if (idx >= 0) applyTheme(THEMES[idx][1]);
        });
    }



    private void setupEvents() {
        // Đăng ký nhận sự kiện Kick đếm ngược 5 giây từ Server
        // Lắng nghe sự kiện Kick từ Server
        ftpCore.setOnKickedListener(() -> SwingUtilities.invokeLater(this::showKickCountdownDialog));

        // Lắng nghe sự kiện ngắt kết nối đột ngột
        ftpCore.setOnDisconnectedListener(() -> SwingUtilities.invokeLater(() -> {
            btnConnect.setEnabled(true);
            btnDisconnect.setEnabled(false);
            modelRemote.setRowCount(0);
            txtRemotePath.setText("/");
        }));

        char defaultEcho = txtPass.getEchoChar();
        btnTogglePass.addActionListener(e -> {
            if (btnTogglePass.isSelected()) {
                txtPass.setEchoChar((char) 0);
            } else {
                txtPass.setEchoChar(defaultEcho);
            }
        });

        // Xử lý tự động khi chọn Anonymous
        cbUser.addActionListener(e -> {
            Object selected = cbUser.getSelectedItem();
            if (selected != null) {
                String u = selected.toString().trim();
                if ("anonymous".equalsIgnoreCase(u)) {
                    txtPass.setText("");
                    txtPass.setEnabled(false);
                } else {
                    txtPass.setEnabled(true);
                    if (new String(txtPass.getPassword()).isEmpty()) {
                        txtPass.setText("123456");
                    }
                }
            }
        });

        btnConnect.addActionListener(e -> connectAction());
        btnDisconnect.addActionListener(e -> disconnectAction());
        btnRegister.addActionListener(e -> registerAction());

        tblLocal.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblLocal.getSelectedRow() != -1) {
                    String name = (String) modelLocal.getValueAt(tblLocal.getSelectedRow(), 0);
                    File selected = new File(currentLocalDir, name.replace("📁 ", ""));
                    if (selected.isDirectory()) {
                        loadLocalDirectory(selected);
                    }
                }
            }
        });

        tblRemote.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblRemote.getSelectedRow() != -1) {
                    String name = (String) modelRemote.getValueAt(tblRemote.getSelectedRow(), 0);
                    if (name.startsWith("📁 ")) {
                        String dirName = name.replace("📁 ", "");
                        new Thread(() -> {
                            if (ftpCore.changeDirectory(dirName)) {
                                refreshRemote();
                            }
                        }).start();
                    }
                }
            }
        });

        JPopupMenu localMenu = new JPopupMenu();
        JMenuItem mnuUpload = new JMenuItem("Tải lên Máy chủ (STOR)");
        JMenuItem mnuLocalDel = new JMenuItem("Xóa tệp cục bộ");
        localMenu.add(mnuUpload);
        localMenu.add(mnuLocalDel);
        tblLocal.setComponentPopupMenu(localMenu);

        mnuUpload.addActionListener(e -> uploadSelectedLocalFile());
        mnuLocalDel.addActionListener(e -> deleteSelectedLocalFile());

        JPopupMenu remoteMenu = new JPopupMenu();
        JMenuItem mnuDownload = new JMenuItem("Tải về Máy tính (RETR)");
        JMenuItem mnuRemoteDel = new JMenuItem("Xóa tệp trên Server (DELE)");
        remoteMenu.add(mnuDownload);
        remoteMenu.add(mnuRemoteDel);
        tblRemote.setComponentPopupMenu(remoteMenu);

        mnuDownload.addActionListener(e -> downloadSelectedRemoteFile());
        mnuRemoteDel.addActionListener(e -> deleteSelectedRemoteFile());
    }

    private void registerAction() {
        JTextField regUser = new JTextField();
        JPasswordField regPass = new JPasswordField();
        Object[] message = {
                "Tên tài khoản mới:", regUser,
                "Mật khẩu:", regPass
        };

        int option = JOptionPane.showConfirmDialog(this, message, "Đăng ký tài khoản FTP mới", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            String u = regUser.getText().trim();
            String p = new String(regPass.getPassword()).trim();

            if (u.isEmpty() || p.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Tên tài khoản và mật khẩu không được để trống!");
                return;
            }

            boolean ok = UserManager.registerUser(u, p);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Đăng ký thành công!\nĐã cấp thư mục riêng: ./ftp_storage_server/users/" + u);
                cbUser.addItem(u);
                cbUser.setSelectedItem(u);
                txtPass.setText(p);
            } else {
                JOptionPane.showMessageDialog(this, "Tên tài khoản đã tồn tại trên Server!", "Lỗi đăng ký", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void uploadSelectedLocalFile() {
        if (!ftpCore.isConnected()) {
            JOptionPane.showMessageDialog(this, "Vui lòng kết nối tới FTP Server trước!");
            return;
        }
        int row = tblLocal.getSelectedRow();
        if (row == -1) return;
        String rawName = (String) modelLocal.getValueAt(row, 0);
        if (rawName.startsWith("📁 ")) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn tệp tin đơn lẻ để tải lên.");
            return;
        }
        File fileToUpload = new File(currentLocalDir, rawName);
        new Thread(() -> {
            boolean ok = ftpCore.uploadFile(fileToUpload, fileToUpload.getName());
            if (ok) refreshRemote();
        }).start();
    }

    private void downloadSelectedRemoteFile() {
        int row = tblRemote.getSelectedRow();
        if (row == -1) return;
        String rawName = (String) modelRemote.getValueAt(row, 0);
        if (rawName.startsWith("📁 ")) return;
        File targetLocal = new File(currentLocalDir, rawName);
        new Thread(() -> {
            boolean ok = ftpCore.downloadFile(rawName, targetLocal);
            if (ok) loadLocalDirectory(currentLocalDir);
        }).start();
    }

    private void deleteSelectedLocalFile() {
        int row = tblLocal.getSelectedRow();
        if (row == -1) return;
        String rawName = (String) modelLocal.getValueAt(row, 0);
        File target = new File(currentLocalDir, rawName.replace("📁 ", ""));
        int confirm = JOptionPane.showConfirmDialog(this, "Xóa tệp/thư mục cục bộ: " + target.getName() + "?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            target.delete();
            loadLocalDirectory(currentLocalDir);
        }
    }

    private void deleteSelectedRemoteFile() {
        int row = tblRemote.getSelectedRow();
        if (row == -1) return;
        String rawName = (String) modelRemote.getValueAt(row, 0);
        if (rawName.startsWith("📁 ")) return;
        int confirm = JOptionPane.showConfirmDialog(this, "Bạn có chắc muốn xóa file: " + rawName + " trên Server?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            new Thread(() -> {
                boolean ok = ftpCore.deleteFile(rawName);
                if (ok) refreshRemote();
            }).start();
        }
    }

    private void createLocalFolder() {
        String name = JOptionPane.showInputDialog(this, "Nhập tên thư mục mới trên máy cục bộ:");
        if (name != null && !name.trim().isEmpty()) {
            File f = new File(currentLocalDir, name.trim());
            f.mkdir();
            loadLocalDirectory(currentLocalDir);
        }
    }

    private void createRemoteFolder() {
        if (!ftpCore.isConnected()) return;
        String name = JOptionPane.showInputDialog(this, "Nhập tên thư mục muốn tạo trên Server:");
        if (name != null && !name.trim().isEmpty()) {
            new Thread(() -> {
                boolean ok = ftpCore.makeDirectory(name.trim());
                if (ok) refreshRemote();
            }).start();
        }
    }

    private void chooseLocalFolder() {
        JFileChooser chooser = new JFileChooser(currentLocalDir);
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            loadLocalDirectory(chooser.getSelectedFile());
        }
    }

    private void connectAction() {
        String host = txtHost.getText().trim();
        int port = Integer.parseInt(txtPort.getText().trim());
        Object userObj = cbUser.getSelectedItem();
        String user = userObj != null ? userObj.toString().trim() : "anonymous";
        String pass = new String(txtPass.getPassword());

        btnConnect.setEnabled(false);
        new Thread(() -> {
            boolean success = ftpCore.connect(host, port, user, pass);
            SwingUtilities.invokeLater(() -> {
                if (success) {
                    btnDisconnect.setEnabled(true);

                    if (!"anonymous".equalsIgnoreCase(user)) {
                        File userLocalFolder = new File("./ftp_storage_client/users/" + user.toLowerCase());
                        if (!userLocalFolder.exists()) userLocalFolder.mkdirs();
                        loadLocalDirectory(userLocalFolder);
                    }

                    refreshRemote();
                } else {
                    btnConnect.setEnabled(true);
                }
            });
        }).start();
    }

    private void disconnectAction() {
        new Thread(() -> {
            ftpCore.disconnect();
            SwingUtilities.invokeLater(() -> {
                btnConnect.setEnabled(true);
                btnDisconnect.setEnabled(false);
                modelRemote.setRowCount(0);
                txtRemotePath.setText("/");
            });
        }).start();
    }

    private void loadLocalDirectory(File dir) {
        currentLocalDir = dir;
        txtLocalPath.setText(dir.getAbsolutePath());
        modelLocal.setRowCount(0);

        File[] files = dir.listFiles();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        if (files != null) {
            for (File f : files) {
                String prefix = f.isDirectory() ? "📁 " : "";
                String size = f.isDirectory() ? "--" : String.valueOf(f.length());
                String date = sdf.format(new Date(f.lastModified()));
                modelLocal.addRow(new Object[]{prefix + f.getName(), size, date});
            }
        }
    }

    private void refreshRemote() {
        try {
            String currentPath = ftpCore.printWorkingDirectory();
            List<RemoteFileItem> remoteFiles = ftpCore.listFiles();

            SwingUtilities.invokeLater(() -> {
                txtRemotePath.setText(currentPath);
                modelRemote.setRowCount(0);
                for (RemoteFileItem item : remoteFiles) {
                    String prefix = item.isDirectory() ? "📁 " : "";
                    String size = item.isDirectory() ? "--" : String.valueOf(item.getSize());
                    modelRemote.addRow(new Object[]{prefix + item.getName(), size, item.getDate()});
                }
            });
        } catch (Exception e) {
            ftpCore.disconnect();
        }
    }

    private static String getPreferredLanIP() {
        try {
            java.util.List<String> addresses = new java.util.ArrayList<>();
            java.util.Enumeration<java.net.NetworkInterface> ifaces = java.net.NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                java.net.NetworkInterface iface = ifaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;
                java.util.Enumeration<java.net.InetAddress> addrs = iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    java.net.InetAddress addr = addrs.nextElement();
                    if (addr instanceof java.net.Inet4Address && !addr.isLoopbackAddress()) {
                        addresses.add(addr.getHostAddress());
                    }
                }
            }
            for (String ip : addresses) { if (ip.startsWith("192.168.")) return ip; }
            for (String ip : addresses) { if (ip.startsWith("10.")) return ip; }
            for (String ip : addresses) { if (ip.startsWith("172.")) return ip; }
            if (!addresses.isEmpty()) return addresses.get(0);
        } catch (Exception ignored) {}
        return "127.0.0.1";
    }

    private void showKickCountdownDialog() {
        // Dùng JDialog modeless (modal = false) để không khóa luồng giao diện Swing
        JDialog dialog = new JDialog(this, "[!] CANH BAO TU QUAN TRI VIEN", false);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.setSize(440, 180);
        dialog.setLocationRelativeTo(this);
        dialog.setAlwaysOnTop(true);
        dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

        JLabel lblMsg = new JLabel("<html><center><b style='color:red; font-size:14px;'>BAN DA BI QUAN TRI VIEN KICK KHOI SERVER!</b><br><br>Ket noi se tu dong dong sau: <b style='font-size:18px; color:#2563eb;'>5</b> giay...</center></html>", SwingConstants.CENTER);
        dialog.add(lblMsg, BorderLayout.CENTER);

        Timer countdownTimer = new Timer(1000, null);
        final int[] secondsLeft = {5};

        countdownTimer.addActionListener(e -> {
            secondsLeft[0]--;
            if (secondsLeft[0] > 0) {
                lblMsg.setText("<html><center><b style='color:red; font-size:14px;'>BAN DA BI QUAN TRI VIEN KICK KHOI SERVER!</b><br><br>Ket noi se tu dong dong sau: <b style='font-size:18px; color:#2563eb;'>" + secondsLeft[0] + "</b> giay...</center></html>");
            } else {
                countdownTimer.stop();
                dialog.dispose();
                disconnectAction();
            }
        });

        countdownTimer.start();
        dialog.setVisible(true);
    }

    private Timer createCountdownTimer(JLabel lblMsg, JDialog dialog) {
        Timer countdownTimer = new Timer(1000, null);
        final int[] secondsLeft = {5};

        countdownTimer.addActionListener(e -> {
            secondsLeft[0]--;
            if (secondsLeft[0] > 0) {
                lblMsg.setText("<html><center><b style='color:red; font-size:14px;'>BẠN ĐÃ BỊ QUẢN TRỊ VIÊN KICK KHỎI SERVER!</b><br><br>Kết nối sẽ tự động đóng sau: <b style='font-size:16px; color:#2563eb;'>" + secondsLeft[0] + "</b> giây...</center></html>");
            } else {
                countdownTimer.stop();
                dialog.dispose();
                disconnectAction();
            }
        });
        return countdownTimer;
    }

    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale.enabled", "false");
        System.setProperty("sun.java2d.d3d", "false");
        System.setProperty("sun.java2d.noddraw", "true");

        SwingUtilities.invokeLater(() -> new FileZillaClientGUI().setVisible(true));
    }
}