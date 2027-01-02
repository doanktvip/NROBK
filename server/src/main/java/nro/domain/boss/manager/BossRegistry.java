package nro.domain.boss.manager;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import nro.app.GameScheduler;
import nro.domain.boss.Boss;
import nro.domain.boss.BossStatus;
import nro.domain.world.map.Zone;

public class BossRegistry {

    private static volatile BossRegistry instance;

    private final EnumMap<BossBucketType, BossBucket> buckets;

    private BossRegistry() {
        this.buckets = new EnumMap<>(BossBucketType.class);
        for (BossBucketType type : BossBucketType.values()) {
            this.buckets.put(type, new BossBucket(type));
        }
    }

    public static BossRegistry gI() {
        BossRegistry current = instance;
        if (current == null) {
            synchronized (BossRegistry.class) {
                current = instance;
                if (current == null) {
                    current = new BossRegistry();
                    instance = current;
                }
            }
        }
        return current;
    }

    public BossBucket bucket(BossBucketType type) {
        return this.buckets.get(type != null ? type : BossBucketType.WORLD);
    }

    public void startAllLoops() {
        for (BossBucketType type : BossBucketType.values()) {
            GameScheduler.runVirtual(type.getThreadName(), this.buckets.get(type));
        }
    }

    public void register(BossBucketType type, Boss boss) {
        if (boss == null) {
            return;
        }
        BossBucket target = bucket(type);
        boss.setOwnerBucket(target);
        target.addBoss(boss);
    }

    public int countActiveInstances(int bossId) {
        int count = 0;
        for (BossBucketType type : BossBucketType.values()) {
            if (!type.isAutoSpawnTracked()) {
                continue;
            }
            for (Boss boss : this.buckets.get(type).getBosses()) {
                if (boss != null && (int) boss.id == bossId) {
                    count++;
                }
            }
        }
        return count;
    }

    public void removeRestingBossesById(int bossId) {
        removeExcessRestingBossesById(bossId, Integer.MAX_VALUE);
    }

    public int removeExcessRestingBossesById(int bossId, int maxToRemove) {
        if (maxToRemove <= 0) {
            return 0;
        }
        int removed = 0;
        for (BossBucketType type : BossBucketType.values()) {
            if (!type.isAutoSpawnTracked()) {
                continue;
            }
            BossBucket bucket = this.buckets.get(type);
            for (Boss boss : bucket.getBosses()) {
                if (removed >= maxToRemove) {
                    return removed;
                }
                if (boss != null && (int) boss.id == bossId && boss.bossStatus == BossStatus.REST) {
                    boss.despawnAndDetachPermanently();
                    bucket.removeBoss(boss);
                    removed++;
                }
            }
        }
        return removed;
    }

    public List<Boss> findAllById(int bossId) {
        List<Boss> matched = new ArrayList<>();
        for (BossBucket bucket : this.buckets.values()) {
            for (Boss boss : bucket.getBosses()) {
                if (boss != null && (int) boss.id == bossId) {
                    matched.add(boss);
                }
            }
        }
        return matched;
    }

    public boolean checkBosses(Zone zone, int bossId) {
        if (zone == null) {
            return false;
        }
        for (BossBucket bucket : this.buckets.values()) {
            if (bucket.checkBosses(zone, bossId)) {
                return true;
            }
        }
        return false;
    }

    public void clearAll() {
        for (BossBucket bucket : this.buckets.values()) {
            bucket.clear();
        }
    }
}
