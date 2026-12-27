package nro.models.shop_ky_gui;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import nro.models.data.LocalManager;
import nro.models.utils.Logger;
import org.json.simple.JSONValue;

/**
 *
 * @author By Mr Blue
 *
 */
public class ConsignShopManager {

    private static ConsignShopManager instance;

    public static ConsignShopManager gI() {
        if (instance == null) {
            instance = new ConsignShopManager();
        }
        return instance;
    }

    public long lastTimeUpdate;

    public String[] tabName = {"Áo Quần", "Găng Tay", "Phụ Kiện", "Linh tinh", ""};

    public List<ConsignItem> listItem = new ArrayList<>();

    public void save() {
        String insertSql = "INSERT INTO `shop_ky_gui` (`id`, `player_id`, `tab`, `item_id`, `thoi_vang`, `quantity`, `itemOption`, `isUpTop`, `isBuy`) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = LocalManager.getServerConnection()) {
            try (Statement s = con.createStatement()) {
                s.execute("TRUNCATE TABLE shop_ky_gui");
            }
            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                for (ConsignItem it : this.listItem) {
                    if (it != null) {
                        String opts = JSONValue.toJSONString(it.options);
                        ps.setInt(1, it.id);
                        ps.setInt(2, it.player_sell);
                        ps.setByte(3, it.tab);
                        ps.setShort(4, it.itemId);
                        ps.setInt(5, it.goldSell);
                        ps.setInt(6, it.quantity);
                        ps.setString(7, (opts == null || "null".equals(opts)) ? "[]" : opts);
                        ps.setInt(8, it.isUpTop);
                        ps.setInt(9, it.isBuy ? 1 : 0);
                        ps.addBatch();
                    }
                }
                ps.executeBatch();
            }
        } catch (Exception e) {
            Logger.logException(ConsignShopManager.class, e, "Lỗi lưu shop_ky_gui");
        }
    }
}
