# GEMINI.md — Bộ Quy Tắc Thực Thi Bắt Buộc Cho AI Agent (NgocRongBaKhi)

> **Chốt chặn phạm vi (Read-Only Legacy):** Toàn bộ các thư mục nằm ngoài `NgocRongBaKhi/` (`ToolCaiGameV3/`, `PRJ_2Tab_550K/`, `GEMINI.md` gốc...) chỉ dùng để đối chiếu **read-only** — **TUYỆT ĐỐI KHÔNG sửa, xóa hay di chuyển** bất kỳ file nào trong đó. Chỉ làm việc bên trong `NgocRongBaKhi/`.
> **Phạm vi dự án:** `server/` (Java 21 Maven Server), `web/` (PHP 8.x MVC Web Portal & Admin), `client/` (Unity C# — vùng cấm sửa), `database/` (`schema/` + `migrations/`).
> **Single Source of Truth:** Toàn bộ cấu trúc CSDL dựa trên `database/schema/nrobakhi_common.sql` (58 bảng) và `database/schema/nrobakhi_sv1.sql` (5 bảng). Luôn `grep` trực tiếp `CREATE TABLE` trong 2 file này trước khi viết SQL — tuyệt đối không bịa bảng/cột.

## 1. Giao Thức Ngữ Cảnh & Tiết Kiệm Token
- **CẤM đọc nguyên file** với các file ≥ 500 dòng (`BossesData.java`, `NPoint.java`, `Player.java`, `Service.java`, `database/schema/nrobakhi_common.sql`...). Luôn dùng `grep` từ khóa hoặc đọc đúng khoảng dòng cần thiết.
- **Cô lập ngữ cảnh:** Làm task Web không đọc file Java (trừ khi đụng đồng bộ); làm task Java không đọc file Web. Không đụng vào `client/`.

## 2. Phạm Vi Thực Thi & Kỷ Luật Viết Code
- **Đúng 100% yêu cầu (Zero-Invention):** Chỉ sửa đúng phần phục vụ task. Cấm tự đẻ task phụ, đổi tên biến/hàm không liên quan, format lại cả file gây nhiễu diff, hay bịa bảng/cột/ID không có trong DB.
- **Thực thi trước — không thuyết giáo:** Viết code chạy được ngay trên kiến trúc hiện có.
- **Sửa chọn lọc & toàn vẹn (Surgical Edit):** Với file > 150 dòng, sửa theo khối dòng. **CẤM** viết comment cắt cụt (`// ... giữ nguyên ...`, `// existing code`).
- **Chuẩn file & lỗi:** Mọi file dùng **UTF-8 (no BOM)**. **CẤM** nuốt ngoại lệ (`catch (Exception ignored) {}`) — phải xử lý nguyên nhân gốc và dùng guard clauses.
- **Cấm hardcode:** Không ghi cứng IP, port, tài khoản DB hay secret trong code; đọc qua `server/Config.properties` (Java) hoặc `web/.env` / `web/config/app.json` (Web).
- **An toàn SQL:** Tuyệt đối **KHÔNG** tự ý import/chạy file `.sql` vào DB đang chạy và **KHÔNG** sửa tay file dump trong `database/schema/`. Mọi migration mới đặt tại `database/migrations/` theo chuẩn `YYYY_MM_DD_NN_<mo_ta>.sql` (idempotent). Không chạy `DELETE FROM` không có `WHERE` xác định.

## 3. Chốt Chặn Riêng Cho Java Server (`server/`)
- **Build & Dependency (Maven + JDK 21):** Quản lý thư viện qua `server/pom.xml`. Mọi class ngoại package phải `import` tường minh ở đầu file — **CẤM** inline FQN trong thân code và cấm `import .*` bừa bãi.
- **Giao thức nhị phân bất biến:** Không đổi kiểu dữ liệu (`writeByte`/`Short`/`Int`/`UTF`), thứ tự ghi trong `Message`, hay phân nhánh `session.version`.
- **Đa luồng & vòng lặp game:**
  - Không tạo `new Thread` + `Thread.sleep` trong skill/pet/event; không gọi `map.run()` (game loop điều phối tập trung ở `Manager.initMap()`).
  - Duyệt danh sách `players`/`mobs`/`items` trong `Zone`/`Map` phải duyệt ngược (`for (int i = size - 1; i >= 0; i--)`) kèm check `null`.
  - Mọi giao dịch (`Trade`, `ShopService`, `ConsignShopService`, `InventoryService`) phải nguyên tử và khóa `synchronized` / `PlayerLockManager` để chống dup.
- **Toàn vẹn dữ liệu & biên số:** `item.itemOptions` không bao giờ `null` (khởi tạo `new ArrayList<>()`). Kiểm tra trần vàng `getLimitGold()` / `LIMIT_GOLD_MAX` (tránh tràn số âm), dùng `long` cho tiềm năng/sức mạnh, kiểm tra `size >= N` trước khi đọc/ghi mảng JSON `player`.

## 4. Chốt Chặn Riêng Cho Web Portal (`web/`)
- **Chuẩn PHP 8.x MVC:** 100% file trong `web/app/` và `web/tests/` có `declare(strict_types=1);` chuẩn `@PSR12`. **0 `SELECT *`**, **0 SQL trong Controller/Middleware**, không dùng superglobals ngoài `app/Core/`.
- **CSP & Bảo mật:** Cấm inline `<script>` thực thi và thuộc tính `on*` trong `views/`. Truyền dữ liệu PHP → JS qua `<script type="application/json">` hoặc `data-*`. Không lộ raw ID nội bộ; bảo vệ admin bằng `AdminMiddleware` + Admin PIN và `RateLimitMiddleware::adminWrite()`.
- **Đồng bộ Game (`GameServerBridge` ↔ `LocalAdminApi`):**
  - Dữ liệu gameplay/nội dung dùng cơ chế chờ đồng bộ thủ công `GameSyncQueue::syncOrQueue()`.
  - Tác vụ tiền tệ/tài khoản/bảo trì giữ đồng bộ tức thời kèm `idempotency_key`.

## 5. Kiểm Chứng Tự Động (Definition of Done)
- **Java Server:** `cd server && mvn clean compile` (hoặc `mvn clean package` tạo `target/NroBaKhiServer.jar`).
- **Web Portal:** `cd web && composer analyse && composer test`, và `node --check` trên các file JS đã sửa.
