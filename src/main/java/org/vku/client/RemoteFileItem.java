package org.vku.client;

public class RemoteFileItem {
    private final String name;
    private final long size;
    private final boolean isDirectory;
    private final String date;

    public RemoteFileItem(String name, long size, boolean isDirectory, String date) {
        this.name = name;
        this.size = size;
        this.isDirectory = isDirectory;
        this.date = date;
    }

    public String getName() {
        return name;
    }

    public long getSize() {
        return size;
    }

    public boolean isDirectory() {
        return isDirectory;
    }

    public String getDate() {
        return date;
    }
}