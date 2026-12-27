# NgocRongBaKhi Operations (`ops/`)

Bộ công cụ vận hành chuẩn production cho monorepo **NgocRongBaKhi** (Java 21 Game Server + MySQL/MariaDB + PHP 8.x WebBaKhi).

## Cấu trúc thư mục

```text
ops/
├── README.md                     # Tài liệu vận hành nhanh (file này)
├── GO_LIVE_CHECKLIST.md          # Checklist Go-Live, Firewall, Nginx/Apache, SSL
├── backup.env.example            # Mẫu cấu hình backup/restore (không chứa secret thật)
├── server/
│   ├── start_server.bat          # Khởi chạy NroBaKhiServer.jar trên Windows
│   ├── start_server.sh           # Khởi chạy NroBaKhiServer.jar trên Linux (ZGC/G1GC, graceful SIGTERM)
│   └── nrobakhi-server.service   # Unit systemd chạy daemon trên Ubuntu/Debian VPS
└── db/
    ├── backup_mysql.sh           # Backup tự động Linux (cron) -> .sql.gz + xoay vòng 14 ngày
    ├── backup_mysql.ps1          # Backup tự động Windows (Task Scheduler) -> .zip + xoay vòng 14 ngày
    └── restore_mysql.sh          # Phục hồi an toàn từ .sql.gz (có bước xác nhận)
```

## 1. Khởi chạy Game Server

### Windows (Dev / Windows Server)
1. Đảm bảo đã build artifact: `cd server && mvn clean package`
2. Tạo `server/Config.properties` từ `server/Config.properties.example` (điền DB + `admin.api.secret`).
3. Chạy:
```cmd
ops\server\start_server.bat
```
Có thể tùy chỉnh RAM/GC qua biến môi trường trước khi chạy:
```cmd
set JVM_XMS=2G
set JVM_XMX=6G
ops\server\start_server.bat
```

### Linux (Ubuntu/Debian VPS + systemd)
1. Cấp quyền thực thi cho script:
```bash
chmod +x ops/server/start_server.sh ops/db/backup_mysql.sh ops/db/restore_mysql.sh
```
2. Cài đặt service `systemd`:
```bash
sudo cp ops/server/nrobakhi-server.service /etc/systemd/system/
# Chỉnh đường dẫn /opt/nrobakhi và User/Group trong file service nếu cần
sudo systemctl daemon-reload
sudo systemctl enable --now nrobakhi-server
```
3. Theo dõi log & quản lý dịch vụ:
```bash
sudo systemctl status nrobakhi-server
sudo journalctl -u nrobakhi-server -f
sudo systemctl restart nrobakhi-server
```

## 2. Backup & Restore CSDL

### Thiết lập cấu hình (bắt buộc)
```bash
cp ops/backup.env.example ops/backup.env
chmod 600 ops/backup.env
# Điền DB_USER, DB_PASS, BACKUP_DIR trong ops/backup.env (file này bị .gitignore chặn)
```

### Backup tự động trên Linux (`cron`)
Chạy thủ công kiểm tra trước:
```bash
./ops/db/backup_mysql.sh
```
Thêm lịch chạy mỗi ngày lúc 03:30 sáng (`crontab -e`):
```cron
30 3 * * * /opt/nrobakhi/ops/db/backup_mysql.sh >> /var/log/nrobakhi-backup.log 2>&1
```

### Backup tự động trên Windows (Task Scheduler)
Chạy thủ công kiểm tra trước:
```powershell
powershell -ExecutionPolicy Bypass -File ops\db\backup_mysql.ps1
```
Đặt lịch trong **Task Scheduler** chạy hàng ngày với Action:
- Program/script: `powershell.exe`
- Arguments: `-NoProfile -ExecutionPolicy Bypass -File "D:\NgocRongBaKhi\NgocRongBaKhi\ops\db\backup_mysql.ps1"`

### Phục hồi CSDL trên Linux
> **Lưu ý:** Luôn dừng `nrobakhi-server` trước khi restore `nrobakhi_sv1` để tránh ghi đè dữ liệu người chơi đang online.
```bash
sudo systemctl stop nrobakhi-server
./ops/db/restore_mysql.sh nrobakhi_sv1 /var/backups/nrobakhi/nrobakhi_sv1_YYYYMMDD_HHMMSS.sql.gz
sudo systemctl start nrobakhi-server
```
