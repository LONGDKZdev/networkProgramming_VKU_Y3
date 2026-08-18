package org.vku.command;

import org.vku.session.ClientSession;
import java.io.BufferedWriter;

public interface FTPCommand {
    void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception;
}