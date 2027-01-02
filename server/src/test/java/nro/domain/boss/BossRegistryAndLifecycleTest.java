package nro.domain.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import nro.app.Maintenance;
import nro.app.Manager;
import nro.app.ServerManager;
import nro.consts.ConstPlayer;
import nro.db.repository.common.BossRepository;
import nro.db.repository.common.BossRepository.BossTemplateMeta;
import nro.domain.boss.manager.BossBucket;
import nro.domain.boss.manager.BossBucketType;
import nro.domain.boss.manager.BossRegistry;
import nro.domain.boss.manager.BossSyncService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class BossRegistryAndLifecycleTest {

    private final boolean prevServerRunning = ServerManager.isRunning;
    private final boolean prevMaintenanceRunning = Maintenance.isRunning;

    @AfterEach
    void tearDown() {
        ServerManager.isRunning = prevServerRunning;
        Maintenance.isRunning = prevMaintenanceRunning;
        BossRegistry.gI().clearAll();
        BossRepository.replaceCachesAtomic(Map.of(), Map.of(), Map.of());
        Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>();
    }

    private static BossData sampleData(String name) {
        return BossData.builder()
                .name(name)
                .gender(ConstPlayer.XAYDA)
                .outfit(new short[]{100, 101, 102, -1, -1, -1})
                .dame(1000L)
                .hp(new long[]{100_000L})
                .mapJoin(new int[]{6})
                .skillTemp(new int[][]{{0, 1}})
                .secondsRest(60)
                .typeAppear(AppearType.DEFAULT_APPEAR)
                .build();
    }

    @Test
    void bucketTypesConfigureSlowAndFastTickIntervalsAndAutoSpawnTracking() {
        Set<BossBucketType> slowBuckets = EnumSet.of(
                BossBucketType.WORLD,
                BossBucketType.BROLY,
                BossBucketType.FINAL_BOSS,
                BossBucketType.YARDART,
                BossBucketType.CHRISTMAS,
                BossBucketType.HALLOWEEN,
                BossBucketType.HUNG_VUONG,
                BossBucketType.LUNAR_NEW_YEAR,
                BossBucketType.TRUNG_THU
        );
        Set<BossBucketType> fastBuckets = EnumSet.of(
                BossBucketType.OTHER,
                BossBucketType.RED_RIBBON_HQ,
                BossBucketType.TREASURE_UNDER_SEA,
                BossBucketType.SNAKE_WAY,
                BossBucketType.GAS_DESTROY,
                BossBucketType.SKILL_SUMMONED
        );

        assertEquals(BossBucketType.values().length, slowBuckets.size() + fastBuckets.size());

        for (BossBucketType type : slowBuckets) {
            assertEquals(1500L, type.getTickIntervalMs(), "Slow bucket must tick at 1500ms: " + type);
            assertEquals(50L, type.getMinSleepMs(), "Slow bucket minSleep must be 50ms: " + type);
        }
        for (BossBucketType type : fastBuckets) {
            assertEquals(150L, type.getTickIntervalMs(), "Fast bucket must tick at 150ms: " + type);
            assertEquals(10L, type.getMinSleepMs(), "Fast bucket minSleep must be 10ms: " + type);
        }

        assertTrue(BossBucketType.WORLD.isAutoSpawnTracked());
        assertTrue(BossBucketType.BROLY.isAutoSpawnTracked());
        for (BossBucketType type : BossBucketType.values()) {
            if (type != BossBucketType.WORLD && type != BossBucketType.BROLY) {
                assertFalse(type.isAutoSpawnTracked(), "Only WORLD and BROLY are auto-spawn tracked: " + type);
            }
        }
    }

    @Test
    void bucketTickIsolatesFaultyBossAndContinuesUpdatingRemainingBosses() throws Exception {
        BossBucket bucket = new BossBucket(BossBucketType.OTHER);
        AtomicInteger healthyUpdates = new AtomicInteger(0);

        Boss faultyBoss = new Boss(BossType.DHVT, -60001, sampleData("FaultyBoss")) {
            @Override
            public void update() {
                throw new RuntimeException("Simulated boss AI failure");
            }
        };
        Boss healthyBoss = new Boss(BossType.DHVT, -60002, sampleData("HealthyBoss")) {
            @Override
            public void update() {
                healthyUpdates.incrementAndGet();
            }
        };

        // Detach from global registry so we test isolated bucket directly
        faultyBoss.detachFromBucket();
        healthyBoss.detachFromBucket();

        bucket.addBoss(faultyBoss);
        bucket.addBoss(healthyBoss);

        bucket.tickOnce();

        assertEquals(1, healthyUpdates.get(), "Healthy boss must still update when preceding boss throws");
        assertFalse(bucket.getBosses().contains(faultyBoss), "Faulty boss must be removed from bucket after throwing");
        assertTrue(bucket.getBosses().contains(healthyBoss), "Healthy boss must remain in bucket");
    }

    @Test
    void registerAndDetachFromBucketTrackOwnerBucketCleanly() throws Exception {
        Boss dungeonBoss = new Boss(BossType.DOANH_TRAI, -60010, sampleData("RedRibbonBoss")) {
            @Override
            public void update() {
                // no-op for lifecycle test
            }
        };

        BossBucket redRibbonBucket = BossRegistry.gI().bucket(BossBucketType.RED_RIBBON_HQ);
        assertSame(redRibbonBucket, dungeonBoss.getOwnerBucket(), "Constructor must register boss into RED_RIBBON_HQ bucket");
        assertTrue(redRibbonBucket.getBosses().contains(dungeonBoss));

        dungeonBoss.detachFromBucket();
        assertNull(dungeonBoss.getOwnerBucket(), "detachFromBucket must clear ownerBucket reference");
        assertFalse(redRibbonBucket.getBosses().contains(dungeonBoss), "detachFromBucket must remove boss from owning bucket");

        // Idempotent second call must not throw
        dungeonBoss.detachFromBucket();
        assertNull(dungeonBoss.getOwnerBucket());
    }

    @Test
    void syncWorldBossesWithDbTracksWorldAndBrolyBucketsWithoutHardcode() {
        int worldId = -60101;
        int brolyId = -60102;

        Map<Integer, List<BossData>> dataMap = new HashMap<>();
        Map<Integer, BossTemplateMeta> metaMap = new HashMap<>();

        dataMap.put(worldId, List.of(sampleData("SyncWorldBoss")));
        metaMap.put(worldId, new BossTemplateMeta(worldId, "SYNC_W", (byte) 0, 0, 0, 0, 0, (byte) 2, 2, "WORLD", true, AppearType.DEFAULT_APPEAR));

        dataMap.put(brolyId, List.of(sampleData("SyncBrolyBoss")));
        metaMap.put(brolyId, new BossTemplateMeta(brolyId, "SYNC_B", (byte) 0, 0, 0, 0, 0, (byte) 2, 2, "BROLY", true, AppearType.DEFAULT_APPEAR));

        BossRepository.replaceCachesAtomic(dataMap, metaMap, Map.of());
        Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>(dataMap);

        BossSyncService.gI().syncWorldBossesWithDb();

        assertEquals(2, BossRegistry.gI().countActiveInstances(worldId));
        assertEquals(2, BossRegistry.gI().countActiveInstances(brolyId));
        assertEquals(2, BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses().size());
        assertEquals(2, BossRegistry.gI().bucket(BossBucketType.BROLY).getBosses().size());

        // Calling sync again must be idempotent (no duplicate spawns)
        BossSyncService.gI().syncWorldBossesWithDb();
        assertEquals(2, BossRegistry.gI().countActiveInstances(worldId));
        assertEquals(2, BossRegistry.gI().countActiveInstances(brolyId));

        // Disable both in DB -> resting bosses in BOTH WORLD and BROLY buckets are removed
        Map<Integer, BossTemplateMeta> disabledMeta = new HashMap<>();
        disabledMeta.put(worldId, new BossTemplateMeta(worldId, "SYNC_W", (byte) 0, 0, 0, 0, 0, (byte) 2, 2, "WORLD", false, AppearType.DEFAULT_APPEAR));
        disabledMeta.put(brolyId, new BossTemplateMeta(brolyId, "SYNC_B", (byte) 0, 0, 0, 0, 0, (byte) 2, 2, "BROLY", false, AppearType.DEFAULT_APPEAR));
        BossRepository.replaceCachesAtomic(dataMap, disabledMeta, Map.of());

        BossSyncService.gI().syncWorldBossesWithDb();

        assertEquals(0, BossRegistry.gI().countActiveInstances(worldId), "Disabled WORLD resting bosses must be removed");
        assertEquals(0, BossRegistry.gI().countActiveInstances(brolyId), "Disabled BROLY resting bosses must be removed");
        assertTrue(BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses().isEmpty());
        assertTrue(BossRegistry.gI().bucket(BossBucketType.BROLY).getBosses().isEmpty());
    }

    @Test
    void bucketRunExitsImmediatelyWhenServerStoppedOrInMaintenance() throws Exception {
        BossBucket bucket = new BossBucket(BossBucketType.WORLD);
        AtomicInteger updateCalls = new AtomicInteger(0);
        Boss spyBoss = new Boss(BossType.WORLD, -60201, sampleData("SpyBoss")) {
            @Override
            public void update() {
                updateCalls.incrementAndGet();
            }
        };
        spyBoss.detachFromBucket();
        bucket.addBoss(spyBoss);

        // Case 1: ServerManager.isRunning == false
        ServerManager.isRunning = false;
        Maintenance.isRunning = false;
        bucket.run();
        assertEquals(0, updateCalls.get(), "Loop must not tick when ServerManager.isRunning is false");

        // Case 2: Maintenance.isRunning == true
        ServerManager.isRunning = true;
        Maintenance.isRunning = true;
        bucket.run();
        assertEquals(0, updateCalls.get(), "Loop must not tick when Maintenance.isRunning is true");
    }
}
