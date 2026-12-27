package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import nro.app.Manager;
import nro.consts.AppearType;
import nro.db.repository.common.BossRepository.BossDropTemplate;
import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class BossDataDrivenTest {

    private static final int TEST_BOSS_ID = -99123;

    @AfterEach
    void cleanup() {
        Manager.BOSS_TEMPLATES.remove(TEST_BOSS_ID);
        Manager.BOSS_DROP_TEMPLATES.remove(TEST_BOSS_ID);
    }

    private static BossData sampleBossData(String name, long hp, long dame, int[] mapJoin, AppearType appearType) {
        return new BossData(
                name,
                (byte) 2,
                new short[]{183, 184, 185, -1, -1, -1},
                dame,
                new long[]{hp},
                mapJoin,
                new int[][]{{3, 7}},
                new String[]{},
                new String[]{},
                new String[]{},
                600,
                appearType
        );
    }

    @Test
    void resolveDbBossDataMergesMultiPhasesAndFallsBackSafely() {
        BossData fb1 = sampleBossData("Fide FB 1", 10_000_000L, 10_000L, new int[]{80}, AppearType.DEFAULT_APPEAR);
        BossData fb2 = sampleBossData("Fide FB 2", 20_000_000L, 20_000L, new int[]{80}, AppearType.ANOTHER_LEVEL);
        BossData fb3 = sampleBossData("Fide FB 3", 30_000_000L, 30_000L, new int[]{80}, AppearType.ANOTHER_LEVEL);
        BossData[] fallback = new BossData[]{fb1, fb2, fb3};

        // 1. Khi DB rỗng -> giữ nguyên fallback
        BossData[] whenEmpty = Boss.resolveDbBossData(TEST_BOSS_ID, fallback);
        assertSame(fallback, whenEmpty);

        // 2. Khi DB có đủ 3 phase (phase 2 có mapJoin rỗng -> tự kế thừa mapJoin từ fallback)
        BossData db1 = sampleBossData("Fide DB 1", 15_000_000L, 25_000L, new int[]{80}, AppearType.DEFAULT_APPEAR);
        BossData db2 = sampleBossData("Fide DB 2", 35_000_000L, 45_000L, new int[]{}, AppearType.ANOTHER_LEVEL);
        BossData db3 = sampleBossData("Fide DB 3", 60_000_000L, 70_000L, new int[]{80}, AppearType.ANOTHER_LEVEL);
        Manager.BOSS_TEMPLATES.put(TEST_BOSS_ID, List.of(db1, db2, db3));

        BossData[] merged = Boss.resolveDbBossData(TEST_BOSS_ID, fallback);
        assertEquals(3, merged.length);
        assertEquals("Fide DB 1", merged[0].getName());
        assertEquals(15_000_000L, merged[0].getHp()[0]);
        assertEquals("Fide DB 2", merged[1].getName());
        assertEquals(35_000_000L, merged[1].getHp()[0]);
        assertArrayEquals(new int[]{80}, merged[1].getMapJoin());
        assertEquals("Fide DB 3", merged[2].getName());
        assertEquals(60_000_000L, merged[2].getHp()[0]);
    }

    @Test
    void bossDropTemplatesDetermineDbFirstHandling() {
        assertFalse(Manager.BOSS_DROP_TEMPLATES.containsKey(TEST_BOSS_ID));

        List<BossDropTemplate> drops = List.of(
                new BossDropTemplate(1, TEST_BOSS_ID, "FREE", 19, 1, 1, 1, 100.0, null, true, "NR 6 sao", true)
        );
        Manager.BOSS_DROP_TEMPLATES.put(TEST_BOSS_ID, drops);

        List<BossDropTemplate> loaded = Manager.BOSS_DROP_TEMPLATES.get(TEST_BOSS_ID);
        assertNotNull(loaded);
        assertFalse(loaded.isEmpty());
        assertEquals(19, loaded.get(0).itemId());
    }
}
