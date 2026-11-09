package org.vku.config;

import java.io.File;

public class ServerConfig {
    public static int CONTROL_PORT = 2121;
    public static String ROOT_DIRECTORY = "./ftp_storage_server";
    public static int THREAD_POOL_SIZE = 50;

    public static File getRootDirectory() {
        File dir = new File(ROOT_DIRECTORY);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static void updateConfig(int controlPort, String rootDir) {
        CONTROL_PORT = controlPort;
        ROOT_DIRECTORY = rootDir;
        File dir = new File(ROOT_DIRECTORY);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }
}