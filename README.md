# NgocRongBaKhi Monorepo

Kho mã nguồn thống nhất cho hệ sinh thái **Ngọc Rồng Bá Khí** gồm Java 21 Maven Game Server, PHP 8.x MVC Web Portal/Admin, Unity Client và lược đồ CSDL chuẩn (64 bảng).

## Cấu trúc thư mục

```text
NgocRongBaKhi/
├── server/      # Java 21 Game Server (Maven)
├── web/         # PHP 8.x MVC Web Portal & Admin (WebBaKhi)
├── client/      # Unity C# Client (chỉ đọc khi refactor server/web)
├── database/
│   ├── schema/      # Dump chuẩn gốc (nrobakhi_common.sql — 59 bảng, nrobakhi_sv1.sql — 5 bảng)
│   └── migrations/  # Migration tăng dần theo ngày (YYYY_MM_DD_NN_<mo_ta>.sql)
├── GEMINI.md    # Bộ quy tắc thực thi cho AI Agent
└── .gitignore   # Quy tắc chặn build/secret/asset nặng
```

## Yêu cầu môi trường

- **Java Server:** JDK 21 + Apache Maven 3.9+
- **Web Portal:** PHP 8.x + Composer + Node.js (kiểm tra cú pháp JS)
- **Cơ sở dữ liệu:** MySQL 8.x / MariaDB 10.x (`utf8mb4_unicode_ci`)
- **Client:** Unity Editor (phiên bản tương thích dự án `client/`)

## Lệnh chạy & kiểm chứng nhanh

### 1. Java Server (`server/`)
```cmd
cd server
mvn clean compile
mvn clean package
```
Kết quả đóng gói: `server/target/NroBaKhiServer.jar`.

### 2. Web Portal (`web/`)
```cmd
cd web
composer analyse
composer test
node --check public/assets/js/pages/<ten_file>.js
```

### 3. Cơ sở dữ liệu (`database/`)
- Schema chuẩn gốc nằm tại `database/schema/nrobakhi_common.sql` (59 bảng) và `database/schema/nrobakhi_sv1.sql` (5 bảng) — **Single Source of Truth, không sửa tay**.
- Mọi thay đổi schema/dữ liệu tạo file migration idempotent mới trong `database/migrations/` (xem `database/migrations/README.md`).
