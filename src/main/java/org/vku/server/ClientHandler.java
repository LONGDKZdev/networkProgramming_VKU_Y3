package org.vku.server;

import org.vku.command.CommandFactory;
import org.vku.command.FTPCommand;
import org.vku.config.ServerConfig;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ClientSession session;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        this.session = new ClientSession(socket, ServerConfig.getRootDirectory());
    }

    @Override
    public void run() {
        try (
                BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
        ) {
            // 1. Gửi phản hồi chào mừng chuẩn FTP (RFC 959)
            writer.write(FTPReply.REPL_220_SERVICE_READY);
            writer.flush();

            String line;
            // 2. Vòng lặp nhận và điều phối lệnh điều khiển
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                System.out.println("[Control IN] " + socket.getRemoteSocketAddress() + " -> " + line);

                String[] parts = line.split("\\s+", 2);
                String commandName = parts[0].toUpperCase();
                String argument = parts.length > 1 ? parts[1] : "";

                FTPCommand command = CommandFactory.getCommand(commandName);
                command.execute(argument, session, writer);

                if ("QUIT".equalsIgnoreCase(commandName)) {
                    break;
                }
            }
        } catch (IOException e) {
            System.err.println("[Client Disconnected] " + socket.getRemoteSocketAddress());
        } catch (Exception e) {
            System.err.println("[Error executing command] " + e.getMessage());
        } finally {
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