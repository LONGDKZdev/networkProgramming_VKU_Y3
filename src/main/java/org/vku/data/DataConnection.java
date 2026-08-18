package org.vku.data;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class DataConnection {
    private ServerSocket passiveServerSocket;
    private String activeHost;
    private int activePort;
    private boolean isPassive = false;

    // Chế độ Passive (Server mở cổng chờ Client kết nối vào)
    public int openPassivePort(InetAddress localAddress) throws IOException {
        close();
        passiveServerSocket = new ServerSocket(0, 1, localAddress); // Cổng 0 để OS tự cấp cổng rảnh ngẫu nhiên
        isPassive = true;
        return passiveServerSocket.getLocalPort();
    }

    // Chế độ Active (Client báo IP/Port, Server sẽ chủ động kết nối tới)
    public void setActiveAddress(String host, int port) {
        close();
        this.activeHost = host;
        this.activePort = port;
        this.isPassive = false;
    }

    // Mở Socket truyền dữ liệu thực tế
    public Socket getDataSocket() throws IOException {
        if (isPassive) {
            if (passiveServerSocket == null || passiveServerSocket.isClosed()) {
                throw new IOException("Passive ServerSocket chưa được khởi tạo hoặc đã đóng.");
            }
            passiveServerSocket.setSoTimeout(10000); // Chờ tối đa 10s
            Socket socket = passiveServerSocket.accept();
            passiveServerSocket.close(); // Đóng ngay ServerSocket sau khi đã chấp nhận 1 luồng dữ liệu
            return socket;
        } else {
            if (activeHost == null || activePort <= 0) {
                throw new IOException("Chưa cấu hình địa chỉ Active (PORT).");
            }
            return new Socket(activeHost, activePort);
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