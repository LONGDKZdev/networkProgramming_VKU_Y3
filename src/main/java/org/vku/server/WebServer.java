package org.vku.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.vku.auth.UserManager;
import org.vku.config.ServerConfig;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

public class WebServer {
    private final int port;
    private HttpServer server;

    public WebServer(int port) {
        this.port = port;
    }

    public void start() {
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/", new DashboardHandler());
            server.createContext("/download", new DownloadHandler());
            server.createContext("/delete", new DeleteHandler());
            server.createContext("/create-user", new CreateUserHandler());

            server.setExecutor(null);
            server.start();
            System.out.println("🌐 Web Admin Monitor đang chạy tại: http://localhost:" + port);
        } catch (IOException e) {
            System.err.println("❌ Lỗi khởi động Web Server: " + e.getMessage());
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            System.out.println("🛑 Web Admin Monitor đã dừng.");
        }
    }

    static class DashboardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            File rootDir = ServerConfig.getRootDirectory();

            // Nhận tham số ?path= để duyệt thư mục con
            String query = exchange.getRequestURI().getQuery();
            String currentRelPath = "";
            if (query != null && query.startsWith("path=")) {
                currentRelPath = URLDecoder.decode(query.substring(5), StandardCharsets.UTF_8);
            }

            File currentDir = new File(rootDir, currentRelPath);
            if (!currentDir.getCanonicalPath().startsWith(rootDir.getCanonicalPath()) || !currentDir.exists()) {
                currentDir = rootDir;
                currentRelPath = "";
            }

            File[] files = currentDir.listFiles();
            long totalStorageBytes = getFolderSize(rootDir);

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html lang='vi'><head><meta charset='UTF-8'>");
            html.append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
            html.append("<title>FTP Server - Web Admin Monitor</title>");
            html.append("<style>");
            html.append("body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background: #0b1329; color: #f1f5f9; margin: 0; padding: 25px; }");
            html.append(".container { max-width: 1050px; margin: auto; background: #1e293b; border-radius: 12px; padding: 28px; box-shadow: 0 10px 30px rgba(0,0,0,0.6); }");
            html.append(".header { display: flex; justify-content: space-between; align-items: center; border-bottom: 2px solid #334155; padding-bottom: 18px; margin-bottom: 22px; }");
            html.append("h2 { margin: 0; color: #38bdf8; font-size: 24px; display: flex; align-items: center; gap: 8px; }");
            html.append(".stats-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 15px; margin-bottom: 25px; }");
            html.append(".stat-card { background: #0f172a; padding: 15px 18px; border-radius: 8px; border-left: 4px solid #38bdf8; }");
            html.append(".stat-label { font-size: 12px; color: #94a3b8; text-transform: uppercase; margin-bottom: 4px; }");
            html.append(".stat-val { font-size: 18px; font-weight: bold; color: #fff; }");
            html.append(".section-title { font-size: 16px; color: #e2e8f0; margin: 20px 0 10px 0; font-weight: 600; }");
            html.append(".reg-box { background: #0f172a; padding: 16px; border-radius: 8px; display: flex; gap: 10px; align-items: center; flex-wrap: wrap; margin-bottom: 25px; }");
            html.append(".reg-box input { background: #1e293b; border: 1px solid #475569; color: #fff; padding: 8px 12px; border-radius: 6px; font-size: 13px; }");
            html.append(".btn { background: #2563eb; color: #fff; border: none; padding: 8px 16px; border-radius: 6px; cursor: pointer; font-size: 13px; text-decoration: none; display: inline-block; font-weight: 500; }");
            html.append(".btn:hover { background: #1d4ed8; }");
            html.append(".btn-del { background: #dc2626; padding: 5px 10px; font-size: 12px; }");
            html.append(".btn-del:hover { background: #b91c1c; }");
            html.append(".btn-down { background: #059669; padding: 5px 10px; font-size: 12px; }");
            html.append(".btn-down:hover { background: #047857; }");
            html.append(".path-bar { background: #0f172a; padding: 10px 15px; border-radius: 6px; font-family: monospace; color: #94a3b8; margin-bottom: 15px; font-size: 13px; }");
            html.append("table { width: 100%; border-collapse: collapse; text-align: left; }");
            html.append("th { background: #334155; color: #cbd5e1; padding: 12px; font-size: 13px; }");
            html.append("td { padding: 12px; border-bottom: 1px solid #334155; font-size: 13px; }");
            html.append("tr:hover { background: #273549; }");
            html.append("a { color: #38bdf8; text-decoration: none; }");
            html.append("a:hover { text-decoration: underline; }");
            html.append("</style></head><body>");

            html.append("<div class='container'>");

            // Header
            html.append("<div class='header'>");
            html.append("<h2>🖥️ FTP Server Web Management Console</h2>");
            html.append("<span style='background: #059669; color: white; padding: 6px 14px; border-radius: 20px; font-size: 12px; font-weight: bold;'>● Máy chủ đang hoạt động</span>");
            html.append("</div>");

            // 1. Thống kê nhanh
            html.append("<div class='stats-grid'>");
            html.append("<div class='stat-card'><div class='stat-label'>Cổng FTP (Control)</div><div class='stat-val'>Port ").append(ServerConfig.CONTROL_PORT).append("</div></div>");
            html.append("<div class='stat-card'><div class='stat-label'>Cổng Web Quản trị</div><div class='stat-val'>Port 8008</div></div>");
            html.append("<div class='stat-card'><div class='stat-label'>Tổng dung lượng lưu trữ</div><div class='stat-val'>").append(formatBytes(totalStorageBytes)).append("</div></div>");
            html.append("<div class='stat-card'><div class='stat-label'>Thư mục gốc vật lý</div><div class='stat-val' style='font-size: 12px; font-family: monospace;'>").append(rootDir.getName()).append("</div></div>");
            html.append("</div>");

            // 2. Khu vực Quản trị viên thêm tài khoản nhanh
            html.append("<div class='section-title'>👤 Quản trị tài khoản FTP (Tạo User & Cấp thư mục riêng)</div>");
            html.append("<form class='reg-box' action='/create-user' method='POST'>");
            html.append("<input type='text' name='username' placeholder='Tên tài khoản mới...' required />");
            html.append("<input type='password' name='password' placeholder='Mật khẩu...' required />");
            html.append("<button type='submit' class='btn'>➕ Thêm tài khoản mới</button>");
            html.append("<span style='color: #64748b; font-size: 12px;'>* Server sẽ tự động cấp kho riêng: ./ftp_storage_server/users/&lt;user&gt;</span>");
            html.append("</form>");

            // 3. Khung duyệt & quản lý file trên ổ đĩa Server
            html.append("<div class='section-title'>📁 Quản trị Kho lưu trữ tập trung (Storage File Manager)</div>");
            String displayPath = "/" + currentRelPath.replace('\\', '/');
            html.append("<div class='path-bar'>Vị trí hiện tại: <span style='color: #38bdf8; font-weight: bold;'>").append(displayPath).append("</span></div>");

            html.append("<table>");
            html.append("<tr><th>Tên file / Thư mục</th><th>Dung lượng</th><th>Thời gian sửa đổi</th><th>Thao tác quản trị</th></tr>");

            // Nút lùi về thư mục cha
            if (!currentRelPath.isEmpty()) {
                File parent = currentDir.getParentFile();
                String parentRelPath = "";
                if (parent != null && parent.getCanonicalPath().startsWith(rootDir.getCanonicalPath())) {
                    parentRelPath = parent.getCanonicalPath().substring(rootDir.getCanonicalPath().length()).replace('\\', '/');
                    if (parentRelPath.startsWith("/")) parentRelPath = parentRelPath.substring(1);
                }
                html.append("<tr><td colspan='4'><a href='/?path=").append(parentRelPath).append("'>⬅️ .. (Lùi lại cấp trước)</a></td></tr>");
            }

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            if (files != null && files.length > 0) {
                for (File f : files) {
                    String subRel = currentRelPath.isEmpty() ? f.getName() : currentRelPath + "/" + f.getName();
                    String lastMod = sdf.format(new Date(f.lastModified()));
                    html.append("<tr>");
                    if (f.isDirectory()) {
                        html.append("<td>📁 <a href='/?path=").append(subRel).append("'><strong>").append(f.getName()).append("</strong></a></td>");
                        html.append("<td>Thư mục</td>");
                        html.append("<td>").append(lastMod).append("</td>");
                        html.append("<td><a class='btn' style='padding: 4px 8px; font-size: 11px;' href='/?path=").append(subRel).append("'>Mở xem</a></td>");
                    } else {
                        html.append("<td>📄 ").append(f.getName()).append("</td>");
                        html.append("<td>").append(formatBytes(f.length())).append("</td>");
                        html.append("<td>").append(lastMod).append("</td>");
                        html.append("<td>");
                        html.append("<a class='btn btn-down' href='/download?path=").append(subRel).append("'>⬇ Tải về</a> ");
                        html.append("<a class='btn btn-del' onclick=\"return confirm('Quản trị viên có chắc chắn muốn xóa file này vĩnh viễn trên Server?');\" href='/delete?path=").append(subRel).append("'>🗑 Xóa</a>");
                        html.append("</td>");
                    }
                    html.append("</tr>");
                }
            } else {
                html.append("<tr><td colspan='4' style='text-align: center; color: #64748b; padding: 20px;'>Thư mục này hiện đang trống</td></tr>");
            }

            html.append("</table>");
            html.append("</div></body></html>");

            byte[] bytes = html.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }

        private long getFolderSize(File folder) {
            long length = 0;
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) length += file.length();
                    else length += getFolderSize(file);
                }
            }
            return length;
        }

        private String formatBytes(long bytes) {
            if (bytes < 1024) return bytes + " B";
            if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
            if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
            return String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
        }
    }

    // 1. Tải file từ Server về qua Web
    static class DownloadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            if (query != null && query.startsWith("path=")) {
                String relPath = URLDecoder.decode(query.substring(5), StandardCharsets.UTF_8);
                File file = new File(ServerConfig.getRootDirectory(), relPath);

                if (file.exists() && file.isFile() && file.getCanonicalPath().startsWith(ServerConfig.getRootDirectory().getCanonicalPath())) {
                    exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + file.getName() + "\"");
                    exchange.getResponseHeaders().set("Content-Type", "application/octet-stream");
                    exchange.sendResponseHeaders(200, file.length());

                    try (InputStream is = new FileInputStream(file); OutputStream os = exchange.getResponseBody()) {
                        byte[] buffer = new byte[4096];
                        int count;
                        while ((count = is.read(buffer)) != -1) {
                            os.write(buffer, 0, count);
                        }
                    }
                    return;
                }
            }
            String notFound = "404 Not Found";
            exchange.sendResponseHeaders(404, notFound.length());
            exchange.getResponseBody().write(notFound.getBytes());
            exchange.getResponseBody().close();
        }
    }

    // 2. Quản trị viên xóa file trực tiếp trên Server qua Web
    static class DeleteHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            String redirectPath = "/";
            if (query != null && query.startsWith("path=")) {
                String relPath = URLDecoder.decode(query.substring(5), StandardCharsets.UTF_8);
                File file = new File(ServerConfig.getRootDirectory(), relPath);

                if (file.exists() && file.isFile() && file.getCanonicalPath().startsWith(ServerConfig.getRootDirectory().getCanonicalPath())) {
                    File parent = file.getParentFile();
                    file.delete();
                    if (parent != null && parent.getCanonicalPath().startsWith(ServerConfig.getRootDirectory().getCanonicalPath())) {
                        String parentRel = parent.getCanonicalPath().substring(ServerConfig.getRootDirectory().getCanonicalPath().length()).replace('\\', '/');
                        if (parentRel.startsWith("/")) parentRel = parentRel.substring(1);
                        if (!parentRel.isEmpty()) redirectPath = "/?path=" + parentRel;
                    }
                }
            }
            exchange.getResponseHeaders().set("Location", redirectPath);
            exchange.sendResponseHeaders(302, -1);
        }
    }

    // 3. Quản trị viên tạo tài khoản mới từ Web
    static class CreateUserHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8);
                BufferedReader br = new BufferedReader(isr);
                String formData = br.readLine();

                if (formData != null) {
                    String[] pairs = formData.split("&");
                    String user = "";
                    String pass = "";
                    for (String pair : pairs) {
                        String[] kv = pair.split("=");
                        if (kv.length == 2) {
                            if ("username".equals(kv[0])) user = URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                            if ("password".equals(kv[0])) pass = URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                        }
                    }
                    if (!user.isEmpty() && !pass.isEmpty()) {
                        UserManager.registerUser(user, pass);
                    }
                }
            }
            exchange.getResponseHeaders().set("Location", "/");
            exchange.sendResponseHeaders(302, -1);
        }
    }
}