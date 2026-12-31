package nro.domain.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import nro.domain.clan.Clan;
import nro.domain.clan.ClanMember;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.domain.world.map.Map;
import nro.domain.world.map.MapService;
import nro.domain.world.map.Zone;
import nro.utils.Util;

/**
 * Dynamic session manager for Destron Gas (Khí Gas Hủy Diệt, maps 147, 148, 149, 151, 152).
 */
public class DestronGasService {

    private static final int[] MAP_IDS = {147, 148, 149, 151, 152};
    private static DestronGasService instance;

    private final ConcurrentHashMap<Integer, DestronGas> activeSessions = new ConcurrentHashMap<>();

    public static DestronGasService gI() {
        if (instance == null) {
            instance = new DestronGasService();
        }
        return instance;
    }

    private DestronGasService() {
    }

    public void openKhiGasHuyDiet(Player player, byte level) {
        Clan clan = player.clan;
        if (clan == null) {
            return;
        }
        ClanMember cm = clan.getClanMember((int) player.id);
        if (cm == null) {
            return;
        }
        if (player.clanMember.getNumDateFromJoinTimeToToday() < 2) {
            return;
        }
        if (clan.members.size() < DestronGas.N_PLAYER_CLAN) {
            return;
        }
        if (player.clan.KhiGasHuyDiet == null) {
            if (level < 1 || level > 110) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            if (clan.isLeader(player)) {
                int clanId = clan.id;
                if (activeSessions.size() >= DestronGas.AVAILABLE) {
                    Service.gI().sendThongBao(player, "Destron Gas đã đầy, hãy quay lại sau 30 phút");
                    return;
                }
                if (Util.isAfterMidnight(player.clan.lastTimeOpenKhiGasHuyDiet)) {
                    player.clan.timesPerDayKGHD = 1;
                } else {
                    player.clan.timesPerDayKGHD++;
                    if (player.clan.timesPerDayKGHD > 3) {
                        Service.gI().sendThongBao(player, "Hãy chờ đến ngày mai");
                        return;
                    }
                }
                DestronGas khiGasHuyDiet = new DestronGas(clanId);
                if (activeSessions.putIfAbsent(clanId, khiGasHuyDiet) == null) {
                    boolean started = false;
                    try {
                        List<Zone> allocatedZones = allocateZones(clanId);
                        if (allocatedZones == null) {
                            Service.gI().sendThongBao(player, "Destron Gas đã đầy, hãy quay lại sau 30 phút");
                            return;
                        }
                        khiGasHuyDiet.getZones().addAll(allocatedZones);
                        khiGasHuyDiet.openKhiGasHuyDiet(player, player.clan, level);
                        started = true;
                    } finally {
                        if (!started) {
                            activeSessions.remove(clanId, khiGasHuyDiet);
                            releaseZones(clanId);
                        }
                    }
                }
            }
        }
        if (player.clan.KhiGasHuyDiet != null && !player.idMark.isGoToKGHD()) {
            player.idMark.setLastTimeGoToKGHD(System.currentTimeMillis());
            player.idMark.setGoToKGHD(true);
            player.type = 4;
            player.maxTime = 5;
            Service.gI().Transport(player, 1);
        }
    }

    public void releaseSession(int clanId) {
        activeSessions.remove(clanId);
        releaseZones(clanId);
    }

    private List<Zone> allocateZones(int clanId) {
        List<Zone> allocated = new ArrayList<>(MAP_IDS.length);
        for (int mapId : MAP_IDS) {
            Map map = MapService.gI().getMapById(mapId);
            if (map == null) {
                releaseZones(clanId);
                return null;
            }
            Zone zone = map.getOrCreateDynamicZone(clanId);
            if (zone == null) {
                releaseZones(clanId);
                return null;
            }
            allocated.add(zone);
        }
        return allocated;
    }

    private void releaseZones(int clanId) {
        for (int mapId : MAP_IDS) {
            Map map = MapService.gI().getMapById(mapId);
            if (map != null) {
                map.releaseDynamicZone(clanId);
            }
        }
    }
}
