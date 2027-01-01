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
    void canSendNotifyAndKillNotifyFollowDbIsNotifyAndMapGuards() throws Exception {
        Zone normalZone = createZone(6, ConstMap.MAP_NORMAL);
        Zone map111Zone = createZone(111, ConstMap.MAP_NORMAL);
        Zone map140Zone = createZone(140, ConstMap.MAP_NORMAL);
        Zone dungeonZone = createZone(53, ConstMap.MAP_CLAN_DUNGEON);
        Player killer = new Player();
        killer.name = "Tester";

        BossRepository.BossTemplateMeta notifyOnMeta = new BossRepository.BossTemplateMeta(
                -5, "KUKU", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "MAIN_TASK", true, AppearType.DEFAULT_APPEAR, true);
        BossRepository.BossTemplateMeta notifyOffWorldMeta = new BossRepository.BossTemplateMeta(
                -30, "COOLER", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.DEFAULT_APPEAR, false);
        BossRepository.BossTemplateMeta notifyOffBrolyMeta = new BossRepository.BossTemplateMeta(
                BossID.BROLY, "BROLY", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "BROLY", true, AppearType.DEFAULT_APPEAR, false);
        BossRepository.BossTemplateMeta notifyOnBrolyMeta = new BossRepository.BossTemplateMeta(
                BossID.SUPER_BROLY, "SUPER_BROLY", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "BROLY", true, AppearType.DEFAULT_APPEAR, true);

        BossRepository.replaceCachesAtomic(
                java.util.Map.of(),
                java.util.Map.of(
                        -5, notifyOnMeta,
                        -30, notifyOffWorldMeta,
                        BossID.BROLY, notifyOffBrolyMeta,
                        BossID.SUPER_BROLY, notifyOnBrolyMeta
                ),
                java.util.Map.of()
        );

        // 1. is_notify = true on normal map -> broadcast spawn & kill
        Boss notifyOnBoss = createTestBoss(-5, 100_000L);
        notifyOnBoss.zone = normalZone;
        assertTrue(notifyOnBoss.canSendNotify(), "DB is_notify=1 on normal map must allow spawn notify");
        assertTrue(notifyOnBoss.willNotifyOnKill(killer), "DB is_notify=1 on normal map must allow kill notify");

        // 2. is_notify = false on normal map (even WORLD) -> silent spawn & kill
        Boss notifyOffWorld = createTestBoss(-30, 100_000L);
        notifyOffWorld.zone = normalZone;
        assertFalse(notifyOffWorld.canSendNotify(), "DB is_notify=0 must silence spawn notify even for WORLD");
        assertFalse(notifyOffWorld.willNotifyOnKill(killer), "DB is_notify=0 must silence kill notify");

        Boss broly = new Broly();
        broly.zone = normalZone;
        assertFalse(broly.canSendNotify(), "BROLY with is_notify=0 must be silent");

        Boss superBroly = createTestBoss(BossID.SUPER_BROLY, 100_000L);
        superBroly.zone = normalZone;
        assertTrue(superBroly.canSendNotify(), "SUPER_BROLY with is_notify=1 must broadcast");

        // 3. is_notify = true on excluded maps (111, 140, dungeon) -> still blocked
        notifyOnBoss.zone = map111Zone;
        assertFalse(notifyOnBoss.canSendNotify(), "Map 111 must block spawn notify even when is_notify=1");
        notifyOnBoss.zone = map140Zone;
        assertFalse(notifyOnBoss.canSendNotify(), "Map 140 must block spawn notify even when is_notify=1");
        assertFalse(notifyOnBoss.willNotifyOnKill(killer), "Map 140 must block kill notify even when is_notify=1");
        notifyOnBoss.zone = dungeonZone;
        assertFalse(notifyOnBoss.canSendNotify(), "Dungeon map must block spawn notify even when is_notify=1");
        assertFalse(notifyOnBoss.willNotifyOnKill(killer), "Dungeon map must block kill notify even when is_notify=1");

        // 4. Runtime boss without DB meta -> silent by default (never spams)
        Boss runtimeBoss = createTestBoss(-9999, 100_000L);
        runtimeBoss.zone = normalZone;
        assertFalse(runtimeBoss.canSendNotify(), "Runtime boss without DB meta must be silent by default");
        assertFalse(runtimeBoss.willNotifyOnKill(killer), "Runtime boss without DB meta must not send kill notify");
    }
}
