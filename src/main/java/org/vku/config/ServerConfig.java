package org.vku.config;

import java.io.File;

public class ServerConfig {
    public static final int CONTROL_PORT = 2121;
    public static final String ROOT_DIRECTORY = "E:/Storage/StorageCode/networkProgramming/FTPServer_Storage"; // Thư mục lưu trữ file
    public static final int THREAD_POOL_SIZE = 50;                     // Số lượng kết nối đồng thời tối đa

    public static File getRootDirectory() {
        File dir = new File(ROOT_DIRECTORY);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }
}