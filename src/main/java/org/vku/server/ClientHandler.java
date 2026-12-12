package org.vku.server;

import org.vku.command.CommandFactory;
import org.vku.command.FTPCommand;
import org.vku.config.ServerConfig;
import org.vku.session.ClientSession;
import org.vku.session.SessionManager;
import org.vku.util.FTPReply;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.function.Consumer;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ClientSession session;
    private final String sessionId;
    private final Consumer<String> logger;

    public ClientHandler(Socket socket, Consumer<String> logger) {
        this.socket = socket;
        this.logger = logger;
        this.session = new ClientSession(socket, ServerConfig.getRootDirectory());
        this.sessionId = UUID.randomUUID().toString().substring(0, 8);
    }

    private void logMsg(String msg) {
        if (logger != null) {
            logger.accept(msg);
        } else {
            System.out.println(msg);
        }
    }

    @Override
    public void run() {
        String clientAddr = socket.getRemoteSocketAddress().toString().replace("/", "");
        SessionManager.registerSession(sessionId, socket);
        logMsg("[+] Client KET NOI VAO: " + clientAddr + " (ID: " + sessionId + ")");

        try (
                BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
        ) {
            writer.write(FTPReply.REPL_220_SERVICE_READY);
            writer.flush();

            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split("\\s+", 2);
                String commandName = parts[0].toUpperCase();
                String argument = parts.length > 1 ? parts[1] : "";

                switch (commandName) {
                    case "STOR" -> {
                        SessionManager.updateAction(sessionId, "Dang tai len: " + argument);
                        logMsg("[UPLOAD] " + (session.getCurrentUser() != null ? session.getCurrentUser().getUsername() : clientAddr) + " dang tai len: " + argument);
                    }
                    case "RETR" -> {
                        SessionManager.updateAction(sessionId, "Dang tai ve: " + argument);
                        logMsg("[DOWNLOAD] " + (session.getCurrentUser() != null ? session.getCurrentUser().getUsername() : clientAddr) + " dang tai ve: " + argument);
                    }
                    case "LIST", "NLST" -> SessionManager.updateAction(sessionId, "Quet thu muc");
                    case "DELE" -> {
                        SessionManager.updateAction(sessionId, "Xoa: " + argument);
                        logMsg("[DELETE] " + (session.getCurrentUser() != null ? session.getCurrentUser().getUsername() : clientAddr) + " da xoa: " + argument);
                    }
                    case "MKD", "XMKD" -> {
                        SessionManager.updateAction(sessionId, "Tao thu muc: " + argument);
                        logMsg("[MKD] " + (session.getCurrentUser() != null ? session.getCurrentUser().getUsername() : clientAddr) + " tao thu muc: " + argument);
                    }
                    case "PASS" -> {
                        FTPCommand command = CommandFactory.getCommand(commandName);
                        command.execute(argument, session, writer);
                        if (session.isLoggedIn()) {
                            String u = session.getCurrentUser().getUsername();
                            SessionManager.updateUsername(sessionId, u);
                            logMsg("[AUTH] Tai khoan [" + u + "] dang nhap thanh cong tu " + clientAddr);
                        } else {
                            logMsg("[AUTH] Dang nhap that bai tu " + clientAddr);
                        }
                        continue;
                    }
                    default -> SessionManager.updateAction(sessionId, "Lenh: " + commandName);
                }

                FTPCommand command = CommandFactory.getCommand(commandName);
                command.execute(argument, session, writer);

                if ("QUIT".equalsIgnoreCase(commandName)) {
                    break;
                }
                SessionManager.updateAction(sessionId, "Cho lenh (Idle)");
            }
        } catch (IOException ignored) {
        } catch (Exception e) {
            logMsg("[!] Loi phien " + sessionId + ": " + e.getMessage());
        } finally {
            String user = session.getCurrentUser() != null ? session.getCurrentUser().getUsername() : "Chua dang nhap";
            logMsg("[-] Client ROI KHOI: " + clientAddr + " | Tai khoan: " + user);
            if (session.getDataConnection() != null) {
                session.getDataConnection().close();
            }
            SessionManager.removeSession(sessionId);
            closeSocket();
        }
    }

    private void closeSocket() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {}
    }
}