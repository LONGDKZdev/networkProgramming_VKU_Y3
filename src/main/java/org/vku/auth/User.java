package org.vku.auth;

public class User {
    private final String username;
    private final String password;
    private final String rootDirectory;

    public User(String username, String password, String rootDirectory) {
        this.username = username;
        this.password = password;
        this.rootDirectory = rootDirectory;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getRootDirectory() {
        return rootDirectory;
    }
}