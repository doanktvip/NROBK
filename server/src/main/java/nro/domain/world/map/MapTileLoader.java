package nro.domain.world.map;

import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import nro.utils.Logger;
import org.slf4j.LoggerFactory;

/**
 * Unified tile map and tileset metadata loader for {@code data/map/tile_set_info}
 * and {@code data/map/tile_map_data/<mapId>}.
 */
public final class MapTileLoader {

    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger(MapTileLoader.class);
    private static final String TILE_SET_INFO_PATH = "data/map/tile_set_info";
    private static final String TILE_MAP_DATA_PREFIX = "data/map/tile_map_data/";

    private MapTileLoader() {
    }

    /**
     * Reads tile indices matching {@code tileTypeFocus} from {@code data/map/tile_set_info}.
     *
     * @param tileTypeFocus tile type bitmask (e.g. {@link Map#T_TOP})
     * @return {@code [tileMapId][tileIndex]}
     */
    public static int[][] readTileIndexTileType(int tileTypeFocus) {
        int[][] tileIndexTileType = null;
        try (DataInputStream dis = new DataInputStream(new FileInputStream(TILE_SET_INFO_PATH))) {
            int numTileMap = dis.readByte();
            tileIndexTileType = new int[numTileMap][];
            for (int i = 0; i < numTileMap; i++) {
                int numTileOfMap = dis.readByte();
                for (int j = 0; j < numTileOfMap; j++) {
                    int tileType = dis.readInt();
                    int numIndex = dis.readByte();
                    if (tileType == tileTypeFocus) {
                        tileIndexTileType[i] = new int[numIndex];
                    }
                    for (int k = 0; k < numIndex; k++) {
                        int typeIndex = dis.readByte();
                        if (tileType == tileTypeFocus) {
                            tileIndexTileType[i][k] = typeIndex;
                        }
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(MapTileLoader.class, e, "Failed to read tile_set_info");
        }
        return tileIndexTileType;
    }

    /**
     * Reads a 2D tile matrix {@code [row][col]} for painting and physics.
     */
    public static int[][] readTileMap(int mapId) {
        int[][] tileMap = null;
        try (DataInputStream dis = new DataInputStream(new FileInputStream(TILE_MAP_DATA_PREFIX + mapId))) {
            dis.readByte();
            int w = dis.readByte();
            int h = dis.readByte();
            tileMap = new int[h][w];
            for (int i = 0; i < tileMap.length; i++) {
                for (int j = 0; j < tileMap[i].length; j++) {
                    tileMap[i][j] = dis.readByte();
                }
            }
        } catch (IOException e) {
            LOG.debug("Tile map data unavailable for mapId={}: {}", mapId, e.getMessage());
        }
        return tileMap;
    }

    /**
     * Populates flat tile array and pixel dimensions on {@code map} from {@code data/map/tile_map_data/<mapId>}.
     */
    public static void loadTileMapInto(Map map, int mapId) {
        if (map == null) {
            return;
        }
        try (DataInputStream dis = new DataInputStream(new FileInputStream(TILE_MAP_DATA_PREFIX + mapId))) {
            dis.readByte();
            map.tmw = dis.readByte();
            map.tmh = dis.readByte();
            map.pxw = map.tmw * MapPhysics.TILE_SIZE;
            map.pxh = map.tmh * MapPhysics.TILE_SIZE;
            map.maps = new int[map.tmw * map.tmh];
            for (int j = 0; j < map.maps.length; j++) {
                map.maps[j] = dis.readByte();
            }
            map.types = new int[map.maps.length];
        } catch (IOException e) {
            LOG.debug("Flat tile map data unavailable for mapId={}: {}", mapId, e.getMessage());
        }
    }
}
