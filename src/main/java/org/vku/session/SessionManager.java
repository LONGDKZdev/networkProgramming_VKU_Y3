package org.vku.session;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    public static class SessionInfo {
        private final String sessionId;
        private final Socket socket;
        private String username;
        private final String remoteAddress;
        private final String loginTime;
        private String currentAction = "Đang xác thực...";
        private boolean isOnline = true;
        private volatile boolean isKicking = false;

        public SessionInfo(String sessionId, Socket socket) {
            this.sessionId = sessionId;
            this.socket = socket;
            this.remoteAddress = socket.getRemoteSocketAddress().toString().replace("/", "");
            this.loginTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        }

        public String getSessionId() { return sessionId; }
        public String getUsername() { return username != null ? username : "Chưa đăng nhập"; }
        public void setUsername(String username) { this.username = username; }
        public String getRemoteAddress() { return remoteAddress; }
        public String getLoginTime() { return loginTime; }
        public String getCurrentAction() { return currentAction; }
        public void setCurrentAction(String action) { this.currentAction = action; }
        public boolean isOnline() { return isOnline; }
        public void setOnline(boolean online) { isOnline = online; }

        public void forceClose() {
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException ignored) {}
            this.isOnline = false;
        }

        /**
         * Gửi cảnh báo 421 tới Client, đếm ngược 5 giây trên Server rồi ngắt hẳn Socket
         */
        public void kickWithWarning() {
            if (isKicking) return;
            isKicking = true;
            this.currentAction = "Bị Kick (Chờ ngắt 5s...)";
            notifyChange();

            new Thread(() -> {
                try {
                    if (socket != null && !socket.isClosed()) {
                        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                        // Mã phản hồi chuẩn FTP 421: Service not available, closing control connection
                        writer.write("421 You have been kicked by administrator. Connection will close in 5 seconds.\r\n");
                        writer.flush();
                    }
                    // Chờ đúng 5 giây
                    Thread.sleep(5000);
                } catch (Exception ignored) {
                } finally {
                    forceClose();
                    this.currentAction = "Đã bị ngắt";
                    removeSession(sessionId);
                    notifyChange();
                }
            }).start();
        }
    }

    private static final ConcurrentHashMap<String, SessionInfo> activeSessions = new ConcurrentHashMap<>();
    private static Runnable onSessionsChanged;

    public static void setListener(Runnable listener) {
        onSessionsChanged = listener;
    }

    private static void notifyChange() {
        if (onSessionsChanged != null) {
            onSessionsChanged.run();
        }
    }

    public static SessionInfo registerSession(String sessionId, Socket socket) {
        SessionInfo info = new SessionInfo(sessionId, socket);
        activeSessions.put(sessionId, info);
        notifyChange();
        return info;
    }

    public static void removeSession(String sessionId) {
        activeSessions.remove(sessionId);
        notifyChange();
    }

    public static void updateAction(String sessionId, String action) {
        SessionInfo info = activeSessions.get(sessionId);
        if (info != null && !info.isKicking) {
            info.setCurrentAction(action);
            notifyChange();
        }
    }

    public static void updateUsername(String sessionId, String username) {
        SessionInfo info = activeSessions.get(sessionId);
        if (info != null) {
            info.setUsername(username);
            info.setCurrentAction("Chờ lệnh (Idle)");
            notifyChange();
        }
    }

    public static List<SessionInfo> getAllSessions() {
        return new ArrayList<>(activeSessions.values());
    }

    public static void kickSession(String sessionId) {
        SessionInfo info = activeSessions.get(sessionId);
        if (info != null) {
            info.kickWithWarning();
        }
    }

    public static void closeAllSessions() {
        for (SessionInfo info : new ArrayList<>(activeSessions.values())) {
            info.forceClose();
        }
        activeSessions.clear();
        notifyChange();
    }
}