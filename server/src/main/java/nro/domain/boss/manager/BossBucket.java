package nro.domain.boss.manager;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import nro.app.Maintenance;
import nro.app.ServerManager;
import nro.domain.boss.Boss;
import nro.domain.player.Player;
import nro.domain.world.map.Zone;
import nro.utils.Functions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BossBucket implements Runnable {

    private static final Logger LOG = LoggerFactory.getLogger(BossBucket.class);

    private final BossBucketType type;
    private final List<Boss> bosses = new CopyOnWriteArrayList<>();

    public BossBucket(BossBucketType type) {
        this.type = type;
    }

    public BossBucketType getType() {
        return type;
    }

    public List<Boss> getBosses() {
        return this.bosses;
    }

    public void addBoss(Boss boss) {
        if (boss != null && !this.bosses.contains(boss)) {
            this.bosses.add(boss);
        }
    }

    public void removeBoss(Boss boss) {
        if (boss != null) {
            this.bosses.remove(boss);
        }
    }

    public void clear() {
        this.bosses.clear();
    }

    public Boss getBoss(int index) {
        if (index < 0 || index >= this.bosses.size()) {
            return null;
        }
        try {
            return this.bosses.get(index);
        } catch (IndexOutOfBoundsException e) {
            LOG.debug("Concurrent index shift in bucket={} index={}", this.type, index, e);
            return null;
        }
    }

    public Boss getBossById(int bossId) {
        for (Boss boss : this.bosses) {
            if (boss != null && boss.id == bossId && !boss.isDie()) {
                return boss;
            }
        }
        return null;
    }

    public Boss getBossById(int bossId, int mapId, int zoneId) {
        for (Boss boss : this.bosses) {
            if (boss != null
                    && boss.id == bossId
                    && boss.zone != null
                    && boss.zone.map != null
                    && boss.zone.map.mapId == mapId
                    && boss.zone.zoneId == zoneId
                    && !boss.isDie()) {
                return boss;
            }
        }
        return null;
    }

    public boolean checkBosses(Zone zone, int bossId) {
        if (zone == null) {
            return false;
        }
        for (Boss boss : this.bosses) {
            if (boss != null && boss.id == bossId && zone.equals(boss.zone) && !boss.isDie()) {
                return true;
            }
        }
        return false;
    }

    public Player findBossClone(Player player) {
        if (player == null || player.zone == null) {
            return null;
        }
        for (Player boss : player.zone.getBosses()) {
            if (boss != null && boss.id < -100_000_000 && !boss.isDie()) {
                return boss;
            }
        }
        return null;
    }

    public void tickOnce() {
        for (Boss boss : this.bosses) {
            if (boss == null) {
                continue;
            }
            try {
                boss.update();
            } catch (Exception e) {
                LOG.error("Error updating boss id={} in bucket={}", boss.id, this.type, e);
                try {
                    removeBoss(boss);
                } catch (Exception removeEx) {
                    LOG.warn("Failed to remove faulty boss id={} from bucket={}", boss.id, this.type, removeEx);
                }
            }
        }
    }

    @Override
    public void run() {
        while (ServerManager.isRunning && !Maintenance.isRunning) {
            long startTime = System.currentTimeMillis();
            try {
                tickOnce();
            } catch (Exception e) {
                LOG.error("Unhandled error in BossBucket loop bucket={}", this.type, e);
            }
            long elapsed = System.currentTimeMillis() - startTime;
            Functions.sleep(Math.max(this.type.getMinSleepMs(), this.type.getTickIntervalMs() - elapsed));
        }
    }
}
