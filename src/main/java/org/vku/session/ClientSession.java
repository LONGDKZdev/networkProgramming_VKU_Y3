package org.vku.session;

import org.vku.auth.User;
import org.vku.data.DataConnection;

import java.io.File;
import java.net.Socket;

public class ClientSession {
    private final Socket controlSocket;
    private String tempUsername;
    private User currentUser;
    private boolean isLoggedIn = false;
    private File currentDirectory;
    private DataConnection dataConnection;
    private String transferType = "I"; // "I" = Binary, "A" = ASCII

    public ClientSession(Socket controlSocket, File rootDirectory) {
        this.controlSocket = controlSocket;
        this.currentDirectory = rootDirectory;
    }

    public Socket getControlSocket() { return controlSocket; }
    public String getTempUsername() { return tempUsername; }
    public void setTempUsername(String tempUsername) { this.tempUsername = tempUsername; }
    public User getCurrentUser() { return currentUser; }
    public void setCurrentUser(User currentUser) { this.currentUser = currentUser; }
    public boolean isLoggedIn() { return isLoggedIn; }
    public void setLoggedIn(boolean loggedIn) { this.isLoggedIn = loggedIn; }
    public File getCurrentDirectory() { return currentDirectory; }
    public void setCurrentDirectory(File currentDirectory) { this.currentDirectory = currentDirectory; }
    public DataConnection getDataConnection() { return dataConnection; }
    public void setDataConnection(DataConnection dataConnection) { this.dataConnection = dataConnection; }
    public String getTransferType() { return transferType; }
    public void setTransferType(String transferType) { this.transferType = transferType; }
}