package org.vku.server;

import org.vku.auth.UserManager;
import org.vku.config.ServerConfig;
import org.vku.session.SessionManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.text.SimpleDateFormat;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.Enumeration;
import java.util.List;

public class FTPServerGUI extends JFrame {
    private JComboBox<String> cbIpList;
    private JTextField txtFtpPort, txtStorageDir;
    private JButton btnChooseDir, btnStart, btnStop, btnKick, btnAddUser;
    private JTextArea txtLogs;
    private JTable tblSessions, tblUsers;
    private DefaultTableModel modelSessions, modelUsers;

    // Thành phần quản trị File trực tiếp trên Server (Thay thế Web cũ)
    private JTextField txtServerCurrentPath;
    private JTable tblServerStorage;
    private DefaultTableModel modelServerStorage;
    private File currentServerDir;

    private FTPServer ftpServer;
    private boolean isRunning = false;

    public FTPServerGUI() {
        super("FTP Central Cloud Server Manager (Java Swing Pure) - VKU");
        applyTheme();
        initComponents();
        setupEvents();
        setupSessionListener();
        UserManager.setOnUsersChangedListener(() -> SwingUtilities.invokeLater(() -> {
            loadUsersTable();
            refreshServerStorageView(currentServerDir);
        }));
        loadUsersTable();
        refreshServerStorageView(ServerConfig.getRootDirectory());
        setSize(1220, 720);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                if (isRunning && ftpServer != null) {
                    ftpServer.stop();
                }
            }
        });
    }

    private void applyTheme() {
        try {
            UIManager.setLookAndFeel("com.jtattoo.plaf.aluminium.AluminiumLookAndFeel");
        } catch (Exception ignored) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored2) {}
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout(5, 5));

        // 1. THANH CẤU HÌNH (NORTH)
        JPanel topContainer = new JPanel(new GridLayout(2, 1, 4, 4));
        topContainer.setBorder(BorderFactory.createTitledBorder("Cấu hình Thông số Mạng & Kho Lưu trữ Server"));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        List<String> ips = getAllLocalIPv4();
        cbIpList = new JComboBox<>(ips.toArray(new String[0]));
        cbIpList.setPreferredSize(new Dimension(380, 26));

        txtFtpPort = new JTextField(String.valueOf(ServerConfig.CONTROL_PORT), 6);

        btnStart = new JButton("[>] Khởi Động Server");
        btnStart.setFont(new Font("Segoe UI", Font.BOLD, 12));

        btnStop = new JButton("[X] Dừng Server");
        btnStop.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnStop.setEnabled(false);

        btnAddUser = new JButton("➕ Tạo Tài Khoản Mới");

        row1.add(new JLabel("IP Card mạng:")); row1.add(cbIpList);
        row1.add(new JLabel("Cổng FTP:")); row1.add(txtFtpPort);
        row1.add(btnStart);
        row1.add(btnStop);
        row1.add(btnAddUser);
        topContainer.add(row1);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        txtStorageDir = new JTextField(new File(ServerConfig.ROOT_DIRECTORY).getAbsolutePath(), 55);
        btnChooseDir = new JButton("Đổi thư mục kho");
        row2.add(new JLabel("Kho máy chủ:"));
        row2.add(txtStorageDir);
        row2.add(btnChooseDir);
        topContainer.add(row2);

        add(topContainer, BorderLayout.NORTH);

        // 2. KHU VỰC TRUNG TÂM (SPLIT 2 BÊN)
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.40);

        // Bên trái: Log thời gian thực
        txtLogs = new JTextArea();
        txtLogs.setEditable(false);
        txtLogs.setBackground(new Color(15, 23, 42));
        txtLogs.setForeground(new Color(56, 189, 248));
        txtLogs.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtLogs.setLineWrap(true);
        txtLogs.setWrapStyleWord(true);
        JScrollPane logScroll = new JScrollPane(txtLogs);
        logScroll.setBorder(BorderFactory.createTitledBorder("Nhật Ký Mạng (Thời gian thực)"));
        splitPane.setLeftComponent(logScroll);

        // Bên phải: TabbedPane quản lý
        JTabbedPane rightTabbed = new JTabbedPane();

        // TAB 1: Giám sát phiên hoạt động
        JPanel pnlSessions = new JPanel(new BorderLayout(4, 4));
        modelSessions = new DefaultTableModel(new String[]{"Mã Phiên", "Tài Khoản", "IP / Port", "Giờ Vào", "Hành Động"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblSessions = new JTable(modelSessions);
        tblSessions.setRowHeight(24);
        pnlSessions.add(new JScrollPane(tblSessions), BorderLayout.CENTER);

        JPanel pnlKickBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        btnKick = new JButton("[!] Kick Tài Khoản");
        btnKick.setFont(new Font("Segoe UI", Font.BOLD, 12));
        pnlKickBar.add(btnKick);
        pnlSessions.add(pnlKickBar, BorderLayout.SOUTH);
        rightTabbed.addTab("Người Dùng Online", pnlSessions);

        // TAB 2: Quản lý danh sách người dùng
        JPanel pnlUsers = new JPanel(new BorderLayout(4, 4));
        modelUsers = new DefaultTableModel(new String[]{"Tên Tài Khoản", "Thư Mục Kho Riêng Biệt"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblUsers = new JTable(modelUsers);
        tblUsers.setRowHeight(24);
        pnlUsers.add(new JScrollPane(tblUsers), BorderLayout.CENTER);
        rightTabbed.addTab("Danh Sách Tài Khoản", pnlUsers);

        // TAB 3: THAY THẾ WEB DASHBOARD - Quản trị file trực tiếp trên Server
        JPanel pnlStorageAdmin = new JPanel(new BorderLayout(4, 4));
        JPanel pnlStorageTop = new JPanel(new BorderLayout(4, 4));
        txtServerCurrentPath = new JTextField();
        txtServerCurrentPath.setEditable(false);

        JPanel pnlStorageBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        JButton btnServerNewFolder = new JButton("📁 Tạo Thư Mục");
        JButton btnServerNewFile   = new JButton("📄 Tạo Tệp Mới");
        JButton btnServerDelete    = new JButton("🗑 Xóa");
        JButton btnServerRefresh   = new JButton("🔄 Làm mới");
        JButton btnServerUp        = new JButton("⬆ Lên cấp");

        pnlStorageBtns.add(btnServerNewFolder);
        pnlStorageBtns.add(btnServerNewFile);
        pnlStorageBtns.add(btnServerDelete);
        pnlStorageBtns.add(btnServerRefresh);
        pnlStorageBtns.add(btnServerUp);

        pnlStorageTop.add(txtServerCurrentPath, BorderLayout.CENTER);
        pnlStorageTop.add(pnlStorageBtns, BorderLayout.EAST);
        pnlStorageAdmin.add(pnlStorageTop, BorderLayout.NORTH);

        modelServerStorage = new DefaultTableModel(new String[]{"Tên tập tin / Thư mục", "Kích thước (Bytes)", "Ngày sửa đổi"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblServerStorage = new JTable(modelServerStorage);
        tblServerStorage.setRowHeight(22);
        pnlStorageAdmin.add(new JScrollPane(tblServerStorage), BorderLayout.CENTER);

        rightTabbed.addTab("Quản Trị Kho Dữ Liệu Server", pnlStorageAdmin);

        splitPane.setRightComponent(rightTabbed);
        add(splitPane, BorderLayout.CENTER);

        // SỰ KIỆN DUYỆT FILE TRÊN SERVER
        tblServerStorage.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && tblServerStorage.getSelectedRow() != -1) {
                    String name = (String) modelServerStorage.getValueAt(tblServerStorage.getSelectedRow(), 0);
                    File selected = new File(currentServerDir, name.replace("📁 ", ""));
                    if (selected.isDirectory()) {
                        refreshServerStorageView(selected);
                    }
                }
            }
        });

        btnServerUp.addActionListener(e -> {
            if (currentServerDir != null && currentServerDir.getParentFile() != null) {
                refreshServerStorageView(currentServerDir.getParentFile());
            }
        });

        btnServerRefresh.addActionListener(e -> refreshServerStorageView(currentServerDir));

        btnServerNewFolder.addActionListener(e -> {
            String folderName = JOptionPane.showInputDialog(this, "Nhập tên thư mục mới trên Server:");
            if (folderName != null && !folderName.trim().isEmpty()) {
                new File(currentServerDir, folderName.trim()).mkdirs();
                refreshServerStorageView(currentServerDir);
            }
        });

        btnServerNewFile.addActionListener(e -> {
            String fileName = JOptionPane.showInputDialog(this, "Nhập tên tệp tin mới (ví dụ: data.txt):");
            if (fileName != null && !fileName.trim().isEmpty()) {
                try {
                    new File(currentServerDir, fileName.trim()).createNewFile();
                    refreshServerStorageView(currentServerDir);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Lỗi tạo file: " + ex.getMessage());
                }
            }
        });

        btnServerDelete.addActionListener(e -> {
            int row = tblServerStorage.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn tệp hoặc thư mục cần xóa!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String rawName = (String) modelServerStorage.getValueAt(row, 0);
            File target = new File(currentServerDir, rawName.replace("📁 ", ""));
            int cf = JOptionPane.showConfirmDialog(this, "Xóa vĩnh viễn trên Server: " + target.getName() + "?", "Xác nhận xóa", JOptionPane.YES_NO_OPTION);
            if (cf == JOptionPane.YES_OPTION) {
                deleteRecursive(target);
                refreshServerStorageView(currentServerDir);
            }
        });
    }

    private void deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] subs = f.listFiles();
            if (subs != null) {
                for (File sub : subs) deleteRecursive(sub);
            }
        }
        f.delete();
    }

    private void refreshServerStorageView(File dir) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;
        currentServerDir = dir;
        txtServerCurrentPath.setText(dir.getAbsolutePath());
        modelServerStorage.setRowCount(0);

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
                modelServerStorage.addRow(new Object[]{prefix + f.getName(), size, date});
            }
        }
    }

    private void setupEvents() {
        btnStart.addActionListener(e -> startServerAction());
        btnStop.addActionListener(e -> stopServerAction());

        btnChooseDir.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(txtStorageDir.getText().trim());
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                String newPath = chooser.getSelectedFile().getAbsolutePath();
                txtStorageDir.setText(newPath);
                int port = ServerConfig.CONTROL_PORT;
                try {
                    port = Integer.parseInt(txtFtpPort.getText().trim());
                } catch (NumberFormatException ignored) {}
                ServerConfig.updateConfig(port, newPath);
                UserManager.loadFromTxt();
                UserManager.saveToTxt();
                loadUsersTable();
                refreshServerStorageView(chooser.getSelectedFile());
            }
        });

        btnAddUser.addActionListener(e -> {
            JTextField regUser = new JTextField();
            JPasswordField regPass = new JPasswordField();
            Object[] message = {
                    "Tên tài khoản mới:", regUser,
                    "Mật khẩu:", regPass
            };
            int option = JOptionPane.showConfirmDialog(this, message, "Tạo Tài Khoản Mới & Cấp Thư Mục Riêng", JOptionPane.OK_CANCEL_OPTION);
            if (option == JOptionPane.OK_OPTION) {
                String u = regUser.getText().trim();
                String p = new String(regPass.getPassword()).trim();
                if (u.isEmpty() || p.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ tên tài khoản và mật khẩu!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (u.contains("|") || u.contains("/") || u.contains("\\") || u.contains("..") || u.matches(".*\\s+.*") || p.contains("|")) {
                    JOptionPane.showMessageDialog(this, "Tên tài khoản/mật khẩu chứa ký tự không hợp lệ (không dùng |, /, \\, .. hoặc khoảng trắng ở tên)!", "Lỗi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (UserManager.registerUser(u, p)) {
                    JOptionPane.showMessageDialog(this, "Đã tạo tài khoản và kho lưu trữ riêng cho: " + u);
                    loadUsersTable();
                } else {
                    JOptionPane.showMessageDialog(this, "Tài khoản đã tồn tại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        btnKick.addActionListener(e -> {
            int row = tblSessions.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn một người dùng để Kick!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String sessionId = (String) modelSessions.getValueAt(row, 0);
            String username = (String) modelSessions.getValueAt(row, 1);
            int confirm = JOptionPane.showConfirmDialog(this, "Chắc chắn muốn ngắt kết nối tài khoản [" + username + "]?", "Xác nhận Kick", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                SessionManager.kickSession(sessionId);
                log("[ADMIN] Đã Kick tài khoản: " + username + " (ID: " + sessionId + ")");
            }
        });
    }

    private void setupSessionListener() {
        SessionManager.setListener(() -> SwingUtilities.invokeLater(this::refreshSessionsTable));
    }

    private void refreshSessionsTable() {
        modelSessions.setRowCount(0);
        for (SessionManager.SessionInfo s : SessionManager.getAllSessions()) {
            modelSessions.addRow(new Object[]{
                    s.getSessionId(),
                    s.getUsername(),
                    s.getRemoteAddress(),
                    s.getLoginTime(),
                    s.getCurrentAction()
            });
        }
    }

    private void loadUsersTable() {
        modelUsers.setRowCount(0);
        for (String u : UserManager.getAllUsernames()) {
            org.vku.auth.User user = UserManager.getUser(u);
            if (user != null) {
                modelUsers.addRow(new Object[]{user.getUsername(), user.getRootDirectory()});
            }
        }
    }

    private void startServerAction() {
        int ftpPort;
        try {
            ftpPort = Integer.parseInt(txtFtpPort.getText().trim());
            if (ftpPort < 1 || ftpPort > 65535) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Số cổng phải nằm trong khoảng 1 - 65535!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String storagePath = txtStorageDir.getText().trim();
        if (storagePath.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn thư mục lưu trữ!");
            return;
        }

        ServerConfig.updateConfig(ftpPort, storagePath);

        ftpServer = new FTPServer(ftpPort);
        ftpServer.setLogger(this::log);
        if (!ftpServer.startAndWait()) {
            JOptionPane.showMessageDialog(this,
                    "Không thể khởi động FTP Server trên cổng " + ftpPort + "!\nChi tiết: "
                            + (ftpServer.getStartError() != null ? ftpServer.getStartError() : "Cổng đang được sử dụng."),
                    "Lỗi khởi động Server", JOptionPane.ERROR_MESSAGE);
            ftpServer = null;
            return;
        }

        isRunning = true;
        btnStart.setEnabled(false);
        btnStop.setEnabled(true);
        cbIpList.setEnabled(false);
        txtFtpPort.setEnabled(false);
        txtStorageDir.setEnabled(false);
        btnChooseDir.setEnabled(false);

        String selectedIpItem = cbIpList.getSelectedItem() != null ? cbIpList.getSelectedItem().toString() : "127.0.0.1";
        String displayIp = selectedIpItem.split("\\s+")[0];
        log("[*] FTP Server đã sẵn sàng phục vụ các Client qua chuẩn TCP Socket.");
        log("[*] Máy khác cùng mạng LAN kết nối tới Host: " + displayIp + " | Port: " + ftpPort + " (PASV ports: 50000-50100)");
    }

    private void stopServerAction() {
        if (ftpServer != null) ftpServer.stop();

        isRunning = false;
        btnStart.setEnabled(true);
        btnStop.setEnabled(false);
        cbIpList.setEnabled(true);
        txtFtpPort.setEnabled(true);
        txtStorageDir.setEnabled(true);
        btnChooseDir.setEnabled(true);

        log("[*] Máy chủ FTP đã dừng hoạt động.");
    }

    public void log(String msg) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        SwingUtilities.invokeLater(() -> {
            txtLogs.append("[" + time + "] " + msg + "\n");
            txtLogs.setCaretPosition(txtLogs.getDocument().getLength());
            if (msg.contains("[UPLOAD]") || msg.contains("[DELETE]") || msg.contains("MKD")) {
                refreshServerStorageView(currentServerDir);
            }
        });
    }

    private List<String> getAllLocalIPv4() {
        List<String> preferred = new ArrayList<>();
        List<String> others = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;
                String dname = iface.getDisplayName() != null ? iface.getDisplayName().toLowerCase() : "";
                boolean isVirtual = dname.contains("vmware") || dname.contains("virtualbox")
                        || dname.contains("hyper-v") || dname.contains("vethernet")
                        || dname.contains("wsl") || dname.contains("loopback");
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String entry = addr.getHostAddress() + " (" + iface.getDisplayName() + ")";
                        if (!isVirtual) preferred.add(entry);
                        else others.add(entry);
                    }
                }
            }
        } catch (SocketException ignored) {}
        preferred.addAll(others);
        if (preferred.isEmpty()) preferred.add("127.0.0.1 (Localhost)");
        return preferred;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new FTPServerGUI().setVisible(true));
    }
}