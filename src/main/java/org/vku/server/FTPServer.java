package org.vku.server;

import org.vku.config.ServerConfig;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FTPServer {
    private final int port;
    private ServerSocket serverSocket;
    private final ExecutorService threadPool;
    private boolean isRunning = false;

    public FTPServer(int port) {
        this.port = port;
        this.threadPool = Executors.newFixedThreadPool(ServerConfig.THREAD_POOL_SIZE);
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(port);
            isRunning = true;
            System.out.println("=================================================");
            System.out.println("🚀 FTP Server đang chạy tại Port: " + port);
            System.out.println("📁 Thư mục gốc: " + ServerConfig.getRootDirectory().getAbsolutePath());
            System.out.println("=================================================");

            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("🔗 Client kết nối từ: " + clientSocket.getRemoteSocketAddress());
                threadPool.execute(new ClientHandler(clientSocket));
            }
        } catch (IOException e) {
            if (isRunning) {
                System.err.println("❌ Lỗi Server Socket: " + e.getMessage());
            }
        } finally {
            stop();
        }
    }

    public void stop() {
        isRunning = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            threadPool.shutdown();
            System.out.println("🛑 FTP Server đã dừng.");
        } catch (IOException e) {
            System.err.println("❌ Lỗi khi tắt Server: " + e.getMessage());
        }
    }
}