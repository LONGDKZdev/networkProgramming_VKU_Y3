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

        String host = parts[0] + "." + parts[1] + "." + parts[2] + "." + parts[3];
        int port = (Integer.parseInt(parts[4]) << 8) + Integer.parseInt(parts[5]);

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