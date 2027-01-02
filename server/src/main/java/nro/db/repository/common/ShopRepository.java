package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import nro.db.LocalManager;
import nro.db.codec.JsonCodec;
import nro.domain.item.ItemService;
import nro.domain.shop.ItemShop;
import nro.domain.shop.Shop;
import nro.domain.shop.TabShop;
import nro.utils.Logger;

/**
 * Repository for {@code shop}, {@code tab_shop}, {@code item_shop}.
 */
public final class ShopRepository {

    private static final String SELECT_SHOPS =
            "SELECT id, npc_id, tag_name, name, shop_type, event_code FROM shop WHERE is_active = 1 ORDER BY npc_id ASC, id ASC";

    private static final String SELECT_TABS =
            "SELECT id, name FROM tab_shop WHERE shop_id = ? AND is_active = 1 ORDER BY sort_order ASC, id ASC";

    private static final String SELECT_ITEMS =
            "SELECT id, item_id, quantity, currency_item_id, cost, options_json, is_new, buy_once "
            + "FROM item_shop WHERE is_active = 1 AND tab_id = ? ORDER BY sort_order ASC, id ASC";

    private ShopRepository() {
    }

    public static List<Shop> loadShops() {
        try (Connection con = LocalManager.getCommonConnection()) {
            return loadShops(con);
        } catch (Exception e) {
            Logger.logException(ShopRepository.class, e);
            return new ArrayList<>();
        }
    }

    public static List<Shop> loadShops(Connection commonCon) {
        List<Shop> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_SHOPS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Shop shop = new Shop();
                shop.id = rs.getInt("id");
                shop.npcId = rs.getByte("npc_id");
                shop.tagName = rs.getString("tag_name");
                shop.name = rs.getString("name");
                shop.shopType = rs.getByte("shop_type");
                shop.eventCode = rs.getString("event_code");
                loadShopTab(commonCon, shop);
                list.add(shop);
            }
        } catch (Exception e) {
            Logger.logException(ShopRepository.class, e);
        }
        return list;
    }

    private static void loadShopTab(Connection commonCon, Shop shop) {
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_TABS)) {
            ps.setInt(1, shop.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TabShop tab = new TabShop();
                    tab.shop = shop;
                    tab.id = rs.getInt("id");
                    String rawName = rs.getString("name");
                    tab.name = rawName != null ? rawName.replaceAll("<>", "\n") : "";
                    loadItemShop(commonCon, tab);
                    shop.tabShops.add(tab);
                }
            }
        } catch (Exception e) {
            Logger.logException(ShopRepository.class, e);
        }
    }

    private static void loadItemShop(Connection commonCon, TabShop tabShop) {
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_ITEMS)) {
            ps.setInt(1, tabShop.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemShop itemShop = new ItemShop();
                    itemShop.tabShop = tabShop;
                    itemShop.id = rs.getInt("id");
                    itemShop.temp = ItemService.gI().getTemplate(rs.getShort("item_id"));
                    if (itemShop.temp == null) {
                        continue;
                    }
                    itemShop.quantity = Math.max(1, rs.getInt("quantity"));
                    int rawCurrency = rs.getInt("currency_item_id");
                    itemShop.currencyItemId = rs.wasNull() ? null : rawCurrency;
                    itemShop.cost = Math.max(0L, rs.getLong("cost"));
                    itemShop.isNew = rs.getBoolean("is_new");
                    itemShop.buyOnce = rs.getBoolean("buy_once");
                    itemShop.options.addAll(JsonCodec.parseItemOptions(rs.getString("options_json")));
                    tabShop.itemShops.add(itemShop);
                }
            }
        } catch (Exception e) {
            Logger.logException(ShopRepository.class, e);
        }
    }
}
