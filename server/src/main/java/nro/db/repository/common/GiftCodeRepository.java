package nro.db.repository.common;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import nro.db.LocalManager;
import nro.db.codec.JsonCodec;
import nro.domain.item.Item.ItemOption;
import nro.domain.player.system.GiftCode;

/**
 * Repository for {@code nrobakhi_common.giftcode}.
 */
public final class GiftCodeRepository {

    private static final String SELECT_GIFTCODES =
            "SELECT id, code, count_left, detail, datecreate, expired FROM giftcode";

    private static final String UPDATE_GIFTCODE_COUNT =
            "UPDATE giftcode SET count_left = ? WHERE id = ?";

    public static final String DECREMENT_GIFTCODE_COUNT_ATOMIC =
            "UPDATE giftcode SET count_left = count_left - 1 WHERE id = ? AND count_left > 0";

    private GiftCodeRepository() {
    }

    public static List<GiftCode> loadAll(Connection commonCon) throws SQLException {
        List<GiftCode> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_GIFTCODES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                GiftCode giftcode = new GiftCode();
                giftcode.code = rs.getString("code");
                giftcode.id = rs.getInt("id");
                giftcode.countLeft = rs.getInt("count_left");
                giftcode.datecreate = rs.getTimestamp("datecreate");
                giftcode.dateexpired = rs.getTimestamp("expired");
                JsonArray jar = JsonCodec.parseArray(rs.getString("detail"));
                for (JsonElement el : jar) {
                    if (!el.isJsonObject()) {
                        continue;
                    }
                    JsonObject jsonObj = el.getAsJsonObject();
                    int itemId = JsonCodec.getInt(jsonObj.get("id"), 0);
                    int quantity = JsonCodec.getInt(jsonObj.get("quantity"), 1);
                    ArrayList<ItemOption> optionList = new ArrayList<>();
                    if (jsonObj.has("options") && jsonObj.get("options").isJsonArray()) {
                        optionList.addAll(JsonCodec.parseItemOptions(jsonObj.get("options").toString()));
                    }
                    giftcode.option.put(itemId, optionList);
                    giftcode.detail.put(itemId, quantity);
                }
                list.add(giftcode);
            }
        }
        return list;
    }

    public static void updateCountLeft(int giftCodeId, int countLeft) throws Exception {
        LocalManager.executeCommonUpdate(UPDATE_GIFTCODE_COUNT, countLeft, giftCodeId);
    }

    public static boolean decrementCountLeftAtomic(int giftCodeId) throws Exception {
        return LocalManager.executeCommonUpdate(DECREMENT_GIFTCODE_COUNT_ATOMIC, giftCodeId) > 0;
    }
}
