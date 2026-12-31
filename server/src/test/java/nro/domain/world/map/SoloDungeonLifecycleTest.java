package nro.domain.world.map;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import nro.app.Manager;
import nro.consts.ConstMap;
import nro.consts.ConstPlayer;
import nro.consts.MapType;
import nro.db.repository.common.BossRepository;
import nro.domain.boss.AppearType;
import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import nro.domain.boss.BossID;
import nro.domain.boss.manager.BossManager;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SoloDungeonLifecycleTest {

    @AfterEach
    void tearDown() {
        BossManager.gI().getBosses().clear();
        BossRepository.replaceCachesAtomic(java.util.Map.of(), java.util.Map.of(), java.util.Map.of());
        Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>();
        Manager.MAPS.clear();
        Manager.rebuildMapIndex();
    }

    private static Map createSoloMap(int mapId) {
        Map map = new Map(
                mapId, "SoloMap-" + mapId, (byte) 0, (byte) 1, (byte) 1, (byte) 1,
                ConstMap.MAP_SOLO_DUNGEON, new int[][]{{0, 0}, {0, 0}}, new int[]{}, 2, 15, new ArrayList<>()
        );
        Manager.MAPS.add(map);
        return map;
    }

    private static void registerTaoPaiPaiInDb(boolean active, String group) {
        BossData data = BossData.builder()
                .name("Tàu Pảy Pảy")
                .gender(ConstPlayer.TRAI_DAT)
                .outfit(new short[]{338, 339, 340, -1, -1, -1})
                .dame(100L)
                .hp(new long[]{10_000L})
                .mapJoin(new int[]{111})
                .secondsRest(60)
                .typeAppear(AppearType.DEFAULT_APPEAR)
                .build();
        BossRepository.BossTemplateMeta meta = new BossRepository.BossTemplateMeta(
                BossID.TAU_PAY_PAY_DONG_NAM_KARIN,
                "TAU_PAY_PAY_DONG_NAM_KARIN",
                (byte) 1, 1.0, 0, 0, 0, (byte) 2, 1, group, active, AppearType.DEFAULT_APPEAR
        );
        BossRepository.replaceCachesAtomic(
                java.util.Map.of(BossID.TAU_PAY_PAY_DONG_NAM_KARIN, List.of(data)),
                java.util.Map.of(BossID.TAU_PAY_PAY_DONG_NAM_KARIN, meta),
                java.util.Map.of()
        );
        Manager.BOSS_TEMPLATES.put(BossID.TAU_PAY_PAY_DONG_NAM_KARIN, List.of(data));
    }

    @Test
    void soloDungeonMapsHaveZeroStaticZones() {
        int[] soloIds = {111, 169, 170, 171};
        for (int id : soloIds) {
            Map m = createSoloMap(id);
            assertEquals(MapType.SOLO_DUNGEON, m.mapType);
            assertTrue(m.zones.isEmpty(), "SOLO_DUNGEON map " + id + " must start with 0 static zones");
        }
    }

    @Test
    void getMapCanJoinSharesZoneBetweenPlayerAndPetAndIsolatesDifferentPlayers() {
        createSoloMap(169);
        Manager.rebuildMapIndex();

        Player p1 = new Player();
        p1.id = 1001L;
        Pet pet1 = new Pet(p1);
        pet1.id = -1001L;
        pet1.isPet = true;

        Player p2 = new Player();
        p2.id = 2002L;

        Zone z1 = MapService.gI().getMapCanJoin(p1, 169, 0);
        Zone zPet1 = MapService.gI().getMapCanJoin(pet1, 169, 0);
        Zone z2 = MapService.gI().getMapCanJoin(p2, 169, 0);

        assertNotNull(z1);
        assertSame(z1, zPet1, "Pet must join the exact same SOLO_DUNGEON zone as its master");
        assertNotNull(z2);
        assertNotSame(z1, z2, "Two different players must get isolated SOLO_DUNGEON zones");
    }

    @Test
    void leavingSoloDungeonRemovesBossesFromBossManagerAndReleasesZone() {
        Map map111 = createSoloMap(111);
        Manager.rebuildMapIndex();
        registerTaoPaiPaiInDb(true, "MINI");

        // Auto-spawn guard must reject boss pointing only to SOLO_DUNGEON map 111
        BossRepository.BossTemplateMeta meta = BossRepository.getBossMeta(BossID.TAU_PAY_PAY_DONG_NAM_KARIN);
        assertFalse(BossManager.isAutoSpawnEligible(meta),
                "Boss whose map_join_json only contains SOLO_DUNGEON must not auto-spawn in BossManager.loadBoss()");

        Player player = new Player();
        player.id = 5555L;
        Zone zone = MapService.gI().getMapCanJoin(player, 111, 0);
        assertNotNull(zone);
        assertSame(zone, map111.getDynamicZone(player.id));

        // Player enters map 111 -> TaoPaiPai (#-1) auto-spawns in this solo zone
        zone.addPlayer(player);
        boolean hasTaoPaiPaiInZone = zone.getBosses().stream()
                .anyMatch(b -> b != null && (int) b.id == BossID.TAU_PAY_PAY_DONG_NAM_KARIN);
        boolean hasTaoPaiPaiInManager = BossManager.gI().getBosses().stream()
                .anyMatch(b -> b != null && (int) b.id == BossID.TAU_PAY_PAY_DONG_NAM_KARIN);
        assertTrue(hasTaoPaiPaiInZone, "TaoPaiPai must auto-spawn when player joins map 111");
        assertTrue(hasTaoPaiPaiInManager, "Spawned TaoPaiPai must be registered in BossManager");

        // Player leaves -> boss cleaned from BossManager & dynamic zone released
        zone.removePlayer(player);
        assertNull(map111.getDynamicZone(player.id), "Dynamic zone must be released after last real player leaves");
        assertTrue(zone.isDisposed(), "Zone must be marked disposed");
        boolean stillInManager = BossManager.gI().getBosses().stream()
                .anyMatch(b -> b != null && (int) b.id == BossID.TAU_PAY_PAY_DONG_NAM_KARIN);
        assertFalse(stillInManager, "Boss in released SOLO_DUNGEON zone must be removed from BossManager");
    }

    @Test
    void evictIdleSoloZonesCleansUpAbandonedEmptyZone() {
        Map map169 = createSoloMap(169);
        Manager.rebuildMapIndex();

        Zone orphan = map169.getOrCreateDynamicZone(9999L);
        assertNotNull(orphan);
        orphan.setLastEmptyAtMs(1_000L);

        assertEquals(0, map169.evictIdleSoloZones(30_000L, 60_000L));
        assertNotNull(map169.getDynamicZone(9999L));

        assertEquals(1, map169.evictIdleSoloZones(65_000L, 60_000L));
        assertNull(map169.getDynamicZone(9999L));
        assertTrue(orphan.isDisposed());
    }
}
