package org.vku;

import org.vku.config.ServerConfig;
import org.vku.server.FTPServer;
import org.vku.server.WebServer;

public class Main {
    public static void main(String[] args) {
        // 1. Chạy FTP Server Socket (Port 2121) trên một Thread riêng
        new Thread(() -> {
            FTPServer ftpServer = new FTPServer(ServerConfig.CONTROL_PORT);
            ftpServer.start();
        }).start();

        // 2. Chạy Web UI Dashboard (Port 8008)
        WebServer webServer = new WebServer(8008);
        webServer.start();
    }
}