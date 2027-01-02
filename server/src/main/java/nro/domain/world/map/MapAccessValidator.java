package nro.domain.world.map;

import nro.consts.ConstPlayer;
import nro.domain.dungeon.BlackBallWarService;
import nro.domain.dungeon.MajinBuuService;
import nro.domain.event.EventManager;
import nro.domain.item.ItemTime;
import nro.domain.player.Player;
import nro.domain.task.TaskService;

/**
 * Access-control, task-progression, power-limit, event-gate, and cooldown rules for map/zone transitions.
 */
public final class MapAccessValidator {

    public static final long MAP_111_POWER_LIMIT = 150_000_000L;
    public static final long NORMAL_CHANGE_ZONE_COOLDOWN_MS = 10_000L;
    public static final long FAST_CHANGE_ZONE_COOLDOWN_MS = 5_000L;

    private MapAccessValidator() {
    }

    public static boolean isBlockedByMap111PowerLimit(Player pl, int mapId) {
        return mapId == 111 && pl != null && pl.isPl() && pl.nPoint != null
                && pl.nPoint.power >= MAP_111_POWER_LIMIT;
    }

    public static long getChangeZoneCooldownMs(Player pl) {
        if (pl != null && pl.itemTime != null && pl.itemTime.hasSystemTimer(ItemTime.SYS_FAST_CHANGE_ZONE)) {
            return FAST_CHANGE_ZONE_COOLDOWN_MS;
        }
        return NORMAL_CHANGE_ZONE_COOLDOWN_MS;
    }

    public static Zone checkMapCanJoin(Player player, Zone zoneJoin) {
        if (zoneJoin == null || zoneJoin.map == null) {
            return null;
        }
        if (zoneJoin.map.mapId == -1) {
            return null;
        }
        if (player.isPet || player.isBoss || (player.getSession() != null && player.isAdmin())) {
            return zoneJoin;
        }
        if (zoneJoin.map.eventCode != null && !zoneJoin.map.eventCode.isBlank()
                && !EventManager.isEventActive(zoneJoin.map.eventCode)) {
            return null;
        }
        if (!hasRequiredTaskForMap(player, zoneJoin.map.mapId)) {
            return null;
        }
        switch (player.gender) {
            case ConstPlayer.TRAI_DAT -> {
                if (zoneJoin.map.mapId == 22 || zoneJoin.map.mapId == 23) {
                    return null;
                }
            }
            case ConstPlayer.NAMEC -> {
                if (zoneJoin.map.mapId == 21 || zoneJoin.map.mapId == 23) {
                    return null;
                }
            }
            case ConstPlayer.XAYDA -> {
                if (zoneJoin.map.mapId == 21 || zoneJoin.map.mapId == 22) {
                    return null;
                }
            }
        }
        return zoneJoin;
    }

    /**
     * Kiểm tra mốc nhiệm vụ chính bắt buộc để mở khóa từng bản đồ.
     * Giai đoạn {@code MAIN_01_TRAIN} chỉ ở 3 map làng (#0 Làng Aru, #7 Làng Mori, #14 Làng Kakarot).
     */
    public static boolean hasRequiredTaskForMap(Player player, int mapId) {
        TaskService ts = TaskService.gI();
        return switch (mapId) {
            case 1, 8, 15 -> ts.hasReachedTaskCode(player, "MAIN_02_FOOD");
            case 42, 43, 44, 51, 52 -> ts.hasReachedTaskCode(player, "MAIN_03_METEOR");
            case 2, 9, 16 -> ts.hasReachedTaskCode(player, "MAIN_04_CHALLENGE");
            case 3, 11, 17, 24, 25, 26 -> ts.hasReachedTaskCode(player, "MAIN_05_RESCUE");
            case 4, 12, 18 -> ts.hasReachedTaskCode(player, "MAIN_06_DRAGONBALL_7");
            case 46, 47, 111 -> ts.hasReachedTaskCode(player, "MAIN_07_KARIN_TAUPAYPAY");
            case 5, 13, 20, 29, 33, 37, 84 -> ts.hasReachedTaskCode(player, "MAIN_09_MASTER");
            case 27, 28, 31, 32, 35, 36 -> ts.hasReachedTaskCode(player, "MAIN_13_CLAN_FIRST");
            case 30, 34, 38 -> ts.hasReachedTaskCode(player, "MAIN_15_CLAN_SECOND");
            case 6, 10, 19 -> ts.hasReachedTaskCode(player, "MAIN_16_TURTLE");
            case 68, 69, 70, 71, 72 -> ts.hasReachedTaskCode(player, "MAIN_21_FIDE_HENCHMEN");
            case 63, 64, 65, 66, 67 -> ts.hasReachedTaskStep(player, "MAIN_22_FIDE_MINIONS", 1);
            case 73, 74, 75, 76, 77 -> ts.hasReachedTaskStep(player, "MAIN_22_FIDE_MINIONS", 2);
            case 79, 81, 82, 83 -> ts.hasReachedTaskCode(player, "MAIN_23_GINYU_FORCE");
            case 80 -> ts.hasReachedTaskCode(player, "MAIN_24_FIDE_BOSS");
            case 92, 102 -> ts.hasReachedTaskCode(player, "MAIN_26_FUTURE_TRUNKS");
            case 93, 94, 96 -> ts.hasReachedTaskCode(player, "MAIN_27_ANDROID_19_20");
            case 104 -> ts.hasReachedTaskCode(player, "MAIN_28_ANDROID_13_14_15");
            case 97, 98, 99 -> ts.hasReachedTaskCode(player, "MAIN_29_PIC_POC_KINGKONG");
            case 100 -> ts.hasReachedTaskCode(player, "MAIN_30_CELL_BOSS");
            case 103 -> ts.hasReachedTaskStep(player, "MAIN_32_CELL_GAMES", 2);
            case 105, 106, 107, 108, 109, 110 -> ts.hasReachedTaskCode(player, "MAIN_34_COLD_SWEEP");
            case 160, 161, 162, 163 -> ts.hasReachedTaskCode(player, "MAIN_38_PLANT_PLANET");
            case 154 -> ts.hasReachedTaskCode(player, "MAIN_41_BILL_PLANET");
            case 155 -> ts.hasReachedTaskCode(player, "MAIN_42_PRISON_SWEEP");
            default -> true;
        };
    }

    public static Zone checkMapCanJoinByYardart(Player player, Zone zoneJoin) {
        if (zoneJoin == null || zoneJoin.map == null) {
            return null;
        }
        if ((!player.isBoss && !player.isAdmin())
                && (zoneJoin.map.mapId == 122 || zoneJoin.map.mapId == 123 || zoneJoin.map.mapId == 124)) {
            return null;
        }
        return zoneJoin;
    }

    public static void checkJoinSpecialMap(Player player) {
        if (player != null && player.zone != null && player.zone.map != null) {
            switch (player.zone.map.mapId) {
                case 85, 86, 87, 88, 89, 90, 91 -> BlackBallWarService.gI().joinMapBlackBallWar(player);
            }
        }
    }

    public static void checkJoinMapMaBu(Player player) {
        if (player != null && player.zone != null && player.zone.map != null) {
            switch (player.zone.map.mapId) {
                case 114, 115, 117, 118, 119, 120 -> MajinBuuService.gI().joinMapMabu(player);
            }
        }
    }
}
