package nro.domain.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import nro.consts.ConstItem;
import java.util.concurrent.ConcurrentHashMap;
import nro.domain.common.Service;
import nro.domain.player.NPoint;
import nro.domain.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Manages timed consumable buffs ({@code item_buff_template}) and system/NPC timers for a {@link Player}.
 * <p>
 * In RAM, stores {@code expireAtMillis} in {@link #activeBuffs} and {@link #systemTimers}.
 * In DB ({@code player.data_item_time}), persists a 2-branch JSON object storing {@code remainingMs}
 * so timers freeze while the player is offline:
 * <pre>
 * {
 *   "buffs": { "381": 480000, "1152": 590000 },
 *   "sys": { "open_power": 3600000, "tdlt": 1200000, "kilis": 2400000, "gtpt": 600000 }
 * }
 * </pre>
 */
public class ItemTime {

    private static final Logger LOG = LoggerFactory.getLogger(ItemTime.class);

    public static final byte DOANH_TRAI = 0;
    public static final byte BAN_DO_KHO_BAU = 1;
    public static final byte CON_DUONG_RAN_DOC = 2;
    public static final byte KHI_GAS_HUY_DIET = 3;
    public static final byte TIME_KEO_BUA_BAO = 4;
    public static final byte TEXT_NHAN_BUA_MIEN_PHI = 5;

    public static final String SYS_OPEN_POWER = "open_power";
    public static final String SYS_TDLT = "tdlt";
    public static final String SYS_KILIS = "kilis";
    public static final String SYS_GTPT = "gtpt";
    public static final String SYS_FAST_CHANGE_ZONE = "fast_change_zone";

    private static final Set<String> VALID_SYSTEM_KEYS = Set.of(
            SYS_OPEN_POWER, SYS_TDLT, SYS_KILIS, SYS_GTPT, SYS_FAST_CHANGE_ZONE);

    public static final long TIME_OPEN_POWER = 8_640_000L;
    public static final long TIME_KILIS = 3_600_000L;
    public static final long TIME_GTPT = 600_000L;

    private static final long MAX_LEGACY_DURATION_MS = 7L * 24 * 60 * 60 * 1000L;

    private Player player;

    /** Active item buffs from {@code item_buff_template}: {@code itemId -> expireAtMillis}. */
    private final Map<Integer, Long> activeBuffs = new ConcurrentHashMap<>();

    /** Active system/NPC timers: {@code key -> expireAtMillis}. */
    private final Map<String, Long> systemTimers = new ConcurrentHashMap<>();

    public ItemTime(Player player) {
        this.player = player;
    }

    // ==================== ITEM BUFFS (branch "buffs") ====================

    public boolean hasBuff(int itemId) {
        return getBuffRemainingMs(itemId) > 0L;
    }

    public long getBuffRemainingMs(int itemId) {
        return getBuffRemainingMs(itemId, System.currentTimeMillis());
    }

    public long getBuffRemainingMs(int itemId, long now) {
        Long expireAt = activeBuffs.get(itemId);
        if (expireAt == null) {
            return 0L;
        }
        long remaining = expireAt - now;
        return remaining > 0L ? remaining : 0L;
    }

    public void setBuffExpireAt(int itemId, long expireAtMillis) {
        if (expireAtMillis > System.currentTimeMillis()) {
            activeBuffs.put(itemId, expireAtMillis);
        } else {
            activeBuffs.remove(itemId);
        }
    }

    public void removeBuff(int itemId) {
        activeBuffs.remove(itemId);
    }

    public Map<Integer, Long> getActiveBuffsSnapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(activeBuffs));
    }

    // ==================== SYSTEM TIMERS (branch "sys") ====================

    public boolean hasSystemTimer(String key) {
        return getSystemTimerRemainingMs(key) > 0L;
    }

    public long getSystemTimerRemainingMs(String key) {
        return getSystemTimerRemainingMs(key, System.currentTimeMillis());
    }

    public long getSystemTimerRemainingMs(String key, long now) {
        if (key == null) {
            return 0L;
        }
        Long expireAt = systemTimers.get(key);
        if (expireAt == null) {
            return 0L;
        }
        long remaining = expireAt - now;
        return remaining > 0L ? remaining : 0L;
    }

    public void setSystemTimer(String key, long durationMs) {
        if (key == null || !VALID_SYSTEM_KEYS.contains(key)) {
            return;
        }
        if (durationMs > 0L) {
            systemTimers.put(key, System.currentTimeMillis() + durationMs);
        } else {
            systemTimers.remove(key);
        }
    }

    public void setSystemTimerExpireAt(String key, long expireAtMillis) {
        if (key == null || !VALID_SYSTEM_KEYS.contains(key)) {
            return;
        }
        if (expireAtMillis > System.currentTimeMillis()) {
            systemTimers.put(key, expireAtMillis);
        } else {
            systemTimers.remove(key);
        }
    }

    public void removeSystemTimer(String key) {
        if (key != null) {
            systemTimers.remove(key);
        }
    }

    public Map<String, Long> getSystemTimersSnapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(systemTimers));
    }

    // ==================== UPDATE TICK ====================

    public void update() {
        long now = System.currentTimeMillis();
        boolean anyBuffExpired = false;

        Iterator<Map.Entry<Integer, Long>> buffIt = activeBuffs.entrySet().iterator();
        while (buffIt.hasNext()) {
            Map.Entry<Integer, Long> entry = buffIt.next();
            Long expireAt = entry.getValue();
            if (expireAt == null || expireAt <= now) {
                int expiredItemId = entry.getKey();
                buffIt.remove();
                anyBuffExpired = true;
                if (player != null) {
                    int iconId = ItemTimeEffectService.resolveIconId(expiredItemId);
                    if (iconId > 0) {
                        ItemTimeService.gI().removeItemTime(player, iconId);
                    }
                    if (expiredItemId == ConstItem.TUI_CHUOT_PHAT_TAI) {
                        Service.gI().sendLuckyMouse(player, false);
                    }
                }
            }
        }

        Iterator<Map.Entry<String, Long>> sysIt = systemTimers.entrySet().iterator();
        while (sysIt.hasNext()) {
            Map.Entry<String, Long> entry = sysIt.next();
            Long expireAt = entry.getValue();
            if (expireAt == null || expireAt <= now) {
                String key = entry.getKey();
                sysIt.remove();
                onSystemTimerExpired(key);
            }
        }

        if (anyBuffExpired && player != null) {
            Service.gI().point(player);
        }
    }

    private void onSystemTimerExpired(String key) {
        if (player == null) {
            return;
        }
        switch (key) {
            case SYS_OPEN_POWER -> {
                if (player.nPoint != null) {
                    player.nPoint.limitPower++;
                    if (player.nPoint.limitPower > NPoint.MAX_LIMIT) {
                        player.nPoint.limitPower = NPoint.MAX_LIMIT;
                    }
                }
                Service.gI().sendThongBao(player, "Giới hạn sức mạnh của bạn đã được tăng lên 1 bậc");
            }
            case SYS_TDLT -> ItemTimeService.gI().sendCanAutoPlay(player);
            default -> {
                // kilis, gtpt expire silently
            }
        }
    }

    // ==================== JSON SERIALIZATION (2-BRANCH OBJECT) ====================

    public String toJson() {
        return toJson(System.currentTimeMillis());
    }

    public String toJson(long now) {
        JsonObject buffsObj = new JsonObject();
        for (Map.Entry<Integer, Long> entry : activeBuffs.entrySet()) {
            Long expireAt = entry.getValue();
            if (expireAt != null) {
                long rem = expireAt - now;
                if (rem > 0L) {
                    buffsObj.addProperty(String.valueOf(entry.getKey()), rem);
                }
            }
        }

        JsonObject sysObj = new JsonObject();
        for (Map.Entry<String, Long> entry : systemTimers.entrySet()) {
            Long expireAt = entry.getValue();
            if (expireAt != null && VALID_SYSTEM_KEYS.contains(entry.getKey())) {
                long rem = expireAt - now;
                if (rem > 0L) {
                    sysObj.addProperty(entry.getKey(), rem);
                }
            }
        }

        if (buffsObj.isEmpty() && sysObj.isEmpty()) {
            return "{}";
        }
        JsonObject root = new JsonObject();
        if (!buffsObj.isEmpty()) {
            root.add("buffs", buffsObj);
        }
        if (!sysObj.isEmpty()) {
            root.add("sys", sysObj);
        }
        return root.toString();
    }

    public void loadFromJson(String raw) {
        loadFromJson(raw, System.currentTimeMillis());
    }

    public void loadFromJson(String raw, long now) {
        activeBuffs.clear();
        systemTimers.clear();
        if (raw == null || raw.isBlank()) {
            return;
        }
        String trimmed = raw.trim();
        try {
            JsonElement parsed = JsonParser.parseString(trimmed);
            if (parsed.isJsonObject()) {
                loadFromJsonObject(parsed.getAsJsonObject(), now);
            } else if (parsed.isJsonArray()) {
                loadFromLegacyArray(parsed.getAsJsonArray(), now);
            }
        } catch (JsonSyntaxException | IllegalStateException e) {
            LOG.warn("Invalid data_item_time JSON ignored for player {}: {}",
                    player != null ? player.name : "unknown", e.getMessage());
        }
    }

    private void loadFromJsonObject(JsonObject root, long now) {
        JsonElement buffsEl = root.get("buffs");
        if (buffsEl != null && buffsEl.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : buffsEl.getAsJsonObject().entrySet()) {
                try {
                    int itemId = Integer.parseInt(entry.getKey());
                    long rem = entry.getValue().getAsLong();
                    if (rem > 0L) {
                        activeBuffs.put(itemId, now + rem);
                    }
                } catch (NumberFormatException | UnsupportedOperationException | IllegalStateException e) {
                    LOG.debug("Skipping malformed buff entry key={}", entry.getKey());
                }
            }
        }
        JsonElement sysEl = root.get("sys");
        if (sysEl != null && sysEl.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : sysEl.getAsJsonObject().entrySet()) {
                String key = entry.getKey();
                if (!VALID_SYSTEM_KEYS.contains(key)) {
                    continue;
                }
                try {
                    long rem = entry.getValue().getAsLong();
                    if (rem > 0L) {
                        systemTimers.put(key, now + rem);
                    }
                } catch (NumberFormatException | UnsupportedOperationException | IllegalStateException e) {
                    LOG.debug("Skipping malformed sys timer entry key={}", key);
                }
            }
        }
    }

    /**
     * Safe fallback for legacy positional JSON array {@code [timeBoHuyet, ...]} so existing players
     * never crash on login and migrate seamlessly to the 2-branch JSON object on their next save.
     */
    private void loadFromLegacyArray(JsonArray arr, long now) {
        putLegacyBuff(arr, 0, 382, now);    // Bổ huyết
        putLegacyBuff(arr, 1, 1152, now);   // Bổ huyết 2
        putLegacyBuff(arr, 2, 383, now);    // Bổ khí
        putLegacyBuff(arr, 3, 1151, now);   // Bổ khí 2
        putLegacyBuff(arr, 4, 384, now);    // Giáp Xên
        putLegacyBuff(arr, 5, 1153, now);   // Giáp Xên 2
        putLegacyBuff(arr, 6, 381, now);    // Cuồng nộ
        putLegacyBuff(arr, 7, 1150, now);   // Cuồng nộ 2
        putLegacySys(arr, 10, SYS_OPEN_POWER, 1L, now);
        putLegacyBuff(arr, 11, 379, now);   // Máy dò Capsule
        putLegacyBuff(arr, 12, 1532, now);  // Rađa kho báu
        putLegacySys(arr, 16, SYS_TDLT, 60_000L, now); // legacy stored in minutes
        putLegacyBuff(arr, 17, 638, now);   // Commeson
        putLegacySys(arr, 18, SYS_GTPT, 1L, now);
        putLegacyBuff(arr, 25, 1628, now);  // Bùa TNSM đệ tử
        putLegacySys(arr, 26, SYS_KILIS, 1L, now);
    }

    private void putLegacyBuff(JsonArray arr, int idx, int itemId, long now) {
        long val = readLegacyLong(arr, idx);
        if (val > 0L && val <= MAX_LEGACY_DURATION_MS) {
            activeBuffs.put(itemId, now + val);
        }
    }

    private void putLegacySys(JsonArray arr, int idx, String key, long multiplier, long now) {
        long val = readLegacyLong(arr, idx);
        if (val > 0L) {
            long ms = Math.min(val * multiplier, MAX_LEGACY_DURATION_MS);
            if (ms > 0L) {
                systemTimers.put(key, now + ms);
            }
        }
    }

    private static long readLegacyLong(JsonArray arr, int idx) {
        if (idx < 0 || idx >= arr.size()) {
            return 0L;
        }
        JsonElement el = arr.get(idx);
        if (el == null || el.isJsonNull()) {
            return 0L;
        }
        try {
            return el.getAsLong();
        } catch (NumberFormatException | UnsupportedOperationException | IllegalStateException e) {
            return 0L;
        }
    }

    public void dispose() {
        activeBuffs.clear();
        systemTimers.clear();
        this.player = null;
    }
}
