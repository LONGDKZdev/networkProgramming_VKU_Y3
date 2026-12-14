package org.vku.command.impl.TransferCommands;

import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;
import org.vku.util.FileUtils;

import java.io.*;
import java.net.Socket;

public class StorCommand implements FTPCommand {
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
        File targetFile = new File(currentDir, argument.trim());

        if (!FileUtils.isSafePath(rootDir, targetFile) || targetFile.isDirectory()
                || targetFile.getParentFile() == null || !targetFile.getParentFile().exists()) {
            writer.write(FTPReply.REPL_550_FILE_NOT_FOUND);
            writer.flush();
            return;
        }

        if (session.getDataConnection() == null) {
            writer.write(FTPReply.REPL_425_CANT_OPEN_DATA);
            writer.flush();
            return;
        }

        writer.write("150 Ready to receive data for " + targetFile.getName() + ".\r\n");
        writer.flush();

        try (
                Socket dataSocket = session.getDataConnection().getDataSocket();
                BufferedInputStream dataIn = new BufferedInputStream(dataSocket.getInputStream());
                BufferedOutputStream fileOut = new BufferedOutputStream(new FileOutputStream(targetFile))
        ) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = dataIn.read(buffer)) != -1) {
                fileOut.write(buffer, 0, bytesRead);
            }
            fileOut.flush();
            writer.write(FTPReply.REPL_226_TRANSFER_COMPLETE);
        } catch (Exception e) {
            writer.write(FTPReply.REPL_425_CANT_OPEN_DATA);
        } finally {
            writer.flush();
        }
    }
}