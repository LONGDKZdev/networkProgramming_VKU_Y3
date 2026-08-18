package org.vku.command.impl.AuthCommands;

import org.vku.auth.User;
import org.vku.auth.UserManager;
import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;

import java.io.BufferedWriter;
import java.io.File;

public class PassCommand implements FTPCommand {
    @Override
    public void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception {
        String username = session.getTempUsername();

        if (username == null) {
            writer.write("503 Bad sequence of commands. Send USER first.\r\n");
            writer.flush();
            return;
        }

        String password = argument != null ? argument : "";

        if (UserManager.validatePassword(username, password)) {
            User user = UserManager.getUser(username);
            session.setCurrentUser(user);
            session.setLoggedIn(true);
            session.setCurrentDirectory(new File(user.getRootDirectory()));

            writer.write(FTPReply.REPL_230_USER_LOGGED_IN);
        } else {
            session.setLoggedIn(false);
            session.setCurrentUser(null);
            writer.write(FTPReply.REPL_530_NOT_LOGGED_IN);
        }
        writer.flush();
    }
}