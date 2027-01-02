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
import nro.domain.boss.GenericDbBoss;
import nro.domain.boss.manager.BossBucketType;
import nro.domain.boss.manager.BossRegistry;
import nro.domain.boss.mini.TaoPaiPai;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SoloDungeonLifecycleTest {

    @AfterEach
    void tearDown() {
        BossRegistry.gI().clearAll();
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
                (byte) 2, 0.10, 0, 0, 0, (byte) 2, 1, group, active, AppearType.DEFAULT_APPEAR
        );
        BossRepository.replaceCachesAtomic(
                java.util.Map.of(BossID.TAU_PAY_PAY_DONG_NAM_KARIN, List.of(data)),
                java.util.Map.of(BossID.TAU_PAY_PAY_DONG_NAM_KARIN, meta),
                java.util.Map.of()
        );
        Manager.BOSS_TEMPLATES.put(BossID.TAU_PAY_PAY_DONG_NAM_KARIN, List.of(data));
    }

    @Test
    void soloDungeonTrainingMapsHaveZeroStaticZones() {
        int[] soloIds = {169, 170, 171};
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
    void leavingSoloDungeonRemovesBossesFromBossManagerAndReleasesZone() throws Exception {
        Map map169 = createSoloMap(169);
        Manager.rebuildMapIndex();

        Player player = new Player();
        player.id = 5555L;
        Zone zone = MapService.gI().getMapCanJoin(player, 169, 0);
        assertNotNull(zone);
        assertSame(zone, map169.getDynamicZone(player.id));

        zone.addPlayer(player);
        BossData dummyData = BossData.builder()
                .name("SoloDummy")
                .gender(ConstPlayer.TRAI_DAT)
                .outfit(new short[]{100, 101, 102, -1, -1, -1})
                .dame(100L)
                .hp(new long[]{10_000L})
                .mapJoin(new int[]{169})
                .secondsRest(60)
                .typeAppear(AppearType.DEFAULT_APPEAR)
                .build();
        Boss dummyBoss = new GenericDbBoss(-9971, new BossData[]{dummyData});
        zone.addPlayer(dummyBoss);
        assertTrue(BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses().contains(dummyBoss));

        // Player leaves -> boss cleaned from BossRegistry & dynamic zone released
        zone.removePlayer(player);
        assertNull(map169.getDynamicZone(player.id), "Dynamic zone must be released after last real player leaves");
        assertTrue(zone.isDisposed(), "Zone must be marked disposed");
        assertFalse(BossRegistry.gI().bucket(BossBucketType.WORLD).getBosses().contains(dummyBoss),
                "Boss in released SOLO_DUNGEON zone must be detached from its bucket");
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

    @Test
    void map111PowerLimitBlocksAt150MillionAndAllowsBelowAndPets() {
        Player under = new Player();
        under.nPoint.power = 149_999_999L;
        assertFalse(ChangeMapService.isBlockedByMap111PowerLimit(under, 111),
                "Player with power 149,999,999 must be allowed into map 111");

        Player atLimit = new Player();
        atLimit.nPoint.power = 150_000_000L;
        assertTrue(ChangeMapService.isBlockedByMap111PowerLimit(atLimit, 111),
                "Player with power 150,000,000 must be blocked from map 111");
        assertFalse(ChangeMapService.isBlockedByMap111PowerLimit(atLimit, 47),
                "Power limit must only apply to map 111");

        Pet strongPet = new Pet(under);
        strongPet.isPet = true;
        strongPet.nPoint.power = 200_000_000L;
        assertFalse(ChangeMapService.isBlockedByMap111PowerLimit(strongPet, 111),
                "Pet must not be blocked by map 111 player power limit");
    }

    @Test
    void taoPaiPaiInjuredGrantsTnsmFromRawDamageAndSkipsWhenDeadOrMissed() throws Exception {
        registerTaoPaiPaiInDb(true, "MINI");
        TaoPaiPai boss = new TaoPaiPai();
        boss.currentLevel = 0;
        boss.initBase();
        boss.nPoint.hpMax = 10_000L;
        boss.nPoint.hp = 10_000L;
        boss.nPoint.tlNeDon = 0;

        Player attacker = new Player();
        attacker.nPoint.power = 2_000L;
        attacker.nPoint.tiemNang = 2_000L;
        attacker.nPoint.limitPower = 0;

        long rawDamage = 5_000L;
        long actualDamage = boss.injured(attacker, rawDamage, true, false);
        assertEquals(10L, actualDamage, "Fixed 0.10% of 10,000 HP must be 10 damage");
        assertTrue(attacker.nPoint.tiemNang > 2_000L + 1_000L,
                "TNSM must be computed from rawDamage (5,000), not capped actualDamage (10)");
        assertTrue(attacker.nPoint.power > 2_000L + 1_000L,
                "Power must increase alongside TNSM");

        // Dead boss -> actualDamage == 0 -> no TNSM granted
        long tiemNangBeforeDeadHit = attacker.nPoint.tiemNang;
        boss.nPoint.hp = 0L;
        long deadHit = boss.injured(attacker, rawDamage, true, false);
        assertEquals(0L, deadHit);
        assertEquals(tiemNangBeforeDeadHit, attacker.nPoint.tiemNang,
                "Hitting a dead boss must not grant TNSM");
    }
}
