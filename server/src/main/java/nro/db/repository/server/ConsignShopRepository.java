package nro.db.repository.server;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import nro.db.codec.JsonCodec;
import nro.domain.item.Item;
import nro.domain.shop.consign.ConsignItem;

/**
 * Repository for {@code nrobakhi_sv1.shop_ky_gui}.
 */
public final class ConsignShopRepository {

    private static final String SELECT_ALL_CONSIGN_ITEMS =
            "SELECT id, player_id, tab, item_id, thoi_vang, quantity, itemOption, isUpTop, isBuy FROM shop_ky_gui";

    private ConsignShopRepository() {
    }

    public static List<ConsignItem> loadAll(Connection serverCon) throws SQLException {
        List<ConsignItem> items = new ArrayList<>();
        try (PreparedStatement ps = serverCon.prepareStatement(SELECT_ALL_CONSIGN_ITEMS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                int playerId = rs.getInt("player_id");
                byte tab = rs.getByte("tab");
                short itemId = rs.getShort("item_id");
                int gold = rs.getInt("thoi_vang");
                int gem = 0;
                int quantity = rs.getInt("quantity");
                byte isUp = rs.getByte("isUpTop");
                boolean isBuy = rs.getByte("isBuy") == 1;
                List<Item.ItemOption> options = JsonCodec.parseItemOptions(rs.getString("itemOption"));
                items.add(new ConsignItem(id, itemId, playerId, tab, gold, gem, quantity, isUp, options, isBuy));
            }
        }
        return items;
    }
}
