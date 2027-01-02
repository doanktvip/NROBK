package nro.network.presenter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import nro.app.Maintenance;
import nro.db.repository.common.BossRepository;
import nro.domain.boss.Boss;
import nro.domain.boss.manager.BossBucket;
import nro.domain.boss.manager.BossBucketType;
import nro.domain.boss.manager.BossRegistry;
import nro.domain.player.Player;
import nro.domain.world.map.MapService;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BossAdminPresenter {

    public static final Set<String> RADAR_GROUPS = Set.of("WORLD", "MAIN_TASK");
    public static final Set<String> MINI_GROUPS = Set.of("MINI");

    private static final int MAX_LIST_ENTRIES = 127;
    private static final Logger LOG = LoggerFactory.getLogger(BossAdminPresenter.class);
    private static volatile BossAdminPresenter instance;

    private BossAdminPresenter() {
    }

    public static BossAdminPresenter gI() {
        BossAdminPresenter current = instance;
        if (current == null) {
            synchronized (BossAdminPresenter.class) {
                current = instance;
                if (current == null) {
                    current = new BossAdminPresenter();
                    instance = current;
                }
            }
        }
        return current;
    }

    public static List<Boss> filterRadarBosses(List<Boss> bosses) {
        List<Boss> matched = filterBossesByGroups(bosses, RADAR_GROUPS);
        matched.sort(Comparator.comparingLong((Boss b) -> b.id).reversed());
        return matched;
    }

    public static List<Boss> filterBossesByGroups(List<Boss> bosses, Set<String> allowedGroups) {
        List<Boss> matched = new ArrayList<>();
        if (bosses == null || allowedGroups == null || allowedGroups.isEmpty()) {
            return matched;
        }
        for (Boss boss : bosses) {
            if (isExcludedFromAdminList(boss)) {
                continue;
            }
            BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) boss.id);
            if (meta != null && meta.bossGroup() != null && allowedGroups.contains(meta.bossGroup())) {
                matched.add(boss);
            }
        }
        return matched;
    }

    public static String formatRespawnStatus(Boss boss) {
        long remain = boss != null ? boss.getRemainingRespawnSeconds() : 0L;
        if (remain > 0L) {
            int clamped = (int) Math.min(Integer.MAX_VALUE, remain);
            return "Hồi sinh sau: " + Maintenance.formatRemainingTime(clamped);
        }
        return "Sắp xuất hiện";
    }

    public void showBossRadar(Player player) {
        if (player == null) {
            return;
        }
        player.idMark.setMenuType(4);
        List<Boss> matched = filterRadarBosses(BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses());
        int count = Math.min(matched.size(), MAX_LIST_ENTRIES);
        Message msg = null;
        try {
            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Rađa dò Boss");
            msg.writer().writeByte(count);
            for (int idx = 0; idx < count; idx++) {
                Boss boss = matched.get(idx);
                int rank = idx + 1;
                msg.writer().writeInt(rank);
                msg.writer().writeInt(-rank);
                writeBossAppearance(msg, player, boss);
                if (boss.zone != null && !boss.isDie()) {
                    msg.writer().writeUTF("Đang xuất hiện");
                    msg.writer().writeUTF(boss.zone.map.mapName);
                } else {
                    msg.writer().writeUTF("Chưa xuất hiện");
                    msg.writer().writeUTF(formatRespawnStatus(boss));
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            LOG.error("Error sending boss radar to player={}", player.name, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void showListBossByGroups(Player player, BossBucket bucket, Set<String> allowedGroups, String title) {
        if (player == null || !player.isAdmin() || bucket == null || allowedGroups == null) {
            return;
        }
        player.idMark.setMenuType(3);
        List<Boss> bosses = bucket.getBosses();
        List<Integer> matchedIndices = new ArrayList<>();
        for (int i = 0; i < bosses.size() && matchedIndices.size() < MAX_LIST_ENTRIES; i++) {
            Boss boss = bosses.get(i);
            if (isExcludedFromAdminList(boss)) {
                continue;
            }
            BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta((int) boss.id);
            if (meta != null && meta.bossGroup() != null && allowedGroups.contains(meta.bossGroup())) {
                matchedIndices.add(i);
            }
        }
        sendAdminBossList(player, bucket, bosses, matchedIndices, title != null ? title : "Boss");
    }

    public void showListBoss(Player player, BossBucket bucket) {
        if (player == null || !player.isAdmin() || bucket == null) {
            return;
        }
        player.idMark.setMenuType(3);
        List<Boss> bosses = bucket.getBosses();
        List<Integer> visibleIndices = new ArrayList<>();
        for (int i = 0; i < bosses.size() && visibleIndices.size() < MAX_LIST_ENTRIES; i++) {
            if (!isExcludedFromAdminList(bosses.get(i))) {
                visibleIndices.add(i);
            }
        }
        sendAdminBossList(player, bucket, bosses, visibleIndices, "Boss");
    }

    private void sendAdminBossList(
            Player player,
            BossBucket bucket,
            List<Boss> bosses,
            List<Integer> indices,
            String title
    ) {
        Message msg = null;
        try {
            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF(title);
            msg.writer().writeByte(indices.size());
            for (int originalIndex : indices) {
                Boss boss = bosses.get(originalIndex);
                msg.writer().writeInt(originalIndex);
                msg.writer().writeInt(originalIndex);
                writeBossAppearance(msg, player, boss);
                msg.writer().writeUTF(boss.bossStatus.toString());
                if (boss.zone != null) {
                    msg.writer().writeUTF(boss.zone.map.mapName + "(" + boss.zone.map.mapId + ") khu " + boss.zone.zoneId);
                } else {
                    msg.writer().writeUTF(formatRespawnStatus(boss));
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            LOG.error("Error sending boss list to admin player={} bucket={}", player.name, bucket.getType(), e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private static void writeBossAppearance(Message msg, Player player, Boss boss) throws Exception {
        short[] outfit = boss.data[0].getOutfit();
        msg.writer().writeShort(outfit[0]);
        if (player.getSession() != null && player.getSession().version >= 214) {
            msg.writer().writeShort(-1);
        }
        msg.writer().writeShort(outfit[1]);
        msg.writer().writeShort(outfit[2]);
        msg.writer().writeUTF(boss.data[0].getName());
    }

    private static boolean isExcludedFromAdminList(Boss boss) {
        if (boss == null || boss.data == null || boss.data.length == 0
                || boss.data[0].getMapJoin() == null || boss.data[0].getMapJoin().length == 0) {
            return true;
        }
        int firstMapId = boss.data[0].getMapJoin()[0];
        MapService mapService = MapService.gI();
        return mapService.isMapBossFinal(firstMapId)
                || mapService.isMapCadic(firstMapId)
                || mapService.isMapYardart(firstMapId)
                || mapService.isMapHuyDiet(firstMapId)
                || mapService.isMapMaBu(firstMapId)
                || mapService.isMapBlackBallWar(firstMapId);
    }
}
