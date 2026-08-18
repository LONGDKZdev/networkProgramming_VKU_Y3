#  Custom Multi-Threaded FTP Server with Web Dashboard Monitor

Dự án xây dựng máy chủ **FTP Server đa luồng (Multi-threaded)** viết bằng Java Socket thuần tuân thủ giao thức chuẩn **RFC 959**, tích hợp **Web Monitoring Dashboard** phục vụ quản lý và giám sát kho lưu trữ trực tiếp trên trình duyệt.

---

##  Tính năng chính

### 1. FTP Server Core (Port 2121)
- **Kiến trúc đa luồng (Multi-threading):** Tối ưu hóa hiệu năng và quản lý kết nối đồng thời thông qua `ExecutorService` (Thread Pool).
- **Mô hình Command Pattern:** Tách biệt module hóa toàn bộ logic xử lý lệnh (`USER`, `PASS`, `PWD`, `CWD`, `CDUP`, `TYPE`, `PASV`, `PORT`, `LIST`, `RETR`, `STOR`, `DELE`, `QUIT`).
- **Hỗ trợ đầy đủ 2 chế độ truyền tải dữ liệu:**
    - **Active Mode (`PORT`):** Khởi tạo socket chủ động từ server tới client.
    - **Passive Mode (`PASV`):** Mở dynamic data port để client kết nối vào, hỗ trợ vượt NAT/Firewall.
- **Bảo mật thư mục:** Tích hợp bộ kiểm soát đường dẫn thực tế (`Canonical Path Verification`) ngăn chặn triệt để tấn công vượt cấp thư mục (Directory Traversal Attack).
- **Tương thích cao:** Kiểm thử thành công 100% trên cả công cụ dòng lệnh (Windows CMD, PowerShell) và ứng dụng FTP Client đồ họa chuyên dụng (**FileZilla Client**).

### 2. Web Storage Dashboard (Port 8008)
- Nhúng máy chủ Web siêu nhẹ dựa trên `com.sun.net.httpserver` mà không cần phụ thuộc thư viện bên thứ ba.
- Giao diện trực quan (Modern Dark UI) hiển thị trạng thái server thời gian thực.
- Cho phép duyệt cây thư mục và tải file trực tiếp qua giao thức HTTP.

---

## 🛠️ Cấu trúc dự án

```text
src/main/java/org/vku/
├── auth/                       # Quản lý tài khoản & phân quyền
│   ├── User.java
│   └── UserManager.java
├── command/                    # Triển khai mô hình Command Pattern
│   ├── impl/
│   │   ├── AuthCommands/       # USER, PASS, QUIT
│   │   ├── DirectoryCommands/  # PWD, CWD, CDUP
│   │   └── TransferCommands/   # TYPE, PASV, PORT, LIST, RETR, STOR, DELE
│   ├── CommandFactory.java
│   └── FTPCommand.java
├── config/                     # Cấu hình cổng, kích thước luồng & Root Dir
│   └── ServerConfig.java
├── data/                       # Quản lý kênh truyền Data Socket (Active/Passive)
│   └── DataConnection.java
├── server/                     # Bộ điều phối kết nối Socket & HTTP Server
│   ├── ClientHandler.java
│   ├── FTPServer.java
│   └── WebServer.java
├── session/                    # Lưu trữ trạng thái phiên làm việc của từng Client
│   └── ClientSession.java
├── util/                       # Bộ mã phản hồi RFC 959 & tiện ích bảo mật file
│   ├── FileUtils.java
│   └── FTPReply.java
└── Main.java                   # Điểm khởi chạy kép (Dual-run FTP + Web)
```

---
##  Hướng dẫn cài đặt và sử dụng

### 1. Yêu cầu môi trường
- **Java Development Kit (JDK):** Phiên bản 17 trở lên.
- **IDE:** IntelliJ IDEA / Eclipse / VS Code.

### 2. Khởi chạy Server
Chạy trực tiếp hàm `main` tại file `src/main/java/org/vku/Main.java`. 
Console sẽ hiển thị:
```text
=================================================
 FTP Server đang chạy tại Port: 2121
 Thư mục gốc: E:/.../FTPServer_Storage
=================================================
 Web Dashboard đang chạy tại: http://localhost:8008
```

### 3. Kết nối kiểm thử

#### A. Qua Trình duyệt Web
Mở trình duyệt và truy cập: `http://localhost:8008`

#### B. Qua FileZilla Client
- **Host:** `127.0.0.1`
- **Username:** `admin` *(hoặc `anonymous`)*
- **Password:** `123456` *(anonymous bỏ trống)*
- **Port:** `2121`
- Nhấn **Quickconnect** để bắt đầu thao tác kéo-thả file.

#### C. Qua Windows Command Prompt (CMD)
```cmd
ftp
open 127.0.0.1 2121
User: admin
Password: 123456
```
Các lệnh cơ bản: `dir`, `ls`, `cd [folder]`, `pwd`, `get [file]`, `delete [file]`, `quit`.

---

##  Mã phản hồi FTP (RFC 959 Response Codes)

| Code | Status Message | Ý nghĩa |
| :--- | :--- | :--- |
| **`220`** | Service ready for new user | Máy chủ sẵn sàng nhận kết nối điều khiển. |
| **`331`** | User name okay, need password | Tên đăng nhập hợp lệ, yêu cầu mật khẩu. |
| **`230`** | User logged in, proceed | Xác thực thành công. |
| **`257`** | "..." is current directory | Trả về thông tin đường dẫn thư mục hiện hành. |
| **`150`** | Opening data connection | Đang khởi tạo kênh truyền tải dữ liệu. |
| **`226`** | Closing data connection | Hoàn tất truyền nhận dữ liệu thành công. |
| **`530`** | Not logged in | Sai thông tin xác thực hoặc chưa đăng nhập. |
| **`550`** | Requested action not taken | File không tồn tại hoặc bị từ chối truy cập. |

