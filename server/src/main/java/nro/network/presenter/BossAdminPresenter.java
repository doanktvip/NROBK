package nro.network.presenter;

import java.util.List;
import nro.domain.boss.Boss;
import nro.domain.boss.manager.BossBucket;
import nro.domain.player.Player;
import nro.domain.world.map.MapService;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BossAdminPresenter {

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

    public void showListBoss(Player player, BossBucket bucket) {
        if (player == null || !player.isAdmin() || bucket == null) {
            return;
        }
        player.idMark.setMenuType(3);
        List<Boss> bosses = bucket.getBosses();
        Message msg = null;
        try {
            int visibleCount = 0;
            for (Boss boss : bosses) {
                if (!isExcludedFromAdminList(boss)) {
                    visibleCount++;
                }
            }
            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Boss");
            msg.writer().writeByte(visibleCount);
            for (int i = 0; i < bosses.size(); i++) {
                Boss boss = bosses.get(i);
                if (isExcludedFromAdminList(boss)) {
                    continue;
                }
                msg.writer().writeInt(i);
                msg.writer().writeInt(i);
                msg.writer().writeShort(boss.data[0].getOutfit()[0]);
                if (player.getSession().version >= 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(boss.data[0].getOutfit()[1]);
                msg.writer().writeShort(boss.data[0].getOutfit()[2]);
                msg.writer().writeUTF(boss.data[0].getName());
                if (boss.zone != null) {
                    msg.writer().writeUTF(boss.bossStatus.toString());
                    msg.writer().writeUTF(boss.zone.map.mapName + "(" + boss.zone.map.mapId + ") khu " + boss.zone.zoneId + "");
                } else {
                    msg.writer().writeUTF(boss.bossStatus.toString());
                    msg.writer().writeUTF("=))");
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
