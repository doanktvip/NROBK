package nro.db;

import nro.domain.player.BodyEquipment;
import nro.domain.player.BodySlot;
import nro.domain.player.EquippedItem;
import nro.domain.player.ItemOption;
import nro.domain.player.PlayerCurrency;
import nro.domain.player.PlayerLocation;
import nro.domain.player.PlayerStats;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerJsonCodecTest {

    @Test
    void roundTripsLocationPointInventoryAnd17SlotBodyEquipment() {
        PlayerLocation loc = new PlayerLocation(21, 350, 336);
        String locJson = PlayerJsonCodec.serializeLocation(loc);
        PlayerLocation parsedLoc = PlayerJsonCodec.parseLocation(locJson, 0);
        assertEquals(21, parsedLoc.mapId());
        assertEquals(350, parsedLoc.x());
        assertEquals(336, parsedLoc.y());

        PlayerStats stats = new PlayerStats(
                (byte) 3, 150_000_000L, 45_000_000L, (short) 900, (short) 1000,
                50_000L, 40_000L, 3_500L, 500L, (byte) 5, (byte) 1, 12, 48_000L, 39_000L
        );
        String pointJson = PlayerJsonCodec.serializePoint(stats);
        PlayerStats parsedStats = PlayerJsonCodec.parsePoint(pointJson, 0);
        assertEquals(3, parsedStats.limitPower());
        assertEquals(150_000_000L, parsedStats.power());
        assertEquals(45_000_000L, parsedStats.tiemNang());
        assertEquals(50_000L, parsedStats.hpg());
        assertEquals(48_000L, parsedStats.hp());
        assertEquals(39_000L, parsedStats.mp());

        PlayerCurrency currency = new PlayerCurrency(500_000_000L, 1200, 350, 80, 500_000, 42);
        String invJson = PlayerJsonCodec.serializeInventory(currency);
        PlayerCurrency parsedCurrency = PlayerJsonCodec.parseInventory(invJson);
        assertEquals(500_000_000L, parsedCurrency.gold());
        assertEquals(1200, parsedCurrency.gem());
        assertEquals(350, parsedCurrency.ruby());
        assertEquals(80, parsedCurrency.capsuleBang());
        assertEquals(500_000, parsedCurrency.diemNap());
        assertEquals(42, parsedCurrency.diemSanBoss());

        BodyEquipment body = new BodyEquipment();
        body.set(BodySlot.AO, new EquippedItem(0, 1, List.of(new ItemOption(47, 10)), 1_700_000_000_000L));
        body.set(BodySlot.BONG_MO, new EquippedItem(1843, 1, List.of(new ItemOption(50, 15), new ItemOption(77, 10)), 1_700_000_000_123L));

        String bodyJson = PlayerJsonCodec.serializeItemsBody(body);
        BodyEquipment parsedBody = PlayerJsonCodec.parseItemsBody(bodyJson);

        assertEquals(17, parsedBody.size());
        assertTrue(parsedBody.has(BodySlot.AO));
        assertEquals(0, parsedBody.get(BodySlot.AO).templateId());
        assertEquals(47, parsedBody.get(BodySlot.AO).options().get(0).optionId());
        assertEquals(10, parsedBody.get(BodySlot.AO).options().get(0).param());

        assertTrue(parsedBody.has(BodySlot.BONG_MO));
        assertEquals(1843, parsedBody.get(BodySlot.BONG_MO).templateId());
        assertEquals(2, parsedBody.get(BodySlot.BONG_MO).options().size());
        assertFalse(parsedBody.has(BodySlot.QUAN));
    }

    @Test
    void padsLegacy15Or16SlotItemsBodyUpTo17SlotsSafely() {
        String legacy5Slot = "[\"[0,1,\\\"[\\\\\\\"[47,5]\\\\\\\"]\\\",1700000000000]\",\"[-1,0,\\\"[]\\\",1700000000000]\"]";
        BodyEquipment parsed = PlayerJsonCodec.parseItemsBody(legacy5Slot);

        assertEquals(BodyEquipment.MAX_SLOTS, parsed.size());
        assertTrue(parsed.has(BodySlot.AO));
        assertEquals(47, parsed.get(BodySlot.AO).options().get(0).optionId());
        assertFalse(parsed.has(BodySlot.BONG_MO));

        // Short data_inventory (5 elements as in nrobakhi_sv1.sql)
        PlayerCurrency cur = PlayerJsonCodec.parseInventory("[1000,38,5,10,20]");
        assertEquals(1000L, cur.gold());
        assertEquals(38, cur.gem());
        assertEquals(5, cur.ruby());
        assertEquals(10, cur.capsuleBang());
        assertEquals(20, cur.diemNap());
        assertEquals(0, cur.diemSanBoss());
    }
}
