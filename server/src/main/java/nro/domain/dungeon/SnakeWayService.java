package nro.domain.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import nro.domain.clan.Clan;
import nro.domain.clan.ClanMember;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.domain.world.map.ChangeMapService;
import nro.domain.world.map.Map;
import nro.domain.world.map.MapService;
import nro.domain.world.map.Zone;
import nro.utils.TimeUtil;
import nro.utils.Util;

/**
 * Dynamic session manager for Snake Way (Con Đường Rắn Độc, maps 141..144).
 */
public class SnakeWayService {

    private static final int[] MAP_IDS = {141, 142, 143, 144};
    private static SnakeWayService instance;

    private final ConcurrentHashMap<Integer, SnakeWay> activeSessions = new ConcurrentHashMap<>();

    public static SnakeWayService gI() {
        if (instance == null) {
            instance = new SnakeWayService();
        }
        return instance;
    }

    private SnakeWayService() {
    }

    public void openConDuongRanDoc(Player player, byte level) {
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
        if (!player.joinCDRD && !Util.isTimeDifferenceGreaterThanNDays(player.dailyLimit.lastTimeJoinCDRD, 7)) {
            Service.gI().sendThongBao(player, "Vui lòng đợi " + TimeUtil.getDateLeft(player.dailyLimit.lastTimeJoinCDRD, 7 * 24 * 60 * 60) + " nữa");
            return;
        } else if (!player.joinCDRD) {
            player.talkToThuongDe = false;
            player.talkToThanMeo = false;
        }
        if (player.clan.ConDuongRanDoc == null) {
            if (level < 1 || level > 110) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            int clanId = clan.id;
            if (activeSessions.size() >= SnakeWay.AVAILABLE) {
                Service.gI().sendThongBao(player, "Con đường rắn độc đã đầy, hãy quay lại sau 30 phút");
                return;
            }
            SnakeWay conDuongRanDoc = new SnakeWay(clanId);
            if (activeSessions.putIfAbsent(clanId, conDuongRanDoc) == null) {
                boolean started = false;
                try {
                    List<Zone> allocatedZones = allocateZones(clanId);
                    if (allocatedZones == null) {
                        Service.gI().sendThongBao(player, "Con đường rắn độc đã đầy, hãy quay lại sau 30 phút");
                        return;
                    }
                    conDuongRanDoc.getZones().addAll(allocatedZones);
                    conDuongRanDoc.openConDuongRanDoc(player, player.clan, level);
                    started = true;
                } finally {
                    if (!started) {
                        activeSessions.remove(clanId, conDuongRanDoc);
                        releaseZones(clanId);
                    }
                }
            }
        }
        if (player.clan.ConDuongRanDoc != null) {
            player.joinCDRD = true;
            player.dailyLimit.lastTimeJoinCDRD = player.clan.lastTimeOpenConDuongRanDoc;
            ChangeMapService.gI().changeMap(player, 143, -1, 1055 + (Util.nextInt(-10, 10)), 0);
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
