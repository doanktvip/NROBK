package nro.domain.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import nro.consts.ConstPlayer;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.player.system.Template;
import nro.domain.world.npc.MagicTreeConfig;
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
}
