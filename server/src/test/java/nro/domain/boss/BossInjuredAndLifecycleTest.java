package nro.domain.boss;

import java.util.ArrayList;
import nro.consts.ConstMap;
import nro.consts.ConstPlayer;
import nro.domain.player.Player;
import nro.domain.world.map.Map;
import nro.domain.world.map.Zone;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossInjuredAndLifecycleTest {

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
}
