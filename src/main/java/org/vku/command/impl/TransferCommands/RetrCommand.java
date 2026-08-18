package org.vku.command.impl.TransferCommands;

import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;
import org.vku.util.FileUtils;

import java.io.*;
import java.net.Socket;

public class RetrCommand implements FTPCommand {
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

        if (!targetFile.exists() || !targetFile.isFile() || !FileUtils.isSafePath(rootDir, targetFile)) {
            writer.write(FTPReply.REPL_550_FILE_NOT_FOUND);
            writer.flush();
            return;
        }

        if (session.getDataConnection() == null) {
            writer.write(FTPReply.REPL_425_CANT_OPEN_DATA);
            writer.flush();
            return;
        }

        writer.write("150 Opening data connection for " + targetFile.getName() + ".\r\n");
        writer.flush();

        try (
                Socket dataSocket = session.getDataConnection().getDataSocket();
                BufferedInputStream fileIn = new BufferedInputStream(new FileInputStream(targetFile));
                BufferedOutputStream dataOut = new BufferedOutputStream(dataSocket.getOutputStream())
        ) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fileIn.read(buffer)) != -1) {
                dataOut.write(buffer, 0, bytesRead);
            }
            dataOut.flush();
            writer.write(FTPReply.REPL_226_TRANSFER_COMPLETE);
        } catch (Exception e) {
            writer.write(FTPReply.REPL_425_CANT_OPEN_DATA);
        } finally {
            writer.flush();
        }
    }
}