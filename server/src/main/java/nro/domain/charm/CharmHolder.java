package nro.domain.charm;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lưu trữ và đọc/ghi JSON thời hạn bùa cho một {@link CharmScope} duy nhất ({@code PERSONAL} hoặc {@code CLAN}).
 * Thread-safe và tương thích ngược với định dạng mảng JSON cũ {@code [t0..t9]} của {@code player.data_charm}.
 */
public class CharmHolder {

    private static final Logger LOG = LoggerFactory.getLogger(CharmHolder.class);

    private final CharmScope scope;
    private final EnumMap<CharmType, Long> expirations = new EnumMap<>(CharmType.class);

    public CharmHolder(CharmScope scope) {
        if (scope == null) {
            throw new IllegalArgumentException("CharmScope must not be null");
        }
        this.scope = scope;
    }

    public CharmScope getScope() {
        return this.scope;
    }

    /**
     * Cộng dồn số phút sử dụng cho bùa đúng {@link CharmScope}.
     * Trả về {@code false} nếu {@code type} không hợp lệ, khác scope, hoặc {@code minutes <= 0}.
     */
    public synchronized boolean addMinutes(CharmType type, long minutes) {
        return addMinutesAt(type, minutes, System.currentTimeMillis());
    }

    public synchronized boolean addMinutesAt(CharmType type, long minutes, long nowMillis) {
        if (type == null || type.scope != this.scope || minutes <= 0) {
            return false;
        }
        long current = expirations.getOrDefault(type, 0L);
        long base = Math.max(nowMillis, current);
        expirations.put(type, base + minutes * 60_000L);
        return true;
    }

    /**
     * Đặt trực tiếp mốc hết hạn (epoch millis) cho bùa đúng {@link CharmScope}.
     * Trả về {@code false} nếu {@code type} null hoặc khác scope.
     */
    public synchronized boolean setExpireAt(CharmType type, long expireAtMillis) {
        if (type == null || type.scope != this.scope) {
            return false;
        }
        if (expireAtMillis <= 0L) {
            expirations.remove(type);
        } else {
            expirations.put(type, expireAtMillis);
        }
        return true;
    }

    public synchronized long getExpireAt(CharmType type) {
        if (type == null || type.scope != this.scope) {
            return 0L;
        }
        return expirations.getOrDefault(type, 0L);
    }

    public synchronized boolean isActive(CharmType type) {
        return isActiveAt(type, System.currentTimeMillis());
    }

    public synchronized boolean isActiveAt(CharmType type, long nowMillis) {
        return getExpireAt(type) > nowMillis;
    }

    public synchronized long getRemainingMinutes(CharmType type) {
        return getRemainingMinutesAt(type, System.currentTimeMillis());
    }

    public synchronized long getRemainingMinutesAt(CharmType type, long nowMillis) {
        long expireAt = getExpireAt(type);
        if (expireAt <= nowMillis) {
            return 0L;
        }
        return (expireAt - nowMillis) / 60_000L;
    }

    /**
     * Xuất JSON object dạng {@code {"213":1735400000000}} gồm các bùa đang có mốc thời hạn dương của scope này.
     */
    public synchronized String toJson() {
        JsonObject obj = new JsonObject();
        for (CharmType type : CharmType.values()) {
            if (type.scope != this.scope) {
                continue;
            }
            Long expireAt = expirations.get(type);
            if (expireAt != null && expireAt > 0L) {
                obj.addProperty(String.valueOf(type.itemId), expireAt);
            }
        }
        return obj.toString();
    }

    /**
     * Nạp dữ liệu bùa từ JSON:
     * <ul>
     *   <li>Tương thích ngược mảng cũ {@code [t0..t9]} khi {@code scope == PERSONAL}.</li>
     *   <li>JSON object mới {@code {"213":1735400000000}} lọc đúng {@link CharmScope}.</li>
     * </ul>
     */
    public synchronized void loadFromJson(String raw) {
        expirations.clear();
        if (raw == null || raw.isBlank()) {
            return;
        }
        String trimmed = raw.trim();
        try {
            if (trimmed.startsWith("[")) {
                if (this.scope != CharmScope.PERSONAL) {
                    return;
                }
                JsonElement parsed = JsonParser.parseString(trimmed);
                if (!parsed.isJsonArray()) {
                    return;
                }
                JsonArray arr = parsed.getAsJsonArray();
                for (int i = 0; i < arr.size(); i++) {
                    CharmType type = CharmType.fromLegacyIndex(i);
                    if (type == null || type.scope != CharmScope.PERSONAL) {
                        continue;
                    }
                    long expireAt = parseLongSafe(arr.get(i));
                    if (expireAt > 0L) {
                        expirations.put(type, expireAt);
                    }
                }
            } else if (trimmed.startsWith("{")) {
                JsonElement parsed = JsonParser.parseString(trimmed);
                if (!parsed.isJsonObject()) {
                    return;
                }
                JsonObject obj = parsed.getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                    int itemId;
                    try {
                        itemId = Integer.parseInt(entry.getKey().trim());
                    } catch (NumberFormatException ex) {
                        LOG.warn("Ignoring non-numeric charm key '{}' in scope {}", entry.getKey(), this.scope);
                        continue;
                    }
                    Optional<CharmType> optType = CharmType.fromItemId(itemId);
                    if (optType.isEmpty()) {
                        continue;
                    }
                    CharmType type = optType.get();
                    if (type.scope != this.scope) {
                        continue;
                    }
                    long expireAt = parseLongSafe(entry.getValue());
                    if (expireAt > 0L) {
                        expirations.put(type, expireAt);
                    }
                }
            }
        } catch (Exception e) {
            LOG.warn("Failed to parse charm JSON for scope {}: {}", this.scope, trimmed, e);
        }
    }

    public synchronized void clear() {
        expirations.clear();
    }

    public synchronized void dispose() {
        expirations.clear();
    }

    private static long parseLongSafe(JsonElement element) {
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return 0L;
        }
        try {
            return element.getAsLong();
        } catch (NumberFormatException ex) {
            try {
                return Long.parseLong(element.getAsString().trim());
            } catch (NumberFormatException ignored) {
                LOG.warn("Invalid charm expiration value: {}", element);
                return 0L;
            }
        }
    }
}
