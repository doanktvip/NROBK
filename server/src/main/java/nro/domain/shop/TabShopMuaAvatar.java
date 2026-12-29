package nro.domain.shop;

import java.util.ArrayList;
import nro.domain.player.Player;

/**
 *
 * @author By Mr Blue
 *
 */
public class TabShopMuaAvatar extends TabShop {

    public TabShopMuaAvatar(TabShop tabShop, Player player) {
        this.itemShops = new ArrayList<>();
        this.shop = tabShop.shop;
        this.id = tabShop.id;
        this.name = tabShop.name;

        for (ItemShop itemShop : tabShop.itemShops) {
            if (itemShop.temp.gender == player.gender || itemShop.temp.gender == 3) {
                this.itemShops.add(new ItemShop(itemShop));
            }
        }
    }
}
