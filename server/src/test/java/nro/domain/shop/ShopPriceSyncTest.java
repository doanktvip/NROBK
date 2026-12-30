package nro.domain.shop;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import nro.domain.player.system.Template;
import org.junit.jupiter.api.Test;

class ShopPriceSyncTest {

    @Test
    void syncTemplatePricesPopulatesLowestGoldAndGemFromCurrencyItemId() {
        Template.ItemTemplate aoCalic = new Template.ItemTemplate();
        aoCalic.id = 2;
        Template.ItemTemplate gemItem = new Template.ItemTemplate();
        gemItem.id = 100;
        Template.ItemTemplate rubyItem = new Template.ItemTemplate();
        rubyItem.id = 150;
        Template.ItemTemplate dropOnly = new Template.ItemTemplate();
        dropOnly.id = 200;

        List<Template.ItemTemplate> templates = List.of(aoCalic, gemItem, rubyItem, dropOnly);

        Shop shop1 = new Shop();
        shop1.shopType = ShopService.SPEC_SHOP;
        TabShop tab1 = new TabShop();

        ItemShop is1 = new ItemShop();
        is1.temp = aoCalic;
        is1.currencyItemId = ShopService.CURRENCY_GOLD; // 190 = Vàng
        is1.cost = 20_000L;
        is1.quantity = 1;
        tab1.itemShops.add(is1);

        ItemShop isGem = new ItemShop();
        isGem.temp = gemItem;
        isGem.currencyItemId = ShopService.CURRENCY_GEM; // 77 = Ngọc xanh
        isGem.cost = 50L;
        isGem.quantity = 1;
        tab1.itemShops.add(isGem);

        ItemShop isRuby = new ItemShop();
        isRuby.temp = rubyItem;
        isRuby.currencyItemId = ShopService.CURRENCY_RUBY; // 861 = Hồng ngọc (không ghi vào gold/gem)
        isRuby.cost = 300L;
        isRuby.quantity = 1;
        tab1.itemShops.add(isRuby);

        shop1.tabShops.add(tab1);

        // Shop 2 bán Áo Calic giá cao hơn -> phải giữ mức thấp hơn (20.000) để chống khai thác chênh lệch
        Shop shop2 = new Shop();
        shop2.shopType = ShopService.SPEC_SHOP;
        TabShop tab2 = new TabShop();
        ItemShop is2 = new ItemShop();
        is2.temp = aoCalic;
        is2.currencyItemId = 189; // alias Vàng
        is2.cost = 50_000L;
        is2.quantity = 1;
        tab2.itemShops.add(is2);
        shop2.tabShops.add(tab2);

        ShopService.syncTemplatePricesFromShops(templates, new ArrayList<>(List.of(shop1, shop2)));

        assertEquals(20_000, aoCalic.gold);
        assertEquals(0, aoCalic.gem);
        assertEquals(0, gemItem.gold);
        assertEquals(50, gemItem.gem);
        assertEquals(0, rubyItem.gold);
        assertEquals(0, rubyItem.gem);
        assertEquals(0, dropOnly.gold);
        assertEquals(0, dropOnly.gem);
    }
}
