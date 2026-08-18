package org.vku.command.impl.DirectoryCommands;

import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;
import org.vku.util.FileUtils;

import java.io.BufferedWriter;
import java.io.File;

public class CdupCommand implements FTPCommand {
    @Override
    public void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception {
        if (!session.isLoggedIn()) {
            writer.write(FTPReply.REPL_530_NOT_LOGGED_IN);
            writer.flush();
            return;
        }

        File rootDir = new File(session.getCurrentUser().getRootDirectory());
        File currentDir = session.getCurrentDirectory();
        File parentDir = currentDir.getParentFile();

        if (parentDir != null && FileUtils.isSafePath(rootDir, parentDir)) {
            session.setCurrentDirectory(parentDir);
            writer.write("200 Directory successfully changed.\r\n");
        } else {
            session.setCurrentDirectory(rootDir);
            writer.write("200 Directory successfully changed.\r\n");
        }
        writer.flush();
    }
}