package nro.domain.world.map;

import nro.consts.ConstMap;
import nro.consts.MapType;

/**
 * Pure map-classification helpers backed by {@link ConstMap} and {@link MapType}.
 */
public final class MapClassifier {

    private MapClassifier() {
    }

    public static boolean isMapOffline(int mapId) {
        return MapService.gI().getMapType(mapId) == MapType.OFFLINE;
    }

    public static boolean isMapBlackBallWar(int mapId) {
        return ConstMap.isBlackBallWar(mapId);
    }

    public static boolean isMapMaBu(int mapId) {
        return ConstMap.isMaBu12H(mapId);
    }

    public static boolean isHome(int mapId) {
        return mapId >= 21 && mapId <= 23;
    }

    public static boolean isMapYardart(int mapId) {
        return mapId >= 131 && mapId <= 133;
    }

    public static boolean isMapCadic(int mapId) {
        return mapId >= 165;
    }

    public static boolean isMapBossFinal(int mapId) {
        return mapId == 111;
    }

    public static boolean isMapCold(Map map) {
        if (map == null) {
            return false;
        }
        int mapId = map.mapId;
        return (mapId >= 105 && mapId <= 110) || mapId == 152;
    }

    public static boolean isMapTuongLai(Map map) {
        if (map == null) {
            return false;
        }
        int mapId = map.mapId;
        return mapId >= 92 && mapId <= 103;
    }

    public static boolean isMapCold(int mapId) {
        return mapId >= 105 && mapId <= 110;
    }

    public static boolean isMapDoanhTrai(int mapId) {
        return ConstMap.isDoanhTrai(mapId);
    }

    public static boolean isMapSieuThanhThuy(int mapId) {
        return ConstMap.isTayKarin(mapId);
    }

    public static boolean isMapRiengTu(int mapId) {
        return mapId == 164;
    }

    public static boolean isMapNgucTu(int mapId) {
        return mapId == 155;
    }

    public static boolean isMapHuyDiet(int mapId) {
        return mapId >= 169 && mapId <= 171;
    }

    public static boolean isMapBanDoKhoBau(int mapId) {
        return ConstMap.isBanDoKhoBau(mapId);
    }

    public static boolean isMapConDuongRanDoc(int mapId) {
        return ConstMap.isConDuongRanDoc(mapId);
    }

    public static boolean isMapKhiGasHuyDiet(int mapId) {
        return ConstMap.isKhiGasHuyDiet(mapId);
    }

    public static boolean isMapHanhTinhThucVat(int mapId) {
        return mapId >= 160 && mapId <= 163;
    }

    public static boolean isMapNguHanhSon(int mapId) {
        return mapId >= 122 && mapId <= 124;
    }

    public static boolean allMap(int mapId) {
        return mapId >= 0 && mapId <= 163;
    }

    public static boolean shouldChangeMap(int currentMapId, int newMapId) {
        return isMapKhiGasHuyDiet(currentMapId)
                && isMapKhiGasHuyDiet(newMapId)
                && currentMapId != 148
                && newMapId != 148;
    }

    public static boolean isMapPhoBan(int mapId) {
        Map map = MapService.gI().getMapById(mapId);
        if (map != null) {
            return map.mapType.isDungeon;
        }
        return isMapBanDoKhoBau(mapId)
                || isMapDoanhTrai(mapId)
                || isMapConDuongRanDoc(mapId)
                || isMapKhiGasHuyDiet(mapId);
    }

    public static boolean isSkh(int mapId) {
        return (mapId >= 1 && mapId <= 3)
                || (mapId >= 8 && mapId <= 11)
                || mapId == 15
                || mapId == 17;
    }

    public static boolean isMapTuongLai(int mapId) {
        return (mapId >= 92 && mapId <= 94)
                || (mapId >= 96 && mapId <= 100)
                || mapId == 102
                || mapId == 103;
    }

    public static boolean isMapEvent8_3(int mapId) {
        return mapId >= 5 && mapId <= 110;
    }

    public static boolean isMapEventHungVuong(int mapId) {
        return mapId >= 1 && mapId <= 163;
    }

    public static boolean isMapUpSKH(int mapId) {
        return mapId == 1 || mapId == 2 || mapId == 3
                || mapId == 8 || mapId == 9 || mapId == 11
                || mapId == 15 || mapId == 16 || mapId == 17;
    }

    public static boolean isMapMabu2H(int mapId) {
        return ConstMap.isMaBu14H(mapId);
    }

    public static boolean isMapUpPorata(int mapId) {
        return mapId == 156 || mapId == 157 || mapId == 158 || mapId == 159;
    }

    public static boolean isMapLuyenTap(int mapId) {
        return mapId >= 45 && mapId <= 50 && mapId != 47;
    }

    public static boolean isMapNappa(int mapId) {
        return mapId >= 63 && mapId <= 83;
    }

    public static boolean isMapStar(int mapId) {
        return mapId >= 63 && mapId <= 83;
    }

    public static boolean isMapEventHalloween(int mapId) {
        return mapId == 174 || mapId == 179 || mapId == 180 || mapId == 181 || mapId == 168;
    }

    public static boolean isMapEvent1(int mapId) {
        return mapId == 0 || mapId == 7 || mapId == 14;
    }

    public static boolean isMap3Planets(int mapId) {
        return mapId <= 38 && !(mapId == 24 || mapId == 25 || mapId == 26
                || mapId == 0 || mapId == 7 || mapId == 14
                || mapId == 21 || mapId == 22 || mapId == 23);
    }
}
