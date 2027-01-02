package nro.domain.world.map;

import java.util.ArrayList;
import java.util.List;
import nro.app.Manager;
import nro.consts.MapType;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.Util;

/**
 * Facade for map lookups, capsule/event map lists, and thin delegates to
 * {@link MapTileLoader}, {@link MapClassifier}, and {@link MapZoneResolver}.
 */
public class MapService {

    private static MapService i;

    public static MapService gI() {
        if (i == null) {
            i = new MapService();
        }
        return i;
    }

    public WayPoint getWaypointPlayerIn(Player player) {
        for (WayPoint wp : player.zone.map.wayPoints) {
            if (wp != null && wp.isActiveForEvent()
                    && player.location.x >= wp.minX && player.location.x <= wp.maxX
                    && player.location.y >= wp.minY && player.location.y <= wp.maxY) {
                return wp;
            }
        }
        return null;
    }

    public int[][] readTileIndexTileType(int tileTypeFocus) {
        return MapTileLoader.readTileIndexTileType(tileTypeFocus);
    }

    public int[][] readTileMap(int mapId) {
        return MapTileLoader.readTileMap(mapId);
    }

    public Zone getMapCanJoin(Player player, int mapId, int zoneId) {
        return MapZoneResolver.resolveMapCanJoin(player, mapId, zoneId);
    }

    public List<Map> getAllMaps() {
        return Manager.MAPS;
    }

    public Zone getZone(int mapId) {
        return MapZoneResolver.getZone(mapId);
    }

    public Zone getZoneByMapIDAndZoneID(int mapId, int zoneId) {
        return MapZoneResolver.getZoneByMapIDAndZoneID(mapId, zoneId);
    }

    public Map getMapById(int mapId) {
        Map[] table = Manager.MAPS_BY_ID;
        if (mapId >= 0 && mapId < table.length) {
            Map found = table[mapId];
            if (found != null) {
                return found;
            }
        } else {
            Map overflow = Manager.MAPS_BY_ID_OVERFLOW.get(mapId);
            if (overflow != null) {
                return overflow;
            }
        }
        // Fallback if MAPS was mutated directly in tests without calling Manager.rebuildMapIndex()
        for (int idx = 0; idx < Manager.MAPS.size(); idx++) {
            Map map = Manager.MAPS.get(idx);
            if (map != null && map.mapId == mapId) {
                return map;
            }
        }
        return null;
    }

    public MapType getMapType(int mapId) {
        Map map = getMapById(mapId);
        return map != null ? map.mapType : MapType.NORMAL;
    }

    public Map getMapForCalich() {
        int mapId = Util.nextInt(27, 29);
        return MapService.gI().getMapById(mapId);
    }

    public Zone getMapWithRandZone(int mapId) {
        return MapZoneResolver.getMapWithRandZone(mapId);
    }

    public Zone getZoneForBossSpawn(int mapId, byte zoneSpawnMode) {
        return MapZoneResolver.getZoneForBossSpawn(mapId, zoneSpawnMode);
    }

    public String getPlanetName(byte planetId) {
        return switch (planetId) {
            case 0 -> "Trái đất";
            case 1 -> "Namếc";
            case 2 -> "Xayda";
            default -> "";
        };
    }

    public List<Zone> getMapCapsule(Player pl) {
        List<Zone> list = new ArrayList<>();
        if (pl.mapBeforeCapsule != null
                && pl.mapBeforeCapsule.map.mapId != 21
                && pl.mapBeforeCapsule.map.mapId != 22
                && pl.mapBeforeCapsule.map.mapId != 23
                && !isMapTuongLai(pl.mapBeforeCapsule.map.mapId)) {
            addListMapCapsule(pl, list, pl.mapBeforeCapsule);
        }
        addListMapCapsule(pl, list, getMapCanJoin(pl, 21 + pl.gender, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 47, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 45, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 0, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 7, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 14, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 5, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 20, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 13, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 24 + pl.gender, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 27, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 19, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 79, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 84, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 154, 0));
        addListMapCapsule(pl, list, getMapCanJoin(pl, 52, 0));
        return list;
    }

    public List<Zone> getMapBlackBall() {
        List<Zone> list = new ArrayList<>();
        for (int idx = 0; idx < 7; idx++) {
            list.add(getMapById(85 + idx).zones.get(0));
        }
        return list;
    }

    public List<Zone> getMapMaBu() {
        List<Zone> list = new ArrayList<>();
        for (int idx = 0; idx < 7; idx++) {
            list.add(getMapById(114 + idx).zones.get(0));
        }
        return list;
    }

    private void addListMapCapsule(Player pl, List<Zone> list, Zone zone) {
        for (Zone z : list) {
            if (z != null && zone != null && z.map.mapId == zone.map.mapId) {
                return;
            }
        }
        if (zone != null && pl.zone.map.mapId != zone.map.mapId) {
            list.add(zone);
        }
    }

    public void sendPlayerMove(Player player) {
        Message msg;
        try {
            msg = new Message(-7);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(player.location.x);
            msg.writer().writeShort(player.location.y);
            Service.gI().sendMessAnotherNotMeInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(MapService.class, e);
        }
    }

    public boolean isMapOffline(int mapId) {
        return MapClassifier.isMapOffline(mapId);
    }

    public boolean isMapBlackBallWar(int mapId) {
        return MapClassifier.isMapBlackBallWar(mapId);
    }

    public boolean isMapMaBu(int mapId) {
        return MapClassifier.isMapMaBu(mapId);
    }

    public boolean isHome(int mapId) {
        return MapClassifier.isHome(mapId);
    }

    public boolean isMapYardart(int mapId) {
        return MapClassifier.isMapYardart(mapId);
    }

    public boolean isMapCadic(int mapId) {
        return MapClassifier.isMapCadic(mapId);
    }

    public boolean isMapBossFinal(int mapId) {
        return MapClassifier.isMapBossFinal(mapId);
    }

    public boolean isMapCold(Map map) {
        return MapClassifier.isMapCold(map);
    }

    public boolean isMapTuongLai(Map map) {
        return MapClassifier.isMapTuongLai(map);
    }

    public boolean isMapCold(int mapId) {
        return MapClassifier.isMapCold(mapId);
    }

    public boolean isMapDoanhTrai(int mapId) {
        return MapClassifier.isMapDoanhTrai(mapId);
    }

    public boolean isMapSieuThanhThuy(int mapId) {
        return MapClassifier.isMapSieuThanhThuy(mapId);
    }

    public boolean isMapRiengTu(int mapId) {
        return MapClassifier.isMapRiengTu(mapId);
    }

    public boolean isMapNgucTu(int mapId) {
        return MapClassifier.isMapNgucTu(mapId);
    }

    public boolean isMapHuyDiet(int mapId) {
        return MapClassifier.isMapHuyDiet(mapId);
    }

    public boolean isMapBanDoKhoBau(int mapId) {
        return MapClassifier.isMapBanDoKhoBau(mapId);
    }

    public boolean isMapConDuongRanDoc(int mapId) {
        return MapClassifier.isMapConDuongRanDoc(mapId);
    }

    public boolean isMapKhiGasHuyDiet(int mapId) {
        return MapClassifier.isMapKhiGasHuyDiet(mapId);
    }

    public boolean isMapHanhTinhThucVat(int mapId) {
        return MapClassifier.isMapHanhTinhThucVat(mapId);
    }

    public boolean isMapNguHanhSon(int mapId) {
        return MapClassifier.isMapNguHanhSon(mapId);
    }

    public boolean AllMap(int mapId) {
        return MapClassifier.allMap(mapId);
    }

    public boolean shouldChangeMap(int currentMapId, int newMapId) {
        return MapClassifier.shouldChangeMap(currentMapId, newMapId);
    }

    public boolean isMapPhoBan(int mapId) {
        return MapClassifier.isMapPhoBan(mapId);
    }

    public boolean isskh(int mapId) {
        return MapClassifier.isSkh(mapId);
    }

    public boolean isMapTuongLai(int mapId) {
        return MapClassifier.isMapTuongLai(mapId);
    }

    public boolean isMapEvent8_3(int mapId) {
        return MapClassifier.isMapEvent8_3(mapId);
    }

    public boolean isMapEventHungVuong(int mapId) {
        return MapClassifier.isMapEventHungVuong(mapId);
    }

    public boolean isMapUpSKH(int mapId) {
        return MapClassifier.isMapUpSKH(mapId);
    }

    public boolean isMapMabu2H(int mapId) {
        return MapClassifier.isMapMabu2H(mapId);
    }

    public boolean isMapUpPorata(int mapId) {
        return MapClassifier.isMapUpPorata(mapId);
    }

    public boolean isMapLuyenTap(int mapId) {
        return MapClassifier.isMapLuyenTap(mapId);
    }

    public boolean isMapNappa(int mapId) {
        return MapClassifier.isMapNappa(mapId);
    }

    public boolean isMapStar(int mapId) {
        return MapClassifier.isMapStar(mapId);
    }

    public boolean isMapEventHalloween(int mapId) {
        return MapClassifier.isMapEventHalloween(mapId);
    }

    public boolean isMapEvent1(int mapId) {
        return MapClassifier.isMapEvent1(mapId);
    }

    public boolean isMap3Planets(int mapId) {
        return MapClassifier.isMap3Planets(mapId);
    }

    public void goToMap(Player player, Zone zoneJoin) {
        Zone oldZone = player.zone;
        if (oldZone != null) {
            ChangeMapService.gI().exitMap(player);
            if (player.mobMe != null) {
                player.mobMe.goToMap(zoneJoin);
            }
        }
        player.zone = zoneJoin;
        player.zone.addPlayer(player);
    }

    public List<Player> getPlayersInMap(int mapId) {
        Map map = getMapById(mapId);
        if (map == null) {
            return new ArrayList<>();
        }
        List<Player> playersInMap = new ArrayList<>();
        for (Zone zone : map.zones) {
            playersInMap.addAll(zone.getPlayers());
        }
        return playersInMap;
    }
}
