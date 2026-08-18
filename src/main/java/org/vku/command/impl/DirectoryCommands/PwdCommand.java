package org.vku.command.impl.DirectoryCommands;

import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;
import org.vku.util.FileUtils;

import java.io.BufferedWriter;
import java.io.File;

public class PwdCommand implements FTPCommand {
    @Override
    public void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception {
        if (!session.isLoggedIn()) {
            writer.write(FTPReply.REPL_530_NOT_LOGGED_IN);
            writer.flush();
            return;
        }

        File rootDir = new File(session.getCurrentUser().getRootDirectory());
        File currentDir = session.getCurrentDirectory();
        String virtualPath = FileUtils.getVirtualPath(rootDir, currentDir);

        writer.write("257 \"" + virtualPath + "\" is current directory.\r\n");
        writer.flush();
    }
}