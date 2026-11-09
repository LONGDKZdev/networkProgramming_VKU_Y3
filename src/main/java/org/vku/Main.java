package org.vku;

import org.vku.config.ServerConfig;
import org.vku.server.FTPServer;

public class Main {
    public static void main(String[] args) {
        // Chỉ chạy FTP Server Socket (Port 2121) trên Thread riêng biệt
        new Thread(() -> {
            FTPServer ftpServer = new FTPServer(ServerConfig.CONTROL_PORT);
            ftpServer.start();
        }).start();
    }
}