package nro.domain.shop;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import nro.domain.player.system.Template;
import org.junit.jupiter.api.Test;

class ShopPriceSyncTest {

    @Test
    void syncTemplatePricesPopulatesLowestGoldAndGemFromShops() {
        Template.ItemTemplate aoCalic = new Template.ItemTemplate();
        aoCalic.id = 2;
        Template.ItemTemplate gemItem = new Template.ItemTemplate();
        gemItem.id = 100;
        Template.ItemTemplate dropOnly = new Template.ItemTemplate();
        dropOnly.id = 200;

        List<Template.ItemTemplate> templates = List.of(aoCalic, gemItem, dropOnly);

        Shop shop1 = new Shop();
        TabShop tab1 = new TabShop();
        ItemShop is1 = new ItemShop();
        is1.temp = aoCalic;
        is1.typeSell = 0; // GOLD
        is1.cost = 20_000;
        is1.quantity = 1;
        tab1.itemShops.add(is1);

        ItemShop isGem = new ItemShop();
        isGem.temp = gemItem;
        isGem.typeSell = 1; // GEM
        isGem.cost = 50;
        isGem.quantity = 1;
        tab1.itemShops.add(isGem);
        shop1.tabShops.add(tab1);

        // Shop 2 bán Áo Calic giá cao hơn -> phải giữ mức thấp hơn (20.000) để chống khai thác chênh lệch
        Shop shop2 = new Shop();
        TabShop tab2 = new TabShop();
        ItemShop is2 = new ItemShop();
        is2.temp = aoCalic;
        is2.typeSell = 0;
        is2.cost = 50_000;
        is2.quantity = 1;
        tab2.itemShops.add(is2);
        shop2.tabShops.add(tab2);

        ShopService.syncTemplatePricesFromShops(templates, new ArrayList<>(List.of(shop1, shop2)));

        assertEquals(20_000, aoCalic.gold);
        assertEquals(0, aoCalic.gem);
        assertEquals(0, gemItem.gold);
        assertEquals(50, gemItem.gem);
        assertEquals(0, dropOnly.gold);
        assertEquals(0, dropOnly.gem);
    }

    @Test
    void specShopUsesIconSpecForGoldAndGemInsteadOfTypeSell() {
        Template.ItemTemplate goldCoin = new Template.ItemTemplate();
        goldCoin.id = 189;
        goldCoin.iconID = 930;

        Template.ItemTemplate greenGem = new Template.ItemTemplate();
        greenGem.id = 77;
        greenGem.iconID = 932;

        Template.ItemTemplate aoVai3Lo = new Template.ItemTemplate();
        aoVai3Lo.id = 0;

        Template.ItemTemplate specGemItem = new Template.ItemTemplate();
        specGemItem.id = 10;

        Shop bunmaSpecShop = new Shop();
        bunmaSpecShop.typeShop = 3; // SPEC_SHOP
        TabShop tab = new TabShop();

        // Giống hệt DB Bunma: typeSell = 1 nhưng iconSpec = 930 (vàng) -> phải map vào gold, KHÔNG phải gem!
        ItemShop isGold = new ItemShop();
        isGold.temp = aoVai3Lo;
        isGold.typeSell = 1;
        isGold.iconSpec = 930;
        isGold.cost = 500;
        tab.itemShops.add(isGold);

        ItemShop isGem = new ItemShop();
        isGem.temp = specGemItem;
        isGem.typeSell = 0;
        isGem.iconSpec = 932;
        isGem.cost = 40;
        tab.itemShops.add(isGem);

        bunmaSpecShop.tabShops.add(tab);

        ShopService.syncTemplatePricesFromShops(
                List.of(goldCoin, greenGem, aoVai3Lo, specGemItem),
                List.of(bunmaSpecShop)
        );

        assertEquals(500, aoVai3Lo.gold);
        assertEquals(0, aoVai3Lo.gem);
        assertEquals(0, specGemItem.gold);
        assertEquals(40, specGemItem.gem);
    }
}
