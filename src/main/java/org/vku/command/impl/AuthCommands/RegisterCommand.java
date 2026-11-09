package org.vku.command.impl.AuthCommands;

import org.vku.auth.UserManager;
import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;

import java.io.BufferedWriter;

public class RegisterCommand implements FTPCommand {
    @Override
    public void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception {
        if (argument == null || argument.trim().isEmpty()) {
            writer.write("501 Syntax error in parameters. Use: REGISTER <user> <pass>\r\n");
            writer.flush();
            return;
        }

        String[] parts = argument.trim().split("\\s+", 2);
        if (parts.length < 2) {
            writer.write("501 Missing username or password.\r\n");
            writer.flush();
            return;
        }

        String username = parts[0].trim();
        String password = parts[1].trim();

        if (UserManager.registerUser(username, password)) {
            writer.write("200 Registration successful for " + username + ".\r\n");
        } else {
            writer.write("550 User already exists or registration failed.\r\n");
        }
        writer.flush();
    }
}