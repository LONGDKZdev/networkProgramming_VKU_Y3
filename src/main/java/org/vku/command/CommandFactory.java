package org.vku.command;

import org.vku.command.impl.AuthCommands.*;
import org.vku.command.impl.DirectoryCommands.*;
import org.vku.command.impl.TransferCommands.*;
import org.vku.command.impl.UnknownCommand;

import java.util.HashMap;
import java.util.Map;

public class CommandFactory {
    private static final Map<String, FTPCommand> commands = new HashMap<>();

    static {
        // Auth Commands
        commands.put("USER", new UserCommand());
        commands.put("PASS", new PassCommand());
        commands.put("QUIT", new QuitCommand());
        commands.put("BYE", new QuitCommand());
        commands.put("REGISTER", new org.vku.command.impl.AuthCommands.RegisterCommand());

        // Directory Commands
        commands.put("PWD", new PwdCommand());
        commands.put("XPWD", new PwdCommand());
        commands.put("CWD", new CwdCommand());
        commands.put("CDUP", new CdupCommand());
        commands.put("XCUP", new CdupCommand());
        commands.put("MKD", new MkdCommand());
        commands.put("XMKD", new MkdCommand());

        // Transfer Commands
        commands.put("TYPE", new TypeCommand());
        commands.put("PASV", new PasvCommand());
        commands.put("PORT", new PortCommand());
        commands.put("LIST", new ListCommand());
        commands.put("NLST", new ListCommand());
        commands.put("RETR", new RetrCommand());
        commands.put("STOR", new StorCommand());
        commands.put("DELE", new DeleCommand());

        // Utility Commands (tuong thich FileZilla Client / CLI)
        commands.put("NOOP", (arg, session, writer) -> {
            writer.write(org.vku.util.FTPReply.REPL_200_OK);
            writer.flush();
        });
        commands.put("SYST", (arg, session, writer) -> {
            writer.write("215 UNIX Type: L8\r\n");
            writer.flush();
        });
        commands.put("FEAT", (arg, session, writer) -> {
            writer.write("211-Features:\r\n UTF8\r\n211 End\r\n");
            writer.flush();
        });
        commands.put("OPTS", (arg, session, writer) -> {
            writer.write(org.vku.util.FTPReply.REPL_200_OK);
            writer.flush();
        });
    }

    public static FTPCommand getCommand(String commandName) {
        return commands.getOrDefault(commandName.toUpperCase(), new UnknownCommand());
    }

    public static void register(String commandName, FTPCommand command) {
        commands.put(commandName.toUpperCase(), command);
    }
}