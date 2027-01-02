package nro.domain.world.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import nro.app.Manager;
import nro.consts.ConstMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MapClassifierTest {

    @AfterEach
    void tearDown() {
        Manager.MAPS.clear();
        Manager.rebuildMapIndex();
    }

    private static Map createTestMap(int mapId, byte type) {
        return new Map(
                mapId,
                "Map-" + mapId,
                (byte) 0,
                (byte) 1,
                (byte) 1,
                (byte) 1,
                type,
                new int[][]{{0, 0}, {0, 0}},
                new int[]{},
                1,
                15,
                new ArrayList<>()
        );
    }

    @Test
    void homeAndPlanetAndRegionClassifiersMatchExpectedIds() {
        assertTrue(MapClassifier.isHome(21));
        assertTrue(MapClassifier.isHome(22));
        assertTrue(MapClassifier.isHome(23));
        assertFalse(MapClassifier.isHome(0));

        assertTrue(MapClassifier.isMapCold(105));
        assertTrue(MapClassifier.isMapCold(110));
        assertFalse(MapClassifier.isMapCold(111));

        Map cold152 = createTestMap(152, ConstMap.MAP_NORMAL);
        assertTrue(MapClassifier.isMapCold(cold152));
        assertFalse(MapClassifier.isMapCold((Map) null));

        assertTrue(MapClassifier.isMapTuongLai(92));
        assertTrue(MapClassifier.isMapTuongLai(103));
        assertFalse(MapClassifier.isMapTuongLai(95));
        assertFalse(MapClassifier.isMapTuongLai(101));

        assertTrue(MapClassifier.isMap3Planets(1));
        assertFalse(MapClassifier.isMap3Planets(0));
        assertFalse(MapClassifier.isMap3Planets(21));
        assertFalse(MapClassifier.isMap3Planets(24));
        assertFalse(MapClassifier.isMap3Planets(39));
    }

    @Test
    void dungeonAndEventClassifiersAlignWithConstMapAndMapType() {
        for (int mapId : new int[]{53, 58, 59, 60, 61, 62, 55, 56, 54, 57}) {
            assertEquals(ConstMap.isDoanhTrai(mapId), MapClassifier.isMapDoanhTrai(mapId));
            assertTrue(MapClassifier.isMapPhoBan(mapId));
        }

        for (int mapId : new int[]{135, 136, 137, 138}) {
            assertEquals(ConstMap.isBanDoKhoBau(mapId), MapClassifier.isMapBanDoKhoBau(mapId));
            assertTrue(MapClassifier.isMapPhoBan(mapId));
        }

        for (int mapId : new int[]{141, 142, 143, 144}) {
            assertEquals(ConstMap.isConDuongRanDoc(mapId), MapClassifier.isMapConDuongRanDoc(mapId));
            assertTrue(MapClassifier.isMapPhoBan(mapId));
        }

        for (int mapId : new int[]{147, 148, 149, 151, 152}) {
            assertEquals(ConstMap.isKhiGasHuyDiet(mapId), MapClassifier.isMapKhiGasHuyDiet(mapId));
            assertTrue(MapClassifier.isMapPhoBan(mapId));
        }

        assertTrue(MapClassifier.isMapBlackBallWar(85));
        assertTrue(MapClassifier.isMapBlackBallWar(91));
        assertFalse(MapClassifier.isMapBlackBallWar(84));

        assertTrue(MapClassifier.isMapMaBu(114));
        assertTrue(MapClassifier.isMapMabu2H(127));
        assertFalse(MapClassifier.isMapMaBu(0));
    }

    @Test
    void offlineAndDungeonChecksRespectLoadedMapType() {
        Map offlineMap = createTestMap(21, ConstMap.MAP_OFFLINE);
        Map soloDungeon = createTestMap(169, ConstMap.MAP_SOLO_DUNGEON);
        Map normalMap = createTestMap(0, ConstMap.MAP_NORMAL);

        Manager.MAPS.add(offlineMap);
        Manager.MAPS.add(soloDungeon);
        Manager.MAPS.add(normalMap);
        Manager.rebuildMapIndex();

        assertTrue(MapClassifier.isMapOffline(21));
        assertFalse(MapClassifier.isMapOffline(0));
        assertTrue(MapClassifier.isMapPhoBan(169));
        assertFalse(MapClassifier.isMapPhoBan(0));
        assertEquals(MapClassifier.isMapOffline(21), MapService.gI().isMapOffline(21));
        assertEquals(MapClassifier.isMapPhoBan(169), MapService.gI().isMapPhoBan(169));
    }
}
