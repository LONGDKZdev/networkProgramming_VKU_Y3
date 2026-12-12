package org.vku.command.impl.DirectoryCommands;

import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;
import org.vku.util.FileUtils;

import java.io.BufferedWriter;
import java.io.File;

public class CwdCommand implements FTPCommand {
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
        String pathArg = argument.trim();
        File targetDir;

        if (pathArg.startsWith("/") || pathArg.startsWith("\\")) {
            targetDir = new File(rootDir, pathArg.substring(1));
        } else {
            targetDir = new File(currentDir, pathArg);
        }

        if (targetDir.exists() && targetDir.isDirectory() && FileUtils.isSafePath(rootDir, targetDir)) {
            session.setCurrentDirectory(targetDir);
            writer.write("250 Directory successfully changed.\r\n");
        } else {
            writer.write(FTPReply.REPL_550_FILE_NOT_FOUND);
        }
        writer.flush();
    }
}