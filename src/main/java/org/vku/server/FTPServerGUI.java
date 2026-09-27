package org.vku.server;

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
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

public class FTPServerGUI extends JFrame {
    private JComboBox<String> cbIpList;
    private JTextField txtFtpPort, txtWebPort, txtStorageDir;
    private JButton btnChooseDir, btnStart, btnStop, btnOpenWeb, btnKick;
    private JTextArea txtLogs;
    private JTable tblSessions;
    private DefaultTableModel modelSessions;

    private FTPServer ftpServer;
    private WebServer webServer;
    private boolean isRunning = false;

    public FTPServerGUI() {
        super("FTP Central Server Manager & Controller - VKU");
        applyTheme();
        initComponents();
        setupEvents();
        setupSessionListener();
        setSize(1100, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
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
        topContainer.setBorder(BorderFactory.createTitledBorder("Cau hinh Thong so Mang & Cong Lang Nghe"));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        List<String> ips = getAllLocalIPv4();
        cbIpList = new JComboBox<>(ips.toArray(new String[0]));
        cbIpList.setPreferredSize(new Dimension(380, 26));

        txtFtpPort = new JTextField(String.valueOf(ServerConfig.CONTROL_PORT), 5);
        txtWebPort = new JTextField(String.valueOf(ServerConfig.WEB_PORT), 5);

        btnStart = new JButton("[>] Khoi Dong Server");
        btnStart.setFont(new Font("Segoe UI", Font.BOLD, 12));

        btnStop = new JButton("[X] Dung Server");
        btnStop.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnStop.setEnabled(false);

        btnOpenWeb = new JButton("[Web] Mo Web Monitor");

        row1.add(new JLabel("IP Card mang:")); row1.add(cbIpList);
        row1.add(new JLabel("Cong FTP:")); row1.add(txtFtpPort);
        row1.add(new JLabel("Cong Web:")); row1.add(txtWebPort);
        row1.add(btnStart);
        row1.add(btnStop);
        row1.add(btnOpenWeb);
        topContainer.add(row1);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        txtStorageDir = new JTextField(new File(ServerConfig.ROOT_DIRECTORY).getAbsolutePath(), 50);
        btnChooseDir = new JButton("Doi thu muc");
        row2.add(new JLabel("Kho Server:"));
        row2.add(txtStorageDir);
        row2.add(btnChooseDir);
        topContainer.add(row2);

        add(topContainer, BorderLayout.NORTH);

        // 2. KHU VỰC TRUNG TÂM
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.48);

        txtLogs = new JTextArea();
        txtLogs.setEditable(false);
        txtLogs.setBackground(new Color(15, 23, 42));
        txtLogs.setForeground(new Color(56, 189, 248));
        txtLogs.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtLogs.setLineWrap(true);
        txtLogs.setWrapStyleWord(true);
        JScrollPane logScroll = new JScrollPane(txtLogs);
        logScroll.setBorder(BorderFactory.createTitledBorder("Nhat Ky Thoi Gian Thuc (Ket Noi / Roi / Thao Tac)"));
        splitPane.setLeftComponent(logScroll);

        JPanel pnlRight = new JPanel(new BorderLayout(4, 4));
        pnlRight.setBorder(BorderFactory.createTitledBorder("Giam Sat Nguoi Dung Dang Hoat Dong (Active Sessions)"));

        modelSessions = new DefaultTableModel(new String[]{"Ma Phien", "Tai Khoan", "IP / Port", "Gio Vao", "Hanh Dong"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblSessions = new JTable(modelSessions);
        tblSessions.setRowHeight(24);
        pnlRight.add(new JScrollPane(tblSessions), BorderLayout.CENTER);

        JPanel pnlKickBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        btnKick = new JButton("[!] Kick (Ngat ket noi)");
        btnKick.setFont(new Font("Segoe UI", Font.BOLD, 12));
        pnlKickBar.add(btnKick);
        pnlRight.add(pnlKickBar, BorderLayout.SOUTH);

        splitPane.setRightComponent(pnlRight);
        add(splitPane, BorderLayout.CENTER);
    }

    private void setupEvents() {
        btnStart.addActionListener(e -> startServerAction());
        btnStop.addActionListener(e -> stopServerAction());

        btnChooseDir.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(txtStorageDir.getText().trim());
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                txtStorageDir.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });

        btnOpenWeb.addActionListener(e -> {
            try {
                int webPort = Integer.parseInt(txtWebPort.getText().trim());
                Desktop.getDesktop().browse(new java.net.URI("http://localhost:" + webPort));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Khong the mo trinh duyet: " + ex.getMessage());
            }
        });

        btnKick.addActionListener(e -> {
            int row = tblSessions.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Vui long chon mot nguoi dung de Kick!", "Thong bao", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String sessionId = (String) modelSessions.getValueAt(row, 0);
            String username = (String) modelSessions.getValueAt(row, 1);
            int confirm = JOptionPane.showConfirmDialog(this, "Chac chan muon ngat ket noi tai khoan [" + username + "]?", "Xac nhan Kick", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                SessionManager.kickSession(sessionId);
                log("[ADMIN] Da Kick tai khoan: " + username + " (ID: " + sessionId + ")");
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

    private void startServerAction() {
        int ftpPort;
        int webPort;
        try {
            ftpPort = Integer.parseInt(txtFtpPort.getText().trim());
            webPort = Integer.parseInt(txtWebPort.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "So cong khong hop le!", "Loi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String storagePath = txtStorageDir.getText().trim();
        if (storagePath.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui long chon thu muc luu tru!");
            return;
        }

        ServerConfig.updateConfig(ftpPort, webPort, storagePath);

        ftpServer = new FTPServer(ftpPort);
        ftpServer.setLogger(this::log);
        ftpServer.start();

        webServer = new WebServer(webPort);
        new Thread(() -> webServer.start()).start();

        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new java.net.URI("http://localhost:" + webPort));
            }
        } catch (Exception ignored) {}

        isRunning = true;
        btnStart.setEnabled(false);
        btnStop.setEnabled(true);
        cbIpList.setEnabled(false);
        txtFtpPort.setEnabled(false);
        txtWebPort.setEnabled(false);
        txtStorageDir.setEnabled(false);
        btnChooseDir.setEnabled(false);

        log("[*] He thong may chu san sang tiep nhan ket noi.");
    }

    private void stopServerAction() {
        if (ftpServer != null) ftpServer.stop();
        if (webServer != null) webServer.stop();

        isRunning = false;
        btnStart.setEnabled(true);
        btnStop.setEnabled(false);
        cbIpList.setEnabled(true);
        txtFtpPort.setEnabled(true);
        txtWebPort.setEnabled(true);
        txtStorageDir.setEnabled(true);
        btnChooseDir.setEnabled(true);

        log("[*] Toan bo dich vu Server da dung lai.");
    }

    public void log(String msg) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        SwingUtilities.invokeLater(() -> {
            txtLogs.append("[" + time + "] " + msg + "\n");
            txtLogs.setCaretPosition(txtLogs.getDocument().getLength());
        });
    }

    private List<String> getAllLocalIPv4() {
        List<String> list = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        list.add(addr.getHostAddress() + " (" + iface.getDisplayName() + ")");
                    }
                }
            }
        } catch (SocketException ignored) {}
        if (list.isEmpty()) list.add("127.0.0.1 (Localhost)");
        return list;
    }

    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale.enabled", "false");
        System.setProperty("sun.java2d.d3d", "false");
        System.setProperty("sun.java2d.noddraw", "true");

        SwingUtilities.invokeLater(() -> new FTPServerGUI().setVisible(true));
    }
}