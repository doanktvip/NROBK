package nro.domain.world.map;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import nro.app.Manager;
import nro.consts.ConstMap;
import nro.consts.MapType;
import nro.domain.player.Player;
import nro.domain.world.mob.Mob;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MapTypeAndZoneAllocationTest {

    @AfterEach
    void tearDown() {
        Manager.MAPS.clear();
        Manager.rebuildMapIndex();
    }

    private static Map createTestMap(int mapId, byte type, int zones) {
        int[][] tileMap = new int[][]{{0, 0}, {0, 0}};
        int[] tileTop = new int[]{};
        return new Map(
                mapId,
                "TestMap-" + mapId,
                (byte) 0,
                (byte) 1,
                (byte) 1,
                (byte) 1,
                type,
                tileMap,
                tileTop,
                zones,
                15,
                new ArrayList<>()
        );
    }

    private static Mob createProtoMob(int id, int tempId) {
        Mob mob = new Mob();
        mob.id = id;
        mob.tempId = tempId;
        mob.point.setHpFull(1000L);
        mob.point.sethp(1000L);
        return mob;
    }

    @Test
    void mapTypePoliciesAndFallbackAreExact() {
        assertTrue(MapType.NORMAL.canChangeZone);
        assertTrue(MapType.NORMAL.canTeleportToPlayer);
        assertTrue(MapType.NORMAL.visibleToOthers);
        assertFalse(MapType.NORMAL.dynamicZone);

        assertFalse(MapType.OFFLINE.canChangeZone);
        assertFalse(MapType.OFFLINE.canTeleportToPlayer);
        assertFalse(MapType.OFFLINE.visibleToOthers);
        assertTrue(MapType.OFFLINE.singleSharedZone);
        assertFalse(MapType.OFFLINE.dynamicZone);

        assertTrue(MapType.CLAN.requiresClan);
        assertTrue(MapType.CLAN.dynamicZone);
        assertFalse(MapType.CLAN.isDungeon);

        assertFalse(MapType.EVENT.canChangeZone);
        assertFalse(MapType.EVENT.canTeleportToPlayer);
        assertFalse(MapType.EVENT.dynamicZone);

        assertTrue(MapType.CLAN_DUNGEON.isDungeon);
        assertTrue(MapType.CLAN_DUNGEON.requiresClan);
        assertTrue(MapType.CLAN_DUNGEON.dynamicZone);

        assertTrue(MapType.SOLO_DUNGEON.isDungeon);
        assertFalse(MapType.SOLO_DUNGEON.requiresClan);
        assertTrue(MapType.SOLO_DUNGEON.dynamicZone);

        assertEquals(MapType.NORMAL, MapType.fromCode((byte) -1));
        assertEquals(MapType.NORMAL, MapType.fromCode((byte) 99));
    }

    @Test
    void mapServiceO1LookupAndGetAllMapsWorkCorrectly() {
        Map normal = createTestMap(0, ConstMap.MAP_NORMAL, 3);
        Map offline = createTestMap(21, ConstMap.MAP_OFFLINE, 5);
        Map dungeon = createTestMap(135, ConstMap.MAP_CLAN_DUNGEON, 10);
        Map highId = createTestMap(9999, ConstMap.MAP_SOLO_DUNGEON, 4);

        Manager.MAPS.add(normal);
        Manager.MAPS.add(offline);
        Manager.MAPS.add(dungeon);
        Manager.MAPS.add(highId);
        Manager.rebuildMapIndex();

        assertSame(normal, MapService.gI().getMapById(0));
        assertSame(offline, MapService.gI().getMapById(21));
        assertSame(dungeon, MapService.gI().getMapById(135));
        assertSame(highId, MapService.gI().getMapById(9999));
        assertNull(MapService.gI().getMapById(1234));

        assertEquals(1, offline.zones.size(), "OFFLINE map must always force exactly 1 static zone");
        assertEquals(3, normal.zones.size(), "NORMAL map must allocate static zones from DB count");
        assertTrue(dungeon.zones.isEmpty(), "CLAN_DUNGEON map must not pre-allocate static zones");
        assertTrue(highId.zones.isEmpty(), "SOLO_DUNGEON map must not pre-allocate static zones");

        assertTrue(MapService.gI().isMapOffline(21));
        assertFalse(MapService.gI().isMapOffline(0));
        assertTrue(MapService.gI().isMapPhoBan(135));
        assertTrue(MapService.gI().isMapPhoBan(9999));
        assertFalse(MapService.gI().isMapPhoBan(0));
        assertEquals(4, MapService.gI().getAllMaps().size());
    }

    @Test
    void concurrentDynamicZoneCreationReturnsSingleZoneWithIndependentMobs() throws Exception {
        Map clanDungeon = createTestMap(135, ConstMap.MAP_CLAN_DUNGEON, 20);
        clanDungeon.initMob(List.of(createProtoMob(0, 1), createProtoMob(1, 2)));

        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        Set<Zone> observed = Collections.newSetFromMap(new ConcurrentHashMap<>());

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    Zone z = clanDungeon.getOrCreateDynamicZone(777L);
                    if (z != null) {
                        observed.add(z);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }

        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        assertTrue(done.await(5, TimeUnit.SECONDS));
        pool.shutdownNow();

        assertEquals(1, observed.size(), "All 16 threads must receive the exact same Zone instance for clan 777");
        Zone clan777Zone = observed.iterator().next();
        assertEquals(0, clan777Zone.zoneId, "Dynamic zone must always report zoneId = 0");
        assertEquals(2, clan777Zone.mobs.size(), "Dynamic zone must be populated with cloned mobs");
        assertEquals(1, clan777Zone.trapMaps.size(), "Map 135 dynamic zone must include its trap");

        Zone clan888Zone = clanDungeon.getOrCreateDynamicZone(888L);
        assertNotNull(clan888Zone);
        assertNotSame(clan777Zone, clan888Zone);
        assertEquals(0, clan888Zone.zoneId);
        assertEquals(2, clan888Zone.mobs.size());
        assertNotSame(clan777Zone.mobs.get(0), clan888Zone.mobs.get(0), "Mobs must never be shared across clans");
        assertSame(clan777Zone, clan777Zone.mobs.get(0).zone);
        assertSame(clan888Zone, clan888Zone.mobs.get(0).zone);
    }

    @Test
    void idleEvictionAppliesOnlyToEmptyClanZonesAndNeverToDungeons() {
        Map clanMap = createTestMap(153, ConstMap.MAP_CLAN, 50);
        Zone emptyClanZone = clanMap.getOrCreateDynamicZone(10L);
        Zone occupiedClanZone = clanMap.getOrCreateDynamicZone(20L);
        assertNotNull(emptyClanZone);
        assertNotNull(occupiedClanZone);

        Player p = new Player();
        p.id = 1001L;
        occupiedClanZone.addPlayer(p);

        long now = System.currentTimeMillis();
        emptyClanZone.setLastEmptyAtMs(now - 400_000L);

        int evicted = clanMap.evictIdleClanZones(now, 300_000L);
        assertEquals(1, evicted);
        assertNull(clanMap.getDynamicZone(10L), "Idle empty CLAN zone must be evicted");
        assertSame(occupiedClanZone, clanMap.getDynamicZone(20L), "Occupied CLAN zone must remain alive");

        // Verify CLAN_DUNGEON and SOLO_DUNGEON are never idle-evicted
        Map clanDungeon = createTestMap(53, ConstMap.MAP_CLAN_DUNGEON, 50);
        Zone dZone = clanDungeon.getOrCreateDynamicZone(10L);
        assertNotNull(dZone);
        dZone.setLastEmptyAtMs(now - 900_000L);
        assertEquals(0, clanDungeon.evictIdleClanZones(now, 300_000L));
        assertSame(dZone, clanDungeon.getDynamicZone(10L));

        Map soloDungeon = createTestMap(500, ConstMap.MAP_SOLO_DUNGEON, 50);
        Zone sZone = soloDungeon.getOrCreateDynamicZone(1001L);
        assertNotNull(sZone);
        sZone.setLastEmptyAtMs(now - 900_000L);
        assertEquals(0, soloDungeon.evictIdleClanZones(now, 300_000L));
        assertSame(sZone, soloDungeon.getDynamicZone(1001L));

        // Explicit release cleans up dynamicZones
        clanDungeon.releaseDynamicZone(10L);
        assertNull(clanDungeon.getDynamicZone(10L));
        assertEquals(0, clanDungeon.getDynamicZoneCount());

        soloDungeon.releaseDynamicZone(1001L);
        assertNull(soloDungeon.getDynamicZone(1001L));
        assertEquals(0, soloDungeon.getDynamicZoneCount());
    }
}
