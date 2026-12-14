package org.vku.auth;

import org.vku.config.ServerConfig;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class UserManager {
    private static final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();
    private static Runnable onUsersChanged;

    static {
        loadFromTxt();
    }

    public static void setOnUsersChangedListener(Runnable listener) {
        onUsersChanged = listener;
    }

    private static void notifyUsersChanged() {
        if (onUsersChanged != null) {
            onUsersChanged.run();
        }
    }

    private static void initDefaultUsers() {
        File baseDir = ServerConfig.getRootDirectory();
        users.put("admin", new User("admin", "123456", getCanonicalOrAbs(baseDir)));

        File publicDir = new File(baseDir, "public");
        if (!publicDir.exists()) publicDir.mkdirs();
        users.put("anonymous", new User("anonymous", "", getCanonicalOrAbs(publicDir)));

        createDefaultUser("long", "123456");
        createDefaultUser("loc", "123456");
        createDefaultUser("user1", "123456");
        seedSampleFileIfEmpty(publicDir, "welcome_ftp.txt",
                "Chao mung den voi VKU FTP Server (RFC 959)!\r\nDay la tep mau duoc tao tu dong trong kho public.\r\n");
        saveToTxt();
    }

    private static void seedSampleFileIfEmpty(File dir, String fileName, String content) {
        File[] existing = dir.listFiles();
        if (existing == null || existing.length == 0) {
            File sample = new File(dir, fileName);
            try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(sample), StandardCharsets.UTF_8))) {
                bw.write(content);
            } catch (IOException ignored) {}
        }
    }

    private static void createDefaultUser(String username, String password) {
        File userDir = new File(new File(ServerConfig.getRootDirectory(), "users"), username);
        if (!userDir.exists()) userDir.mkdirs();
        users.put(username, new User(username, password, getCanonicalOrAbs(userDir)));
    }

    private static String getCanonicalOrAbs(File file) {
        try {
            return file.getCanonicalPath();
        } catch (IOException e) {
            return file.getAbsolutePath();
        }
    }

    private static File getDbFile() {
        return new File(ServerConfig.getRootDirectory(), "users.txt");
    }

    private static File resolveUserDirectory(String username, String storedPath) {
        File baseDir = ServerConfig.getRootDirectory();
        if (storedPath == null || storedPath.isEmpty()) {
            return defaultDirForUser(baseDir, username);
        }

        File candidate = new File(storedPath);
        if (!candidate.isAbsolute()) {
            candidate = new File(baseDir, storedPath);
            return candidate;
        }

        // Nếu file users.txt cũ lưu đường dẫn tuyệt đối của thư mục/máy cũ, tự động ánh xạ về kho hiện tại
        try {
            String baseCanonical = baseDir.getCanonicalPath();
            String candCanonical = candidate.getCanonicalPath();
            if (candCanonical.equals(baseCanonical) || candCanonical.startsWith(baseCanonical + File.separator)) {
                return candidate;
            }
        } catch (IOException ignored) {}

        return defaultDirForUser(baseDir, username);
    }

    private static File defaultDirForUser(File baseDir, String username) {
        if ("admin".equalsIgnoreCase(username)) {
            return baseDir;
        }
        if ("anonymous".equalsIgnoreCase(username)) {
            return new File(baseDir, "public");
        }
        return new File(new File(baseDir, "users"), username.toLowerCase());
    }

    private static String toRelativeStoragePath(File userDir) {
        File baseDir = ServerConfig.getRootDirectory();
        try {
            Path basePath = baseDir.getCanonicalFile().toPath();
            Path targetPath = userDir.getCanonicalFile().toPath();
            if (targetPath.equals(basePath)) {
                return ".";
            }
            if (targetPath.startsWith(basePath)) {
                return basePath.relativize(targetPath).toString().replace('\\', '/');
            }
        } catch (IOException ignored) {}
        return userDir.getAbsolutePath();
    }

    public static synchronized boolean registerUser(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null) return false;
        String cleanUser = username.trim().toLowerCase();
        if (cleanUser.contains("|") || cleanUser.contains("/") || cleanUser.contains("\\")
                || cleanUser.contains("..") || cleanUser.matches(".*\\s+.*") || password.contains("|")) {
            return false;
        }
        if (users.containsKey(cleanUser)) return false;

        File userDir = new File(new File(ServerConfig.getRootDirectory(), "users"), cleanUser);
        if (!userDir.exists()) {
            userDir.mkdirs();
        }

        users.put(cleanUser, new User(cleanUser, password, getCanonicalOrAbs(userDir)));
        saveToTxt();
        notifyUsersChanged();
        System.out.println("[UserManager] Da luu tai khoan vao users.txt: " + cleanUser);
        return true;
    }

    public static synchronized void saveToTxt() {
        File dbFile = getDbFile();
        try {
            if (!dbFile.getParentFile().exists()) dbFile.getParentFile().mkdirs();
            try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(dbFile), StandardCharsets.UTF_8))) {
                for (User u : users.values()) {
                    String storedPath = toRelativeStoragePath(new File(u.getRootDirectory()));
                    bw.write(u.getUsername() + "|" + u.getPassword() + "|" + storedPath);
                    bw.newLine();
                }
            }
        } catch (IOException e) {
            System.err.println("[!] Loi ghi file users.txt: " + e.getMessage());
        }
    }

    public static synchronized void loadFromTxt() {
        File dbFile = getDbFile();
        users.clear();
        if (!dbFile.exists()) {
            initDefaultUsers();
            notifyUsersChanged();
            return;
        }

        boolean needsMigrationSave = false;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(dbFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split("\\|", 3);
                if (parts.length == 3) {
                    String uname = parts[0].trim().toLowerCase();
                    String pass = parts[1];
                    String rawPath = parts[2].trim();
                    File dir = resolveUserDirectory(uname, rawPath);
                    if (!dir.exists()) dir.mkdirs();
                    String resolvedAbs = getCanonicalOrAbs(dir);
                    if (new File(rawPath).isAbsolute()) {
                        needsMigrationSave = true;
                    }
                    users.put(uname, new User(uname, pass, resolvedAbs));
                }
            }
        } catch (IOException e) {
            System.err.println("[!] Loi doc file users.txt: " + e.getMessage());
        }

        if (users.isEmpty()) {
            initDefaultUsers();
        } else if (needsMigrationSave) {
            saveToTxt();
        }
        notifyUsersChanged();
    }

    public static boolean validateUser(String username) {
        return username != null && users.containsKey(username.toLowerCase());
    }

    public static boolean validatePassword(String username, String password) {
        if (!validateUser(username)) return false;
        User user = users.get(username.toLowerCase());
        if ("anonymous".equalsIgnoreCase(user.getUsername())) return true;
        return user.getPassword().equals(password);
    }

    public static User getUser(String username) {
        return username != null ? users.get(username.toLowerCase()) : null;
    }

    public static List<String> getAllUsernames() {
        return new ArrayList<>(users.keySet());
    }
}