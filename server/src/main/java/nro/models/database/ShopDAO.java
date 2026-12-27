package nro.models.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import nro.models.data.LocalManager;
import nro.models.item.Item;
import nro.models.services.ItemService;
import nro.models.shop.ItemShop;
import nro.models.shop.Shop;
import nro.models.shop.TabShop;
import nro.models.utils.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

public class ShopDAO {

    public static List<Shop> getShops() {
        try (Connection con = LocalManager.getCommonConnection()) {
            return getShops(con);
        } catch (Exception e) {
            Logger.logException(ShopDAO.class, e);
            return new ArrayList<>();
        }
    }

    public static List<Shop> getShops(Connection commonCon) {
        List<Shop> list = new ArrayList<>();
        String sql = "SELECT id, npc_id, tag_name, type_shop FROM shop WHERE is_active = 1 ORDER BY npc_id ASC, id ASC";
        try (PreparedStatement ps = commonCon.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Shop shop = new Shop();
                shop.id = rs.getInt("id");
                shop.npcId = rs.getByte("npc_id");
                shop.tagName = rs.getString("tag_name");
                shop.typeShop = rs.getByte("type_shop");
                loadShopTab(commonCon, shop);
                list.add(shop);
            }
        } catch (Exception e) {
            Logger.logException(ShopDAO.class, e);
        }
        return list;
    }

    private static void loadShopTab(Connection commonCon, Shop shop) {
        String sql = "SELECT id, NAME FROM tab_shop WHERE shop_id = ? AND is_active = 1 ORDER BY sort_order ASC, id ASC";
        try (PreparedStatement ps = commonCon.prepareStatement(sql)) {
            ps.setInt(1, shop.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TabShop tab = new TabShop();
                    tab.shop = shop;
                    tab.id = rs.getInt("id");
                    String rawName = rs.getString("NAME");
                    tab.name = rawName != null ? rawName.replaceAll("<>", "\n") : "";
                    loadItemShop(commonCon, tab);
                    shop.tabShops.add(tab);
                }
            }
        } catch (Exception e) {
            Logger.logException(ShopDAO.class, e);
        }
    }

    private static void loadItemShop(Connection commonCon, TabShop tabShop) {
        String sql = "SELECT id, temp_id, is_new, cost, icon_spec, type_sell, options_json "
                + "FROM item_shop WHERE is_sell = 1 AND tab_id = ? ORDER BY sort_order ASC, id ASC";
        try (PreparedStatement ps = commonCon.prepareStatement(sql)) {
            ps.setInt(1, tabShop.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemShop itemShop = new ItemShop();
                    itemShop.tabShop = tabShop;
                    itemShop.id = rs.getInt("id");
                    itemShop.temp = ItemService.gI().getTemplate(rs.getShort("temp_id"));
                    itemShop.isNew = rs.getBoolean("is_new");
                    itemShop.cost = rs.getInt("cost");
                    itemShop.iconSpec = rs.getInt("icon_spec");
                    itemShop.typeSell = rs.getByte("type_sell");
                    parseOptionsJson(rs.getString("options_json"), itemShop.options);
                    tabShop.itemShops.add(itemShop);
                }
            }
        } catch (Exception e) {
            Logger.logException(ShopDAO.class, e);
        }
    }

    private static void parseOptionsJson(String optionsJson, List<Item.ItemOption> target) {
        if (optionsJson == null || optionsJson.isBlank()) {
            return;
        }
        Object parsed = JSONValue.parse(optionsJson);
        if (!(parsed instanceof JSONArray arr)) {
            return;
        }
        for (Object entry : arr) {
            if (entry instanceof JSONArray optArr && optArr.size() >= 2) {
                int optionId = Integer.parseInt(String.valueOf(optArr.get(0)));
                int param = Integer.parseInt(String.valueOf(optArr.get(1)));
                target.add(new Item.ItemOption(optionId, param));
            } else if (entry instanceof JSONObject optObj && optObj.get("id") != null && optObj.get("param") != null) {
                int optionId = Integer.parseInt(String.valueOf(optObj.get("id")));
                int param = Integer.parseInt(String.valueOf(optObj.get("param")));
                target.add(new Item.ItemOption(optionId, param));
            }
        }
    }
}
