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
            "SELECT id, NAME, zones, max_player, type, planet_id, bg_type, tile_id, bg_id, genderType, event_code "
            + "FROM map_template WHERE is_active = 1 ORDER BY id";

    private static final String SELECT_WAYPOINTS =
            "SELECT map_id, name, min_x, min_y, max_x, max_y, is_enter, is_offline, go_map, go_x, go_y, event_code "
            + "FROM map_waypoints WHERE is_active = 1 ORDER BY map_id, sort_order, id";

    private static final String SELECT_MOBS =
            "SELECT map_id, mob_id, level, hp, dame, def, dodge, damage_mode, damage_cap_value, x, y, respawn_ms "
            + "FROM map_mobs WHERE is_active = 1 ORDER BY map_id, sort_order, id";

    private static final String SELECT_NPCS =
            "SELECT map_id, npc_id, x, y, event_code "
            + "FROM map_npcs WHERE is_active = 1 ORDER BY map_id, sort_order, id";

    public record MobSpawnRow(
            int mobId,
            int level,
            long hp,
            long dame,
            int def,
            int dodge,
            String damageMode,
            double damageCapValue,
            short x,
            short y,
            int respawnMs
    ) {
    }

    private record NpcSpawnRow(int npcId, short x, short y, String eventCode) {
    }

    private MapRepository() {
    }

    public static Map<Integer, List<MobSpawnRow>> loadActiveMapMobs(Connection commonCon) throws SQLException {
        Map<Integer, List<MobSpawnRow>> mobsByMap = new HashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_MOBS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int mapId = rs.getInt("map_id");
                Object dameObj = rs.getObject("dame");
                long dame = dameObj != null ? ((Number) dameObj).longValue() : 0L;
                Object capObj = rs.getObject("damage_cap_value");
                double cap = capObj != null ? ((Number) capObj).doubleValue() : 0.0;
                Object respawnObj = rs.getObject("respawn_ms");
                int respawnMs = respawnObj != null ? ((Number) respawnObj).intValue() : 0;
                String dmgMode = rs.getString("damage_mode");
                mobsByMap.computeIfAbsent(mapId, k -> new ArrayList<>()).add(new MobSpawnRow(
                        rs.getInt("mob_id"),
                        rs.getInt("level"),
                        rs.getLong("hp"),
                        dame,
                        rs.getInt("def"),
                        rs.getInt("dodge"),
                        dmgMode != null && !dmgMode.isBlank() ? dmgMode : "normal",
                        cap,
                        rs.getShort("x"),
                        rs.getShort("y"),
                        respawnMs
                ));
            }
        }
        return mobsByMap;
    }

    public static void applyMobsToTemplate(MapTemplate mapTemplate, List<MobSpawnRow> mobRows) {
        List<MobSpawnRow> safeRows = mobRows != null ? mobRows : Collections.emptyList();
        int mSize = safeRows.size();
        mapTemplate.mobTemp = new byte[mSize];
        mapTemplate.mobLevel = new byte[mSize];
        mapTemplate.mobHp = new long[mSize];
        mapTemplate.mobDame = new long[mSize];
        mapTemplate.mobDef = new int[mSize];
        mapTemplate.mobDodge = new int[mSize];
        mapTemplate.mobDamageMode = new String[mSize];
        mapTemplate.mobDamageCapValue = new double[mSize];
        mapTemplate.mobRespawnMs = new int[mSize];
        mapTemplate.mobX = new short[mSize];
        mapTemplate.mobY = new short[mSize];
        for (int j = 0; j < mSize; j++) {
            MobSpawnRow m = safeRows.get(j);
            mapTemplate.mobTemp[j] = (byte) m.mobId();
            mapTemplate.mobLevel[j] = (byte) m.level();
            mapTemplate.mobHp[j] = m.hp();
            mapTemplate.mobDame[j] = m.dame();
            mapTemplate.mobDef[j] = m.def();
            mapTemplate.mobDodge[j] = m.dodge();
            mapTemplate.mobDamageMode[j] = m.damageMode();
            mapTemplate.mobDamageCapValue[j] = m.damageCapValue();
            mapTemplate.mobRespawnMs[j] = m.respawnMs();
            mapTemplate.mobX[j] = m.x();
            mapTemplate.mobY[j] = m.y();
        }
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
                mapTemplate.genderType = rs.getByte("genderType");
                mapTemplate.eventCode = rs.getString("event_code");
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
                wp.eventCode = rs.getString("event_code");
                mapTemplate.wayPoints.add(wp);
            }
        }

        Map<Integer, List<MobSpawnRow>> mobsByMap = loadActiveMapMobs(commonCon);

        Map<Integer, List<NpcSpawnRow>> npcsByMap = new HashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_NPCS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int mapId = rs.getInt("map_id");
                if (!mapById.containsKey(mapId)) {
                    continue;
                }
                npcsByMap.computeIfAbsent(mapId, k -> new ArrayList<>()).add(new NpcSpawnRow(
                        rs.getInt("npc_id"),
                        rs.getShort("x"),
                        rs.getShort("y"),
                        rs.getString("event_code")
                ));
            }
        }

        for (MapTemplate mapTemplate : mapList) {
            applyMobsToTemplate(mapTemplate, mobsByMap.getOrDefault(mapTemplate.id, Collections.emptyList()));

            List<NpcSpawnRow> npcRows = npcsByMap.getOrDefault(mapTemplate.id, Collections.emptyList());
            int nSize = npcRows.size();
            mapTemplate.npcId = new byte[nSize];
            mapTemplate.npcX = new short[nSize];
            mapTemplate.npcY = new short[nSize];
            mapTemplate.npcEventCode = new String[nSize];
            for (int j = 0; j < nSize; j++) {
                NpcSpawnRow n = npcRows.get(j);
                mapTemplate.npcId[j] = (byte) n.npcId();
                mapTemplate.npcX[j] = n.x();
                mapTemplate.npcY[j] = n.y();
                mapTemplate.npcEventCode[j] = n.eventCode();
            }
        }

        return mapList.toArray(new MapTemplate[0]);
    }
}
