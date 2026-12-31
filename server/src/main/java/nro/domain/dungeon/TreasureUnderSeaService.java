package nro.domain.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.world.map.Map;
import nro.domain.world.map.MapService;
import nro.domain.world.map.Zone;
import nro.utils.Util;

/**
 * Dynamic session manager for Treasure Under Sea (Bản Đồ Kho Báu, maps 135..138).
 */
public class TreasureUnderSeaService {

    private static final int[] MAP_IDS = {135, 136, 137, 138};
    private static TreasureUnderSeaService instance;

    private final ConcurrentHashMap<Integer, BanDoKhoBau> activeSessions = new ConcurrentHashMap<>();

    public static TreasureUnderSeaService gI() {
        if (instance == null) {
            instance = new TreasureUnderSeaService();
        }
        return instance;
    }

    private TreasureUnderSeaService() {
    }

    public void openBanDoKhoBau(Player player, byte level) {
        if (level < 1 || level > 110) {
            return;
        }
        if (player.clan == null || player.clan.BanDoKhoBau != null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        Item item = InventoryService.gI().findItemBag(player, 611);
        if (item == null || item.quantity <= 0) {
            Service.gI().sendThongBao(player, "Không tìm thấy bản đồ kho báu");
            return;
        }
        if (Util.isAfterMidnight(player.dailyLimit.lastTimeJoinBDKB)) {
            player.dailyLimit.timesPerDayBDKB = 1;
        } else if (player.dailyLimit.lastTimeJoinBDKB != player.clan.lastTimeOpenBanDoKhoBau) {
            if (player.dailyLimit.timesPerDayBDKB >= 3) {
                Service.gI().sendThongBao(player, "Bạn đã vào hang kho báu 3 lần trong hôm nay, hẹn gặp lại ngày mai");
                return;
            }
        }

        int clanId = player.clan.id;
        if (activeSessions.size() >= BanDoKhoBau.AVAILABLE) {
            Service.gI().sendThongBao(player, "Hang kho báu đã đầy, hãy quay lại sau 30 phút");
            return;
        }
        BanDoKhoBau banDoKhoBau = new BanDoKhoBau(clanId);
        if (activeSessions.putIfAbsent(clanId, banDoKhoBau) != null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        boolean started = false;
        try {
            List<Zone> allocatedZones = allocateZones(clanId);
            if (allocatedZones == null) {
                Service.gI().sendThongBao(player, "Hang kho báu đã đầy, hãy quay lại sau 30 phút");
                return;
            }
            banDoKhoBau.getZones().addAll(allocatedZones);
            InventoryService.gI().subQuantityItemsBag(player, item, 1);
            InventoryService.gI().sendItemBags(player);
            banDoKhoBau.openBanDoKhoBau(player, player.clan, level);
            started = true;
        } finally {
            if (!started) {
                activeSessions.remove(clanId, banDoKhoBau);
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
