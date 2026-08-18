package org.vku.session;

import java.io.File;
import java.net.Socket;

public class ClientSession {
    private final Socket controlSocket;
    private boolean isLoggedIn = false;
    private File currentDirectory;

    public ClientSession(Socket controlSocket, File rootDirectory) {
        this.controlSocket = controlSocket;
        this.currentDirectory = rootDirectory;
    }

    public Socket getControlSocket() { return controlSocket; }
    public boolean isLoggedIn() { return isLoggedIn; }
    public void setLoggedIn(boolean loggedIn) { this.isLoggedIn = loggedIn; }
    public File getCurrentDirectory() { return currentDirectory; }
    public void setCurrentDirectory(File currentDirectory) { this.currentDirectory = currentDirectory; }
}