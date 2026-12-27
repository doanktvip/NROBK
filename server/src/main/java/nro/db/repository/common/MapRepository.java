package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nro.domain.player.system.Template.MapTemplate;
import nro.domain.world.map.WayPoint;

/**
 * Repository for {@code map_template}, {@code map_waypoints}, {@code map_mobs}, {@code map_npcs}.
 */
public final class MapRepository {

    private static final String SELECT_MAPS =
            "SELECT id, NAME, zones, max_player, type, planet_id, bg_type, tile_id, bg_id "
            + "FROM map_template WHERE is_active = 1 ORDER BY id";

    private static final String SELECT_WAYPOINTS =
            "SELECT map_id, name, min_x, min_y, max_x, max_y, is_enter, is_offline, go_map, go_x, go_y "
            + "FROM map_waypoints WHERE is_active = 1 ORDER BY map_id, sort_order, id";

    private static final String SELECT_MOBS =
            "SELECT map_id, mob_id, level, hp, x, y FROM map_mobs WHERE is_active = 1 ORDER BY map_id, sort_order, id";

    private static final String SELECT_NPCS =
            "SELECT map_id, npc_id, x, y FROM map_npcs WHERE is_active = 1 ORDER BY map_id, sort_order, id";

    private MapRepository() {
    }

    public static MapTemplate[] loadMapTemplates(Connection commonCon) throws SQLException {
        List<MapTemplate> mapList = new ArrayList<>();
        Map<Integer, MapTemplate> mapById = new LinkedHashMap<>();

        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_MAPS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MapTemplate mapTemplate = new MapTemplate();
                mapTemplate.id = rs.getInt("id");
                mapTemplate.name = rs.getString("NAME");
                mapTemplate.zones = rs.getByte("zones");
                mapTemplate.maxPlayerPerZone = rs.getByte("max_player");
                mapTemplate.type = rs.getByte("type");
                mapTemplate.planetId = rs.getByte("planet_id");
                mapTemplate.bgType = rs.getByte("bg_type");
                mapTemplate.tileId = rs.getByte("tile_id");
                mapTemplate.bgId = rs.getByte("bg_id");
                mapList.add(mapTemplate);
                mapById.put(mapTemplate.id, mapTemplate);
            }
        }

        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_WAYPOINTS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MapTemplate mapTemplate = mapById.get(rs.getInt("map_id"));
                if (mapTemplate == null) {
                    continue;
                }
                WayPoint wp = new WayPoint();
                wp.name = rs.getString("name");
                wp.minX = rs.getShort("min_x");
                wp.minY = rs.getShort("min_y");
                wp.maxX = rs.getShort("max_x");
                wp.maxY = rs.getShort("max_y");
                wp.isEnter = rs.getBoolean("is_enter");
                wp.isOffline = rs.getBoolean("is_offline");
                wp.goMap = rs.getShort("go_map");
                wp.goX = rs.getShort("go_x");
                wp.goY = rs.getShort("go_y");
                mapTemplate.wayPoints.add(wp);
            }
        }

        Map<Integer, List<long[]>> mobsByMap = new HashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_MOBS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int mapId = rs.getInt("map_id");
                if (!mapById.containsKey(mapId)) {
                    continue;
                }
                mobsByMap.computeIfAbsent(mapId, k -> new ArrayList<>()).add(new long[]{
                        rs.getInt("mob_id"),
                        rs.getInt("level"),
                        rs.getLong("hp"),
                        rs.getInt("x"),
                        rs.getInt("y")
                });
            }
        }

        Map<Integer, List<int[]>> npcsByMap = new HashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_NPCS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int mapId = rs.getInt("map_id");
                if (!mapById.containsKey(mapId)) {
                    continue;
                }
                npcsByMap.computeIfAbsent(mapId, k -> new ArrayList<>()).add(new int[]{
                        rs.getInt("npc_id"),
                        rs.getInt("x"),
                        rs.getInt("y")
                });
            }
        }

        for (MapTemplate mapTemplate : mapList) {
            List<long[]> mobRows = mobsByMap.getOrDefault(mapTemplate.id, Collections.emptyList());
            mapTemplate.mobTemp = new byte[mobRows.size()];
            mapTemplate.mobLevel = new byte[mobRows.size()];
            mapTemplate.mobHp = new long[mobRows.size()];
            mapTemplate.mobX = new short[mobRows.size()];
            mapTemplate.mobY = new short[mobRows.size()];
            for (int j = 0; j < mobRows.size(); j++) {
                long[] m = mobRows.get(j);
                mapTemplate.mobTemp[j] = (byte) m[0];
                mapTemplate.mobLevel[j] = (byte) m[1];
                mapTemplate.mobHp[j] = m[2];
                mapTemplate.mobX[j] = (short) m[3];
                mapTemplate.mobY[j] = (short) m[4];
            }

            List<int[]> npcRows = npcsByMap.getOrDefault(mapTemplate.id, Collections.emptyList());
            mapTemplate.npcId = new byte[npcRows.size()];
            mapTemplate.npcX = new short[npcRows.size()];
            mapTemplate.npcY = new short[npcRows.size()];
            for (int j = 0; j < npcRows.size(); j++) {
                int[] n = npcRows.get(j);
                mapTemplate.npcId[j] = (byte) n[0];
                mapTemplate.npcX[j] = (short) n[1];
                mapTemplate.npcY[j] = (short) n[2];
            }
        }

        return mapList.toArray(new MapTemplate[0]);
    }
}
