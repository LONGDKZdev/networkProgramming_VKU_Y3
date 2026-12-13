package org.vku.server;

import org.vku.config.ServerConfig;
import org.vku.session.SessionManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class FTPServer implements Runnable {
    private final int port;
    private ServerSocket serverSocket;
    private final ExecutorService threadPool;
    private volatile boolean isRunning = false;
    private volatile String startError = null;
    private CountDownLatch bindLatch;
    private Consumer<String> logger;

    public FTPServer(int port) {
        this.port = port;
        this.threadPool = Executors.newFixedThreadPool(ServerConfig.THREAD_POOL_SIZE);
    }

    public void setLogger(Consumer<String> logger) {
        this.logger = logger;
    }

    private void log(String msg) {
        if (logger != null) logger.accept(msg);
        else System.out.println(msg);
    }

    public void start() {
        bindLatch = new CountDownLatch(1);
        startError = null;
        new Thread(this, "FTPServer-Thread").start();
    }

    public boolean startAndWait() {
        start();
        try {
            bindLatch.await(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return isRunning && startError == null;
    }

    public String getStartError() {
        return startError;
    }

    @Override
    public void run() {
        try {
            serverSocket = new ServerSocket(port);
            serverSocket.setReuseAddress(true);
            isRunning = true;
            if (bindLatch != null) bindLatch.countDown();
            log("[*] FTP Server da khoi dong tren cong: " + port);

            while (isRunning && !serverSocket.isClosed()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    threadPool.execute(new ClientHandler(clientSocket, this.logger));
                } catch (IOException e) {
                    if (!isRunning) break;
                    log("[!] Loi chap nhan ket noi: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            startError = e.getMessage();
            isRunning = false;
            if (bindLatch != null) bindLatch.countDown();
            log("[X] Khong the mo cong FTP " + port + ": " + e.getMessage());
        }
    }

    public synchronized void stop() {
        isRunning = false;
        try {
            SessionManager.closeAllSessions();
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            threadPool.shutdownNow();
            log("[*] FTP Server da dung hoat dong.");
        } catch (IOException e) {
            log("[!] Loi khi dung FTP Server: " + e.getMessage());
        }
    }

    public boolean isRunning() {
        return isRunning;
    }
}