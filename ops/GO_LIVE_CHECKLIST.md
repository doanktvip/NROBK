# NgocRongBaKhi — Production Go-Live Checklist

Checklist chuẩn hóa trước khi mở máy chủ công khai (Ubuntu/Debian VPS hoặc Windows Server).

---

## 1. Bảo mật & Bí mật cấu hình
- [ ] Tạo `server/Config.properties` từ `Config.properties.example`:
  - Không dùng `root` rỗng mật khẩu; tạo user MySQL riêng cho game server (chỉ cấp quyền trên `nrobakhi_common` và `nrobakhi_sv1`).
  - Đặt `admin.api.host=127.0.0.1` (tuyệt đối **không** bind `0.0.0.0` cho cổng `14446`).
  - Sinh `admin.api.secret` ngẫu nhiên ≥ 32 ký tự (`openssl rand -hex 32`) và đặt **trùng khớp 100%** với `ADMIN_API_SECRET` trong `web/.env`.
- [ ] Tạo `web/.env` từ `web/.env.example`:
  - `APP_ENV=production`, `APP_DEBUG=false`.
  - Đổi toàn bộ mật khẩu mặc định, khóa phiên, và Admin PIN.
- [ ] Tạo `ops/backup.env` từ `ops/backup.env.example` và đặt quyền `chmod 600 ops/backup.env`.
- [ ] Xác nhận `git status` không theo dõi các file chứa secret (`Config.properties`, `web/.env`, `ops/backup.env`).

## 2. Cơ sở dữ liệu (MySQL 8 / MariaDB 10.6+)
- [ ] Tạo 2 database `nrobakhi_common` và `nrobakhi_sv1` với charset `utf8mb4` / collation `utf8mb4_unicode_ci`.
- [ ] Import sạch `database/schema/nrobakhi_common.sql` (59 bảng) và `database/schema/nrobakhi_sv1.sql` (5 bảng) — tổng 64 bảng.
- [ ] Cập nhật cột user/password kết nối DB từng máy chủ trong bảng `servers` (tuyệt đối không để `root` hoặc mật khẩu rỗng).
- [ ] Áp dụng toàn bộ migration mới trong `database/migrations/` (nếu có) theo thứ tự tên file.
- [ ] Chạy thử `./ops/db/backup_mysql.sh` (hoặc `ops\db\backup_mysql.ps1`) và xác nhận file nén tạo ra khác 0 byte.
- [ ] Lên lịch backup tự động hàng ngày (cron / Task Scheduler) + đồng bộ bản sao off-site (S3 / R2 / máy khác).

## 3. Firewall (`ufw` / Windows Firewall)
Chỉ mở các cổng thực sự cần thiết ra Internet:

| Cổng | Giao thức | Phạm vi mở | Mục đích |
| :--- | :--- | :--- | :--- |
| `22` | TCP | Chỉ IP quản trị | SSH (tắt PasswordAuthentication, dùng SSH key) |
| `80` / `443` | TCP | Công khai (`0.0.0.0/0`) | Web Portal & Admin (HTTP redirect -> HTTPS) |
| `14445` | TCP | Công khai (`0.0.0.0/0`) | Game Server Socket (Unity Client kết nối) |
| `14446` | TCP | **CHẶN NGOÀI** (`127.0.0.1` only) | `LocalAdminApi` (chỉ WebBaKhi nội bộ gọi) |
| `3306` | TCP | **CHẶN NGOÀI** (`127.0.0.1` only) | MySQL/MariaDB |

Ví dụ thiết lập nhanh `ufw` trên Ubuntu:
```bash
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw allow OpenSSH
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw allow 14445/tcp
sudo ufw deny 14446/tcp
sudo ufw deny 3306/tcp
sudo ufw enable
sudo ufw status verbose
```

## 4. Web Server (Nginx + PHP-FPM) & SSL (Let's Encrypt)
- [ ] Trỏ `root` (DocumentRoot) vào **`/opt/nrobakhi/web/public`** — tuyệt đối không trỏ vào thư mục cha `web/` (tránh lộ `.env`, `app/`, `vendor/`).
- [ ] Chặn truy cập trực tiếp file ẩn (`location ~ /\. { deny all; }`).
- [ ] Cấu hình Nginx mẫu:
```nginx
server {
    listen 80;
    server_name example.com www.example.com;
    return 301 https://$host$request_uri;
}

server {
    listen 443 ssl http2;
    server_name example.com www.example.com;

    root /opt/nrobakhi/web/public;
    index index.php;

    ssl_certificate     /etc/letsencrypt/live/example.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/example.com/privkey.pem;

    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header Referrer-Policy "strict-origin-when-cross-origin" always;

    location / {
        try_files $uri $uri/ /index.php?$query_string;
    }

    location ~* ^/(uploads|downloads)/.*\.(php|phtml|php3|php4|php5|php7|php8|phar|pl|py|cgi|sh)$ {
        deny all;
    }

    location ~ \.php$ {
        include snippets/fastcgi-php.conf;
        fastcgi_pass unix:/run/php/php8.2-fpm.sock;
    }

    location ~ /\. {
        deny all;
    }
}
```
- [ ] Cấp chứng chỉ SSL bằng Certbot (`sudo certbot --nginx -d example.com -d www.example.com`) và kiểm tra tự gia hạn (`sudo certbot renew --dry-run`).

## 5. Build, Chạy thử & Kiểm chứng Smoke Test cuối
- [ ] Build & test Java Server:
  ```bash
  cd server && mvn clean test package
  ```
- [ ] Kiểm tra chất lượng Web Portal trên CI/staging:
  ```bash
  cd web && composer install && composer analyse && composer test
  ```
- [ ] Cài đặt phụ thuộc Web Portal trên production (không cài dev dependencies):
  ```bash
  cd web && composer install --no-dev --optimize-autoloader
  ```
- [ ] Khởi động `nrobakhi-server` (systemd hoặc `start_server.bat`) và soi log:
  - Xác nhận nạp đủ toàn bộ bảng `nrobakhi_common` + `nrobakhi_sv1` (0 `SQLException`, 0 `NullPointerException`).
  - Xác nhận `Server initialized and listening on port 14445`.
  - Xác nhận `LocalAdminApi initialized and listening on http://127.0.0.1:14446/api/admin` (không có cảnh báo `admin.api.secret is empty`).
- [ ] Kiểm tra cầu đồng bộ Web Admin (`/admin`):
  - Health hiển thị **Online**.
  - Thử sửa 1 bản ghi (task/shop/boss) → bấm **Đồng bộ Game** → xác nhận log server báo `Hot-reloaded ...`.
- [ ] Kiểm tra bằng Unity Client: đăng nhập → tạo nhân vật mới → đánh quái/nhiệm vụ → thoát game → đăng nhập lại xác nhận dữ liệu lưu toàn vẹn.
