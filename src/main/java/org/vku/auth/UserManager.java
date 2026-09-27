package org.vku.auth;

import org.vku.config.ServerConfig;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class UserManager {
    private static final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();

    static {
        File baseDir = ServerConfig.getRootDirectory();

        // 1. Tài khoản admin: Toàn quyền truy cập cả cây thư mục gốc
        users.put("admin", new User("admin", "123456", baseDir.getAbsolutePath()));

        // 2. Tài khoản anonymous: Truy cập thư mục công cộng public
        File publicDir = new File(baseDir, "public");
        if (!publicDir.exists()) publicDir.mkdirs();
        users.put("anonymous", new User("anonymous", "", publicDir.getAbsolutePath()));

        // 3. Khởi tạo sẵn tài khoản mẫu cho các thành viên
        registerUser("long", "123456");
        registerUser("loc", "123456");
        registerUser("user1", "123456");
    }

    /**
     * Tự động tạo thư mục cô lập riêng biệt cho từng người dùng:
     * Cấu trúc: ./ftp_storage_server/users/<username>/
     */
    public static synchronized boolean registerUser(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null) return false;
        String cleanUser = username.trim().toLowerCase();
        if (users.containsKey(cleanUser)) return false;

        File userDir = new File(new File(ServerConfig.getRootDirectory(), "users"), cleanUser);
        if (!userDir.exists()) {
            userDir.mkdirs();
        }

        users.put(cleanUser, new User(cleanUser, password, userDir.getAbsolutePath()));
        System.out.println("✅ [UserManager] Đã tạo người dùng mới: " + cleanUser + " | Thư mục: " + userDir.getAbsolutePath());
        return true;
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
        return users.get(username.toLowerCase());
    }

    // Bổ sung phương thức này để FTPServerGUI lấy danh sách hiển thị
    public static List<String> getAllUsernames() {
        return new ArrayList<>(users.keySet());
    }
}