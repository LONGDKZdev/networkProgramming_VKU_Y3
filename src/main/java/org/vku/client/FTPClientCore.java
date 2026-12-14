package org.vku.client;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class FTPClientCore {
    private Socket controlSocket;
    private BufferedReader reader;
    private BufferedWriter writer;
    private String host;
    private int port;
    private volatile boolean connected = false;
    private volatile String lastError = "";
    private Consumer<String> logger;
    private Runnable onKickedCallback;
    private Runnable onDisconnectedCallback;

    private final BlockingQueue<String> responseQueue = new LinkedBlockingQueue<>();
    private Thread readerThread;

    public void setLogger(Consumer<String> logger) {
        this.logger = logger;
    }

    public void setOnKickedListener(Runnable callback) {
        this.onKickedCallback = callback;
    }

    public void setOnDisconnectedListener(Runnable callback) {
        this.onDisconnectedCallback = callback;
    }

    private void log(String msg) {
        if (logger != null) {
            logger.accept(msg);
        }
    }

    public String getLastError() {
        return lastError;
    }

    public synchronized boolean connect(String host, int port, String user, String pass) {
        try {
            this.lastError = "";
            this.host = host;
            this.port = port;
            responseQueue.clear();

            log("[*] Dang ket noi toi " + host + ":" + port + "...");
            controlSocket = new Socket();
            controlSocket.connect(new java.net.InetSocketAddress(host, port), 5000);
            reader = new BufferedReader(new InputStreamReader(controlSocket.getInputStream(), StandardCharsets.UTF_8));
            writer = new BufferedWriter(new OutputStreamWriter(controlSocket.getOutputStream(), StandardCharsets.UTF_8));

            connected = true;
            startReaderThread();

            String welcome = readResponse();
            if (!welcome.startsWith("220")) {
                this.lastError = "Server không phản hồi mã chào 220 (kiểm tra đúng cổng FTP).";
                disconnect();
                return false;
            }

            sendCommand("USER " + user);
            String userResp = readResponse();
            if (userResp.startsWith("331")) {
                sendPasswordCommand(pass);
                String passResp = readResponse();
                if (!passResp.startsWith("230")) {
                    this.lastError = "Sai tên tài khoản hoặc mật khẩu (530).";
                    log("[!] Mat khau khong dung hoac tu choi truy cap.");
                    disconnect();
                    return false;
                }
            } else if (!userResp.startsWith("230")) {
                this.lastError = "Xác thực tài khoản thất bại: " + userResp;
                disconnect();
                return false;
            }

            sendCommand("TYPE I");
            readResponse();

            log("[*] Dang nhap thanh cong. San sang truyen nhan tep.");
            return true;
        } catch (Exception e) {
            this.lastError = "Không kết nối được tới " + host + ":" + port + " (" + e.getMessage() + "). Kiểm tra Server đã bật, đúng IP LAN và mở Firewall chưa.";
            log("[!] Loi ket noi: " + e.getMessage());
            disconnect();
            return false;
        }
    }

    private void startReaderThread() {
        readerThread = new Thread(() -> {
            try {
                String line;
                while (connected && (line = reader.readLine()) != null) {
                    log("Phan hoi: " + line);

                    if (line.startsWith("421") && line.toLowerCase().contains("kicked")) {
                        if (onKickedCallback != null) {
                            onKickedCallback.run();
                        }
                    } else {
                        responseQueue.offer(line);
                    }
                }
            } catch (IOException e) {
                if (connected) {
                    log("[!] Mat ket noi voi FTP Server.");
                }
            } finally {
                if (connected) {
                    connected = false;
                    if (onDisconnectedCallback != null) {
                        onDisconnectedCallback.run();
                    }
                }
            }
        }, "FTPClient-Reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    public synchronized void sendCommand(String command) throws IOException {
        log("Lenh: " + command);
        writer.write(command + "\r\n");
        writer.flush();
    }

    private synchronized void sendPasswordCommand(String pass) throws IOException {
        log("Lenh: PASS ******");
        writer.write("PASS " + pass + "\r\n");
        writer.flush();
    }

    public String readResponse() throws IOException {
        long deadline = System.currentTimeMillis() + 10000L;
        try {
            while (System.currentTimeMillis() < deadline) {
                String res = responseQueue.poll(200, TimeUnit.MILLISECONDS);
                if (res != null) {
                    return res;
                }
                if (!connected && responseQueue.isEmpty()) {
                    return "";
                }
            }
            return "";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "";
        }
    }

    private Socket openPassiveDataSocket() throws Exception {
        sendCommand("PASV");
        String response = readResponse();
        if (!response.startsWith("227")) {
            throw new IOException("Server khong ho tro Passive Mode: " + response);
        }

        int start = response.indexOf('(');
        int end = response.indexOf(')');
        if (start == -1 || end == -1) {
            throw new IOException("PASV sai dinh dang: " + response);
        }

        String[] parts = response.substring(start + 1, end).split(",");
        int dataPort = (Integer.parseInt(parts[4].trim()) << 8) + Integer.parseInt(parts[5].trim());

        String dataHost = (this.host != null && !this.host.isEmpty()) ? this.host :
                (parts[0].trim() + "." + parts[1].trim() + "." + parts[2].trim() + "." + parts[3].trim());

        Socket dataSocket = new Socket();
        dataSocket.connect(new java.net.InetSocketAddress(dataHost, dataPort), 10000);
        dataSocket.setSoTimeout(30000);
        return dataSocket;
    }

    public synchronized List<RemoteFileItem> listFiles() throws Exception {
        List<RemoteFileItem> list = new ArrayList<>();
        Socket dataSocket = openPassiveDataSocket();
        sendCommand("LIST");
        String listResp = readResponse();
        if (!listResp.startsWith("150") && !listResp.startsWith("125")) {
            dataSocket.close();
            throw new IOException("LIST bi tu choi: " + listResp);
        }

        try (BufferedReader dataReader = new BufferedReader(new InputStreamReader(dataSocket.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = dataReader.readLine()) != null) {
                String[] parts = line.split("\\s+", 9);
                if (parts.length >= 9) {
                    boolean isDir = parts[0].startsWith("d");
                    long size = 0;
                    try {
                        size = Long.parseLong(parts[4]);
                    } catch (Exception ignored) {}
                    String date = parts[5] + " " + parts[6] + " " + parts[7];
                    String name = parts[8];
                    if (!".".equals(name) && !"..".equals(name)) {
                        list.add(new RemoteFileItem(name, size, isDir, date));
                    }
                }
            }
        } finally {
            dataSocket.close();
            readResponse();
        }
        return list;
    }

    public synchronized boolean uploadFile(File localFile, String remoteFileName) {
        try {
            Socket dataSocket = openPassiveDataSocket();
            sendCommand("STOR " + remoteFileName);
            String resp = readResponse();
            if (!resp.startsWith("150") && !resp.startsWith("125")) {
                dataSocket.close();
                return false;
            }

            try (FileInputStream fileIn = new FileInputStream(localFile);
                 BufferedOutputStream dataOut = new BufferedOutputStream(dataSocket.getOutputStream())) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = fileIn.read(buffer)) != -1) {
                    dataOut.write(buffer, 0, bytesRead);
                }
                dataOut.flush();
            }
            dataSocket.close();
            String completeResp = readResponse();
            return completeResp.startsWith("226");
        } catch (Exception e) {
            log("[!] Loi tai len: " + e.getMessage());
            return false;
        }
    }

    public synchronized boolean downloadFile(String remoteFileName, File targetLocalFile) {
        try {
            Socket dataSocket = openPassiveDataSocket();
            sendCommand("RETR " + remoteFileName);
            String resp = readResponse();
            if (!resp.startsWith("150") && !resp.startsWith("125")) {
                dataSocket.close();
                return false;
            }

            try (BufferedInputStream dataIn = new BufferedInputStream(dataSocket.getInputStream());
                 FileOutputStream fileOut = new FileOutputStream(targetLocalFile)) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = dataIn.read(buffer)) != -1) {
                    fileOut.write(buffer, 0, bytesRead);
                }
                fileOut.flush();
            }
            dataSocket.close();
            String completeResp = readResponse();
            return completeResp.startsWith("226");
        } catch (Exception e) {
            log("[!] Loi tai ve: " + e.getMessage());
            return false;
        }
    }

    /**
     * NÂNG CẤP KIỂU GOOGLE DRIVE: Tải lên toàn bộ thư mục và cây tệp con đệ quy
     */
    public synchronized boolean uploadFolderRecursive(File localFolder) {
        if (localFolder == null || !localFolder.isDirectory()) return false;
        String folderName = localFolder.getName();

        // 1. Tạo thư mục tương ứng trên Server (bỏ qua nếu thư mục đã tồn tại)
        makeDirectory(folderName);

        // 2. Chuyển vào thư mục vừa tạo
        if (!changeDirectory(folderName)) return false;

        boolean allOk = true;
        File[] files = localFolder.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    if (!uploadFolderRecursive(file)) allOk = false;
                } else {
                    if (!uploadFile(file, file.getName())) allOk = false;
                }
            }
        }

        // 3. Lùi lại thư mục cha sau khi hoàn tất nhánh
        changeToParentDirectory();
        return allOk;
    }

    /**
     * NÂNG CẤP KIỂU GOOGLE DRIVE: Tải về toàn bộ thư mục từ máy chủ đệ quy
     */
    public synchronized boolean downloadFolderRecursive(String remoteFolderName, File localDestParentDir) {
        File newLocalFolder = new File(localDestParentDir, remoteFolderName);
        if (!newLocalFolder.exists()) {
            newLocalFolder.mkdirs();
        }

        if (!changeDirectory(remoteFolderName)) return false;

        boolean allOk = true;
        try {
            List<RemoteFileItem> remoteItems = listFiles();
            for (RemoteFileItem item : remoteItems) {
                if (item.isDirectory()) {
                    if (!downloadFolderRecursive(item.getName(), newLocalFolder)) allOk = false;
                } else {
                    File targetFile = new File(newLocalFolder, item.getName());
                    if (!downloadFile(item.getName(), targetFile)) allOk = false;
                }
            }
        } catch (Exception e) {
            log("[!] Loi duyet thu muc tai ve: " + e.getMessage());
            allOk = false;
        }

        changeToParentDirectory();
        return allOk;
    }

    public synchronized boolean changeDirectory(String path) {
        try {
            sendCommand("CWD " + path);
            String resp = readResponse();
            return resp.startsWith("250");
        } catch (Exception e) {
            return false;
        }
    }

    public synchronized boolean changeToParentDirectory() {
        try {
            sendCommand("CDUP");
            String resp = readResponse();
            return resp.startsWith("200") || resp.startsWith("250");
        } catch (Exception e) {
            return false;
        }
    }

    public synchronized String printWorkingDirectory() {
        try {
            sendCommand("PWD");
            String resp = readResponse();
            int firstQuote = resp.indexOf('"');
            int lastQuote = resp.lastIndexOf('"');
            if (firstQuote != -1 && lastQuote > firstQuote) {
                return resp.substring(firstQuote + 1, lastQuote);
            }
        } catch (Exception ignored) {}
        return "/";
    }

    public synchronized boolean deleteFile(String fileName) {
        try {
            sendCommand("DELE " + fileName);
            String resp = readResponse();
            return resp.startsWith("250");
        } catch (Exception e) {
            return false;
        }
    }

    public synchronized boolean makeDirectory(String dirName) {
        try {
            sendCommand("MKD " + dirName);
            String resp = readResponse();
            return resp.startsWith("257");
        } catch (Exception e) {
            return false;
        }
    }

    public synchronized void disconnect() {
        connected = false;
        try {
            if (writer != null) {
                writer.write("QUIT\r\n");
                writer.flush();
            }
        } catch (Exception ignored) {}
        try {
            if (controlSocket != null && !controlSocket.isClosed()) {
                controlSocket.close();
            }
        } catch (Exception ignored) {}
        log("[*] Da ngat ket noi khoi FTP Server.");
    }

    public synchronized boolean registerAccount(String host, int port, String user, String pass) {
        this.lastError = "";
        try (Socket sock = new Socket()) {
            sock.connect(new java.net.InetSocketAddress(host, port), 5000);
            try (BufferedReader tempReader = new BufferedReader(new InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8));
                 BufferedWriter tempWriter = new BufferedWriter(new OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8))) {

                // 1. Đọc dòng chào mừng 220 của Server
                String welcome = tempReader.readLine();
                if (welcome == null || !welcome.startsWith("220")) {
                    this.lastError = "Server không phản hồi mã 220.";
                    return false;
                }

                // 2. Gửi lệnh REGISTER
                tempWriter.write("REGISTER " + user + " " + pass + "\r\n");
                tempWriter.flush();

                // 3. Đọc chính xác phản hồi từ Server
                String resp = tempReader.readLine();
                if (resp == null) {
                    this.lastError = "Mất kết nối khi chờ phản hồi đăng ký.";
                    return false;
                }

                // Chỉ chấp nhận thành công khi server trả về đúng mã 200
                if (!resp.startsWith("200")) {
                    this.lastError = "Tài khoản [" + user + "] đã tồn tại hoặc tên không hợp lệ.";
                    return false;
                }
                return true;
            }
        } catch (Exception e) {
            this.lastError = "Không kết nối được tới " + host + ":" + port + " (" + e.getMessage() + ").";
            log("[!] Lỗi đăng ký tài khoản từ xa: " + e.getMessage());
            return false;
        }
    }

    public boolean isConnected() {
        return connected;
    }
}