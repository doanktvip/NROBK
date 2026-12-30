package nro.domain.shop;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nro.app.Manager;
import nro.consts.ConstPlayer;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.player.system.Template;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ShopServiceTest {

    private List<Template.ItemTemplate> savedList;
    private Map<Integer, Template.ItemTemplate> savedMap;

    @BeforeEach
    void snapshotTemplates() {
        savedList = new ArrayList<>(Manager.ITEM_TEMPLATES);
        savedMap = new HashMap<>(Manager.ITEM_TEMPLATE_MAP);
    }

    @AfterEach
    void restoreTemplates() {
        Manager.ITEM_TEMPLATES.clear();
        Manager.ITEM_TEMPLATES.addAll(savedList);
        Manager.ITEM_TEMPLATE_MAP.clear();
        Manager.ITEM_TEMPLATE_MAP.putAll(savedMap);
    }

    private static Template.ItemTemplate registerTemplate(int id, int type, int gender, String name, int iconId) {
        Template.ItemTemplate tpl = new Template.ItemTemplate();
        tpl.id = (short) id;
        tpl.type = (byte) type;
        tpl.gender = (byte) gender;
        tpl.name = name;
        tpl.iconID = (short) iconId;
        Manager.ITEM_TEMPLATE_MAP.put(id, tpl);
        Manager.ITEM_TEMPLATES.add(tpl);
        return tpl;
    }

    private static Item makeItem(Template.ItemTemplate tpl, int qty) {
        Item it = new Item();
        it.template = tpl;
        it.quantity = qty;
        return it;
    }

    @Test
    void tryPayItemShopDeductsAllSixCurrenciesAndBagItemAndRejectsInsufficientBalance() {
        Template.ItemTemplate thoiVang = registerTemplate(457, 27, 3, "Thỏi vàng", 4028);
        Player pl = new Player();
        pl.inventory.gold = 10_000L;
        pl.inventory.gem = 100;
        pl.inventory.ruby = 50;
        pl.inventory.capsuleBang = 30;
        pl.inventory.diemNap = 20;
        pl.inventory.diemSanBoss = 15;
        pl.inventory.itemsBag.add(makeItem(thoiVang, 5));

        ShopService svc = ShopService.gI();

        // 1. Vàng (190)
        ItemShop goldItem = new ItemShop();
        goldItem.currencyItemId = ShopService.CURRENCY_GOLD;
        goldItem.cost = 4_000L;
        assertTrue(svc.tryPayItemShop(pl, goldItem));
        assertEquals(6_000L, pl.inventory.gold);
        goldItem.cost = 9_999L;
        assertFalse(svc.tryPayItemShop(pl, goldItem));
        assertEquals(6_000L, pl.inventory.gold);

        // 2. Ngọc xanh (77) — xác nhận trừ gem thật sự
        ItemShop gemItem = new ItemShop();
        gemItem.currencyItemId = ShopService.CURRENCY_GEM;
        gemItem.cost = 40L;
        assertTrue(svc.tryPayItemShop(pl, gemItem));
        assertEquals(60, pl.inventory.gem);
        gemItem.cost = 100L;
        assertFalse(svc.tryPayItemShop(pl, gemItem));
        assertEquals(60, pl.inventory.gem);

        // 3. Hồng ngọc (861)
        ItemShop rubyItem = new ItemShop();
        rubyItem.currencyItemId = ShopService.CURRENCY_RUBY;
        rubyItem.cost = 20L;
        assertTrue(svc.tryPayItemShop(pl, rubyItem));
        assertEquals(30, pl.inventory.ruby);
        rubyItem.cost = 31L;
        assertFalse(svc.tryPayItemShop(pl, rubyItem));

        // 4. Capsule Bang (360)
        ItemShop capItem = new ItemShop();
        capItem.currencyItemId = ShopService.CURRENCY_CAPSULE_BANG;
        capItem.cost = 10L;
        assertTrue(svc.tryPayItemShop(pl, capItem));
        assertEquals(20, pl.inventory.capsuleBang);
        capItem.cost = 25L;
        assertFalse(svc.tryPayItemShop(pl, capItem));

        // 5. Điểm nạp (1849)
        ItemShop napItem = new ItemShop();
        napItem.currencyItemId = ShopService.CURRENCY_DIEM_NAP;
        napItem.cost = 5L;
        assertTrue(svc.tryPayItemShop(pl, napItem));
        assertEquals(15, pl.inventory.diemNap);
        napItem.cost = 20L;
        assertFalse(svc.tryPayItemShop(pl, napItem));

        // 6. Điểm săn boss (1850)
        ItemShop bossItem = new ItemShop();
        bossItem.currencyItemId = ShopService.CURRENCY_DIEM_SAN_BOSS;
        bossItem.cost = 10L;
        assertTrue(svc.tryPayItemShop(pl, bossItem));
        assertEquals(5, pl.inventory.diemSanBoss);
        bossItem.cost = 6L;
        assertFalse(svc.tryPayItemShop(pl, bossItem));

        // 7. Vật phẩm hành trang (457 Thỏi vàng)
        ItemShop bagPayItem = new ItemShop();
        bagPayItem.currencyItemId = 457;
        bagPayItem.cost = 3L;
        assertTrue(svc.tryPayItemShop(pl, bagPayItem));
        assertEquals(2, pl.inventory.itemsBag.get(0).quantity);
        bagPayItem.cost = 3L;
        assertFalse(svc.tryPayItemShop(pl, bagPayItem));
        assertEquals(2, pl.inventory.itemsBag.get(0).quantity);
    }

    @Test
    void buyOnceHidesOwnedItemsInResolveShopAndBlocksDuplicatePurchase() {
        Template.ItemTemplate tennis = registerTemplate(453, 16, 3, "Tàu vũ trụ Tennis", 4123);
        Template.ItemTemplate bongTai = registerTemplate(454, 16, 3, "Bông tai Porata", 4124);
        Template.ItemTemplate uniqueBox = registerTemplate(900, 16, 3, "Vật phẩm mua 1 lần", 4125);
        Template.ItemTemplate normalItem = registerTemplate(901, 17, 3, "Vật phẩm thường", 4126);

        Player pl = new Player();
        pl.gender = ConstPlayer.TRAI_DAT;
        pl.haveTennisSpaceShip = true;
        pl.inventory.gold = 100_000L;
        pl.inventory.itemsBag.add(makeItem(bongTai, 1));
        pl.inventory.itemsBag.add(makeItem(uniqueBox, 1));
        // Thêm 1 ô trống hành trang để không bị chặn bởi "Hành trang đầy"
        pl.inventory.itemsBag.add(new Item());

        Shop rawShop = new Shop();
        rawShop.shopType = ShopService.SPEC_SHOP;
        rawShop.tagName = "TEST_BUY_ONCE";
        TabShop tab = new TabShop();
        tab.shop = rawShop;
        tab.id = 1;
        tab.name = "Tab 1";

        ItemShop isTennis = new ItemShop();
        isTennis.tabShop = tab;
        isTennis.temp = tennis;
        isTennis.buyOnce = true;
        isTennis.currencyItemId = ShopService.CURRENCY_GOLD;
        isTennis.cost = 1_000L;

        ItemShop isBongTai = new ItemShop();
        isBongTai.tabShop = tab;
        isBongTai.temp = bongTai;
        isBongTai.buyOnce = true;
        isBongTai.currencyItemId = ShopService.CURRENCY_GOLD;
        isBongTai.cost = 1_000L;

        ItemShop isUnique = new ItemShop();
        isUnique.tabShop = tab;
        isUnique.temp = uniqueBox;
        isUnique.buyOnce = true;
        isUnique.currencyItemId = ShopService.CURRENCY_GOLD;
        isUnique.cost = 1_000L;

        ItemShop isNormal = new ItemShop();
        isNormal.tabShop = tab;
        isNormal.temp = normalItem;
        isNormal.buyOnce = false;
        isNormal.currencyItemId = ShopService.CURRENCY_GOLD;
        isNormal.cost = 1_000L;

        tab.itemShops.addAll(List.of(isTennis, isBongTai, isUnique, isNormal));
        rawShop.tabShops.add(tab);

        // 1. resolveShop phải ẩn cả 3 món buyOnce đã sở hữu, chỉ giữ lại normalItem
        Shop resolved = ShopService.gI().resolveShop(pl, rawShop, true);
        assertEquals(1, resolved.tabShops.get(0).itemShops.size());
        assertEquals(901, resolved.tabShops.get(0).itemShops.get(0).temp.id);

        // 2. Chặn mua trùng trực tiếp ở server (giả lập client spoof gói mua món đã sở hữu)
        pl.idMark.setShopOpen(rawShop);
        ShopService.gI().buyItem(pl, 900);
        assertEquals(100_000L, pl.inventory.gold, "Không được trừ tiền khi mua trùng món buy_once đã sở hữu");
    }

    @Test
    void getCurrencyIconIdResolvesDirectlyByCurrencyItemIdWithoutIconCollision() {
        // Hai item khác nhau cố tình có cùng iconID = 7223, và item 1850 có icon riêng 8888
        registerTemplate(1849, 25, 3, "Điểm nạp", 7223);
        registerTemplate(1850, 25, 3, "Điểm săn boss", 8888);
        registerTemplate(9999, 25, 3, "Item trùng icon 7223", 7223);

        ItemShop isDiemNap = new ItemShop();
        isDiemNap.currencyItemId = 1849;
        assertEquals(7223, isDiemNap.getCurrencyIconId());

        ItemShop isDiemSanBoss = new ItemShop();
        isDiemSanBoss.currencyItemId = 1850;
        assertEquals(8888, isDiemSanBoss.getCurrencyIconId());

        // currencyItemId == null -> fallback an toàn 930
        ItemShop isNull = new ItemShop();
        isNull.currencyItemId = null;
        assertEquals(930, isNull.getCurrencyIconId());
    }

    @Test
    void resolveShopDynamicCostFor1627DoesNotMutateOriginalShop() {
        Template.ItemTemplate expandBag = registerTemplate(1627, 26, 3, "Mở rộng hành trang", 5000);

        Shop rawShop = new Shop();
        rawShop.shopType = ShopService.SPEC_SHOP;
        rawShop.tagName = "TEST_1627";
        TabShop tab = new TabShop();
        tab.shop = rawShop;
        tab.id = 1;
        tab.name = "Tab 1";

        ItemShop is = new ItemShop();
        is.tabShop = tab;
        is.temp = expandBag;
        is.currencyItemId = ShopService.CURRENCY_GEM;
        is.cost = 100L;
        tab.itemShops.add(is);
        rawShop.tabShops.add(tab);

        Player pl40 = new Player();
        for (int i = 0; i < 40; i++) {
            pl40.inventory.itemsBag.add(new Item());
        }
        Player pl20 = new Player();
        for (int i = 0; i < 20; i++) {
            pl20.inventory.itemsBag.add(new Item());
        }

        Shop resolved40 = ShopService.gI().resolveShop(pl40, rawShop, true);
        Shop resolved20 = ShopService.gI().resolveShop(pl20, rawShop, true);

        assertEquals(12L, resolved40.tabShops.get(0).itemShops.get(0).cost);
        assertEquals(1L, resolved20.tabShops.get(0).itemShops.get(0).cost);
        assertEquals(100L, is.cost, "Không được ghi đè cost trên Shop gốc trong Manager.SHOPS");
    }

    @Test
    void tryPayItemShopRejectsNullCurrencyWhenCostPositiveAndAllowsZeroCost() {
        Player pl = new Player();
        pl.inventory.gold = 10_000L;
        ShopService svc = ShopService.gI();

        ItemShop missingCurrency = new ItemShop();
        missingCurrency.cost = 500L;
        missingCurrency.currencyItemId = null;
        assertFalse(svc.tryPayItemShop(pl, missingCurrency));
        assertEquals(10_000L, pl.inventory.gold);

        ItemShop freeNullCurrency = new ItemShop();
        freeNullCurrency.cost = 0L;
        freeNullCurrency.currencyItemId = null;
        assertTrue(svc.tryPayItemShop(pl, freeNullCurrency));

        ItemShop freeWithCurrency = new ItemShop();
        freeWithCurrency.cost = 0L;
        freeWithCurrency.currencyItemId = ShopService.CURRENCY_GOLD;
        assertTrue(svc.tryPayItemShop(pl, freeWithCurrency));
        assertEquals(10_000L, pl.inventory.gold);
    }

    @Test
    void buyItemInLegacyTabIdsUsesUnifiedCurrencyPayment() {
        int[] legacyTabIds = {30, 44, 49, 59, 60};
        Template.ItemOptionTemplate dummyOpt = new Template.ItemOptionTemplate();
        dummyOpt.id = 102;
        dummyOpt.name = "Không có chức năng";

        Shop shop = new Shop();
        shop.shopType = ShopService.SPEC_SHOP;
        shop.tagName = "TEST_LEGACY_TABS";

        Player pl = new Player();
        pl.inventory.gold = 5_000L;
        for (int i = 0; i < legacyTabIds.length; i++) {
            pl.inventory.itemsBag.add(new Item());
            int itemId = 950 + i;
            Template.ItemTemplate tpl = registerTemplate(itemId, 17, 3, "Item tab " + legacyTabIds[i], 6000 + i);
            TabShop tab = new TabShop();
            tab.shop = shop;
            tab.id = legacyTabIds[i];
            tab.name = "Tab " + legacyTabIds[i];

            ItemShop is = new ItemShop();
            is.tabShop = tab;
            is.temp = tpl;
            is.quantity = 1;
            is.currencyItemId = ShopService.CURRENCY_GOLD;
            is.cost = 1_000L;
            is.options.add(new Item.ItemOption(dummyOpt, 0));
            tab.itemShops.add(is);
            shop.tabShops.add(tab);
        }

        pl.idMark.setShopOpen(shop);
        long expectedGold = 5_000L;
        for (int i = 0; i < legacyTabIds.length; i++) {
            int itemId = 950 + i;
            ShopService.gI().buyItem(pl, itemId);
            expectedGold -= 1_000L;
            assertEquals(expectedGold, pl.inventory.gold, "Tab " + legacyTabIds[i] + " phải trừ đúng 1000 vàng");
        }
        assertEquals(0L, pl.inventory.gold);
    }

    @Test
    void santaHeadChargesViaTryPayItemShopAndRejectsInsufficientBalance() {
        Template.ItemTemplate hairTpl = registerTemplate(800, 5, 3, "Tóc Santa", 7000);
        hairTpl.head = 555;

        Shop santaShop = new Shop();
        santaShop.shopType = ShopService.SPEC_SHOP;
        santaShop.tagName = "SANTA_HEAD";
        TabShop tab = new TabShop();
        tab.shop = santaShop;
        tab.id = 1;
        tab.name = "Tóc";

        ItemShop is = new ItemShop();
        is.tabShop = tab;
        is.temp = hairTpl;
        is.currencyItemId = ShopService.CURRENCY_GOLD;
        is.cost = 5_000L;
        tab.itemShops.add(is);
        santaShop.tabShops.add(tab);

        Player pl = new Player();
        pl.head = 10;
        pl.inventory.gold = 3_000L;
        pl.idMark.setTagNameShop("SANTA_HEAD");
        pl.idMark.setShopOpen(santaShop);

        // Không đủ tiền -> từ chối đổi đầu, không trừ vàng
        ShopService.gI().takeItem(pl, (byte) 0, 800);
        assertEquals(10, pl.head);
        assertEquals(3_000L, pl.inventory.gold);

        // Đủ tiền -> trừ đúng 5000 vàng và đổi sang đầu 555
        pl.inventory.gold = 5_000L;
        ShopService.gI().takeItem(pl, (byte) 0, 800);
        assertEquals(555, pl.head);
        assertEquals(0L, pl.inventory.gold);
    }
}
