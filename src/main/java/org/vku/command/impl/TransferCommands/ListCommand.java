package org.vku.command.impl.TransferCommands;

import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;

import java.io.BufferedWriter;
import java.io.File;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ListCommand implements FTPCommand {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd HH:mm", Locale.ENGLISH)
            .withZone(ZoneId.systemDefault());

    @Override
    public void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception {
        if (!session.isLoggedIn()) {
            writer.write(FTPReply.REPL_530_NOT_LOGGED_IN);
            writer.flush();
            return;
        }

        if (session.getDataConnection() == null) {
            writer.write(FTPReply.REPL_425_CANT_OPEN_DATA);
            writer.flush();
            return;
        }

        writer.write("150 Here comes the directory listing.\r\n");
        writer.flush();

        try (
                Socket dataSocket = session.getDataConnection().getDataSocket();
                BufferedWriter dataWriter = new BufferedWriter(new OutputStreamWriter(dataSocket.getOutputStream(), StandardCharsets.UTF_8))
        ) {
            File currentDir = session.getCurrentDirectory();
            File[] files = currentDir.listFiles();

            if (files != null) {
                for (File file : files) {
                    String permission = file.isDirectory() ? "drwxr-xr-x" : "-rw-r--r--";
                    long size = file.length();
                    String date = DATE_FORMAT.format(Instant.ofEpochMilli(file.lastModified()));
                    String line = String.format("%s 1 owner group %10d %s %s\r\n",
                            permission, size, date, file.getName());
                    dataWriter.write(line);
                }
            }
            dataWriter.flush();
            writer.write(FTPReply.REPL_226_TRANSFER_COMPLETE);
        } catch (Exception e) {
            writer.write(FTPReply.REPL_425_CANT_OPEN_DATA);
        } finally {
            writer.flush();
        }
    }
}