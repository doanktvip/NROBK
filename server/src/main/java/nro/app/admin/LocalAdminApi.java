package nro.app.admin;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import nro.app.AccountLockManager;
import nro.app.AutoMaintenance;
import nro.app.Client;
import nro.app.Maintenance;
import nro.app.Manager;
import nro.app.ServerNotify;
import nro.data.DataGame;
import nro.db.LocalManager;
import nro.db.codec.JsonCodec;
import nro.db.repository.common.BossRepository;
import nro.db.repository.server.PlayerRepository;
import nro.domain.boss.manager.BossSyncService;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.player.StatCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Local HTTP Admin API (default {@code 127.0.0.1:14446}) implementing all 21 endpoints
 * required by WebBaKhi {@code GameServerBridge}, {@code ServerHealthService}, and {@code GameSyncQueue}.
 */
public class LocalAdminApi {

    private static final Logger LOG = LoggerFactory.getLogger(LocalAdminApi.class);
    private static final long IDEMPOTENCY_TTL_MS = 10L * 60L * 1000L; // 10 minutes

    private static volatile LocalAdminApi instance;

    private final boolean enabled;
    private final String host;
    private final int port;
    private final String secret;
    private final long startedAtMs;
    private final Map<String, Long> idempotencyCache = new ConcurrentHashMap<>();

    private HttpServer server;
    private ExecutorService executor;

    public LocalAdminApi(boolean enabled, String host, int port, String secret) {
        this.enabled = enabled;
        this.host = (host == null || host.isBlank()) ? "127.0.0.1" : host.trim();
        this.port = port;
        this.secret = secret == null ? "" : secret.trim();
        this.startedAtMs = System.currentTimeMillis();
    }

    public static LocalAdminApi gI() {
        if (instance == null) {
            synchronized (LocalAdminApi.class) {
                if (instance == null) {
                    instance = new LocalAdminApi(
                            Manager.ADMIN_API_ENABLED,
                            Manager.ADMIN_API_HOST,
                            Manager.ADMIN_API_PORT,
                            Manager.ADMIN_API_SECRET
                    );
                }
            }
        }
        return instance;
    }

    public synchronized void start() throws IOException {
        if (!enabled) {
            LOG.info("LocalAdminApi is disabled by configuration.");
            return;
        }
        if (server != null) {
            return;
        }
        if (secret.isEmpty()) {
            LOG.warn("admin.api.secret is empty! LocalAdminApi will reject all incoming requests with HTTP 401.");
        }
        server = HttpServer.create(new InetSocketAddress(host, port), 0);
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(executor);
        server.createContext("/api/admin", this::handleExchange);
        server.start();
        nro.utils.Logger.success("LocalAdminApi initialized and listening on http://" + host + ":" + getBoundPort() + "/api/admin\n");
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(1);
            server = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
        nro.utils.Logger.log("LocalAdminApi stopped.\n");
    }

    public int getBoundPort() {
        return server != null ? server.getAddress().getPort() : port;
    }

    private void handleExchange(HttpExchange exchange) throws IOException {
        try {
            if (!isAuthorized(exchange)) {
                sendJson(exchange, 401, false, "Unauthorized", null);
                return;
            }
            String method = exchange.getRequestMethod().toUpperCase();
            String path = exchange.getRequestURI().getPath();
            String body;
            try {
                body = readBody(exchange);
            } catch (PayloadTooLargeException ex) {
                sendJson(exchange, 413, false, "Request body exceeds maximum allowed size of 64KB", null);
                return;
            }
            JsonObject payload = JsonCodec.parseObject(body);

            switch (path) {
                // === Operations & Health (4) ===
                case "/api/admin/health" -> {
                    if (!"GET".equals(method)) {
                        sendJson(exchange, 405, false, "Method Not Allowed", null);
                        return;
                    }
                    handleHealth(exchange);
                }
                case "/api/admin/server/config" -> {
                    if (!"POST".equals(method)) {
                        sendJson(exchange, 405, false, "Method Not Allowed", null);
                        return;
                    }
                    handleServerConfig(exchange, payload);
                }
                case "/api/admin/server/maintenance" -> {
                    if (!"POST".equals(method)) {
                        sendJson(exchange, 405, false, "Method Not Allowed", null);
                        return;
                    }
                    handleMaintenance(exchange, payload);
                }
                case "/api/admin/broadcast" -> {
                    if (!"POST".equals(method)) {
                        sendJson(exchange, 405, false, "Method Not Allowed", null);
                        return;
                    }
                    handleBroadcast(exchange, payload);
                }

                // === Account & Player (3) ===
                case "/api/admin/player/kick" -> {
                    if (!"POST".equals(method)) {
                        sendJson(exchange, 405, false, "Method Not Allowed", null);
                        return;
                    }
                    handleKickPlayer(exchange, payload);
                }
                case "/api/admin/player/sync-account" -> {
                    if (!"POST".equals(method)) {
                        sendJson(exchange, 405, false, "Method Not Allowed", null);
                        return;
                    }
                    handleSyncAccount(exchange, payload);
                }
                case "/api/admin/player/send-gift" -> {
                    if (!"POST".equals(method)) {
                        sendJson(exchange, 405, false, "Method Not Allowed", null);
                        return;
                    }
                    handleSendGift(exchange, payload);
                }

                // === 14 Reload Endpoints (GameSyncQueue::MODULES) ===
                case "/api/admin/reload/item-options" -> handlePostReload(exchange, method, "item_options", Manager::reloadItemOptions);
                case "/api/admin/reload/items" -> handleReloadItems(exchange, method, payload);
                case "/api/admin/reload/shops" -> handlePostReload(exchange, method, "shops", Manager::reloadShops);
                case "/api/admin/reload/giftcodes" -> handlePostReload(exchange, method, "giftcodes", Manager::reloadGiftCodes);
                case "/api/admin/reload/recipes" -> handlePostReload(exchange, method, "recipes", Manager::reloadRecipes);
                case "/api/admin/reload/tasks" -> handlePostReload(exchange, method, "tasks", Manager::reloadTasks);
                case "/api/admin/reload/events" -> handlePostReload(exchange, method, "events", Manager::reloadEvents);
                case "/api/admin/events/reset-points" -> {
                    if (!"POST".equals(method)) {
                        sendJson(exchange, 405, false, "Method Not Allowed", null);
                        return;
                    }
                    handleResetEventPoints(exchange);
                }
                case "/api/admin/reload/notifies" -> handlePostReload(exchange, method, "notifies", Manager::reloadNotifies);
                case "/api/admin/reload/bosses" -> handlePostReload(exchange, method, "bosses", Manager::reloadBosses);
                case "/api/admin/boss/respawn" -> {
                    if (!"POST".equals(method)) {
                        sendJson(exchange, 405, false, "Method Not Allowed", null);
                        return;
                    }
                    handleBossRespawn(exchange, payload);
                }
                case "/api/admin/reload/npcs" -> handlePostReload(exchange, method, "npcs", Manager::reloadNpcs);
                case "/api/admin/reload/mob-drops" -> handlePostReload(exchange, method, "mob_drops", Manager::reloadMobDrops);
                case "/api/admin/reload/map-mobs" -> handlePostReload(exchange, method, "map_mobs", Manager::reloadMapMobs);
                case "/api/admin/reload/clan-flags" -> handlePostReload(exchange, method, "clan_flags", Manager::reloadClanFlags);
                case "/api/admin/reload/power-limits" -> handlePostReload(exchange, method, "power_limits", Manager::reloadPowerLimits);
                case "/api/admin/reload/settings" -> handlePostReload(exchange, method, "settings", Manager::reloadSettings);

                default -> sendJson(exchange, 404, false, "Endpoint not found: " + path, null);
            }
        } catch (Exception ex) {
            LOG.error("LocalAdminApi error handling {}", exchange.getRequestURI(), ex);
            sendJson(exchange, 500, false, "Internal server error", null);
        } finally {
            exchange.close();
        }
    }

    private boolean isAuthorized(HttpExchange exchange) {
        if (secret.isEmpty()) {
            return false;
        }
        String headerSecret = exchange.getRequestHeaders().getFirst("X-Admin-Secret");
        if (headerSecret == null || headerSecret.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(
                secret.getBytes(StandardCharsets.UTF_8),
                headerSecret.getBytes(StandardCharsets.UTF_8)
        );
    }

    private void handleResetEventPoints(HttpExchange exchange) throws IOException {
        try {
            for (Player p : Client.gI().getPlayers()) {
                if (p == null) {
                    continue;
                }
                if (p.event != null) {
                    p.event.setEventPoint(0);
                }
                if (p.getSession() != null) {
                    p.getSession().eventPoint = 0;
                }
            }
            LocalManager.executeServerUpdate("UPDATE player SET event_point = 0");
            LOG.info("Reset event_point = 0 for all online players and database.");
            sendJson(exchange, 200, true, "Đã reset điểm sự kiện về 0 cho toàn bộ nhân vật (online & DB).", null);
        } catch (Exception ex) {
            LOG.error("Failed to reset event points", ex);
            sendJson(exchange, 500, false, "Lỗi khi reset điểm sự kiện: " + ex.getMessage(), null);
        }
    }

    private void handleBossRespawn(HttpExchange exchange, JsonObject payload) throws IOException {
        if (!payload.has("boss_id")) {
            sendJson(exchange, 400, false, "Missing boss_id", null);
            return;
        }
        int bossId = JsonCodec.getInt(payload.get("boss_id"), Integer.MIN_VALUE);
        if (bossId == Integer.MIN_VALUE) {
            sendJson(exchange, 400, false, "Invalid boss_id", null);
            return;
        }
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta(bossId);
        if (meta == null) {
            sendJson(exchange, 404, false, "Không tìm thấy boss #" + bossId + " trong bộ nhớ server (hãy Đồng bộ Game trước nếu mới tạo).", null);
            return;
        }
        if (!meta.active()) {
            sendJson(exchange, 400, false, "Boss #" + bossId + " đang ở trạng thái tắt (is_active = 0).", null);
            return;
        }
        if (!BossSyncService.isAutoSpawnEligible(meta)) {
            sendJson(exchange, 400, false, "Boss #" + bossId + " thuộc nhóm phó bản/giải đấu/phụ, không hỗ trợ tạo lại thủ công.", null);
            return;
        }

        String idempotencyKey = JsonCodec.getString(payload.get("idempotency_key"), "").trim();
        if (!idempotencyKey.isEmpty()) {
            purgeExpiredIdempotencyKeys();
            Long prev = idempotencyCache.putIfAbsent(idempotencyKey, System.currentTimeMillis() + IDEMPOTENCY_TTL_MS);
            if (prev != null) {
                JsonObject dup = new JsonObject();
                dup.addProperty("duplicate", true);
                dup.addProperty("boss_id", bossId);
                dup.addProperty("idempotency_key", idempotencyKey);
                sendJson(exchange, 200, true, "Duplicate request ignored (idempotent)", dup);
                return;
            }
        }

        BossSyncService.ForceRespawnResult result = BossSyncService.gI().forceRespawnBoss(bossId);
        if (result == null || result.totalActive() == 0) {
            sendJson(exchange, 500, false, "Không thể tạo lại boss #" + bossId + ".", null);
            return;
        }
        JsonObject data = new JsonObject();
        data.addProperty("duplicate", false);
        data.addProperty("boss_id", result.bossId());
        data.addProperty("respawned", result.respawnedCount());
        data.addProperty("spawned", result.spawnedCount());
        data.addProperty("total", result.totalActive());
        LOG.info("Force respawned boss id={} (respawned={}, spawned={})", bossId, result.respawnedCount(), result.spawnedCount());
        sendJson(exchange, 200, true,
                "Đã tạo lại boss #" + bossId + " (" + result.respawnedCount() + " hồi sinh, " + result.spawnedCount() + " tạo mới).",
                data);
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
        long maxMb = rt.maxMemory() / (1024L * 1024L);

        int onlinePlayers = 0;
        try {
            onlinePlayers = Client.gI().getPlayers().size();
        } catch (Exception ex) {
            LOG.warn("Unable to read online player count", ex);
        }

        JsonObject data = new JsonObject();
        data.addProperty("online_players", onlinePlayers);
        data.addProperty("rate_exp_server", (int) Manager.RATE_EXP_SERVER);
        data.addProperty("max_player", Manager.MAX_PLAYER);
        data.addProperty("maintenance_running", Maintenance.isRunning);
        data.addProperty("maintenance", Maintenance.isRunning);
        data.addProperty("maintenance_countdown", Maintenance.gI().isCountdownActive());
        data.addProperty("maintenance_remaining_seconds", Maintenance.gI().getRemainingSeconds());
        data.addProperty("maintenance_total_seconds", Maintenance.gI().getTotalSeconds());
        data.addProperty("auto_maintenance_enabled", AutoMaintenance.gI().isEnabled());
        data.addProperty("auto_maintenance_time", AutoMaintenance.gI().getScheduledTimeString());
        data.addProperty("vs_item", (int) DataGame.vsItem);
        data.addProperty("uptime_ms", System.currentTimeMillis() - startedAtMs);
        data.addProperty("memory_used_mb", usedMb);
        data.addProperty("memory_max_mb", maxMb);
        data.addProperty("server_id", (int) Manager.SERVER);

        sendJson(exchange, 200, true, "OK", data);
    }

    private void handleServerConfig(HttpExchange exchange, JsonObject payload) throws IOException {
        if (payload.has("rate_exp_server") || payload.has("exp_server")) {
            int rate = payload.has("rate_exp_server")
                    ? JsonCodec.getInt(payload.get("rate_exp_server"), Manager.RATE_EXP_SERVER)
                    : JsonCodec.getInt(payload.get("exp_server"), Manager.RATE_EXP_SERVER);
            if (rate >= 1 && rate <= 127) {
                Manager.RATE_EXP_SERVER = (byte) rate;
            }
        }
        if (payload.has("max_player")) {
            int maxP = JsonCodec.getInt(payload.get("max_player"), Manager.MAX_PLAYER);
            if (maxP >= 1) {
                Manager.MAX_PLAYER = maxP;
            }
        }
        if (payload.has("maintenance_seconds")
                || payload.has("auto_maintenance_enabled")
                || payload.has("auto_maintenance_time")) {
            int maintSec = JsonCodec.getInt(payload.get("maintenance_seconds"), AutoMaintenance.gI().getCountdownSeconds());
            boolean autoEnabled = payload.has("auto_maintenance_enabled")
                    ? JsonCodec.getInt(payload.get("auto_maintenance_enabled"), 0) == 1
                    : AutoMaintenance.gI().isEnabled();
            String autoTime = payload.has("auto_maintenance_time")
                    ? JsonCodec.getString(payload.get("auto_maintenance_time"), "")
                    : AutoMaintenance.gI().getScheduledTimeString();
            AutoMaintenance.gI().configure(autoEnabled, autoTime, maintSec);
        }
        JsonObject data = new JsonObject();
        data.addProperty("rate_exp_server", (int) Manager.RATE_EXP_SERVER);
        data.addProperty("max_player", Manager.MAX_PLAYER);
        data.addProperty("maintenance_seconds", AutoMaintenance.gI().getCountdownSeconds());
        data.addProperty("auto_maintenance_enabled", AutoMaintenance.gI().isEnabled());
        data.addProperty("auto_maintenance_time", AutoMaintenance.gI().getScheduledTimeString());
        sendJson(exchange, 200, true, "Updated server config", data);
    }

    private void handleMaintenance(HttpExchange exchange, JsonObject payload) throws IOException {
        String action = JsonCodec.getString(payload.get("action"), "start").trim();
        if ("start".equalsIgnoreCase(action) || "update".equalsIgnoreCase(action)) {
            int rawSeconds = JsonCodec.getInt(payload.get("seconds"), 60);
            int seconds = Math.max(1, Math.min(86400, rawSeconds));
            Maintenance.gI().startOrUpdateSeconds(seconds);
            JsonObject data = new JsonObject();
            data.addProperty("countdown_active", Maintenance.gI().isCountdownActive());
            data.addProperty("maintenance_running", Maintenance.isRunning);
            data.addProperty("seconds", Maintenance.gI().getTotalSeconds());
            data.addProperty("remaining_seconds", Maintenance.gI().getRemainingSeconds());
            data.addProperty("announcement_count", Maintenance.buildAnnouncementMilestones(seconds).size());
            sendJson(exchange, 200, true,
                    "Đã đặt lịch bảo trì sau " + Maintenance.formatRemainingTime(seconds),
                    data);
        } else if ("cancel".equalsIgnoreCase(action)) {
            boolean cancelled = Maintenance.gI().cancel();
            JsonObject data = new JsonObject();
            data.addProperty("cancelled", cancelled);
            data.addProperty("countdown_active", Maintenance.gI().isCountdownActive());
            data.addProperty("maintenance_running", Maintenance.isRunning);
            sendJson(exchange, 200, true,
                    cancelled ? "Đã hủy lịch bảo trì máy chủ" : "Không có lịch bảo trì nào đang chạy",
                    data);
        } else {
            sendJson(exchange, 400, false, "Unsupported maintenance action: " + action, null);
        }
    }

    private void handleBroadcast(HttpExchange exchange, JsonObject payload) throws IOException {
        String message = JsonCodec.getString(payload.get("message"), "").trim();
        if (message.isEmpty()) {
            sendJson(exchange, 400, false, "Message is required", null);
            return;
        }
        String mode = JsonCodec.getString(payload.get("mode"), "ticker");
        Service.gI().sendThongBaoAllPlayer(message);
        if ("ticker".equalsIgnoreCase(mode)) {
            ServerNotify.gI().notify(message);
        }
        JsonObject data = new JsonObject();
        data.addProperty("mode", mode);
        sendJson(exchange, 200, true, "Broadcast sent", data);
    }

    private void handleKickPlayer(HttpExchange exchange, JsonObject payload) throws IOException {
        int accountId = JsonCodec.getInt(payload.get("account_id"), 0);
        if (accountId <= 0) {
            sendJson(exchange, 400, false, "Invalid account_id", null);
            return;
        }
        JsonObject data = AccountLockManager.withAccountLock(accountId, () -> {
            JsonObject res = new JsonObject();
            Player target = findOnlinePlayerByAccountId(accountId);
            if (target == null) {
                res.addProperty("online", false);
                return res;
            }
            PlayerRepository.updatePlayer(target);
            if (target.getSession() != null) {
                Client.gI().kickSession(target.getSession());
            }
            res.addProperty("online", true);
            res.addProperty("player_id", target.id);
            return res;
        });
        boolean wasOnline = data.get("online").getAsBoolean();
        sendJson(exchange, 200, true, wasOnline ? "Player saved and kicked" : "Player is not online", data);
    }

    private void handleSyncAccount(HttpExchange exchange, JsonObject payload) throws IOException {
        int accountId = JsonCodec.getInt(payload.get("account_id"), 0);
        if (accountId <= 0) {
            sendJson(exchange, 400, false, "Invalid account_id", null);
            return;
        }

        String idempotencyKey = JsonCodec.getString(payload.get("idempotency_key"), "").trim();
        if (!idempotencyKey.isEmpty()) {
            purgeExpiredIdempotencyKeys();
            Long prev = idempotencyCache.putIfAbsent(idempotencyKey, System.currentTimeMillis() + IDEMPOTENCY_TTL_MS);
            if (prev != null) {
                JsonObject dup = new JsonObject();
                dup.addProperty("duplicate", true);
                dup.addProperty("idempotency_key", idempotencyKey);
                sendJson(exchange, 200, true, "Duplicate request ignored (idempotent)", dup);
                return;
            }
        }

        JsonObject data = AccountLockManager.withAccountLock(accountId, () -> {
            JsonObject res = new JsonObject();
            res.addProperty("duplicate", false);
            Player target = findOnlinePlayerByAccountId(accountId);
            if (target == null) {
                res.addProperty("online", false);
                return res;
            }
            if (target.inventory != null) {
                synchronized (target.inventory) {
                    if (payload.has("active") && target.getSession() != null) {
                        target.getSession().actived = JsonCodec.getInt(payload.get("active"), 0) == 1;
                    }
                    int vndDelta = JsonCodec.getInt(payload.get("vnd_delta"), 0);
                    if (vndDelta != 0 && target.getSession() != null) {
                        target.getSession().vnd = clampAddInt(target.getSession().vnd, vndDelta);
                    }
                    int rubyDelta = JsonCodec.getInt(payload.get("hong_ngoc_delta"),
                            JsonCodec.getInt(payload.get("ruby_delta"), 0));
                    if (rubyDelta != 0) {
                        target.inventory.ruby = clampAddInt(target.inventory.ruby, rubyDelta);
                    }
                    Service.gI().sendMoney(target);
                }
            } else {
                synchronized (target) {
                    if (payload.has("active") && target.getSession() != null) {
                        target.getSession().actived = JsonCodec.getInt(payload.get("active"), 0) == 1;
                    }
                    int vndDelta = JsonCodec.getInt(payload.get("vnd_delta"), 0);
                    if (vndDelta != 0 && target.getSession() != null) {
                        target.getSession().vnd = clampAddInt(target.getSession().vnd, vndDelta);
                    }
                }
            }
            res.addProperty("online", true);
            res.addProperty("player_id", target.id);
            return res;
        });

        boolean online = data.get("online").getAsBoolean();
        sendJson(exchange, 200, true, online ? "Account synced live" : "Player offline; DB value will apply on login", data);
    }

    private void handleSendGift(HttpExchange exchange, JsonObject payload) throws IOException {
        int accountId = JsonCodec.getInt(payload.get("account_id"), 0);
        if (accountId <= 0) {
            sendJson(exchange, 400, false, "Invalid account_id", null);
            return;
        }
        long gold = JsonCodec.getLong(payload.get("gold"), 0L);
        int gem = JsonCodec.getInt(payload.get("gem"), 0);
        int ruby = JsonCodec.getInt(payload.get("ruby"), 0);
        int itemId = JsonCodec.getInt(payload.get("item_id"), -1);
        int itemQty = Math.max(1, JsonCodec.getInt(payload.get("item_qty"), 1));
        String message = JsonCodec.getString(payload.get("message"), "Bạn nhận được quà từ Quản trị viên!");

        JsonObject data = AccountLockManager.withAccountLock(accountId, () -> {
            Player target = findOnlinePlayerByAccountId(accountId);
            if (target == null) {
                return null;
            }
            synchronized (target.inventory) {
                if (gold > 0) {
                    target.inventory.addGoldClamped(gold);
                }
                if (gem > 0) {
                    target.inventory.addGemClamped(gem);
                }
                if (ruby > 0) {
                    target.inventory.addRubyClamped(ruby);
                }
                if (itemId >= 0) {
                    Item reward = ItemService.gI().createNewItem((short) itemId, itemQty);
                    if (InventoryService.gI().getCountEmptyBag(target) > 0) {
                        InventoryService.gI().addItemBag(target, reward);
                        InventoryService.gI().sendItemBags(target);
                    } else {
                        target.inventory.itemsBox.add(reward);
                    }
                }
                Service.gI().sendMoney(target);
                if (!message.isBlank()) {
                    Service.gI().sendThongBao(target, message);
                }
            }
            JsonObject res = new JsonObject();
            res.addProperty("player_id", target.id);
            return res;
        });

        if (data == null) {
            sendJson(exchange, 200, false, "Player is offline", null);
            return;
        }
        sendJson(exchange, 200, true, "Gift delivered live", data);
    }

    private void handleReloadItems(HttpExchange exchange, String method, JsonObject payload) throws IOException {
        if (!"POST".equals(method)) {
            sendJson(exchange, 405, false, "Method Not Allowed", null);
            return;
        }
        Manager.reloadItems();
        boolean bumped = payload.has("bump_vs_item") && payload.get("bump_vs_item").getAsBoolean();
        if (bumped) {
            DataGame.vsItem = (byte) (DataGame.vsItem + 1);
        }
        JsonObject data = new JsonObject();
        data.addProperty("module", "items");
        data.addProperty("vs_item", (int) DataGame.vsItem);
        sendJson(exchange, 200, true, "Reloaded items", data);
    }

    private void handlePostReload(HttpExchange exchange, String method, String module, Runnable action) throws IOException {
        if (!"POST".equals(method)) {
            sendJson(exchange, 405, false, "Method Not Allowed", null);
            return;
        }
        action.run();
        JsonObject data = new JsonObject();
        data.addProperty("module", module);
        sendJson(exchange, 200, true, "Reloaded " + module, data);
    }

    private Player findOnlinePlayerByAccountId(int accountId) {
        List<Player> players = Client.gI().getPlayers();
        for (int i = players.size() - 1; i >= 0; i--) {
            Player pl = players.get(i);
            if (pl != null && pl.getSession() != null && pl.getSession().userId == accountId) {
                return pl;
            }
        }
        return null;
    }

    private void purgeExpiredIdempotencyKeys() {
        long now = System.currentTimeMillis();
        idempotencyCache.entrySet().removeIf(e -> e.getValue() < now);
    }

    private static final int MAX_REQUEST_BODY_BYTES = 64 * 1024;

    private static final class PayloadTooLargeException extends IOException {
        PayloadTooLargeException() {
            super("Payload exceeds maximum allowed size");
        }
    }

    public static int clampAddInt(int current, int delta) {
        long sum = (long) current + (long) delta;
        if (sum < 0L) {
            return 0;
        }
        if (sum > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) sum;
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            byte[] buf = is.readNBytes(MAX_REQUEST_BODY_BYTES + 1);
            if (buf.length > MAX_REQUEST_BODY_BYTES) {
                throw new PayloadTooLargeException();
            }
            return new String(buf, StandardCharsets.UTF_8);
        }
    }

    private static void sendJson(HttpExchange exchange, int status, boolean ok, String message, JsonObject data) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("ok", ok);
        root.addProperty("message", message);
        root.add("data", data != null ? data : new JsonObject());
        byte[] bytes = root.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
