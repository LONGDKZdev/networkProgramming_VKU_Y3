package org.vku.util;

import java.io.File;
import java.io.IOException;

public class FileUtils {
    /**
     * Kiểm tra xem thư mục đích có nằm an toàn trong thư mục gốc của User hay không.
     */
    public static boolean isSafePath(File rootDir, File targetFile) {
        try {
            String rootCanonical = rootDir.getCanonicalPath();
            String targetCanonical = targetFile.getCanonicalPath();
            return targetCanonical.startsWith(rootCanonical);
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Lấy đường dẫn ảo (Virtual Path) hiển thị cho Client dạng "/..." thay vì đường dẫn thật "E:\FTPServer_Storage\..."
     */
    public static String getVirtualPath(File rootDir, File currentDir) {
        try {
            String rootCanonical = rootDir.getCanonicalPath();
            String currentCanonical = currentDir.getCanonicalPath();

            if (rootCanonical.equals(currentCanonical)) {
                return "/";
            }
            String relative = currentCanonical.substring(rootCanonical.length()).replace('\\', '/');
            return relative.startsWith("/") ? relative : "/" + relative;
        } catch (IOException e) {
            return "/";
        }
    }
}