package nro.db.repository.server;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import nro.db.codec.JsonCodec;
import nro.db.pool.ServerDataSource;
import nro.domain.item.Item;
import nro.domain.shop.consign.ConsignItem;
import nro.utils.Logger;

/**
 * Repository for {@code nrobakhi_sv1.shop_ky_gui}.
 */
public final class ConsignShopRepository {

    private static final String SELECT_ALL_CONSIGN_ITEMS =
            "SELECT id, player_id, tab, item_id, thoi_vang, quantity, itemOption, isUpTop, isBuy FROM shop_ky_gui";

    private static final String DELETE_ALL_CONSIGN = "DELETE FROM shop_ky_gui";

    private static final String INSERT_CONSIGN_ITEM =
            "INSERT INTO shop_ky_gui (id, player_id, tab, item_id, thoi_vang, quantity, itemOption, isUpTop, isBuy) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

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

    public static void saveAll(List<ConsignItem> items) {
        try (Connection con = ServerDataSource.getConnection()) {
            saveAll(con, items);
        } catch (Exception e) {
            Logger.logException(ConsignShopRepository.class, e, "Error saving shop_ky_gui");
        }
    }

    public static void saveAll(Connection con, List<ConsignItem> items) throws SQLException {
        boolean previousAutoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            try (Statement s = con.createStatement()) {
                s.executeUpdate(DELETE_ALL_CONSIGN);
            }
            if (items != null && !items.isEmpty()) {
                try (PreparedStatement ps = con.prepareStatement(INSERT_CONSIGN_ITEM)) {
                    for (ConsignItem it : items) {
                        if (it == null) {
                            continue;
                        }
                        ps.setInt(1, it.id);
                        ps.setInt(2, it.player_sell);
                        ps.setByte(3, it.tab);
                        ps.setShort(4, it.itemId);
                        ps.setInt(5, it.goldSell);
                        ps.setInt(6, it.quantity);
                        ps.setString(7, JsonCodec.toJson(it.options));
                        ps.setInt(8, it.isUpTop);
                        ps.setInt(9, it.isBuy ? 1 : 0);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
            }
            con.commit();
        } catch (SQLException | RuntimeException e) {
            try {
                con.rollback();
            } catch (SQLException rollbackEx) {
                e.addSuppressed(rollbackEx);
            }
            throw e;
        } finally {
            try {
                con.setAutoCommit(previousAutoCommit);
            } catch (SQLException restoreEx) {
                Logger.logException(ConsignShopRepository.class, restoreEx, "Failed to restore autoCommit on shop_ky_gui save");
            }
        }
    }
}
