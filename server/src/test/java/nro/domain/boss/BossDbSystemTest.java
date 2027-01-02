package nro.domain.boss;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import nro.app.Manager;
import nro.consts.ConstMap;
import nro.db.repository.common.BossRepository;
import nro.db.repository.common.BossRepository.BossTemplateMeta;
import nro.domain.boss.manager.BossBucketType;
import nro.domain.boss.manager.BossFactory;
import nro.domain.boss.manager.BossRegistry;
import nro.domain.boss.manager.BossSyncService;
import nro.domain.world.map.MapService;
import nro.domain.world.map.Zone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class BossDbSystemTest {

    @AfterEach
    void tearDown() {
        BossRegistry.gI().clearAll();
        BossRepository.replaceCachesAtomic(Map.of(), Map.of(), Map.of());
        Manager.BOSS_TEMPLATES = new java.util.concurrent.ConcurrentHashMap<>();
        Manager.MAPS.clear();
        Manager.rebuildMapIndex();
    }

    private static BossData sampleData(String name, int[] mapJoin, AppearType appearType) {
        return BossData.builder()
                .name(name)
                .gender((byte) 0)
                .outfit(new short[]{100, 101, 102, -1, -1, -1})
                .dame(1000L)
                .hp(new long[]{100_000L})
                .mapJoin(mapJoin)
                .skillTemp(new int[][]{{0, 1}})
                .secondsRest(60)
                .typeAppear(appearType)
                .build();
    }

    private static nro.domain.world.map.Map createMap(int id, byte type, int zones) {
        return new nro.domain.world.map.Map(
                id, "Map-" + id, (byte) 0, (byte) 1, (byte) 1, (byte) 1,
                type, new int[][]{{0, 0}, {0, 0}}, new int[]{}, zones, 15, new ArrayList<>()
        );
    }

    @Test
    void atomicCacheSwapNeverExposesEmptyCacheUnderConcurrentReads() throws Exception {
        int bossId = -50001;
        BossData d1 = sampleData("ReloadBoss-V1", new int[]{0}, AppearType.DEFAULT_APPEAR);
        BossTemplateMeta m1 = new BossTemplateMeta(bossId, "RELOAD_1", (byte) 0, 0, 10, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.DEFAULT_APPEAR);
        BossRepository.replaceCachesAtomic(Map.of(bossId, List.of(d1)), Map.of(bossId, m1), Map.of());

        AtomicBoolean sawEmpty = new AtomicBoolean(false);
        AtomicBoolean stop = new AtomicBoolean(false);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch started = new CountDownLatch(6);

        for (int i = 0; i < 6; i++) {
            pool.submit(() -> {
                started.countDown();
                while (!stop.get()) {
                    if (BossRepository.getBossMeta(bossId) == null || BossRepository.getBossData(bossId).isEmpty()) {
                        sawEmpty.set(true);
                    }
                }
            });
        }

        assertTrue(started.await(5, TimeUnit.SECONDS));
        for (int round = 0; round < 500; round++) {
            BossData dn = sampleData("ReloadBoss-V" + round, new int[]{0}, AppearType.DEFAULT_APPEAR);
            BossTemplateMeta mn = new BossTemplateMeta(bossId, "RELOAD_" + round, (byte) 0, 0, 10 + round, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.DEFAULT_APPEAR);
            BossRepository.replaceCachesAtomic(Map.of(bossId, List.of(dn)), Map.of(bossId, mn), Map.of());
        }
        stop.set(true);
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        assertFalse(sawEmpty.get(), "Readers must never observe an empty cache during atomic swap");
    }

    @Test
    void zoneSpawnModeRespectsBoundsAndRejectsOfflineAndDynamicMaps() {
        Manager.MAPS.add(createMap(1, ConstMap.MAP_NORMAL, 1));
        Manager.MAPS.add(createMap(2, ConstMap.MAP_NORMAL, 2));
        Manager.MAPS.add(createMap(10, ConstMap.MAP_NORMAL, 10));
        Manager.MAPS.add(createMap(21, ConstMap.MAP_OFFLINE, 1));
        Manager.MAPS.add(createMap(153, ConstMap.MAP_CLAN, 10));
        Manager.MAPS.add(createMap(53, ConstMap.MAP_CLAN_DUNGEON, 10));
        Manager.MAPS.add(createMap(500, ConstMap.MAP_SOLO_DUNGEON, 10));
        Manager.rebuildMapIndex();

        // Reject OFFLINE and all dynamic maps
        assertNull(MapService.gI().getZoneForBossSpawn(21, (byte) 2));
        assertNull(MapService.gI().getZoneForBossSpawn(153, (byte) 2));
        assertNull(MapService.gI().getZoneForBossSpawn(53, (byte) 2));
        assertNull(MapService.gI().getZoneForBossSpawn(500, (byte) 2));

        // Mode 0: zones 0..1 only
        for (int i = 0; i < 40; i++) {
            Zone z10 = MapService.gI().getZoneForBossSpawn(10, (byte) 0);
            assertNotNull(z10);
            assertTrue(z10.zoneId >= 0 && z10.zoneId <= 1);

            Zone z1 = MapService.gI().getZoneForBossSpawn(1, (byte) 0);
            assertNotNull(z1);
            assertEquals(0, z1.zoneId);
        }

        // Mode 1: zones 2..N-1 when size > 2; fallback 0..size-1 when size <= 2
        for (int i = 0; i < 40; i++) {
            Zone z10 = MapService.gI().getZoneForBossSpawn(10, (byte) 1);
            assertNotNull(z10);
            assertTrue(z10.zoneId >= 2 && z10.zoneId <= 9);

            Zone z2 = MapService.gI().getZoneForBossSpawn(2, (byte) 1);
            assertNotNull(z2);
            assertTrue(z2.zoneId >= 0 && z2.zoneId <= 1);
        }

        // Mode 2: all zones
        for (int i = 0; i < 40; i++) {
            Zone z10 = MapService.gI().getZoneForBossSpawn(10, (byte) 2);
            assertNotNull(z10);
            assertTrue(z10.zoneId >= 0 && z10.zoneId <= 9);
        }
    }

    @Test
    void loadBossFiltersGroupsSpawnsMaxAliveAndCreatesGenericDbBossForUnknownId() {
        int customWorldId = -50101;
        int customMiniId = -50102;
        int inactiveId = -50103;
        int companionId = -50104;
        int dungeonId = -50105;
        int eventId = -50106;

        Map<Integer, List<BossData>> dataMap = new HashMap<>();
        Map<Integer, BossTemplateMeta> metaMap = new HashMap<>();

        dataMap.put(customWorldId, List.of(sampleData("Custom World Boss", new int[]{0}, AppearType.DEFAULT_APPEAR)));
        metaMap.put(customWorldId, new BossTemplateMeta(customWorldId, "CUSTOM_W", (byte) 0, 0, 50, 0, 0, (byte) 2, 3, "WORLD", true, AppearType.DEFAULT_APPEAR));

        dataMap.put(customMiniId, List.of(sampleData("Custom Mini Boss", new int[]{0}, AppearType.DEFAULT_APPEAR)));
        metaMap.put(customMiniId, new BossTemplateMeta(customMiniId, "CUSTOM_M", (byte) 0, 0, 0, 0, 0, (byte) 2, 2, "MINI", true, AppearType.DEFAULT_APPEAR));

        metaMap.put(inactiveId, new BossTemplateMeta(inactiveId, "INACTIVE", (byte) 0, 0, 0, 0, 0, (byte) 2, 2, "WORLD", false, AppearType.DEFAULT_APPEAR));

        dataMap.put(companionId, List.of(sampleData("Companion", new int[]{0}, AppearType.APPEAR_WITH_ANOTHER)));
        metaMap.put(companionId, new BossTemplateMeta(companionId, "COMP", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.APPEAR_WITH_ANOTHER));

        dataMap.put(dungeonId, List.of(sampleData("Doanh Trai Boss", new int[]{55}, AppearType.DEFAULT_APPEAR)));
        metaMap.put(dungeonId, new BossTemplateMeta(dungeonId, "DT_BOSS", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "DOANH_TRAI", true, AppearType.DEFAULT_APPEAR));

        dataMap.put(eventId, List.of(sampleData("Event Boss", new int[]{0}, AppearType.DEFAULT_APPEAR)));
        metaMap.put(eventId, new BossTemplateMeta(eventId, "EV_BOSS", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "EVENT_TET", true, AppearType.DEFAULT_APPEAR));

        BossRepository.replaceCachesAtomic(dataMap, metaMap, Map.of());
        Manager.BOSS_TEMPLATES = new java.util.concurrent.ConcurrentHashMap<>(dataMap);

        BossSyncService.gI().loadBoss();

        List<Boss> worldBosses = BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses();
        long worldCount = worldBosses.stream().filter(b -> (int) b.id == customWorldId).count();
        long miniCount = worldBosses.stream().filter(b -> (int) b.id == customMiniId).count();
        assertEquals(3, worldCount, "WORLD boss with max_alive=3 must spawn 3 GenericDbBoss instances");
        assertEquals(2, miniCount, "MINI boss with max_alive=2 must spawn 2 GenericDbBoss instances");
        assertEquals(5, worldBosses.size(), "Inactive, companion, DOANH_TRAI, and EVENT_* must not auto-spawn");

        Boss firstWorld = worldBosses.stream().filter(b -> (int) b.id == customWorldId).findFirst().orElseThrow();
        assertInstanceOf(GenericDbBoss.class, firstWorld);
    }

    @Test
    void respawnRemovesBossWhenHotDisabledInDb() throws Exception {
        int bossId = -50201;
        BossData data = sampleData("HotDisableBoss", new int[]{0}, AppearType.DEFAULT_APPEAR);
        BossTemplateMeta activeMeta = new BossTemplateMeta(bossId, "HOT_DIS", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.DEFAULT_APPEAR);
        BossRepository.replaceCachesAtomic(Map.of(bossId, List.of(data)), Map.of(bossId, activeMeta), Map.of());
        Manager.BOSS_TEMPLATES = new java.util.concurrent.ConcurrentHashMap<>(Map.of(bossId, List.of(data)));

        Boss boss = BossFactory.gI().createBoss(bossId);
        assertNotNull(boss);
        assertTrue(BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses().contains(boss));

        // Hot-disable boss (is_active = 0)
        BossTemplateMeta disabledMeta = new BossTemplateMeta(bossId, "HOT_DIS", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", false, AppearType.DEFAULT_APPEAR);
        BossRepository.replaceCachesAtomic(Map.of(), Map.of(bossId, disabledMeta), Map.of());

        boss.respawn();
        assertEquals(BossStatus.LEAVE_MAP, boss.bossStatus);
        assertFalse(BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses().contains(boss),
                "Disabled boss must detach itself from its bucket on respawn");
    }
}
