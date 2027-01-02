package nro.domain.world.map;

import java.util.function.IntPredicate;
import java.util.function.Supplier;
import nro.consts.MapType;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.world.mob.Mob;
import nro.utils.Logger;
import nro.utils.Util;

/**
 * Zone selection and dynamic-zone resolution for players and bosses across all {@link MapType}s.
 */
public final class MapZoneResolver {

    private MapZoneResolver() {
    }

    public static Zone resolveMapCanJoin(Player player, int mapId, int zoneId) {
        Map targetMap = MapService.gI().getMapById(mapId);
        if (targetMap == null) {
            return null;
        }
        if (targetMap.mapType == MapType.OFFLINE) {
            return targetMap.zones.isEmpty() ? null : targetMap.zones.get(0);
        }
        if (targetMap.mapType == MapType.CLAN) {
            if (player == null || player.clan == null) {
                return null;
            }
            return targetMap.getOrCreateDynamicZone(player.clan.id);
        }
        if (targetMap.mapType == MapType.SOLO_DUNGEON) {
            if (player == null) {
                return null;
            }
            long ownerId = (player.isPet && player instanceof Pet pet && pet.master != null)
                    ? pet.master.id
                    : player.id;
            return targetMap.getOrCreateDynamicZone(ownerId);
        }

        if (MapClassifier.isMapDoanhTrai(mapId)) {
            return resolveClanDungeonZone(
                    player,
                    21 + player.gender,
                    player.clan != null && player.clan.doanhTrai != null,
                    MapClassifier::isMapDoanhTrai,
                    () -> player.clan.doanhTrai.getMapById(mapId)
            );
        }
        if (MapClassifier.isMapBanDoKhoBau(mapId)) {
            return resolveClanDungeonZone(
                    player,
                    5,
                    player.clan != null && player.clan.BanDoKhoBau != null,
                    MapClassifier::isMapBanDoKhoBau,
                    () -> player.clan.BanDoKhoBau.getMapById(mapId)
            );
        }
        if (MapClassifier.isMapKhiGasHuyDiet(mapId)) {
            return resolveClanDungeonZone(
                    player,
                    5,
                    player.clan != null && player.clan.KhiGasHuyDiet != null,
                    MapClassifier::isMapKhiGasHuyDiet,
                    () -> player.clan.KhiGasHuyDiet.getMapById(mapId)
            );
        }
        if (MapClassifier.isMapConDuongRanDoc(mapId)) {
            return resolveClanDungeonZone(
                    player,
                    48,
                    player.clan != null && player.clan.ConDuongRanDoc != null,
                    MapClassifier::isMapConDuongRanDoc,
                    () -> player.clan.ConDuongRanDoc.getMapById(mapId)
            );
        }

        return zoneId == -1 ? getZone(mapId) : getZoneByMapIDAndZoneID(mapId, zoneId);
    }

    private static Zone resolveClanDungeonZone(
            Player player,
            int fallbackMapId,
            boolean hasActiveDungeon,
            IntPredicate isSameDungeonMap,
            Supplier<Zone> targetZoneSupplier
    ) {
        if (player.zone == null || !hasActiveDungeon) {
            Zone fallback = getZone(fallbackMapId);
            if (fallback != null) {
                player.location.x = Util.nextInt(100, fallback.map.mapWidth - 100);
                player.location.y = fallback.map.yPhysicInTop(player.location.x, 100);
            }
            return fallback;
        }
        Zone targetZone = targetZoneSupplier.get();
        if (isSameDungeonMap.test(player.zone.map.mapId)) {
            if (targetZone != null && isZoneCleared(targetZone)) {
                return targetZone;
            }
            if (!isZoneCleared(player.zone)) {
                return null;
            }
        }
        return targetZone;
    }

    private static boolean isZoneCleared(Zone zone) {
        for (Mob mob : zone.mobs) {
            if (!mob.isDie()) {
                return false;
            }
        }
        for (Player boss : zone.getBosses()) {
            if (!boss.isDie()) {
                return false;
            }
        }
        return true;
    }

    public static Zone getZone(int mapId) {
        Map map = MapService.gI().getMapById(mapId);
        if (map == null || map.zones.isEmpty()) {
            return null;
        }

        int size = map.zones.size();
        int z = Util.nextInt(0, size - 1);
        for (int tries = 0; tries < size; tries++) {
            Zone candidate = map.zones.get(z);
            if (candidate.getNumOfPlayers() < candidate.maxPlayer) {
                return candidate;
            }
            z = (z + 1) % size;
        }
        return map.zones.get(z);
    }

    public static Zone getZoneByMapIDAndZoneID(int mapId, int zoneId) {
        Zone zoneJoin = null;
        try {
            Map map = MapService.gI().getMapById(mapId);
            if (map != null && zoneId >= 0 && zoneId < map.zones.size()) {
                zoneJoin = map.zones.get(zoneId);
            }
        } catch (Exception e) {
            Logger.logException(MapZoneResolver.class, e);
        }
        return zoneJoin;
    }

    public static Zone getMapWithRandZone(int mapId) {
        Map map = MapService.gI().getMapById(mapId);
        if (map == null || map.zones.isEmpty()) {
            return null;
        }
        return map.zones.get(Util.nextInt(map.zones.size()));
    }

    /**
     * Zero-allocation O(1) zone selector for World/Task/Mini Boss spawning.
     * Rejects dynamic-zone maps ({@code CLAN}, {@code CLAN_DUNGEON}, {@code SOLO_DUNGEON})
     * and {@code OFFLINE} maps so World Bosses never leak into private/clan instances.
     */
    public static Zone getZoneForBossSpawn(int mapId, byte zoneSpawnMode) {
        Map map = MapService.gI().getMapById(mapId);
        if (map == null || map.mapType.dynamicZone || map.mapType == MapType.OFFLINE || map.zones.isEmpty()) {
            return null;
        }
        int size = map.zones.size();
        int idx = switch (zoneSpawnMode) {
            case 0 -> Util.nextInt(0, Math.min(2, size) - 1);
            case 1 -> size > 2 ? Util.nextInt(2, size - 1) : Util.nextInt(0, size - 1);
            default -> Util.nextInt(0, size - 1);
        };
        return map.zones.get(idx);
    }
}
