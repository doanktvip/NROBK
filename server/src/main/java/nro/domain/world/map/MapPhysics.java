package nro.domain.world.map;

import nro.domain.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tile collision and ground-snapping physics calculations for {@link Map}.
 */
public final class MapPhysics {

    public static final int TILE_SIZE = 24;
    private static final Logger LOG = LoggerFactory.getLogger(MapPhysics.class);

    private MapPhysics() {
    }

    public static int yPhysicInTop(Map map, int x, int y) {
        if (map == null || map.tileMap == null || map.tileMap.length == 0 || map.tileMap[0] == null) {
            return y;
        }
        try {
            int rX = x / TILE_SIZE;
            int rY = 0;

            if (rX < 0 || rX >= map.tileMap[0].length) {
                return y;
            }

            int rYIndex = y / TILE_SIZE;
            if (rYIndex < 0 || rYIndex >= map.tileMap.length) {
                return y;
            }

            if (isTileTop(map, map.tileMap[rYIndex][rX])) {
                return y;
            }

            for (int i = rYIndex; i < map.tileMap.length; i++) {
                if (isTileTop(map, map.tileMap[i][rX])) {
                    rY = i * TILE_SIZE;
                    break;
                }
            }
            return rY;
        } catch (Exception e) {
            LOG.error("yPhysicInTop error mapId={} x={} y={}", map.mapId, x, y, e);
            return y;
        }
    }

    public static int lastY(Map map, int cx, int cy) {
        int num = 0;
        int ySd = 0;
        int xSd = cx;
        if (tileTypeAt(map, cx, cy, Map.T_TOP)) {
            return cy;
        }
        while (num < 30) {
            num++;
            ySd += TILE_SIZE;
            if (tileTypeAt(map, xSd, ySd, Map.T_TOP)) {
                if (ySd % TILE_SIZE != 0) {
                    ySd -= ySd % TILE_SIZE;
                }
                break;
            }
        }
        return ySd;
    }

    public static boolean tileTypeAt(Map map, int x, int y, int type) {
        if (map == null || map.types == null || map.tmw <= 0) {
            return false;
        }
        try {
            int idx = (y / TILE_SIZE) * map.tmw + (x / TILE_SIZE);
            if (idx < 0 || idx >= map.types.length) {
                return false;
            }
            return (map.types[idx] & type) == type;
        } catch (Exception e) {
            LOG.error("tileTypeAt error mapId={} x={} y={} type={}", map.mapId, x, y, type, e);
            return false;
        }
    }

    public static int[] moveXY(Map map, Player player) {
        int xsd = player.location.x / TILE_SIZE;
        int ysd = player.location.y / TILE_SIZE;
        int p = map.mapId == 103 ? 4 : 3;
        if (map.tileMap[ysd][xsd] != 0) {
            if (map.tileMap[ysd - p][xsd] != 0) {
                if (map.tileMap[lastY(map, player.location.x, player.location.y - p * TILE_SIZE) / TILE_SIZE][xsd] != 0) {
                    return new int[]{player.xSend, player.ySend};
                }
                return new int[]{player.xSend, lastY(map, player.location.x, 120)};
            }
            return new int[]{player.location.x, ysd};
        }
        if (lastY(map, player.location.x, player.location.y) >= map.pxh - TILE_SIZE) {
            return new int[]{player.xSend, player.ySend};
        }
        return new int[]{player.location.x, ysd};
    }

    public static boolean isTileTop(Map map, int tileValue) {
        if (map == null || map.tileTop == null) {
            return false;
        }
        for (int i = 0; i < map.tileTop.length; i++) {
            if (map.tileTop[i] == tileValue) {
                return true;
            }
        }
        return false;
    }
}
