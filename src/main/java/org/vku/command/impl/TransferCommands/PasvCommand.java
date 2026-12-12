package org.vku.command.impl.TransferCommands;

import org.vku.command.FTPCommand;
import org.vku.data.DataConnection;
import org.vku.session.ClientSession;
import org.vku.util.FTPReply;

import java.io.BufferedWriter;
import java.net.Inet4Address;
import java.net.InetAddress;

public class PasvCommand implements FTPCommand {
    @Override
    public void execute(String argument, ClientSession session, BufferedWriter writer) throws Exception {
        if (!session.isLoggedIn()) {
            writer.write(FTPReply.REPL_530_NOT_LOGGED_IN);
            writer.flush();
            return;
        }

        DataConnection dataConnection = session.getDataConnection();
        if (dataConnection == null) {
            dataConnection = new DataConnection();
            session.setDataConnection(dataConnection);
        }

        InetAddress inetAddress = session.getControlSocket().getLocalAddress();
        if (inetAddress == null || inetAddress.isAnyLocalAddress() || !(inetAddress instanceof Inet4Address)) {
            inetAddress = InetAddress.getByAddress(new byte[]{127, 0, 0, 1});
        }
        int port = dataConnection.openPassivePort(inetAddress);

        byte[] ipBytes = inetAddress.getAddress();
        int p1 = (port >> 8) & 0xFF;
        int p2 = port & 0xFF;

        // BẮT BUỘC DÙNG DẤU PHẨY THEO CHUẨN RFC 959: (h1,h2,h3,h4,p1,p2)
        String pasvResponse = String.format("227 Entering Passive Mode (%d,%d,%d,%d,%d,%d).\r\n",
                ipBytes[0] & 0xFF, ipBytes[1] & 0xFF, ipBytes[2] & 0xFF, ipBytes[3] & 0xFF, p1, p2);

        writer.write(pasvResponse);
        writer.flush();
    }
}