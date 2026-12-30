package nro.domain.item;

import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.shop.ShopService;

/**
 *
 * @author By Mr Blue
 * 
 */

public class BuyBackService {

    private static BuyBackService i;

    public static BuyBackService gI() {
        if (i == null) {
            i = new BuyBackService();
        }
        return i;
    }

    public void addItem(Player player, Item item) {
        if (player.inventory.itemsDaBan.size() + 1 > Inventory.MAX_ITEMS_DA_BAN) {
            player.inventory.itemsDaBan.remove(0);
        }
        Item itemmua = ItemService.gI().copyItem(item);
        player.inventory.itemsDaBan.add(itemmua);
        if (player.idMark != null && "ITEMS_DABAN".equals(player.idMark.getTagNameShop())) {
            ShopService.gI().opendShop(player, "ITEMS_DABAN", true);
        }
    }
}
