package org.vku.command.impl.TransferCommands;

import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;

import java.io.BufferedWriter;

public class TypeCommand implements FTPCommand {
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

        String type = argument.trim().toUpperCase();
        if ("A".equals(type) || "I".equals(type) || "L8".equals(type)) {
            session.setTransferType(type);
            writer.write("200 Type set to " + type + ".\r\n");
        } else {
            writer.write(FTPReply.REPL_502_NOT_IMPLEMENTED);
        }
        writer.flush();
    }
}