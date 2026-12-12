package org.vku.command.impl.TransferCommands;

import org.vku.command.FTPCommand;
import org.vku.data.DataConnection;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;

import java.io.BufferedWriter;

public class PortCommand implements FTPCommand {
    @Override
    public void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception {
        if (!session.isLoggedIn()) {
            writer.write(FTPReply.REPL_530_NOT_LOGGED_IN);
            writer.flush();
            return;
        }

        if (argument == null || argument.trim().isEmpty()) {
            writer.write(FTPReply.REPL_500_SYNTAX_ERROR);
            writer.flush();
            return;
        }

        String[] parts = argument.trim().split(",");
        if (parts.length != 6) {
            writer.write(FTPReply.REPL_500_SYNTAX_ERROR);
            writer.flush();
            return;
        }

        String host;
        int port;
        try {
            for (int i = 0; i < 6; i++) {
                int val = Integer.parseInt(parts[i].trim());
                if (val < 0 || val > 255) {
                    writer.write(FTPReply.REPL_500_SYNTAX_ERROR);
                    writer.flush();
                    return;
                }
            }
            host = parts[0].trim() + "." + parts[1].trim() + "." + parts[2].trim() + "." + parts[3].trim();
            port = (Integer.parseInt(parts[4].trim()) << 8) + Integer.parseInt(parts[5].trim());
        } catch (NumberFormatException e) {
            writer.write(FTPReply.REPL_500_SYNTAX_ERROR);
            writer.flush();
            return;
        }

        DataConnection dataConnection = session.getDataConnection();
        if (dataConnection == null) {
            dataConnection = new DataConnection();
            session.setDataConnection(dataConnection);
        }

        dataConnection.setActiveAddress(host, port);
        writer.write(FTPReply.REPL_200_OK);
        writer.flush();
    }
}