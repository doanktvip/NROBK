package nro.domain.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import nro.app.Manager;
import nro.consts.ConstMap;
import nro.consts.ConstPlayer;
import nro.db.repository.common.BossRepository;
import nro.db.repository.common.BossRepository.BossTemplateMeta;
import nro.domain.boss.manager.BossRegistry;
import nro.domain.world.map.Zone;
import nro.network.presenter.BossAdminPresenter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BossRadarPresenterTest {

    @BeforeEach
    void setUp() {
        BossRegistry.gI().clearAll();
    }

    @AfterEach
    void tearDown() {
        BossRegistry.gI().clearAll();
        BossRepository.replaceCachesAtomic(Map.of(), Map.of(), Map.of());
        Manager.BOSS_TEMPLATES = new ConcurrentHashMap<>();
    }

    private static BossData sampleData(String name, int mapId) {
        return BossData.builder()
                .name(name)
                .gender(ConstPlayer.XAYDA)
                .outfit(new short[]{100, 101, 102, -1, -1, -1})
                .dame(1000L)
                .hp(new long[]{100_000L})
                .mapJoin(new int[]{mapId})
                .skillTemp(new int[][]{{0, 1}})
                .secondsRest(300)
                .typeAppear(AppearType.DEFAULT_APPEAR)
                .build();
    }

    @Test
    void remainingRespawnSecondsReturnsZeroWhenAliveAndPositiveWhenResting() throws Exception {
        Boss boss = new GenericDbBoss(-61001, new BossData[]{sampleData("RespawnCheck", 6)});
        boss.nPoint.hpMax = 100_000L;
        boss.nPoint.hp = 100_000L;

        // Alive on a zone -> 0s
        nro.domain.world.map.Map map = new nro.domain.world.map.Map(
                6, "Map-6", (byte) 0, (byte) 1, (byte) 1, (byte) 1,
                ConstMap.MAP_NORMAL, new int[][]{{0, 0}, {0, 0}}, new int[]{}, 1, 15, new ArrayList<>()
        );
        Zone zone = map.zones.get(0);
        boss.zone = zone;
        assertEquals(0L, boss.getRemainingRespawnSeconds(), "Alive boss on map must report 0s remaining");

        // Resting with 120s rest started 20s ago -> ~100s remaining
        boss.zone = null;
        boss.secondsRest = 120;
        boss.lastTimeRest = System.currentTimeMillis() - 20_000L;
        long remain = boss.getRemainingRespawnSeconds();
        assertTrue(remain >= 98L && remain <= 101L, "Expected ~100s remaining, got " + remain);

        // Already past rest window -> 0s
        boss.lastTimeRest = System.currentTimeMillis() - 150_000L;
        assertEquals(0L, boss.getRemainingRespawnSeconds(), "Expired rest window must clamp to 0s");
    }

    @Test
    void radarFilterIncludesOnlyWorldAndMainTaskAndAdminMiniFilterIncludesOnlyMini() throws Exception {
        int worldId = -61101;
        int taskId = -61102;
        int miniId = -61103;
        int dungeonId = -61104;
        int eventId = -61105;

        Map<Integer, BossTemplateMeta> metas = new HashMap<>();
        metas.put(worldId, new BossTemplateMeta(worldId, "W1", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "WORLD", true, AppearType.DEFAULT_APPEAR));
        metas.put(taskId, new BossTemplateMeta(taskId, "T1", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "MAIN_TASK", true, AppearType.DEFAULT_APPEAR));
        metas.put(miniId, new BossTemplateMeta(miniId, "M1", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "MINI", true, AppearType.DEFAULT_APPEAR));
        metas.put(dungeonId, new BossTemplateMeta(dungeonId, "D1", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "DOANH_TRAI", true, AppearType.DEFAULT_APPEAR));
        metas.put(eventId, new BossTemplateMeta(eventId, "E1", (byte) 0, 0, 0, 0, 0, (byte) 2, 1, "EVENT", true, AppearType.DEFAULT_APPEAR));
        BossRepository.replaceCachesAtomic(Map.of(), metas, Map.of());

        Boss worldBoss = new GenericDbBoss(worldId, new BossData[]{sampleData("WorldBoss", 6)});
        Boss taskBoss = new GenericDbBoss(taskId, new BossData[]{sampleData("TaskBoss", 6)});
        Boss miniBoss = new GenericDbBoss(miniId, new BossData[]{sampleData("MiniBoss", 6)});
        Boss dungeonBoss = new GenericDbBoss(dungeonId, new BossData[]{sampleData("DungeonBoss", 53)});
        Boss eventBoss = new GenericDbBoss(eventId, new BossData[]{sampleData("EventBoss", 6)});

        List<Boss> all = List.of(taskBoss, worldBoss, miniBoss, dungeonBoss, eventBoss);

        List<Boss> radar = BossAdminPresenter.filterRadarBosses(all);
        assertEquals(2, radar.size(), "Radar #1358 must include only WORLD and MAIN_TASK");
        assertEquals(worldBoss, radar.get(0), "Radar must be sorted descending by boss.id (-61101 before -61102)");
        assertEquals(taskBoss, radar.get(1));

        List<Boss> miniOnly = BossAdminPresenter.filterBossesByGroups(all, BossAdminPresenter.MINI_GROUPS);
        assertEquals(1, miniOnly.size(), "Admin Mini Boss filter must include only MINI");
        assertTrue(miniOnly.contains(miniBoss));
    }
}
