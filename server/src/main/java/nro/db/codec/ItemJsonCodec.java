package nro.db.codec;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import java.util.ArrayList;
import java.util.List;
import nro.domain.item.Item;
import nro.domain.item.ItemService;

/**
 * Codec đọc/ghi danh sách {@link Item} bằng Gson native (0% double-escape chuỗi):
 * <ul>
 *     <li>Item thật: {@code [itemId, quantity, [[optId, param], ...], createTime]}</li>
 *     <li>Ô trống (khi {@code preserveSlots = true}): {@code null}</li>
 *     <li>Danh sách động ({@code preserveSlots = false}): bỏ qua hoàn toàn ô trống</li>
 * </ul>
 */
public final class ItemJsonCodec {

    private ItemJsonCodec() {
    }

    /**
     * Mã hóa 1 {@link Item} thành {@link JsonElement} ({@link JsonArray} nếu có đồ, {@link JsonNull} nếu trống).
     */
    public static JsonElement encodeItemElement(Item item) {
        if (item == null || !item.isNotNullItem()) {
            return JsonNull.INSTANCE;
        }
        JsonArray entry = new JsonArray();
        entry.add(item.template.id);
        entry.add(item.quantity);
        JsonArray options = new JsonArray();
        if (item.itemOptions != null) {
            for (Item.ItemOption io : item.itemOptions) {
                if (io == null || io.optionTemplate == null) {
                    continue;
                }
                JsonArray opt = new JsonArray();
                opt.add(io.optionTemplate.id);
                opt.add(io.param);
                options.add(opt);
            }
        }
        entry.add(options);
        entry.add(item.createTime);
        return entry;
    }

    /**
     * Mã hóa nhanh 1 item khởi tạo (khi tạo nhân vật mới) thành {@link JsonArray} chuẩn.
     */
    public static JsonArray encodeRawEntry(int itemId, int quantity, int[][] rawOptions, long createTime) {
        JsonArray entry = new JsonArray();
        entry.add(itemId);
        entry.add(quantity);
        JsonArray options = new JsonArray();
        if (rawOptions != null) {
            for (int[] pair : rawOptions) {
                if (pair != null && pair.length >= 2) {
                    JsonArray opt = new JsonArray();
                    opt.add(pair[0]);
                    opt.add(pair[1]);
                    options.add(opt);
                }
            }
        }
        entry.add(options);
        entry.add(createTime);
        return entry;
    }

    /**
     * Chuyển danh sách {@link Item} sang {@link JsonArray} native (dùng trực tiếp cho cột {@code items_*} hoặc nhúng vào {@code pet.body}).
     */
    public static JsonArray serializeItemArray(List<Item> items, boolean preserveSlots) {
        JsonArray arr = new JsonArray();
        if (items != null) {
            for (Item item : items) {
                if (item != null && item.isNotNullItem()) {
                    arr.add(encodeItemElement(item));
                } else if (preserveSlots) {
                    arr.add(JsonNull.INSTANCE);
                }
            }
        }
        return arr;
    }

    /**
     * Chuyển danh sách {@link Item} sang chuỗi JSON sạch.
     */
    public static String serializeItemList(List<Item> items, boolean preserveSlots) {
        return serializeItemArray(items, preserveSlots).toString();
    }

    /**
     * Đọc danh sách {@link Item} từ chuỗi JSON.
     */
    public static List<Item> parseItemList(String raw, boolean preserveSlots, boolean checkExpired, int maxItems) {
        if (raw == null || raw.isBlank()) {
            return new ArrayList<>();
        }
        return deserializeItemList(JsonCodec.parseArray(raw), preserveSlots, checkExpired, maxItems);
    }

    /**
     * Đọc danh sách {@link Item} từ {@link JsonArray} native.
     *
     * @param arr           mảng JSON từ DB
     * @param preserveSlots giữ đúng độ dài và vị trí {@code null} (body/bag/box/box_caitrang/pet.body) hay lọc bỏ (lucky_round/daban)
     * @param checkExpired  có kiểm tra hết hạn vật phẩm qua {@link ItemService#isOutOfDateTime(Item)} không
     * @param maxItems      giới hạn số lượng tối đa ({@code <= 0} là không giới hạn)
     */
    public static List<Item> deserializeItemList(JsonArray arr, boolean preserveSlots, boolean checkExpired, int maxItems) {
        List<Item> result = new ArrayList<>();
        if (arr == null) {
            return result;
        }
        for (int i = 0; i < arr.size(); i++) {
            if (maxItems > 0 && result.size() >= maxItems) {
                break;
            }
            JsonElement el = arr.get(i);
            if (el == null || el.isJsonNull() || !el.isJsonArray()) {
                if (preserveSlots) {
                    result.add(ItemService.gI().createItemNull());
                }
                continue;
            }
            JsonArray dataItem = el.getAsJsonArray();
            short tempId = (short) (dataItem.size() > 0 ? JsonCodec.getInt(dataItem.get(0), -1) : -1);
            if (tempId < 0) {
                if (preserveSlots) {
                    result.add(ItemService.gI().createItemNull());
                }
                continue;
            }
            int quantity = dataItem.size() > 1 ? JsonCodec.getInt(dataItem.get(1), 1) : 1;
            Item item = ItemService.gI().createNewItem(tempId, quantity);
            if (dataItem.size() > 2 && dataItem.get(2) != null && dataItem.get(2).isJsonArray()) {
                JsonArray options = dataItem.get(2).getAsJsonArray();
                for (JsonElement optEl : options) {
                    if (optEl != null && optEl.isJsonArray()) {
                        JsonArray opt = optEl.getAsJsonArray();
                        if (opt.size() >= 2) {
                            item.itemOptions.add(new Item.ItemOption(
                                    JsonCodec.getInt(opt.get(0), 0),
                                    JsonCodec.getInt(opt.get(1), 0)));
                        }
                    }
                }
            }
            item.createTime = dataItem.size() > 3
                    ? JsonCodec.getLong(dataItem.get(3), System.currentTimeMillis())
                    : System.currentTimeMillis();
            if (checkExpired && ItemService.gI().isOutOfDateTime(item)) {
                if (preserveSlots) {
                    result.add(ItemService.gI().createItemNull());
                }
            } else {
                result.add(item);
            }
        }
        return result;
    }
}
