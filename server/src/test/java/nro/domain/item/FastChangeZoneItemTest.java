package nro.domain.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nro.app.Manager;
import nro.consts.ConstItem;
import nro.consts.ConstOption;
import nro.domain.player.Player;
import nro.domain.player.system.Template;
import nro.domain.shop.ItemShop;
import nro.domain.shop.Shop;
import nro.domain.shop.ShopService;
import nro.domain.shop.TabShop;
import nro.domain.world.map.ChangeMapService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FastChangeZoneItemTest {

    private List<Template.ItemTemplate> savedItemList;
    private Map<Integer, Template.ItemTemplate> savedItemMap;
    private Map<Integer, Template.ItemOptionTemplate> savedOptMap;

    @BeforeEach
    void setUp() {
        savedItemList = new ArrayList<>(Manager.ITEM_TEMPLATES);
        savedItemMap = new HashMap<>(Manager.ITEM_TEMPLATE_MAP);
        savedOptMap = new HashMap<>(Manager.ITEM_OPTION_TEMPLATE_MAP);

        Template.ItemOptionTemplate opt92 = new Template.ItemOptionTemplate();
        opt92.id = ConstOption.USE_DURATION_MINUTES;
        opt92.name = "Thời gian sử dụng # phút";
        Manager.ITEM_OPTION_TEMPLATE_MAP.put(ConstOption.USE_DURATION_MINUTES, opt92);

        Template.ItemTemplate tpl1523 = new Template.ItemTemplate();
        tpl1523.id = (short) ConstItem.CHUYEN_KHU_NHANH;
        tpl1523.type = 16;
        tpl1523.gender = 3;
        tpl1523.name = "Giảm thời gian đổi khu";
        tpl1523.iconID = 4387;
        tpl1523.itemOptions.add(new Item.ItemOption(ConstOption.USE_DURATION_MINUTES, 60));
        Manager.ITEM_TEMPLATE_MAP.put(ConstItem.CHUYEN_KHU_NHANH, tpl1523);
        Manager.ITEM_TEMPLATES.add(tpl1523);
    }

    @AfterEach
    void tearDown() {
        Manager.ITEM_TEMPLATES.clear();
        Manager.ITEM_TEMPLATES.addAll(savedItemList);
        Manager.ITEM_TEMPLATE_MAP.clear();
        Manager.ITEM_TEMPLATE_MAP.putAll(savedItemMap);
        Manager.ITEM_OPTION_TEMPLATE_MAP.clear();
        Manager.ITEM_OPTION_TEMPLATE_MAP.putAll(savedOptMap);
    }

    private static int getOption92Param(Item item) {
        for (Item.ItemOption opt : item.itemOptions) {
            if (opt != null && opt.optionTemplate != null
                    && opt.optionTemplate.id == ConstOption.USE_DURATION_MINUTES) {
                return opt.param;
            }
        }
        return -1;
    }

    @Test
    void buyingItem1523CreatesOnceAndStacksOption92MinutesOnRepeatPurchase() {
        Template.ItemTemplate tpl = Manager.ITEM_TEMPLATE_MAP.get(ConstItem.CHUYEN_KHU_NHANH);
        Shop shop = new Shop();
        shop.tagName = "TEST_SHOP";
        TabShop tab = new TabShop();
        tab.shop = shop;
        tab.id = 1;
        tab.name = "Tiện ích";

        ItemShop is = new ItemShop();
        is.tabShop = tab;
        is.temp = tpl;
        is.quantity = 1;
        is.currencyItemId = ShopService.CURRENCY_GOLD;
        is.cost = 1_000L;
        is.options.add(new Item.ItemOption(ConstOption.USE_DURATION_MINUTES, 60));
        tab.itemShops.add(is);
        shop.tabShops.add(tab);

        Player pl = new Player();
        pl.inventory.gold = 5_000L;
        // Bag with exactly 1 empty slot
        pl.inventory.itemsBag.add(ItemService.gI().createItemNull());
        pl.idMark.setShopOpen(shop);

        // 1st purchase -> creates 1 item #1523 with option #92 = 60
        ShopService.gI().buyItem(pl, ConstItem.CHUYEN_KHU_NHANH);
        long countAfterFirst = pl.inventory.itemsBag.stream()
                .filter(it -> it != null && it.isNotNullItem() && it.template.id == ConstItem.CHUYEN_KHU_NHANH)
                .count();
        assertEquals(1L, countAfterFirst);
        Item owned = pl.inventory.itemsBag.get(0);
        assertEquals(ConstItem.CHUYEN_KHU_NHANH, owned.template.id);
        assertEquals(60, getOption92Param(owned));
        assertEquals(4_000L, pl.inventory.gold);

        // 2nd purchase (even with 0 empty bag slots!) -> stacks +60 -> 120 onto existing item
        assertEquals(0, InventoryService.gI().getCountEmptyBag(pl));
        ShopService.gI().buyItem(pl, ConstItem.CHUYEN_KHU_NHANH);
        long countAfterSecond = pl.inventory.itemsBag.stream()
                .filter(it -> it != null && it.isNotNullItem() && it.template.id == ConstItem.CHUYEN_KHU_NHANH)
                .count();
        assertEquals(1L, countAfterSecond, "Repeat purchase must not create a second #1523 item");
        assertEquals(120, getOption92Param(owned));
        assertEquals(3_000L, pl.inventory.gold);

        // Purchase that would exceed 500 minutes cap -> rejected without deducting gold
        owned.itemOptions.get(0).param = 460;
        ShopService.gI().buyItem(pl, ConstItem.CHUYEN_KHU_NHANH);
        assertEquals(460, getOption92Param(owned), "Purchase exceeding 500 minutes must be blocked");
        assertEquals(3_000L, pl.inventory.gold, "Gold must not be deducted when cap is exceeded");
    }

    @Test
    void toggleFastChangeZoneDrawsCapsAt500MinutesRefundsAndRejectsZeroMinutes() {
        Player pl = new Player();
        Item item = ItemService.gI().createNewItem((short) ConstItem.CHUYEN_KHU_NHANH);
        item.itemOptions.clear();
        item.itemOptions.add(new Item.ItemOption(ConstOption.USE_DURATION_MINUTES, 600));

        // Turn on: draws 500 minutes (caps at 500), leaves 100 minutes on item
        ItemTimeService.gI().turnOnFastChangeZone(pl, item);
        assertTrue(pl.itemTime.hasSystemTimer(ItemTime.SYS_FAST_CHANGE_ZONE));
        assertEquals(100, getOption92Param(item));
        assertEquals(ChangeMapService.FAST_CHANGE_ZONE_COOLDOWN_MS, ChangeMapService.getChangeZoneCooldownMs(pl));

        // Turn off: refunds remaining minutes back to option #92 and removes timer
        ItemTimeService.gI().turnOffFastChangeZone(pl, item);
        assertFalse(pl.itemTime.hasSystemTimer(ItemTime.SYS_FAST_CHANGE_ZONE));
        int afterRefund = getOption92Param(item);
        assertTrue(afterRefund >= 599 && afterRefund <= 600, "Expected ~600 minutes after refund, got " + afterRefund);
        assertEquals(ChangeMapService.NORMAL_CHANGE_ZONE_COOLDOWN_MS, ChangeMapService.getChangeZoneCooldownMs(pl));

        // 0 minutes -> blocked, timer stays inactive, item stays intact
        item.itemOptions.get(0).param = 0;
        ItemTimeService.gI().turnOnFastChangeZone(pl, item);
        assertFalse(pl.itemTime.hasSystemTimer(ItemTime.SYS_FAST_CHANGE_ZONE));
        assertEquals(0, getOption92Param(item));
        assertEquals(ChangeMapService.NORMAL_CHANGE_ZONE_COOLDOWN_MS, ChangeMapService.getChangeZoneCooldownMs(pl));

        // Permanent item #1523 must never expire or drain option #92 in isOutOfDateTime
        item.createTime = System.currentTimeMillis() - (10L * 24 * 60 * 60 * 1000L);
        assertFalse(ItemService.gI().isOutOfDateTime(item), "Item #1523 must never expire even at 0 minutes");
        item.itemOptions.get(0).param = 120;
        assertFalse(ItemService.gI().isOutOfDateTime(item));
        assertEquals(120, getOption92Param(item), "Item #1523 option #92 must not drain passively while in bag");
    }
}
