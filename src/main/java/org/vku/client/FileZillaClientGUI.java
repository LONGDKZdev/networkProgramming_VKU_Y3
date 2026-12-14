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
    // Để ftpCore không là final để nhận phiên từ LoginDialog
    private FTPClientCore ftpCore;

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

    // Thanh trạng thái (Status Bar)
    private JLabel lblStatus;

    private final String[][] THEMES = {
            {"Aluminium", "com.jtattoo.plaf.aluminium.AluminiumLookAndFeel"},
            {"McWin", "com.jtattoo.plaf.mcwin.McWinLookAndFeel"},
            {"Aero", "com.jtattoo.plaf.aero.AeroLookAndFeel"},
            {"Acryl", "com.jtattoo.plaf.acryl.AcrylLookAndFeel"},
            {"HiFi (Dark)", "com.jtattoo.plaf.hifi.HiFiLookAndFeel"},
            {"Mint", "com.jtattoo.plaf.mint.MintLookAndFeel"}
    };

    public FileZillaClientGUI() {
        this(new FTPClientCore(), null, 0, null);
    }

    // Constructor chuẩn nhận phiên từ LoginDialog
    public FileZillaClientGUI(FTPClientCore existingCore, String host, int port, String user) {
        super("VKU Drive & FileZilla Client Suite (RFC 959)");
        this.ftpCore = (existingCore != null) ? existingCore : new FTPClientCore();

        applyTheme(THEMES[0][1]);
        initComponents();
        setupEvents();

        File publicFolder = new File("./ftp_storage_client/public");
        if (!publicFolder.exists()) {
            publicFolder.mkdirs();
        }
        loadLocalDirectory(publicFolder);

        setSize(1240, 760);
        setMinimumSize(new Dimension(850, 500));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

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

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                if (ftpCore != null && ftpCore.isConnected()) {
                    new Thread(ftpCore::disconnect).start();
                }
            }
        });

        // Nếu đã kết nối từ trước qua LoginDialog -> Khởi tạo đồng bộ ngay
        if (host != null && port > 0 && user != null && ftpCore.isConnected()) {
            txtHost.setText(host);
            txtPort.setText(String.valueOf(port));
            cbUser.setSelectedItem(user);
            btnConnect.setEnabled(false);
            btnDisconnect.setEnabled(true);
            setStatus("Đã kết nối tới " + host + ":" + port + " | Tài khoản: " + user);

            if (!"anonymous".equalsIgnoreCase(user)) {
                File userLocalFolder = new File("./ftp_storage_client/users/" + user.toLowerCase());
                if (!userLocalFolder.exists()) userLocalFolder.mkdirs();
                loadLocalDirectory(userLocalFolder);
            }

            // Đồng bộ lại Logger cho Core
            ftpCore.setLogger(msg -> SwingUtilities.invokeLater(() -> {
                logArea.append(msg + "\n");
                logArea.setCaretPosition(logArea.getDocument().getLength());
            }));

            new Thread(this::refreshRemote).start();
        }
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

        String[] defaultUsers = {"long", "loc", "vhl", "anonymous", "admin", "user1"};
        cbUser = new JComboBox<>(defaultUsers);
        cbUser.setEditable(true);
        cbUser.setPreferredSize(new Dimension(105, 25));

        txtPass = new JPasswordField("123456", 7);
        txtPort = new JTextField("2121", 4);

        btnTogglePass = new JToggleButton("👁");
        btnTogglePass.setMargin(new Insets(2, 4, 2, 4));
        btnTogglePass.setFocusPainted(false);

        btnConnect = new JButton("Kết nối");
        btnConnect.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnConnect.setFocusPainted(false);

        btnDisconnect = new JButton("Ngắt");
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
        logScroll.setBorder(BorderFactory.createTitledBorder("Nhật ký thông điệp mạng (Console Log)"));
        logScroll.setPreferredSize(new Dimension(0, 140));
        mainSplit.setTopComponent(logScroll);

        dualPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        dualPane.setDividerSize(5);
        dualPane.setContinuousLayout(true);
        dualPane.setResizeWeight(0.5);

        // BẢNG TRÁI: LOCAL PC
        JPanel pnlLocal = new JPanel(new BorderLayout(4, 4));
        pnlLocal.setBorder(BorderFactory.createTitledBorder("Kho máy khách (Local Drive)"));
        pnlLocal.setMinimumSize(new Dimension(300, 200));

        JPanel pnlLocalTop = new JPanel(new BorderLayout(4, 4));
        txtLocalPath = new JTextField();
        txtLocalPath.setEditable(false);

        JPanel pnlLocalBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        JButton btnLocalUpload = new JButton("⬆ Tải tệp");
        JButton btnLocalUploadFolder = new JButton("📁 Tải thư mục");
        JButton btnLocalNewFolder = new JButton("➕ Tạo mục");
        JButton btnLocalDel = new JButton("🗑 Xóa");
        JButton btnLocalChoose = new JButton("📂 Đổi kho");
        JButton btnLocalUp = new JButton("⬆ Lên");

        pnlLocalBtns.add(btnLocalUpload);
        pnlLocalBtns.add(btnLocalUploadFolder);
        pnlLocalBtns.add(btnLocalNewFolder);
        pnlLocalBtns.add(btnLocalDel);
        pnlLocalBtns.add(btnLocalChoose);
        pnlLocalBtns.add(btnLocalUp);

        pnlLocalTop.add(txtLocalPath, BorderLayout.CENTER);
        pnlLocalTop.add(pnlLocalBtns, BorderLayout.EAST);
        pnlLocal.add(pnlLocalTop, BorderLayout.NORTH);

        modelLocal = new DefaultTableModel(new String[]{"Tên tập tin / Thư mục", "Kích thước (Bytes)", "Ngày sửa đổi"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblLocal = new JTable(modelLocal);
        tblLocal.setRowHeight(22);
        pnlLocal.add(new JScrollPane(tblLocal), BorderLayout.CENTER);
        dualPane.setLeftComponent(pnlLocal);

        // BẢNG PHẢI: REMOTE FTP SERVER
        JPanel pnlRemote = new JPanel(new BorderLayout(4, 4));
        pnlRemote.setBorder(BorderFactory.createTitledBorder("Kho máy chủ đám mây (Cloud Storage)"));
        pnlRemote.setMinimumSize(new Dimension(300, 200));

        JPanel pnlRemoteTop = new JPanel(new BorderLayout(4, 4));
        txtRemotePath = new JTextField("/");
        txtRemotePath.setEditable(false);

        JPanel pnlRemoteBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        JButton btnRemoteDownload = new JButton("⬇ Tải về tệp");
        JButton btnRemoteDownloadFolder = new JButton("📁 Tải cả thư mục");
        JButton btnRemoteNewFolder = new JButton("➕ Tạo mục");
        JButton btnRemoteDel = new JButton("🗑 Xóa");
        JButton btnRemoteRefresh = new JButton("🔄 Làm mới");
        JButton btnRemoteUp = new JButton("⬆ Lên");

        pnlRemoteBtns.add(btnRemoteDownload);
        pnlRemoteBtns.add(btnRemoteDownloadFolder);
        pnlRemoteBtns.add(btnRemoteNewFolder);
        pnlRemoteBtns.add(btnRemoteDel);
        pnlRemoteBtns.add(btnRemoteRefresh);
        pnlRemoteBtns.add(btnRemoteUp);

        pnlRemoteTop.add(txtRemotePath, BorderLayout.CENTER);
        pnlRemoteTop.add(pnlRemoteBtns, BorderLayout.EAST);
        pnlRemote.add(pnlRemoteTop, BorderLayout.NORTH);

        modelRemote = new DefaultTableModel(new String[]{"Tên tập tin / Thư mục", "Kích thước (Bytes)", "Ngày sửa đổi"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblRemote = new JTable(modelRemote);
        tblRemote.setRowHeight(22);
        pnlRemote.add(new JScrollPane(tblRemote), BorderLayout.CENTER);
        dualPane.setRightComponent(pnlRemote);

        mainSplit.setBottomComponent(dualPane);
        add(mainSplit, BorderLayout.CENTER);

        lblStatus = new JLabel(" Trạng thái: Chưa kết nối");
        lblStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblStatus.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(203, 213, 225)),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));
        add(lblStatus, BorderLayout.SOUTH);

        ftpCore.setLogger(msg -> SwingUtilities.invokeLater(() -> {
            logArea.append(msg + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        }));

        btnLocalUpload.addActionListener(e -> uploadSelectedLocalFile());
        btnLocalUploadFolder.addActionListener(e -> uploadSelectedLocalFolder());
        btnLocalNewFolder.addActionListener(e -> createLocalFolder());
        btnLocalDel.addActionListener(e -> deleteSelectedLocalFile());
        btnLocalChoose.addActionListener(e -> chooseLocalFolder());
        btnLocalUp.addActionListener(e -> {
            if (currentLocalDir != null && currentLocalDir.getParentFile() != null) {
                loadLocalDirectory(currentLocalDir.getParentFile());
            }
        });

        btnRemoteDownload.addActionListener(e -> downloadSelectedRemoteFile());
        btnRemoteDownloadFolder.addActionListener(e -> downloadSelectedRemoteFolder());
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
        ftpCore.setOnKickedListener(() -> SwingUtilities.invokeLater(this::showKickCountdownDialog));

        ftpCore.setOnDisconnectedListener(() -> SwingUtilities.invokeLater(() -> {
            btnConnect.setEnabled(true);
            btnDisconnect.setEnabled(false);
            modelRemote.setRowCount(0);
            txtRemotePath.setText("/");
            setStatus("Đã ngắt kết nối");
        }));

        char defaultEcho = txtPass.getEchoChar();
        btnTogglePass.addActionListener(e -> {
            if (btnTogglePass.isSelected()) {
                txtPass.setEchoChar((char) 0);
            } else {
                txtPass.setEchoChar(defaultEcho);
            }
        });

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
            if (u.contains("|") || u.contains("/") || u.contains("\\") || u.contains("..") || u.matches(".*\\s+.*") || p.contains("|")) {
                JOptionPane.showMessageDialog(this, "Tên tài khoản/mật khẩu chứa ký tự không hợp lệ (không dùng |, /, \\, .. hoặc khoảng trắng ở tên)!", "Lỗi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String host = txtHost.getText().trim();
            if (host.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập địa chỉ Host!", "Lỗi", JOptionPane.ERROR_MESSAGE);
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

            new Thread(() -> {
                boolean ok = ftpCore.registerAccount(host, port, u, p);
                SwingUtilities.invokeLater(() -> {
                    if (ok) {
                        JOptionPane.showMessageDialog(this, "Đăng ký thành công tài khoản [" + u + "] trên Server!");
                        cbUser.addItem(u);
                        cbUser.setSelectedItem(u);
                        txtPass.setEnabled(true);
                        txtPass.setText(p);
                    } else {
                        String err = ftpCore.getLastError().isEmpty() ? ("Đăng ký thất bại! Tài khoản [" + u + "] đã tồn tại hoặc mất kết nối tới Server.") : ftpCore.getLastError();
                        JOptionPane.showMessageDialog(this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                        // Không thực hiện cbUser.setSelectedItem(u) khi trùng tài khoản
                    }
                });
            }).start();
        }
    }

    private void uploadSelectedLocalFile() {
        if (!ftpCore.isConnected()) {
            JOptionPane.showMessageDialog(this, "Vui lòng kết nối tới FTP Server trước!");
            return;
        }
        int row = tblLocal.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một tệp ở bảng bên trái (Local Drive) để tải lên!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String rawName = (String) modelLocal.getValueAt(row, 0);
        if (rawName.startsWith("📁 ")) {
            uploadSelectedLocalFolder();
            return;
        }
        File fileToUpload = new File(currentLocalDir, rawName);
        setStatus("Đang tải lên tệp: " + fileToUpload.getName() + "...");
        new Thread(() -> {
            boolean ok = ftpCore.uploadFile(fileToUpload, fileToUpload.getName());
            if (ok) {
                refreshRemote();
                setStatus("Đã tải lên xong: " + fileToUpload.getName());
            } else {
                setStatus("Tải lên thất bại: " + fileToUpload.getName());
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Tải lên tệp [" + fileToUpload.getName() + "] thất bại! Kiểm tra Console Log.", "Lỗi", JOptionPane.ERROR_MESSAGE));
            }
        }).start();
    }

    private void uploadSelectedLocalFolder() {
        if (!ftpCore.isConnected()) {
            JOptionPane.showMessageDialog(this, "Vui lòng kết nối tới FTP Server trước!");
            return;
        }
        int row = tblLocal.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một thư mục ở bảng bên trái (Local Drive) để tải lên!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String rawName = (String) modelLocal.getValueAt(row, 0);
        File folderToUpload = new File(currentLocalDir, rawName.replace("📁 ", ""));
        if (!folderToUpload.isDirectory()) {
            uploadSelectedLocalFile();
            return;
        }

        setStatus("Đang tải lên thư mục: " + folderToUpload.getName() + "...");
        new Thread(() -> {
            boolean ok = ftpCore.uploadFolderRecursive(folderToUpload);
            refreshRemote();
            if (ok) setStatus("Đã tải lên xong thư mục: " + folderToUpload.getName());
            else {
                setStatus("Tải lên thư mục có lỗi: " + folderToUpload.getName());
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Một số tệp trong thư mục tải lên chưa hoàn tất! Kiểm tra Console Log.", "Cảnh báo", JOptionPane.WARNING_MESSAGE));
            }
        }).start();
    }

    private void downloadSelectedRemoteFile() {
        if (!ftpCore.isConnected()) {
            JOptionPane.showMessageDialog(this, "Vui lòng kết nối tới FTP Server trước!");
            return;
        }
        int row = tblRemote.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một tệp ở bảng bên phải (Cloud Storage) để tải về!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String rawName = (String) modelRemote.getValueAt(row, 0);
        if (rawName.startsWith("📁 ")) {
            downloadSelectedRemoteFolder();
            return;
        }
        File targetLocal = new File(currentLocalDir, rawName);
        setStatus("Đang tải về tệp: " + rawName + "...");
        new Thread(() -> {
            boolean ok = ftpCore.downloadFile(rawName, targetLocal);
            if (ok) {
                SwingUtilities.invokeLater(() -> loadLocalDirectory(currentLocalDir));
                setStatus("Đã tải về xong: " + rawName);
            } else {
                setStatus("Tải về thất bại: " + rawName);
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Tải về tệp [" + rawName + "] thất bại! Kiểm tra Console Log.", "Lỗi", JOptionPane.ERROR_MESSAGE));
            }
        }).start();
    }

    private void downloadSelectedRemoteFolder() {
        if (!ftpCore.isConnected()) {
            JOptionPane.showMessageDialog(this, "Vui lòng kết nối tới FTP Server trước!");
            return;
        }
        int row = tblRemote.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một thư mục ở bảng bên phải (Cloud Storage) để tải về!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String rawName = (String) modelRemote.getValueAt(row, 0);
        if (!rawName.startsWith("📁 ")) {
            downloadSelectedRemoteFile();
            return;
        }
        String folderName = rawName.replace("📁 ", "");
        setStatus("Đang tải về thư mục: " + folderName + "...");
        new Thread(() -> {
            boolean ok = ftpCore.downloadFolderRecursive(folderName, currentLocalDir);
            SwingUtilities.invokeLater(() -> loadLocalDirectory(currentLocalDir));
            if (ok) setStatus("Đã tải về xong thư mục: " + folderName);
            else {
                setStatus("Tải về thư mục có lỗi: " + folderName);
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Một số tệp trong thư mục tải về chưa hoàn tất! Kiểm tra Console Log.", "Cảnh báo", JOptionPane.WARNING_MESSAGE));
            }
        }).start();
    }

    private void deleteSelectedLocalFile() {
        int row = tblLocal.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn tệp hoặc thư mục cần xóa ở bảng bên trái (Local Drive)!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String rawName = (String) modelLocal.getValueAt(row, 0);
        File target = new File(currentLocalDir, rawName.replace("📁 ", ""));
        int confirm = JOptionPane.showConfirmDialog(this, "Xác nhận xóa: " + target.getName() + "?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            deleteLocalRecursive(target);
            loadLocalDirectory(currentLocalDir);
        }
    }

    private void deleteLocalRecursive(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File c : children) deleteLocalRecursive(c);
            }
        }
        file.delete();
    }

    private void deleteSelectedRemoteFile() {
        if (!ftpCore.isConnected()) {
            JOptionPane.showMessageDialog(this, "Vui lòng kết nối tới FTP Server trước!");
            return;
        }
        int row = tblRemote.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn tệp cần xóa ở bảng bên phải (Cloud Storage)!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String rawName = (String) modelRemote.getValueAt(row, 0);
        if (rawName.startsWith("📁 ")) {
            JOptionPane.showMessageDialog(this, "Tính năng xóa thư mục máy chủ đang được bảo vệ an toàn.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Bạn có chắc muốn xóa file: " + rawName + " trên Server?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            new Thread(() -> {
                boolean ok = ftpCore.deleteFile(rawName);
                if (ok) refreshRemote();
                else SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Không thể xóa tệp [" + rawName + "] trên Server!", "Lỗi", JOptionPane.ERROR_MESSAGE));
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
        if (!ftpCore.isConnected()) {
            JOptionPane.showMessageDialog(this, "Vui lòng kết nối tới FTP Server trước!");
            return;
        }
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
        if (host.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập địa chỉ Host!", "Lỗi", JOptionPane.ERROR_MESSAGE);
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
        Object userObj = cbUser.getSelectedItem();
        String user = userObj != null ? userObj.toString().trim() : "anonymous";
        String pass = new String(txtPass.getPassword());

        btnConnect.setEnabled(false);
        new Thread(() -> {
            boolean success = ftpCore.connect(host, port, user, pass);
            SwingUtilities.invokeLater(() -> {
                if (success) {
                    btnDisconnect.setEnabled(true);
                    setStatus("Đã kết nối tới " + host + ":" + port + " | Tài khoản: " + user);

                    if (!"anonymous".equalsIgnoreCase(user)) {
                        File userLocalFolder = new File("./ftp_storage_client/users/" + user.toLowerCase());
                        if (!userLocalFolder.exists()) userLocalFolder.mkdirs();
                        loadLocalDirectory(userLocalFolder);
                    } else {
                        File publicLocalFolder = new File("./ftp_storage_client/public");
                        if (!publicLocalFolder.exists()) publicLocalFolder.mkdirs();
                        loadLocalDirectory(publicLocalFolder);
                    }

                    refreshRemote();
                } else {
                    btnConnect.setEnabled(true);
                    String err = ftpCore.getLastError().isEmpty() ? "Không thể kết nối hoặc sai thông tin đăng nhập!" : ftpCore.getLastError();
                    JOptionPane.showMessageDialog(this, err, "Lỗi kết nối", JOptionPane.ERROR_MESSAGE);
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
                setStatus("Đã ngắt kết nối");
            });
        }).start();
    }

    private void loadLocalDirectory(File dir) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;
        currentLocalDir = dir;
        txtLocalPath.setText(dir.getAbsolutePath());
        modelLocal.setRowCount(0);

        File[] files = dir.listFiles();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        if (files != null) {
            java.util.Arrays.sort(files, (a, b) -> {
                if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                return a.getName().compareToIgnoreCase(b.getName());
            });
            for (File f : files) {
                String prefix = f.isDirectory() ? "📁 " : "";
                String size = f.isDirectory() ? "--" : String.valueOf(f.length());
                String date = sdf.format(new Date(f.lastModified()));
                modelLocal.addRow(new Object[]{prefix + f.getName(), size, date});
            }
        }
    }

    private void setStatus(String text) {
        if (lblStatus != null) {
            SwingUtilities.invokeLater(() -> lblStatus.setText(" Trạng thái: " + text));
        }
    }

    private void refreshRemote() {
        try {
            String currentPath = ftpCore.printWorkingDirectory();
            List<RemoteFileItem> remoteFiles = ftpCore.listFiles();
            remoteFiles.sort((a, b) -> {
                if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                return a.getName().compareToIgnoreCase(b.getName());
            });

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
            SwingUtilities.invokeLater(() -> {
                logArea.append("[!] Khong the tai danh sach tep: " + e.getMessage() + "\n");
                logArea.setCaretPosition(logArea.getDocument().getLength());
            });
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

        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                countdownTimer.stop();
            }
        });

        countdownTimer.start();
        dialog.setVisible(true);
    }

    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale.enabled", "false");
        System.setProperty("sun.java2d.d3d", "false");
        System.setProperty("sun.java2d.noddraw", "true");

        SwingUtilities.invokeLater(() -> new FileZillaClientGUI().setVisible(true));
    }
}