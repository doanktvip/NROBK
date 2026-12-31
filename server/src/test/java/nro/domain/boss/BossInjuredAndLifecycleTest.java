package nro.domain.boss;

import java.util.ArrayList;
import java.util.List;
import nro.consts.ConstMap;
import nro.consts.ConstPlayer;
import nro.db.repository.common.BossRepository;
import nro.domain.boss.manager.BossManager;
import nro.domain.boss.manager.BrolyManager;
import nro.domain.boss.world.Broly;
import nro.domain.player.Player;
import nro.domain.world.map.Map;
import nro.domain.world.map.Zone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossInjuredAndLifecycleTest {

    @AfterEach
    void tearDown() {
        BossManager.gI().getBosses().clear();
        BrolyManager.gI().getBosses().clear();
        BossRepository.replaceCachesAtomic(java.util.Map.of(), java.util.Map.of(), java.util.Map.of());
    }

    private static Boss createTestBoss(int id, long hpMax) throws Exception {
        BossData data = BossData.builder()
                .name("TestBoss")
                .gender(ConstPlayer.XAYDA)
                .outfit(new short[]{100, 101, 102, -1, -1, -1})
                .dame(1000L)
                .hp(new long[]{hpMax})
                .mapJoin(new int[]{6})
                .secondsRest(60)
                .typeAppear(AppearType.DEFAULT_APPEAR)
                .build();
        Boss boss = new GenericDbBoss(id, new BossData[]{data});
        boss.nPoint.hpMax = hpMax;
        boss.nPoint.hp = hpMax;
        boss.nPoint.tlNeDon = 0;
        return boss;
    }

    private static Zone createZone(int mapId, byte mapType) {
        Map map = new Map(
                mapId, "Map-" + mapId, (byte) 0, (byte) 1, (byte) 1, (byte) 1,
                mapType, new int[][]{{0, 0}, {0, 0}}, new int[]{}, 1, 15, new ArrayList<>()
        );
        return map.mapType.dynamicZone ? map.getOrCreateDynamicZone(1L) : map.zones.get(0);
    }

    @Test
    void bossInjuredReturnsFullLongWithoutIntOverflow() throws Exception {
        Boss boss = createTestBoss(-9981, 5_000_000_000L);
        long hugeDamage = 3_000_000_000L; // > Integer.MAX_VALUE

        long dealt = boss.injured(null, hugeDamage, true, false);

        assertEquals(hugeDamage, dealt, "injured() must return full long without int overflow");
        assertEquals(2_000_000_000L, boss.nPoint.hp);
    }

    @Test
    void shouldNotifyGlobalKillExcludesDungeonAndSpecialMaps() {
        Player killer = new Player();
        killer.name = "Tester";

        assertFalse(Boss.shouldNotifyGlobalKill(null, createZone(6, ConstMap.MAP_NORMAL)));
        assertFalse(Boss.shouldNotifyGlobalKill(killer, null));
        assertFalse(Boss.shouldNotifyGlobalKill(killer, createZone(140, ConstMap.MAP_NORMAL)));
        assertFalse(Boss.shouldNotifyGlobalKill(killer, createZone(114, ConstMap.MAP_EVENT)));   // Mabu 12h
        assertFalse(Boss.shouldNotifyGlobalKill(killer, createZone(127, ConstMap.MAP_EVENT)));   // Mabu 2h
        assertFalse(Boss.shouldNotifyGlobalKill(killer, createZone(53, ConstMap.MAP_CLAN_DUNGEON))); // Doanh Trai
        assertFalse(Boss.shouldNotifyGlobalKill(killer, createZone(135, ConstMap.MAP_CLAN_DUNGEON))); // BDKB

        assertTrue(Boss.shouldNotifyGlobalKill(killer, createZone(6, ConstMap.MAP_NORMAL)));
    }

    @Test
    void setBomReturnsImmediatelyWithoutBusyWait() throws Exception {
        Boss boss = createTestBoss(-9982, 100_000L);
        boss.zone = createZone(6, ConstMap.MAP_NORMAL);

        long startMs = System.currentTimeMillis();
        boss.setBom(null);
        long elapsedMs = System.currentTimeMillis() - startMs;

        assertTrue(boss.prepareBom, "prepareBom must be set immediately");
        assertEquals(1L, boss.nPoint.hp, "HP must drop to 1 while charging self-destruct");
        assertTrue(elapsedMs < 200L, "setBom() must be non-blocking (< 200ms), took " + elapsedMs + "ms");
        // Detach zone so scheduled detonation exits cleanly without touching uninitialized static services in unit tests
        boss.zone = null;
    }

    @Test
    void canSendNotifyRespectsBossGroupAndSuperBrolyException() throws Exception {
        Zone normalZone = createZone(6, ConstMap.MAP_NORMAL);

        BossRepository.BossTemplateMeta mainTaskMeta = new BossRepository.BossTemplateMeta(
                -5, "KUKU", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "MAIN_TASK", true, AppearType.DEFAULT_APPEAR);
        BossRepository.BossTemplateMeta worldMeta = new BossRepository.BossTemplateMeta(
                -30, "COOLER", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.DEFAULT_APPEAR);
        BossRepository.BossTemplateMeta brolyMeta = new BossRepository.BossTemplateMeta(
                BossID.BROLY, "BROLY", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "BROLY", true, AppearType.DEFAULT_APPEAR);
        BossRepository.BossTemplateMeta superBrolyMeta = new BossRepository.BossTemplateMeta(
                BossID.SUPER_BROLY, "SUPER_BROLY", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "BROLY", true, AppearType.DEFAULT_APPEAR);
        BossRepository.BossTemplateMeta miniMeta = new BossRepository.BossTemplateMeta(
                -72, "AN_TROM", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "MINI", true, AppearType.DEFAULT_APPEAR);
        BossRepository.BossTemplateMeta eventMeta = new BossRepository.BossTemplateMeta(
                -133, "GOLDEN_FRIEZA", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "EVENT", true, AppearType.DEFAULT_APPEAR);

        BossRepository.replaceCachesAtomic(
                java.util.Map.of(),
                java.util.Map.of(
                        -5, mainTaskMeta,
                        -30, worldMeta,
                        BossID.BROLY, brolyMeta,
                        BossID.SUPER_BROLY, superBrolyMeta,
                        -72, miniMeta,
                        -133, eventMeta
                ),
                java.util.Map.of()
        );

        Boss mainTaskBoss = createTestBoss(-5, 100_000L);
        mainTaskBoss.zone = normalZone;
        assertTrue(mainTaskBoss.canSendNotify(), "MAIN_TASK boss should broadcast");

        Boss worldBoss = createTestBoss(-30, 100_000L);
        worldBoss.zone = normalZone;
        assertTrue(worldBoss.canSendNotify(), "WORLD boss should broadcast");

        Broly broly = new Broly();
        broly.zone = normalZone;
        assertTrue(broly.isNotifyDisabled, "Broly constructor must set isNotifyDisabled = true");
        assertFalse(broly.canSendNotify(), "Regular BROLY (#-70) must be silent");

        Boss superBroly = createTestBoss(BossID.SUPER_BROLY, 100_000L);
        superBroly.zone = normalZone;
        assertTrue(superBroly.canSendNotify(), "SUPER_BROLY (#-71) should broadcast");

        Boss miniBoss = createTestBoss(-72, 100_000L);
        miniBoss.zone = normalZone;
        assertFalse(miniBoss.canSendNotify(), "MINI boss must be silent");

        Boss eventBoss = createTestBoss(-133, 100_000L);
        eventBoss.zone = normalZone;
        assertFalse(eventBoss.canSendNotify(), "EVENT boss must be silent");

        Boss unknownMetaBoss = createTestBoss(-9999, 100_000L);
        unknownMetaBoss.zone = normalZone;
        assertFalse(unknownMetaBoss.canSendNotify(), "Boss without DB meta must not accidentally broadcast");
    }
}
