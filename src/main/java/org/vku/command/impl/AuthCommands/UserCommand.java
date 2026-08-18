package org.vku.command.impl.AuthCommands;

import org.vku.auth.UserManager;
import org.vku.command.FTPCommand;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;

import java.io.BufferedWriter;

public class UserCommand implements FTPCommand {
    @Override
    public void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception {
        if (argument == null || argument.trim().isEmpty()) {
            writer.write(FTPReply.REPL_500_SYNTAX_ERROR);
            writer.flush();
            return;
        }

        String username = argument.trim();
        session.setTempUsername(username);

        if (UserManager.validateUser(username)) {
            if ("anonymous".equalsIgnoreCase(username)) {
                // Anonymous có thể yêu cầu mật khẩu bất kỳ (email) hoặc login luôn
                writer.write(FTPReply.REPL_331_NEED_PASSWORD);
            } else {
                writer.write(FTPReply.REPL_331_NEED_PASSWORD);
            }
        } else {
            // Cho phép nhập pass để tránh lộ danh sách user hợp lệ
            writer.write(FTPReply.REPL_331_NEED_PASSWORD);
        }
        writer.flush();
    }
}