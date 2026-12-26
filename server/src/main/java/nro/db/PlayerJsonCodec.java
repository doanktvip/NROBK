package nro.db;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import nro.domain.player.BodyEquipment;
import nro.domain.player.EquippedItem;
import nro.domain.player.ItemOption;
import nro.domain.player.PlayerCurrency;
import nro.domain.player.PlayerLocation;
import nro.domain.player.PlayerStats;

import java.util.ArrayList;
import java.util.List;

/**
 * Parse / serialize an toàn các cột JSON cốt lõi của bảng `player` (`nrobakhi_sv1.sql`),
 * có kiểm tra biên `size >= N` và hỗ trợ chuẩn 17 slot `items_body` (gồm slot 16 BONG_MO).
 */
public final class PlayerJsonCodec {

    private static final Gson GSON = new Gson();

    private PlayerJsonCodec() {
    }

    // ==================== data_location: [map_id, x, y] ====================

    public static PlayerLocation parseLocation(String json, int fallbackMapId) {
        JsonArray arr = parseArray(json);
        if (arr == null || arr.size() < 3) {
            return new PlayerLocation(fallbackMapId, 300, 336);
        }
        int mapId = getInt(arr, 0, fallbackMapId);
        int x = getInt(arr, 1, 300);
        int y = getInt(arr, 2, 336);
        return new PlayerLocation(mapId, x, y);
    }

    public static String serializeLocation(PlayerLocation location) {
        JsonArray arr = new JsonArray();
        arr.add(location.mapId());
        arr.add(location.x());
        arr.add(location.y());
        return GSON.toJson(arr);
    }

    // ==================== data_point: 14 elements ====================

    public static PlayerStats parsePoint(String json, int gender) {
        JsonArray arr = parseArray(json);
        if (arr == null || arr.size() < 14) {
            return PlayerStats.defaultForGender(gender);
        }
        return new PlayerStats(
                (byte) getInt(arr, 0, 0),
                getLong(arr, 1, 2000L),
                getLong(arr, 2, 2000L),
                (short) getInt(arr, 3, 1000),
                (short) getInt(arr, 4, 1000),
                getLong(arr, 5, 200L),
                getLong(arr, 6, 100L),
                getLong(arr, 7, 12L),
                getLong(arr, 8, 0L),
                (byte) getInt(arr, 9, 0),
                (byte) getInt(arr, 10, 0),
                getInt(arr, 11, 0),
                getLong(arr, 12, 200L),
                getLong(arr, 13, 100L)
        );
    }

    public static String serializePoint(PlayerStats stats) {
        JsonArray arr = new JsonArray();
        arr.add(stats.limitPower());
        arr.add(stats.power());
        arr.add(stats.tiemNang());
        arr.add(stats.stamina());
        arr.add(stats.maxStamina());
        arr.add(stats.hpg());
        arr.add(stats.mpg());
        arr.add(stats.dameg());
        arr.add(stats.defg());
        arr.add(stats.critg());
        arr.add(stats.critDragon());
        arr.add(stats.nangDong());
        arr.add(stats.hp());
        arr.add(stats.mp());
        return GSON.toJson(arr);
    }

    // ==================== data_inventory: [gold, gem, ruby, capsule_bang, diem_nap, diem_san_boss] ====================

    public static PlayerCurrency parseInventory(String json) {
        JsonArray arr = parseArray(json);
        if (arr == null || arr.size() < 3) {
            return PlayerCurrency.defaultNew();
        }
        long gold = getLong(arr, 0, 0L);
        int gem = getInt(arr, 1, 0);
        int ruby = getInt(arr, 2, 0);
        int capsuleBang = arr.size() >= 4 ? getInt(arr, 3, 0) : 0;
        int diemNap = arr.size() >= 5 ? getInt(arr, 4, 0) : 0;
        int diemSanBoss = arr.size() >= 6 ? getInt(arr, 5, 0) : 0;
        return new PlayerCurrency(gold, gem, ruby, capsuleBang, diemNap, diemSanBoss);
    }

    public static String serializeInventory(PlayerCurrency currency) {
        JsonArray arr = new JsonArray();
        arr.add(currency.gold());
        arr.add(currency.gem());
        arr.add(currency.ruby());
        arr.add(currency.capsuleBang());
        arr.add(currency.diemNap());
        arr.add(currency.diemSanBoss());
        return GSON.toJson(arr);
    }

    // ==================== items_body: 17 slots ====================

    public static BodyEquipment parseItemsBody(String json) {
        JsonArray arr = parseArray(json);
        if (arr == null) {
            return new BodyEquipment();
        }
        List<EquippedItem> items = new ArrayList<>(BodyEquipment.MAX_SLOTS);
        int limit = Math.min(arr.size(), BodyEquipment.MAX_SLOTS);
        for (int i = 0; i < limit; i++) {
            items.add(parseSingleItemElement(arr.get(i)));
        }
        return new BodyEquipment(items);
    }

    public static String serializeItemsBody(BodyEquipment body) {
        JsonArray outer = new JsonArray();
        List<EquippedItem> slots = body.snapshot();
        for (int i = 0; i < BodyEquipment.MAX_SLOTS; i++) {
            EquippedItem item = i < slots.size() ? slots.get(i) : EquippedItem.empty();
            outer.add(serializeSingleItem(item));
        }
        return GSON.toJson(outer);
    }

    private static EquippedItem parseSingleItemElement(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return EquippedItem.empty();
        }
        JsonArray itemArr = element.isJsonArray()
                ? element.getAsJsonArray()
                : parseArray(element.getAsString());
        if (itemArr == null || itemArr.size() < 2) {
            return EquippedItem.empty();
        }
        int templateId = getInt(itemArr, 0, -1);
        int quantity = getInt(itemArr, 1, 0);
        long createTime = itemArr.size() >= 4 ? getLong(itemArr, 3, System.currentTimeMillis()) : System.currentTimeMillis();
        if (templateId < 0) {
            return EquippedItem.empty(createTime);
        }

        List<ItemOption> options = new ArrayList<>();
        if (itemArr.size() >= 3 && !itemArr.get(2).isJsonNull()) {
            JsonElement optEl = itemArr.get(2);
            JsonArray optArr = optEl.isJsonArray() ? optEl.getAsJsonArray() : parseArray(optEl.getAsString());
            if (optArr != null) {
                for (JsonElement entry : optArr) {
                    JsonArray pair = entry.isJsonArray() ? entry.getAsJsonArray() : parseArray(entry.getAsString());
                    if (pair != null && pair.size() >= 2) {
                        options.add(new ItemOption(getInt(pair, 0, 0), getInt(pair, 1, 0)));
                    }
                }
            }
        }
        return new EquippedItem(templateId, quantity, options, createTime);
    }

    private static String serializeSingleItem(EquippedItem item) {
        JsonArray itemArr = new JsonArray();
        itemArr.add(item.templateId());
        itemArr.add(item.quantity());

        JsonArray optsArr = new JsonArray();
        for (ItemOption opt : item.options()) {
            JsonArray pair = new JsonArray();
            pair.add(opt.optionId());
            pair.add(opt.param());
            optsArr.add(GSON.toJson(pair));
        }
        itemArr.add(GSON.toJson(optsArr));
        itemArr.add(item.createTime());
        return GSON.toJson(itemArr);
    }

    private static JsonArray parseArray(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            JsonElement el = JsonParser.parseString(raw);
            return el != null && el.isJsonArray() ? el.getAsJsonArray() : null;
        } catch (JsonParseException e) {
            return null;
        }
    }

    private static int getInt(JsonArray arr, int idx, int fallback) {
        if (idx < 0 || idx >= arr.size() || arr.get(idx).isJsonNull()) {
            return fallback;
        }
        try {
            return arr.get(idx).getAsInt();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static long getLong(JsonArray arr, int idx, long fallback) {
        if (idx < 0 || idx >= arr.size() || arr.get(idx).isJsonNull()) {
            return fallback;
        }
        try {
            return arr.get(idx).getAsLong();
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
