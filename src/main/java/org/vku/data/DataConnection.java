package org.vku.data;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class DataConnection {
    private ServerSocket passiveServerSocket;
    private String activeHost;
    private int activePort;
    private boolean isPassive = false;

    // Chế độ Passive: Lắng nghe trên mọi card mạng (0.0.0.0) để không bị chặn
    public int openPassivePort(InetAddress localAddress) throws IOException {
        close();
        passiveServerSocket = new ServerSocket(0, 50, null); // null = 0.0.0.0 (chấp nhận mọi kết nối)
        isPassive = true;
        return passiveServerSocket.getLocalPort();
    }

    public void setActiveAddress(String host, int port) {
        close();
        this.activeHost = host;
        this.activePort = port;
        this.isPassive = false;
    }

    public Socket getDataSocket() throws IOException {
        if (isPassive) {
            if (passiveServerSocket == null || passiveServerSocket.isClosed()) {
                throw new IOException("Passive ServerSocket chưa được khởi tạo hoặc đã đóng.");
            }
            passiveServerSocket.setSoTimeout(15000); // Tăng thời gian chờ lên 15 giây
            Socket socket = passiveServerSocket.accept();
            passiveServerSocket.close();
            return socket;
        } else {
            if (activeHost == null || activePort <= 0) {
                throw new IOException("Chưa cấu hình địa chỉ Active (PORT).");
            }
            Socket socket = new Socket();
            socket.connect(new InetSocketAddress(activeHost, activePort), 10000);
            return socket;
        }
    }

    public void close() {
        if (passiveServerSocket != null && !passiveServerSocket.isClosed()) {
            try {
                passiveServerSocket.close();
            } catch (IOException ignored) {}
        }
    }
}