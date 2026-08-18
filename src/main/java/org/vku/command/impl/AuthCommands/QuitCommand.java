package org.vku.command.impl.AuthCommands;

import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;

import java.io.BufferedWriter;

public class QuitCommand implements FTPCommand {
    @Override
    public void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception {
        writer.write(FTPReply.REPL_221_GOODBYE);
        writer.flush();
    }
}