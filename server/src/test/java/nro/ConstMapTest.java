package nro;

import static org.junit.jupiter.api.Assertions.*;

import nro.consts.ConstMap;
import nro.consts.MapType;
import org.junit.jupiter.api.Test;

class ConstMapTest {

    @Test
    void standardMapTypesMatchZeroToFive() {
        assertEquals(0, ConstMap.MAP_NORMAL);
        assertEquals(1, ConstMap.MAP_OFFLINE);
        assertEquals(2, ConstMap.MAP_CLAN);
        assertEquals(3, ConstMap.MAP_EVENT);
        assertEquals(4, ConstMap.MAP_CLAN_DUNGEON);
        assertEquals(5, ConstMap.MAP_SOLO_DUNGEON);

        assertEquals(MapType.NORMAL, MapType.fromCode(ConstMap.MAP_NORMAL));
        assertEquals(MapType.OFFLINE, MapType.fromCode(ConstMap.MAP_OFFLINE));
        assertEquals(MapType.CLAN, MapType.fromCode(ConstMap.MAP_CLAN));
        assertEquals(MapType.EVENT, MapType.fromCode(ConstMap.MAP_EVENT));
        assertEquals(MapType.CLAN_DUNGEON, MapType.fromCode(ConstMap.MAP_CLAN_DUNGEON));
        assertEquals(MapType.SOLO_DUNGEON, MapType.fromCode(ConstMap.MAP_SOLO_DUNGEON));
        assertEquals(MapType.NORMAL, MapType.fromCode((byte) -1));
        assertEquals(MapType.NORMAL, MapType.fromCode((byte) 99));
    }

    @Test
    void mapCategoryHelpersMatchExpectedRangesAndNeverOverlap() {
        // Spot-check exact boundaries
        assertTrue(ConstMap.isDoanhTrai(53));
        assertTrue(ConstMap.isDoanhTrai(62));
        assertFalse(ConstMap.isDoanhTrai(52));
        assertFalse(ConstMap.isDoanhTrai(63));

        assertTrue(ConstMap.isBlackBallWar(85));
        assertTrue(ConstMap.isBlackBallWar(91));
        assertFalse(ConstMap.isBlackBallWar(84));

        assertTrue(ConstMap.isMaBu12H(114));
        assertTrue(ConstMap.isMaBu12H(120));
        assertTrue(ConstMap.isMaBu14H(127));
        assertTrue(ConstMap.isMaBu14H(128));

        assertTrue(ConstMap.isBanDoKhoBau(135));
        assertTrue(ConstMap.isBanDoKhoBau(138));
        assertTrue(ConstMap.isConDuongRanDoc(141));
        assertTrue(ConstMap.isConDuongRanDoc(144));

        assertTrue(ConstMap.isTayKarin(146));
        assertTrue(ConstMap.isKhiGasHuyDiet(147));
        assertTrue(ConstMap.isKhiGasHuyDiet(149));
        assertFalse(ConstMap.isKhiGasHuyDiet(150)); // Loi Dai
        assertTrue(ConstMap.isKhiGasHuyDiet(151));
        assertTrue(ConstMap.isKhiGasHuyDiet(152));

        assertTrue(ConstMap.isClanMap(153));
        assertFalse(ConstMap.isClanMap(154));

        // Exhaustive non-overlap check across 0..300
        for (int id = 0; id <= 300; id++) {
            int matches = 0;
            if (ConstMap.isDoanhTrai(id)) matches++;
            if (ConstMap.isBanDoKhoBau(id)) matches++;
            if (ConstMap.isConDuongRanDoc(id)) matches++;
            if (ConstMap.isKhiGasHuyDiet(id)) matches++;
            if (ConstMap.isBlackBallWar(id)) matches++;
            if (ConstMap.isMaBu12H(id)) matches++;
            if (ConstMap.isMaBu14H(id)) matches++;
            if (ConstMap.isTayKarin(id)) matches++;
            if (ConstMap.isClanMap(id)) matches++;
            assertTrue(matches <= 1, "Map ID " + id + " matched " + matches + " categories!");
        }
    }
}
