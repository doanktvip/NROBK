package nro.domain.world.npc;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nro.app.Manager;
import nro.consts.ConstNpc;
import nro.consts.ConstOption;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.item.use.BuffAndCharmUseHandler;
import nro.domain.player.Player;
import nro.domain.player.system.Template.ItemOptionTemplate;
import nro.domain.player.system.Template.ItemTemplate;
import nro.domain.player.system.Template.NpcTemplate;
import nro.domain.shop.TabShop;
import nro.domain.shop.TabShopHangDoc;
import nro.domain.shop.TabShopMuaAvatar;
import nro.domain.shop.TabShopSanta;
import nro.domain.shop.TabShopUron;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MagicTreeAndPeaTest {

    private List<NpcTemplate> savedNpcTemplates;
    private List<ItemTemplate> savedItemTemplates;
    private Map<Integer, ItemTemplate> savedItemTemplateMap;

    @AfterEach
    void restoreManagerState() {
        if (savedNpcTemplates != null) {
            Manager.NPC_TEMPLATES.clear();
            Manager.NPC_TEMPLATES.addAll(savedNpcTemplates);
            savedNpcTemplates = null;
        }
        if (savedItemTemplates != null) {
            Manager.ITEM_TEMPLATES.clear();
            Manager.ITEM_TEMPLATES.addAll(savedItemTemplates);
            savedItemTemplates = null;
        }
        if (savedItemTemplateMap != null) {
            Manager.ITEM_TEMPLATE_MAP.clear();
            Manager.ITEM_TEMPLATE_MAP.putAll(savedItemTemplateMap);
            savedItemTemplateMap = null;
        }
        MagicTree.invalidateIconCache();
    }

    @Test
    void elevenLevelsMaxPeasAnd33ElementIconIdsJson() {
        byte[] expectedMaxPeas = {5, 7, 9, 10, 11, 12, 13, 14, 15, 16, 17};
        Player player = new Player();
        for (byte lvl = 1; lvl <= MagicTree.MAX_LEVEL; lvl++) {
            MagicTree tree = new MagicTree(player, lvl, (byte) 0, System.currentTimeMillis(), false, 0L);
            assertEquals(expectedMaxPeas[lvl - 1], tree.getMaxPea(), "getMaxPea sai ở cấp " + lvl);
        }

        // Mock npc_template id=4 với mảng 33 phần tử (3 hành tinh x 11 cấp)
        savedNpcTemplates = new ArrayList<>(Manager.NPC_TEMPLATES);
        Manager.NPC_TEMPLATES.clear();
        StringBuilder json = new StringBuilder("[");
        for (int g = 0; g < 3; g++) {
            for (int l = 1; l <= 11; l++) {
                if (g > 0 || l > 1) {
                    json.append(',');
                }
                json.append(1000 + g * 100 + l);
            }
        }
        json.append(']');

        NpcTemplate dauThan = new NpcTemplate();
        dauThan.id = ConstNpc.DAU_THAN;
        dauThan.iconIdsJson = json.toString();
        Manager.NPC_TEMPLATES.add(dauThan);
        MagicTree.invalidateIconCache();

        for (byte g = 0; g < 3; g++) {
            for (byte l = 1; l <= 11; l++) {
                short expected = (short) (1000 + g * 100 + l);
                assertEquals(expected, MagicTree.resolveTreeIconId(g, l),
                        "Sai iconId cho gender=" + g + ", level=" + l);
            }
        }
    }

    @Test
    void unupgradeMagicTreePreventsGoldDupAndRefundsExactlyHalf() {
        Player player = new Player();
        long costLv4 = MagicTree.getUpgradeGoldCost((byte) 4);
        long initialGold = costLv4 * 2L;
        player.inventory.gold = initialGold;
        MagicTree tree = new MagicTree(player, (byte) 4, (byte) 5, System.currentTimeMillis(), false, 0L);

        // Chưa nâng cấp -> không được cộng vàng
        tree.unupgradeMagicTree();
        assertEquals(initialGold, player.inventory.gold, "Chưa nâng cấp không được hoàn vàng");

        // Nâng cấp cấp 4 -> trừ đúng costLv4
        tree.upgradeMagicTree();
        assertTrue(tree.isUpgrade);
        assertEquals(initialGold - costLv4, player.inventory.gold);

        // Hủy nâng cấp hoàn đúng 50%
        tree.unupgradeMagicTree();
        assertFalse(tree.isUpgrade);
        assertEquals(initialGold - costLv4 + (costLv4 / 2L), player.inventory.gold, "Phải hoàn đúng 50% vàng");

        // Gọi lặp lần 2 -> không cộng thêm (chống dup vàng)
        tree.unupgradeMagicTree();
        assertEquals(initialGold - costLv4 + (costLv4 / 2L), player.inventory.gold, "Gọi lặp unupgradeMagicTree không được dup vàng");
    }

    @Test
    void upgradeMagicTreeBlocksDoubleChargeAndMaxLevel() {
        Player player = new Player();
        long costLv5 = MagicTree.getUpgradeGoldCost((byte) 5);
        long initialGold = costLv5 * 3L;
        player.inventory.gold = initialGold;
        MagicTree tree = new MagicTree(player, (byte) 5, (byte) 5, System.currentTimeMillis(), false, 0L);

        tree.upgradeMagicTree();
        assertTrue(tree.isUpgrade);
        assertEquals(initialGold - costLv5, player.inventory.gold);

        // Gọi lại khi đang isUpgrade == true -> không trừ thêm vàng
        tree.upgradeMagicTree();
        assertEquals(initialGold - costLv5, player.inventory.gold, "Đang nâng cấp không được trừ thêm vàng");

        // Ở cấp 11 (MAX_LEVEL) -> không trừ vàng, không bật isUpgrade
        MagicTree maxTree = new MagicTree(player, MagicTree.MAX_LEVEL, (byte) 17, System.currentTimeMillis(), false, 0L);
        maxTree.upgradeMagicTree();
        assertFalse(maxTree.isUpgrade);
        assertEquals(initialGold - costLv5, player.inventory.gold, "Cấp tối đa không được trừ vàng");
    }

    @Test
    void updateOfflineOver30DaysDoesNotOverflowAndClampsMaxPeas() {
        Player player = new Player();
        long over30DaysAgo = System.currentTimeMillis() - (40L * 24L * 60L * 60L * 1000L);
        MagicTree tree = new MagicTree(player, (byte) 11, (byte) 0, over30DaysAgo, false, 0L);

        tree.update();

        assertEquals(17, tree.currPeas, "Offline > 30 ngày phải đầy đúng getMaxPea() = 17, không tràn int");
    }

    @Test
    void recognizesAll11PeasIncludingType17AndReadsOption109() {
        assertEquals(11, MagicTree.getPeaLevel(1715));
        assertEquals(-1, MagicTree.getPeaLevel(9999));

        for (int i = 0; i < MagicTree.PEA_TEMP.length; i++) {
            Item pea = new Item();
            pea.template = new ItemTemplate();
            pea.template.id = MagicTree.PEA_TEMP[i];
            pea.template.type = 17; // type = 17 như trong item_template DB
            pea.template.name = "Đậu thần cấp " + (i + 1);
            pea.quantity = 1;

            assertEquals(i + 1, MagicTree.getPeaLevel(pea.template.id));
            assertTrue(MagicTree.isPeaItem(pea), "Phải nhận diện đậu cấp " + (i + 1) + " dù type = 17");
        }

        // Kiểm tra đọc hồi HP/KI theo option 109 (ConstOption.RESTORE_HP_KI_FLAT)
        Item pea11 = new Item();
        pea11.template = new ItemTemplate();
        pea11.template.id = 1715;
        pea11.template.type = 17;
        pea11.quantity = 1;

        ItemOptionTemplate opt109 = new ItemOptionTemplate();
        opt109.id = ConstOption.RESTORE_HP_KI_FLAT;
        Item.ItemOption io109 = new Item.ItemOption();
        io109.optionTemplate = opt109;
        io109.param = 2_048_000;
        pea11.itemOptions.add(io109);

        assertEquals(2_048_000, BuffAndCharmUseHandler.resolvePeaHealAmount(pea11));
    }

    @Test
    void fastUpgradeAndFastHarvestGemCostsScaleByRemainingTime() {
        Player player = new Player();
        long now = System.currentTimeMillis();

        // Nâng cấp 9 -> 10: tổng 21d4h (508h), full 7.500 ngọc.
        // Nếu chỉ còn đúng 1 ngày (24h) -> ceil(7500 * 24 / 508) = 355 ngọc
        long totalLv9Ms = (21L * 24L + 4L) * 60L * 60L * 1000L;
        long oneDayMs = 24L * 60L * 60L * 1000L;
        MagicTree upgradeTree = new MagicTree(player, (byte) 9, (byte) 15, now, true, now - (totalLv9Ms - oneDayMs));
        int remainUpgradeGem = upgradeTree.getRemainingUpgradeGemCost();
        assertTrue(remainUpgradeGem >= 354 && remainUpgradeGem <= 356,
                "Cấp 9 còn 1 ngày phải tốn khoảng 355 ngọc thay vì 7.500, thực tế=" + remainUpgradeGem);

        // Kết hạt nhanh cấp 7: maxPea=13, full=15 ngọc.
        // Đang có 12/13 hạt (chỉ thiếu 1 hạt, mới bắt đầu mọc) -> ceil(15 * 1 / 13) = 2 ngọc
        MagicTree harvestTree = new MagicTree(player, (byte) 7, (byte) 12, now, false, 0L);
        int remainHarvestGem = harvestTree.getRemainingHarvestGemCost();
        assertEquals(2, remainHarvestGem, "Thiếu 1/13 hạt phải giảm xuống còn 2 ngọc thay vì 15");

        // Đang 0/13 vừa thu hoạch xong -> phải bằng full 15 ngọc
        MagicTree emptyTree = new MagicTree(player, (byte) 7, (byte) 0, now, false, 0L);
        assertEquals(15, emptyTree.getRemainingHarvestGemCost());
    }

    @Test
    void tabShopsHandleMagicTreeLevel11WithoutThrowing() {
        Player player = new Player();
        player.magicTree = new MagicTree(player, MagicTree.MAX_LEVEL, (byte) 17, System.currentTimeMillis(), false, 0L);

        TabShop emptyTab = new TabShop();
        emptyTab.itemShops = new ArrayList<>();

        assertDoesNotThrow(() -> new TabShopUron(emptyTab, player));
        assertDoesNotThrow(() -> new TabShopSanta(emptyTab, player));
        assertDoesNotThrow(() -> new TabShopHangDoc(emptyTab, player));
        assertDoesNotThrow(() -> new TabShopMuaAvatar(emptyTab, player));
    }

    @Test
    void all11PeasType17AreBlockedFromTradeAndConsign() {
        for (short peaId : MagicTree.PEA_TEMP) {
            Item pea = new Item();
            pea.template = new ItemTemplate();
            pea.template.id = peaId;
            pea.template.type = 17;
            pea.quantity = 1;

            assertTrue(MagicTree.isPeaItem(pea), "Phải nhận diện đậu id=" + peaId);
            assertTrue(pea.isNoTrade(), "Đậu id=" + peaId + " (type 17) phải bị khóa giao dịch trực tiếp");
            assertFalse(pea.isDoKyGui(), "Đậu id=" + peaId + " không được phép ký gửi");
        }
    }

    @Test
    void resolveTreeIconIdReturnsZeroSafelyWhenDbMissing() {
        savedNpcTemplates = new ArrayList<>(Manager.NPC_TEMPLATES);
        Manager.NPC_TEMPLATES.clear();
        MagicTree.invalidateIconCache();

        for (byte g = 0; g < 3; g++) {
            for (byte l = 1; l <= MagicTree.MAX_LEVEL; l++) {
                assertEquals(0, MagicTree.resolveTreeIconId(g, l),
                        "Phải trả về 0 an toàn khi thiếu icon_ids_json (gender=" + g + ", level=" + l + ")");
            }
        }
    }

    @Test
    void fastUpgradeWhenTimerExpiredCompletesWithoutChargingGems() {
        Player player = new Player();
        player.inventory.gem = 500;
        long expiredStart = System.currentTimeMillis() - (2L * 60L * 60L * 1000L); // quá 10 phút của cấp 1
        MagicTree tree = new MagicTree(player, (byte) 1, (byte) 0, expiredStart, true, expiredStart);

        tree.fastUpgradeMagicTree();

        assertEquals(2, tree.level, "Hết giờ nâng cấp phải tự tăng cấp 1 -> 2");
        assertFalse(tree.isUpgrade, "Sau khi hoàn tất nâng cấp isUpgrade phải về false");
        assertEquals(500, player.inventory.gem, "Hết giờ nâng cấp không được trừ ngọc");
    }

    @Test
    void addPeaHarvestCopiesTemplateOption109IndependentlyForAll11Levels() {
        savedItemTemplates = new ArrayList<>(Manager.ITEM_TEMPLATES);
        savedItemTemplateMap = new HashMap<>(Manager.ITEM_TEMPLATE_MAP);
        Manager.ITEM_TEMPLATES.clear();
        Manager.ITEM_TEMPLATE_MAP.clear();

        int[] expectedHeals = {
            2_000, 4_000, 8_000, 16_000, 32_000, 64_000,
            128_000, 256_000, 512_000, 1_024_000, 2_048_000
        };
        ItemOptionTemplate opt109 = new ItemOptionTemplate();
        opt109.id = ConstOption.RESTORE_HP_KI_FLAT;

        for (int i = 0; i < MagicTree.PEA_TEMP.length; i++) {
            ItemTemplate tpl = new ItemTemplate();
            tpl.id = MagicTree.PEA_TEMP[i];
            tpl.type = 17;
            tpl.name = "Đậu thần cấp " + (i + 1);
            tpl.isUpToUp = true;
            Item.ItemOption tplOpt = new Item.ItemOption();
            tplOpt.optionTemplate = opt109;
            tplOpt.param = expectedHeals[i];
            tpl.itemOptions.add(tplOpt);
            Manager.ITEM_TEMPLATES.add(tpl);
            Manager.ITEM_TEMPLATE_MAP.put((int) tpl.id, tpl);
        }

        for (byte lvl = 1; lvl <= MagicTree.MAX_LEVEL; lvl++) {
            Player player = new Player();
            player.inventory.itemsBag.add(ItemService.gI().createItemNull());
            MagicTree tree = new MagicTree(player, lvl, (byte) 5, System.currentTimeMillis(), false, 0L);

            int remain = tree.addPeaHarvest(lvl, 3);
            assertEquals(0, remain, "Phải thu hoạch hết 3 hạt vào hành trang ở cấp " + lvl);

            Item harvested = player.inventory.itemsBag.get(0);
            assertTrue(harvested.isNotNullItem());
            assertEquals(MagicTree.PEA_TEMP[lvl - 1], harvested.template.id);
            assertEquals(1, harvested.itemOptions.size(), "Hạt đậu thu hoạch phải có option 109 từ template");
            assertNotSame(harvested.template.itemOptions, harvested.itemOptions, "Không được dùng chung list với template");
            assertNotSame(harvested.template.itemOptions.get(0), harvested.itemOptions.get(0),
                    "Phải clone ItemOption độc lập");
            assertEquals(expectedHeals[lvl - 1], BuffAndCharmUseHandler.resolvePeaHealAmount(harvested),
                    "Lượng hồi HP/KI sai ở cấp " + lvl);
        }
    }

    @Test
    void resolvePeaHealAmountFallsBackToTemplateOptionsWhenItemOptionsEmpty() {
        ItemOptionTemplate opt109 = new ItemOptionTemplate();
        opt109.id = ConstOption.RESTORE_HP_KI_FLAT;

        ItemTemplate tpl = new ItemTemplate();
        tpl.id = 1715;
        tpl.type = 17;
        Item.ItemOption tplOpt = new Item.ItemOption();
        tplOpt.optionTemplate = opt109;
        tplOpt.param = 2_048_000;
        tpl.itemOptions.add(tplOpt);

        Item oldPea = new Item();
        oldPea.template = tpl;
        oldPea.quantity = 1;
        assertTrue(oldPea.itemOptions.isEmpty());

        assertEquals(2_048_000, BuffAndCharmUseHandler.resolvePeaHealAmount(oldPea),
                "Đậu cũ có itemOptions rỗng phải fallback sang template.itemOptions");
    }

    @Test
    void fastRespawnPeaDoesNotChargeGemWhenAlreadyFullAfterUpdate() {
        Player player = new Player();
        player.inventory.gem = 100;
        long longAgo = System.currentTimeMillis() - (2L * 60L * 60L * 1000L); // 2 giờ đủ mọc đầy 5 hạt cấp 1
        MagicTree tree = new MagicTree(player, (byte) 1, (byte) 0, longAgo, false, 0L);

        tree.fastRespawnPea();

        assertEquals(5, tree.currPeas, "Cây phải tự cập nhật đầy 5 hạt");
        assertEquals(100, player.inventory.gem, "Khi đã đủ hạt trước lúc bấm không được trừ ngọc");
    }

    @Test
    void unupgradeWhenTimerExpiredCompletesLevelUpWithoutRefundingGold() {
        Player player = new Player();
        player.inventory.gold = 1_000_000L;
        long expiredStart = System.currentTimeMillis() - (2L * 60L * 60L * 1000L); // quá 10 phút cấp 1
        MagicTree tree = new MagicTree(player, (byte) 1, (byte) 0, expiredStart, true, expiredStart);

        tree.unupgradeMagicTree();

        assertEquals(2, tree.level, "Hết giờ nâng cấp phải tự lên cấp 2");
        assertFalse(tree.isUpgrade);
        assertEquals(1_000_000L, player.inventory.gold, "Đã nâng cấp xong không được hoàn 50% vàng");
    }

    @Test
    void magicTreeConfigSpecPreservesAll11LevelValues() {
        long[] expectedGold = {
            5_000_000L, 10_000_000L, 20_000_000L, 50_000_000L, 100_000_000L,
            200_000_000L, 400_000_000L, 800_000_000L, 1_200_000_000L, 2_000_000_000L, 0L
        };
        int[] expectedUpgradeGem = {10, 50, 100, 200, 500, 1_000, 2_000, 4_000, 7_500, 10_000, 0};
        int[] expectedHarvestGem = {1, 2, 5, 7, 9, 12, 15, 20, 25, 30, 35};
        int[] expectedMinsPerPea = {1, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50};
        byte[] expectedMaxPeas = {5, 7, 9, 10, 11, 12, 13, 14, 15, 16, 17};

        for (int lvl = 1; lvl <= MagicTreeConfig.MAX_LEVEL; lvl++) {
            MagicTreeConfig.LevelSpec spec = MagicTreeConfig.spec(lvl);
            assertEquals(expectedGold[lvl - 1], spec.gold(), "gold sai ở cấp " + lvl);
            assertEquals(expectedUpgradeGem[lvl - 1], spec.upgradeGem(), "upgradeGem sai ở cấp " + lvl);
            assertEquals(expectedHarvestGem[lvl - 1], spec.harvestGem(), "harvestGem sai ở cấp " + lvl);
            assertEquals(expectedMinsPerPea[lvl - 1], spec.minsPerPea(), "minsPerPea sai ở cấp " + lvl);
            assertEquals(expectedMaxPeas[lvl - 1], spec.maxPeas(), "maxPeas sai ở cấp " + lvl);
        }
    }
}
