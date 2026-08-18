package org.vku.auth;

import org.vku.config.ServerConfig;
import java.util.concurrent.ConcurrentHashMap;

public class UserManager {
    private static final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();

    static {
        // Tài khoản anonymous mặc định (chuẩn FTP)
        users.put("anonymous", new User("anonymous", "", ServerConfig.ROOT_DIRECTORY));

        // Tài khoản admin mẫu
        users.put("admin", new User("admin", "123456", ServerConfig.ROOT_DIRECTORY));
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
}