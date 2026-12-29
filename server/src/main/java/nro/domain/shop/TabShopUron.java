package nro.domain.shop;

import java.util.ArrayList;
import nro.domain.item.InventoryService;
import nro.domain.player.Player;

/**
 *
 * @author By Mr Blue
 *
 */
public class TabShopUron extends TabShop {

    public TabShopUron(TabShop tabShop, Player player) {
        this.itemShops = new ArrayList<>();
        this.shop = tabShop.shop;
        this.id = tabShop.id;
        this.name = tabShop.name;

        boolean hasBongTai = InventoryService.gI().findItemBongTai(player);

        for (ItemShop itemShop : tabShop.itemShops) {
            if (itemShop.temp.gender == player.gender || itemShop.temp.gender == 3) {
                if (player.haveTennisSpaceShip && itemShop.temp.id == 453) {
                    continue;
                }
                if (hasBongTai && itemShop.temp.id == 454) {
                    continue;
                }
                this.itemShops.add(new ItemShop(itemShop));
            }
        }
    }
}
