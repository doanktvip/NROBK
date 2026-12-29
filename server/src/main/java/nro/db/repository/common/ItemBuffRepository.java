package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import nro.domain.item.ItemBuffTemplate;

/**
 * Repository for {@code nrobakhi_common.item_buff_template}.
 */
public final class ItemBuffRepository {

    private static final String SELECT_ACTIVE_ITEM_BUFFS =
            "SELECT item_id, buff_group, duration_sec, is_active "
            + "FROM item_buff_template WHERE is_active = 1 ORDER BY item_id ASC";

    private ItemBuffRepository() {
    }

    /**
     * Loads all active rows from {@code item_buff_template} keyed by {@code item_id}.
     */
    public static Map<Integer, ItemBuffTemplate> loadActiveTemplates(Connection commonCon) throws SQLException {
        Map<Integer, ItemBuffTemplate> result = new LinkedHashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_ACTIVE_ITEM_BUFFS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                short itemId = rs.getShort("item_id");
                String buffGroup = rs.getString("buff_group");
                int durationSec = rs.getInt("duration_sec");
                boolean active = rs.getInt("is_active") != 0;
                result.put((int) itemId, new ItemBuffTemplate(itemId, buffGroup, durationSec, active));
            }
        }
        return result;
    }
}
