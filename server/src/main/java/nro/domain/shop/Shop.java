package nro.domain.shop;

import java.util.ArrayList;
import java.util.List;

public class Shop {

    public int id;

    public byte npcId;

    public List<TabShop> tabShops;

    public String tagName;

    public String name;

    public byte shopType;

    public String eventCode;

    /** Lưu trạng thái allGender khi mở shop để refresh UI chính xác sau khi mua món buyOnce. */
    public boolean openedAllGender;

    public Shop() {
        this.tabShops = new ArrayList<>();
    }

    public Shop(Shop shop) {
        this.tabShops = new ArrayList<>();
        this.id = shop.id;
        this.npcId = shop.npcId;
        this.tagName = shop.tagName;
        this.name = shop.name;
        this.shopType = shop.shopType;
        this.eventCode = shop.eventCode;
        this.openedAllGender = shop.openedAllGender;
        for (TabShop tabShop : shop.tabShops) {
            this.tabShops.add(new TabShop(tabShop));
        }
    }

    public ItemShop getItemShop(int temp) {
        for (TabShop tab : this.tabShops) {
            for (ItemShop is : tab.itemShops) {
                if (is.temp != null && is.temp.id == temp) {
                    return is;
                }
            }
        }
        return null;
    }

    public void dispose() {
        if (this.tabShops != null) {
            for (TabShop ts : this.tabShops) {
                ts.dispose();
            }
            this.tabShops.clear();
        }
        this.tabShops = null;
    }
}
