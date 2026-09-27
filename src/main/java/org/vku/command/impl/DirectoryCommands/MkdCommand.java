package org.vku.command.impl.DirectoryCommands;

import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;
import org.vku.util.FileUtils;

import java.io.BufferedWriter;
import java.io.File;

public class MkdCommand implements FTPCommand {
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

        File rootDir = new File(session.getCurrentUser().getRootDirectory());
        File currentDir = session.getCurrentDirectory();
        File newDir = new File(currentDir, argument.trim());

        if (FileUtils.isSafePath(rootDir, newDir)) {
            if (newDir.mkdir()) {
                writer.write("257 \"" + argument.trim() + "\" created successfully.\r\n");
            } else {
                writer.write("550 Directory could not be created or already exists.\r\n");
            }
        } else {
            writer.write(FTPReply.REPL_550_FILE_NOT_FOUND);
        }
        writer.flush();
    }
}