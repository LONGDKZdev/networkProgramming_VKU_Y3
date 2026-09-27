package org.vku.config;

import java.io.File;

public class ServerConfig {
    // Giá trị cấu hình động (có thể thay đổi qua GUI)
    public static int CONTROL_PORT = 2121;
    public static int WEB_PORT = 8008;
    public static String ROOT_DIRECTORY = "./ftp_storage_server";
    public static int THREAD_POOL_SIZE = 50;

    public static File getRootDirectory() {
        File dir = new File(ROOT_DIRECTORY);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static void updateConfig(int controlPort, int webPort, String rootDir) {
        CONTROL_PORT = controlPort;
        WEB_PORT = webPort;
        ROOT_DIRECTORY = rootDir;
        File dir = new File(ROOT_DIRECTORY);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }
}