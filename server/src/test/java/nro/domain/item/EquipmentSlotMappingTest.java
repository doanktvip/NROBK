package nro.domain.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import nro.consts.ConstItem;
import nro.consts.ConstOption;
import nro.consts.ConstPlayer;
import nro.data.DataGame;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.player.system.Template;
import nro.domain.world.npc.MagicTreeConfig;
import nro.network.presenter.EffectPresenter;
import org.junit.jupiter.api.Test;

class EquipmentSlotMappingTest {

    private static Item makeEquip(int id, int type, int head) {
        Template.ItemTemplate tpl = new Template.ItemTemplate();
        tpl.id = (short) id;
        tpl.type = (byte) type;
        tpl.gender = 3;
        tpl.name = "Item-" + id;
        tpl.head = (short) head;
        Item item = new Item();
        item.template = tpl;
        item.quantity = 1;
        Template.ItemOptionTemplate optTpl = new Template.ItemOptionTemplate();
        optTpl.id = 73;
        optTpl.name = "Default";
        Item.ItemOption opt = new Item.ItemOption();
        opt.optionTemplate = optTpl;
        opt.param = 0;
        item.itemOptions.add(opt);
        return item;
    }

    @Test
    void resolveBodySlotMapsAll17WearableTypesAndRejectsNonWearables() {
        for (int type = 0; type <= 15; type++) {
            assertEquals(type, InventoryService.resolveBodySlot(type), "Type " + type + " must map to slot " + type);
            assertTrue(InventoryService.isWearableType(type));
        }
        assertEquals(16, InventoryService.resolveBodySlot(31), "Type 31 (Bóng mờ) must map to slot 16");
        assertTrue(InventoryService.isWearableType(31));

        for (int type = 16; type <= 30; type++) {
            assertEquals(-1, InventoryService.resolveBodySlot(type), "Type " + type + " must not be wearable");
            assertFalse(InventoryService.isWearableType(type));
        }
        assertEquals(-1, InventoryService.resolveBodySlot(32));
        assertEquals(-1, InventoryService.resolveBodySlot(99));
        assertEquals(-1, InventoryService.resolveBodySlot(-1));
    }

    @Test
    void playerGetHeadRespectsPriorityBaseAvatarCostumeFusionAndFallsThroughWhenCostumeHeadMinusOne() {
        Player pl = new Player();
        pl.gender = ConstPlayer.TRAI_DAT;
        pl.head = 100;
        pl.fusion.typeFusion = ConstPlayer.NON_FUSION;
        while (pl.inventory.itemsBody.size() < Inventory.BODY_SLOT_COUNT) {
            pl.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }

        // 1. Only base head
        assertEquals((short) 100, pl.getHead());

        // 2. Avatar (slot 6) overrides base head
        pl.inventory.itemsBody.set(6, makeEquip(682, 6, 600));
        assertEquals((short) 600, pl.getHead(), "Avatar (slot 6) must override base head");

        // 3. Costume (slot 5) with head == -1 falls through to Avatar (slot 6)
        pl.inventory.itemsBody.set(5, makeEquip(900, 5, -1));
        assertEquals((short) 600, pl.getHead(), "Costume with head == -1 must fall through to Avatar");

        // 4. Costume (slot 5) with valid head overrides Avatar
        pl.inventory.itemsBody.set(5, makeEquip(901, 5, 500));
        assertEquals((short) 500, pl.getHead(), "Costume (slot 5) must override Avatar (slot 6)");

        // 5. Fusion overrides Costume
        pl.fusion.typeFusion = ConstPlayer.LUONG_LONG_NHAT_THE;
        assertEquals((short) 380, pl.getHead(), "Fusion must override Costume (slot 5)");
    }

    @Test
    void magicTreeConfigIsPeaItemRejectsAvatarType6AndAcceptsActualPea() {
        Item avatar = makeEquip(682, 6, 600);
        assertFalse(MagicTreeConfig.isPeaItem(avatar), "Avatar (type 6, id 682) must not be treated as a pea");

        Item peaLv1 = makeEquip(13, 17, -1);
        assertTrue(MagicTreeConfig.isPeaItem(peaLv1), "Pea #13 (type 17) must be recognized as a pea");
    }

    @Test
    void addItemBagKeepsType9MountAndType10LinhThuWhileAddingSystemCurrencyById() {
        Player pl = new Player();
        pl.inventory.gold = 0;
        pl.inventory.gem = 0;
        pl.inventory.ruby = 0;
        for (int i = 0; i < 10; i++) {
            pl.inventory.itemsBag.add(ItemService.gI().createItemNull());
        }

        Item mount = makeEquip(733, 9, -1);
        Item linhThu = makeEquip(1393, 10, -1);
        assertTrue(InventoryService.gI().addItemBag(pl, mount), "Type 9 mount must be added to bag");
        assertTrue(InventoryService.gI().addItemBag(pl, linhThu), "Type 10 linh thu must be added to bag");
        assertEquals(0L, pl.inventory.gold, "Type 9 mount must not be converted to gold");
        assertEquals(0, pl.inventory.gem, "Type 10 linh thu must not be converted to gem");
        assertTrue(InventoryService.gI().isExistItemBag(pl, 733), "Mount #733 must exist in bag");
        assertTrue(InventoryService.gI().isExistItemBag(pl, 1393), "Linh thu #1393 must exist in bag");

        Item gold76 = makeEquip(76, 19, -1);
        gold76.quantity = 500;
        Item gold190 = makeEquip(190, 19, -1);
        gold190.quantity = 1500;
        Item gem77 = makeEquip(77, 19, -1);
        gem77.quantity = 25;
        Item ruby861 = makeEquip(861, 19, -1);
        ruby861.quantity = 40;

        assertTrue(InventoryService.gI().addItemBag(pl, gold76));
        assertTrue(InventoryService.gI().addItemBag(pl, gold190));
        assertTrue(InventoryService.gI().addItemBag(pl, gem77));
        assertTrue(InventoryService.gI().addItemBag(pl, ruby861));

        assertEquals(2000L, pl.inventory.gold, "Currency #76 and #190 must add gold");
        assertEquals(25, pl.inventory.gem, "Currency #77 must add gem");
        assertEquals(40, pl.inventory.ruby, "Currency #861 must add ruby");
    }

    @Test
    void playerGetMountReturnsMappedOrFallbackPartPlus30000ForType9() {
        Player pl = new Player();
        pl.gender = ConstPlayer.TRAI_DAT;
        while (pl.inventory.itemsBody.size() < Inventory.BODY_SLOT_COUNT) {
            pl.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }

        // 1. Type 9 with id >= 500 using fallback (part + 30000) when not in MAP_MOUNT_NUM
        Item fallbackMount = makeEquip(733, 9, -1);
        fallbackMount.template.part = 42;
        DataGame.MAP_MOUNT_NUM.remove(fallbackMount.template.id);
        pl.inventory.itemsBody.set(9, fallbackMount);
        assertEquals((short) 30042, pl.getMount(), "Type 9 mount >= 500 must fallback to part + 30000");

        // 2. Type 9 with id >= 500 using MAP_MOUNT_NUM entry
        DataGame.MAP_MOUNT_NUM.put(fallbackMount.template.id, (short) 30099);
        try {
            assertEquals((short) 30099, pl.getMount(), "Type 9 mount >= 500 must prefer MAP_MOUNT_NUM");
        } finally {
            DataGame.MAP_MOUNT_NUM.remove(fallbackMount.template.id);
        }

        // 3. Type 9 with id < 500 returns template id directly
        Item classicMount = makeEquip(346, 9, -1);
        pl.inventory.itemsBody.set(9, classicMount);
        assertEquals((short) 346, pl.getMount(), "Type 9 mount < 500 must return template id");

        // 4. Wrong gender returns -1
        classicMount.template.gender = ConstPlayer.NAMEC;
        assertEquals((short) -1, pl.getMount(), "Mount with mismatched gender must return -1");

        // 5. Effect layer helper check (slot 10 Linh thu -> layer 5; slot 13 Danh hieu -> layer 6; slot 15 -> -1 if >=201 else 1)
        assertEquals(5, EffectPresenter.resolveBodyEffectLayer(10, 1029));
        assertEquals(5, EffectPresenter.resolveBodyEffectLayer(10, 150));
        assertEquals(6, EffectPresenter.resolveBodyEffectLayer(13, 1009));
        assertEquals(6, EffectPresenter.resolveBodyEffectLayer(13, 150));
        assertEquals(-1, EffectPresenter.resolveBodyEffectLayer(15, 201));
        assertEquals(-1, EffectPresenter.resolveBodyEffectLayer(15, 350));
        assertEquals(1, EffectPresenter.resolveBodyEffectLayer(15, 200));
    }

    @Test
    void trainArmorTiersAndOption92NeverExpireInIsOutOfDateTime() {
        int[] validIds = {
            ConstItem.GIAP_TAP_LUYEN_CAP_1,
            ConstItem.GIAP_TAP_LUYEN_CAP_2,
            ConstItem.GIAP_TAP_LUYEN_CAP_3,
            ConstItem.GIAP_TAP_LUYEN_CAP_4,
            ConstItem.GIAP_TAP_LUYEN_CAP_5
        };
        int[] expectedPercents = {10, 20, 30, 40, 50};
        for (int i = 0; i < validIds.length; i++) {
            Item armor = makeEquip(validIds[i], 7, -1);
            armor.itemOptions.clear();
            Template.ItemOptionTemplate opt92 = new Template.ItemOptionTemplate();
            opt92.id = ConstOption.USE_DURATION_MINUTES;
            opt92.name = "Use duration minutes";
            Item.ItemOption io = new Item.ItemOption();
            io.optionTemplate = opt92;
            io.param = 0;
            armor.itemOptions.add(io);
            armor.createTime = System.currentTimeMillis() - 3_600_000L;

            assertTrue(ItemService.gI().isTrainArmor(armor));
            assertEquals(expectedPercents[i], ItemService.gI().getPercentTrainArmor(armor));
            assertFalse(ItemService.gI().isOutOfDateTime(armor), "Train armor with option #92 must never expire");
        }

        // Chân thiên tử #534, #535, #536 must NOT be treated as Train Armor
        for (int cttId : new int[]{534, 535, 536}) {
            Item ctt = makeEquip(cttId, 15, -1);
            assertFalse(ItemService.gI().isTrainArmor(ctt));
            assertEquals(0, ItemService.gI().getPercentTrainArmor(ctt));
        }
    }
}
