package nro.domain.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.domain.world.map.ChangeMapService;
import nro.domain.world.map.Map;
import nro.domain.world.map.MapService;
import nro.domain.world.map.Zone;
import nro.utils.Util;

/**
 * Dynamic session manager for Red Ribbon HQ (Doanh Trại Độc Nhãn, maps 53..62).
 */
public class RedRibbonHQService {

    private static final int[] MAP_IDS = {53, 54, 55, 56, 57, 58, 59, 60, 61, 62};
    private static RedRibbonHQService instance;

    private final ConcurrentHashMap<Integer, RedRibbonHQ> activeSessions = new ConcurrentHashMap<>();

    public static RedRibbonHQService gI() {
        if (RedRibbonHQService.instance == null) {
            RedRibbonHQService.instance = new RedRibbonHQService();
        }
        return RedRibbonHQService.instance;
    }

    private RedRibbonHQService() {
    }

    public void joinDoanhTrai(Player pl) {
        if (pl.clan == null) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            return;
        }
        if (pl.clan.haveGoneDoanhTrai && !Util.isAfterMidnight(pl.clan.lastTimeOpenDoanhTrai)) {
            Service.gI().sendThongBao(pl, "Vui lòng chờ đến ngày mai");
            return;
        }
        if (pl.clanMember.getNumDateFromJoinTimeToToday() < 1) {
            return;
        }
        if (pl.clan.doanhTrai != null) {
            pl.dailyLimit.lastTimeJoinDT = System.currentTimeMillis();
            pl.clan.doanhTrai.updateHPDame();
            ChangeMapService.gI().changeMapInYard(pl, 53, -1, 60);
            return;
        }

        int clanId = pl.clan.id;
        if (activeSessions.size() >= RedRibbonHQ.AVAILABLE) {
            Service.gI().sendThongBao(pl, "Doanh trại đã đầy, hãy quay lại vào lúc khác!");
            return;
        }

        RedRibbonHQ doanhTrai = new RedRibbonHQ(clanId);
        if (activeSessions.putIfAbsent(clanId, doanhTrai) != null) {
            Service.gI().sendThongBao(pl, "Bang hội của bạn đã mở Doanh trại!");
            return;
        }
        boolean started = false;
        try {
            List<Zone> allocatedZones = allocateZones(clanId);
            if (allocatedZones == null) {
                Service.gI().sendThongBao(pl, "Doanh trại đã đầy, hãy quay lại vào lúc khác!");
                return;
            }
            doanhTrai.getZones().addAll(allocatedZones);
            doanhTrai.openDoanhTrai(pl);
            started = true;
        } finally {
            if (!started) {
                activeSessions.remove(clanId, doanhTrai);
                releaseZones(clanId);
            }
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
