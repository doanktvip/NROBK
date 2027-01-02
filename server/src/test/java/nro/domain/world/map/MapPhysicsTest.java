package nro.domain.world.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import nro.consts.ConstMap;
import org.junit.jupiter.api.Test;

class MapPhysicsTest {

    private static Map createSyntheticMap() {
        // 4 columns x 5 rows; row 3 (y = 72) is solid ground (tile id = 5)
        int[][] tileMap = new int[][]{
                {0, 0, 0, 0},
                {0, 0, 0, 0},
                {0, 0, 0, 0},
                {5, 5, 5, 5},
                {5, 5, 5, 5}
        };
        int[] tileTop = new int[]{5};
        Map map = new Map(
                999,
                "SyntheticPhysicsMap",
                (byte) 0,
                (byte) 1,
                (byte) 1,
                (byte) 1,
                ConstMap.MAP_NORMAL,
                tileMap,
                tileTop,
                1,
                15,
                new ArrayList<>()
        );
        map.tmw = 4;
        map.tmh = 5;
        map.types = new int[map.tmw * map.tmh];
        for (int col = 0; col < map.tmw; col++) {
            map.types[3 * map.tmw + col] = Map.T_TOP;
        }
        return map;
    }

    @Test
    void isTileTopDetectsGroundTilesAndHandlesNull() {
        Map map = createSyntheticMap();

        assertTrue(MapPhysics.isTileTop(map, 5));
        assertFalse(MapPhysics.isTileTop(map, 0));
        assertFalse(MapPhysics.isTileTop(null, 5));
    }

    @Test
    void yPhysicInTopSnapsToGroundAndPreservesOutOfBounds() {
        Map map = createSyntheticMap();

        // Falling from air (row 1 -> y=24) should snap to row 3 (3 * 24 = 72)
        assertEquals(72, MapPhysics.yPhysicInTop(map, 24, 24));
        assertEquals(72, map.yPhysicInTop(24, 24));

        // Already on ground row 3 -> keep original y
        assertEquals(75, MapPhysics.yPhysicInTop(map, 24, 75));

        // Out-of-bounds x or y -> return original y safely
        assertEquals(24, MapPhysics.yPhysicInTop(map, -24, 24));
        assertEquals(24, MapPhysics.yPhysicInTop(map, 400, 24));
        assertEquals(300, MapPhysics.yPhysicInTop(map, 24, 300));
    }

    @Test
    void tileTypeAtAndLastYLocateTopSurface() {
        Map map = createSyntheticMap();

        assertFalse(MapPhysics.tileTypeAt(map, 24, 24, Map.T_TOP));
        assertTrue(MapPhysics.tileTypeAt(map, 24, 72, Map.T_TOP));
        assertFalse(MapPhysics.tileTypeAt(map, 24, 999, Map.T_TOP));

        // Starting above ground, lastY scans downwards in TILE_SIZE steps to row 3 (y=72)
        assertEquals(72, MapPhysics.lastY(map, 24, 0));
        // Starting on ground row 3, lastY returns cy directly
        assertEquals(72, MapPhysics.lastY(map, 24, 72));
        assertTrue(map.tileTypeAt(24, 72, Map.T_TOP));
    }
}
