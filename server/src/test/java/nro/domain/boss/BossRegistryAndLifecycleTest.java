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
import nro.domain.boss.manager.BossFactory;
import nro.domain.boss.manager.BossRegistry;
import nro.domain.boss.manager.BossSyncService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BossRegistryAndLifecycleTest {

    private final boolean prevServerRunning = ServerManager.isRunning;
    private final boolean prevMaintenanceRunning = Maintenance.isRunning;

    @BeforeEach
    void setUp() {
        BossRegistry.gI().clearAll();
    }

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
                BossBucketType.TRUNG_THU,
                BossBucketType.WOMENS_DAY,
                BossBucketType.NATIONAL_HOLIDAY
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

    @Test
    void forceRespawnBossRejectsInactiveDungeonAndCompanionBossesWithoutSideEffects() {
        int inactiveId = -60301;
        int dungeonId = -60302;
        int companionId = -60303;

        Map<Integer, List<BossData>> dataMap = new HashMap<>();
        Map<Integer, BossTemplateMeta> metaMap = new HashMap<>();

        dataMap.put(inactiveId, List.of(sampleData("InactiveBoss")));
        metaMap.put(inactiveId, new BossTemplateMeta(inactiveId, "INACTIVE_B", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", false, AppearType.DEFAULT_APPEAR));

        dataMap.put(dungeonId, List.of(sampleData("DoanhTraiBoss")));
        metaMap.put(dungeonId, new BossTemplateMeta(dungeonId, "DT_B", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "DOANH_TRAI", true, AppearType.DEFAULT_APPEAR));

        dataMap.put(companionId, List.of(sampleData("CompanionBoss")));
        metaMap.put(companionId, new BossTemplateMeta(companionId, "COMP_B", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.APPEAR_WITH_ANOTHER));

        BossRepository.replaceCachesAtomic(dataMap, metaMap, Map.of());
        Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>(dataMap);

        assertNull(BossSyncService.gI().forceRespawnBoss(inactiveId), "Inactive boss must be rejected");
        assertNull(BossSyncService.gI().forceRespawnBoss(dungeonId), "DOANH_TRAI boss must be rejected");
        assertNull(BossSyncService.gI().forceRespawnBoss(companionId), "Companion boss (APPEAR_WITH_ANOTHER) must be rejected");
        assertTrue(BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses().isEmpty());
        assertTrue(BossRegistry.gI().bucket(BossBucketType.RED_RIBBON_HQ).getBosses().isEmpty());
    }

    @Test
    void forceRespawnBossResetsExistingInstancesWithoutExceedingMaxAlive() {
        int brolyId = -60310;
        Map<Integer, List<BossData>> dataMap = Map.of(brolyId, List.of(sampleData("ForceBroly")));
        Map<Integer, BossTemplateMeta> metaMap = Map.of(
                brolyId,
                new BossTemplateMeta(brolyId, "FORCE_BROLY", (byte) 0, 0, 0, 0, 0, (byte) 2, 2, "BROLY", true, AppearType.DEFAULT_APPEAR)
        );
        BossRepository.replaceCachesAtomic(dataMap, metaMap, Map.of());
        Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>(dataMap);

        // Spawn 2 existing instances and simulate them being mid-fight / phase 1
        BossSyncService.gI().syncWorldBossesWithDb();
        List<Boss> existing = BossRegistry.gI().findAllById(brolyId);
        assertEquals(2, existing.size());
        for (Boss b : existing) {
            b.currentLevel = 1;
            b.changeStatus(BossStatus.ACTIVE);
        }

        BossSyncService.ForceRespawnResult res = BossSyncService.gI().forceRespawnBoss(brolyId);

        assertEquals(2, res.respawnedCount());
        assertEquals(0, res.spawnedCount());
        assertEquals(2, res.totalActive());
        assertEquals(2, BossRegistry.gI().countActiveInstances(brolyId), "Total instances must not exceed max_alive");
        for (Boss b : BossRegistry.gI().findAllById(brolyId)) {
            assertEquals(-1, b.currentLevel, "currentLevel must be reset to -1");
            assertEquals(BossStatus.RESPAWN, b.bossStatus, "status must be set to RESPAWN");
        }
    }

    @Test
    void forceRespawnBossSpawnsMissingInstancesUpToMaxAlive() {
        int worldId = -60320;
        Map<Integer, List<BossData>> dataMap = Map.of(worldId, List.of(sampleData("MissingWorldBoss")));
        Map<Integer, BossTemplateMeta> metaMap = Map.of(
                worldId,
                new BossTemplateMeta(worldId, "MISS_W", (byte) 0, 0, 0, 0, 0, (byte) 2, 3, "WORLD", true, AppearType.DEFAULT_APPEAR)
        );
        BossRepository.replaceCachesAtomic(dataMap, metaMap, Map.of());
        Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>(dataMap);

        // Spawn only 1 of 3 initially
        Boss first = BossFactory.gI().createBoss(worldId);
        first.currentLevel = 0;
        first.changeStatus(BossStatus.REST);

        BossSyncService.ForceRespawnResult res = BossSyncService.gI().forceRespawnBoss(worldId);

        assertEquals(1, res.respawnedCount());
        assertEquals(2, res.spawnedCount());
        assertEquals(3, res.totalActive());
        assertEquals(3, BossRegistry.gI().countActiveInstances(worldId));
        for (Boss b : BossRegistry.gI().findAllById(worldId)) {
            assertEquals(BossStatus.RESPAWN, b.bossStatus, "All respawned and newly spawned instances must enter RESPAWN");
        }
    }

    @Test
    void forceRespawnBossTrimsSurplusInstancesAndCompanionsWhenMaxAliveDecreased() {
        int suId = -60401;
        int maiId = -60402;
        int pilafId = -60403;

        BossData suData = sampleData("Su").toBuilder()
                .bossesAppearTogether(new int[]{maiId, pilafId})
                .build();
        BossData maiData = sampleData("Mai").toBuilder()
                .typeAppear(AppearType.APPEAR_WITH_ANOTHER)
                .build();
        BossData pilafData = sampleData("Pi-láp").toBuilder()
                .typeAppear(AppearType.APPEAR_WITH_ANOTHER)
                .build();

        Map<Integer, List<BossData>> dataMap = new HashMap<>();
        dataMap.put(suId, List.of(suData));
        dataMap.put(maiId, List.of(maiData));
        dataMap.put(pilafId, List.of(pilafData));

        Map<Integer, BossTemplateMeta> metaMapTwo = new HashMap<>();
        metaMapTwo.put(suId, new BossTemplateMeta(suId, "SU", (byte) 0, 0, 0, 0, 0, (byte) 2, 2, "WORLD", true, AppearType.DEFAULT_APPEAR));
        metaMapTwo.put(maiId, new BossTemplateMeta(maiId, "MAI", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.APPEAR_WITH_ANOTHER));
        metaMapTwo.put(pilafId, new BossTemplateMeta(pilafId, "PILAF", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.APPEAR_WITH_ANOTHER));

        BossRepository.replaceCachesAtomic(dataMap, metaMapTwo, Map.of());
        Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>(dataMap);

        BossSyncService.gI().syncWorldBossesWithDb();
        assertEquals(2, BossRegistry.gI().findAllById(suId).size());
        assertEquals(2, BossRegistry.gI().findAllById(maiId).size());
        assertEquals(2, BossRegistry.gI().findAllById(pilafId).size());

        // Decrease max_alive from 2 -> 1 and force respawn
        Map<Integer, BossTemplateMeta> metaMapOne = new HashMap<>(metaMapTwo);
        metaMapOne.put(suId, new BossTemplateMeta(suId, "SU", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.DEFAULT_APPEAR));
        BossRepository.replaceCachesAtomic(dataMap, metaMapOne, Map.of());

        BossSyncService.ForceRespawnResult result = BossSyncService.gI().forceRespawnBoss(suId);

        assertEquals(1, result.respawnedCount());
        assertEquals(0, result.spawnedCount());
        assertEquals(1, result.totalActive());
        assertEquals(1, BossRegistry.gI().findAllById(suId).size(), "Surplus Su instance must be removed");
        assertEquals(1, BossRegistry.gI().findAllById(maiId).size(), "Surplus Mai companion must be detached");
        assertEquals(1, BossRegistry.gI().findAllById(pilafId).size(), "Surplus Pilaf companion must be detached");
        assertEquals(BossStatus.RESPAWN, BossRegistry.gI().findAllById(suId).get(0).bossStatus);
    }

    @Test
    void syncWorldBossesWithDbTrimsExcessRestingInstancesWhenMaxAliveDecreased() {
        int bossId = -60410;
        Map<Integer, List<BossData>> dataMap = Map.of(bossId, List.of(sampleData("TrimSyncBoss")));
        Map<Integer, BossTemplateMeta> metaTwo = Map.of(
                bossId,
                new BossTemplateMeta(bossId, "TRIM_SYNC", (byte) 0, 0, 0, 0, 0, (byte) 2, 2, "WORLD", true, AppearType.DEFAULT_APPEAR)
        );
        BossRepository.replaceCachesAtomic(dataMap, metaTwo, Map.of());
        Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>(dataMap);

        BossSyncService.gI().syncWorldBossesWithDb();
        assertEquals(2, BossRegistry.gI().countActiveInstances(bossId));

        // Reduce max_alive from 2 -> 1 while both are REST
        Map<Integer, BossTemplateMeta> metaOne = Map.of(
                bossId,
                new BossTemplateMeta(bossId, "TRIM_SYNC", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.DEFAULT_APPEAR)
        );
        BossRepository.replaceCachesAtomic(dataMap, metaOne, Map.of());

        BossSyncService.gI().syncWorldBossesWithDb();

        assertEquals(1, BossRegistry.gI().countActiveInstances(bossId), "Excess REST instance must be trimmed to max_alive=1");
        assertEquals(1, BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses().size());
    }
}
