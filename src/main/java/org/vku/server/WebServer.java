package org.vku.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.vku.config.ServerConfig;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public class WebServer {
    private final int port;
    private HttpServer server;

    public WebServer(int port) {
        this.port = port;
    }

    public void start() {
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);

            // Đăng ký các route xử lý
            server.createContext("/", new DashboardHandler());
            server.createContext("/download", new DownloadHandler());

            server.setExecutor(null);
            server.start();
            System.out.println("🌐 Web Dashboard đang chạy tại: http://localhost:" + port);
        } catch (IOException e) {
            System.err.println("❌ Lỗi khởi động Web Server: " + e.getMessage());
        }
    }

    static class DashboardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            File rootDir = ServerConfig.getRootDirectory();

            // Xử lý duyệt thư mục con qua tham số ?path=...
            String query = exchange.getRequestURI().getQuery();
            String currentRelPath = "";
            if (query != null && query.startsWith("path=")) {
                currentRelPath = URLDecoder.decode(query.substring(5), StandardCharsets.UTF_8);
            }

            File currentDir = new File(rootDir, currentRelPath);
            // Bảo vệ chống leo thang thư mục
            if (!currentDir.getCanonicalPath().startsWith(rootDir.getCanonicalPath()) || !currentDir.exists()) {
                currentDir = rootDir;
                currentRelPath = "";
            }

            File[] files = currentDir.listFiles();

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
            html.append("<title>FTP Server Dashboard</title>");
            html.append("<style>");
            html.append("body { font-family: 'Segoe UI', Arial, sans-serif; background: #0f172a; color: #f8fafc; margin: 0; padding: 40px 20px; }");
            html.append(".container { max-width: 900px; margin: auto; background: #1e293b; border-radius: 12px; padding: 24px; box-shadow: 0 10px 25px rgba(0,0,0,0.5); }");
            html.append(".header { display: flex; justify-content: space-between; align-items: center; border-bottom: 1px solid #334155; padding-bottom: 16px; margin-bottom: 20px; }");
            html.append("h2 { margin: 0; color: #38bdf8; font-size: 24px; }");
            html.append(".badge { background: #059669; color: #fff; padding: 4px 10px; border-radius: 20px; font-size: 13px; font-weight: bold; }");
            html.append(".path-bar { background: #0f172a; padding: 10px 14px; border-radius: 6px; font-family: monospace; color: #94a3b8; margin-bottom: 20px; font-size: 14px; }");
            html.append("table { width: 100%; border-collapse: collapse; text-align: left; }");
            html.append("th { background: #334155; color: #cbd5e1; padding: 12px; font-size: 14px; }");
            html.append("td { padding: 12px; border-bottom: 1px solid #334155; font-size: 14px; }");
            html.append("tr:hover { background: #273549; }");
            html.append("a { color: #38bdf8; text-decoration: none; font-weight: 500; }");
            html.append("a:hover { text-decoration: underline; }");
            html.append(".btn-download { background: #2563eb; color: #fff; padding: 6px 12px; border-radius: 6px; font-size: 12px; }");
            html.append("</style></head><body>");

            html.append("<div class='container'>");
            html.append("<div class='header'>");
            html.append("<h2>📁 FTP Storage Web Monitor</h2>");
            html.append("<span class='badge'>FTP Port: ").append(ServerConfig.CONTROL_PORT).append(" - Online</span>");
            html.append("</div>");

            String displayPath = "/" + currentRelPath.replace('\\', '/');
            html.append("<div class='path-bar'>Vị trí hiện tại: <span style='color: #f8fafc;'>").append(displayPath).append("</span></div>");

            html.append("<table>");
            html.append("<tr><th>Tên file / Thư mục</th><th>Kích thước</th><th>Hành động</th></tr>");

            // Nút quay lại thư mục cha nếu đang ở thư mục con
            if (!currentRelPath.isEmpty()) {
                File parent = currentDir.getParentFile();
                String parentRelPath = "";
                if (parent != null && parent.getCanonicalPath().startsWith(rootDir.getCanonicalPath())) {
                    parentRelPath = parent.getCanonicalPath().substring(rootDir.getCanonicalPath().length()).replace('\\', '/');
                    if (parentRelPath.startsWith("/")) parentRelPath = parentRelPath.substring(1);
                }
                html.append("<tr><td><a href='/?path=").append(parentRelPath).append("'>⬅️ .. (Lùi lại)</a></td><td>--</td><td>--</td></tr>");
            }

            if (files != null && files.length > 0) {
                for (File f : files) {
                    String subRel = currentRelPath.isEmpty() ? f.getName() : currentRelPath + "/" + f.getName();
                    html.append("<tr>");
                    if (f.isDirectory()) {
                        html.append("<td>📁 <a href='/?path=").append(subRel).append("'><strong>").append(f.getName()).append("</strong></a></td>");
                        html.append("<td>Thư mục</td>");
                        html.append("<td><a href='/?path=").append(subRel).append("'>Mở</a></td>");
                    } else {
                        html.append("<td>📄 ").append(f.getName()).append("</td>");
                        html.append("<td>").append(f.length()).append(" B</td>");
                        html.append("<td><a class='btn-download' href='/download?path=").append(subRel).append("'>Tải xuống</a></td>");
                    }
                    html.append("</tr>");
                }
            } else {
                html.append("<tr><td colspan='3' style='text-align: center; color: #64748b;'>Thư mục trống</td></tr>");
            }

            html.append("</table></div></body></html>");

            byte[] bytes = html.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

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
}