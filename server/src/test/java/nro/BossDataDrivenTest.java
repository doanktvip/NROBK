package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import nro.app.Manager;
import nro.domain.boss.AppearType;
import nro.consts.ConstMob;
import nro.db.repository.common.BossRepository.BossDropTemplate;
import nro.db.repository.common.BossRepository.BossTemplateMeta;
import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import nro.domain.world.mob.Mob;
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
        return BossData.builder()
                .name(name)
                .gender((byte) 2)
                .outfit(new short[]{183, 184, 185, -1, -1, -1})
                .dame(dame)
                .hp(new long[]{hp})
                .mapJoin(mapJoin)
                .skillTemp(new int[][]{{3, 7}})
                .secondsRest(600)
                .typeAppear(appearType)
                .build();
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

    @Test
    void mobInjuredAppliesDbFixedHitAndRespectsNormalMocNhanCap() {
        // 1. Mộc nhân với fixed_hit = 20, def = 50 -> nhận đúng 20 dame (không bị trừ giáp, không bị cắt về 10)
        Mob fixedMocNhan = new Mob();
        fixedMocNhan.tempId = ConstMob.MOC_NHAN;
        fixedMocNhan.point.setHpFull(100L);
        fixedMocNhan.point.sethp(100L);
        fixedMocNhan.point.def = 50;
        fixedMocNhan.point.dodge = 0;
        fixedMocNhan.damageMode = "fixed_hit";
        fixedMocNhan.damageCapValue = 20.0;

        fixedMocNhan.injured(null, 500L, false);
        assertEquals(80L, fixedMocNhan.point.hp, "fixed_hit=20 must deal exact 20 damage (not capped to 10 or reduced by def)");

        // Đòn đánh nhỏ hơn 20 vẫn trừ đúng 20 HP cố định (và bỏ qua def=50)
        fixedMocNhan.injured(null, 5L, false);
        assertEquals(60L, fixedMocNhan.point.hp, "fixed_hit=20 must enforce exact fixed HP even for low incoming damage");

        // 2. Mộc nhân với max_hp_percent = 25 -> trần 25% HP (25 dame), không bị cắt ngược về 10
        Mob pctMocNhan = new Mob();
        pctMocNhan.tempId = ConstMob.MOC_NHAN;
        pctMocNhan.point.setHpFull(100L);
        pctMocNhan.point.sethp(100L);
        pctMocNhan.point.def = 0;
        pctMocNhan.point.dodge = 0;
        pctMocNhan.damageMode = "max_hp_percent";
        pctMocNhan.damageCapValue = 25.0;

        pctMocNhan.injured(null, 500L, false);
        assertEquals(75L, pctMocNhan.point.hp, "max_hp_percent=25 must cap at 25 (not overridden by MocNhan /10)");

        // 3. Mộc nhân ở chế độ normal -> vẫn bị chặn trần maxHp / 10 = 10
        Mob normalMocNhan = new Mob();
        normalMocNhan.tempId = ConstMob.MOC_NHAN;
        normalMocNhan.point.setHpFull(100L);
        normalMocNhan.point.sethp(100L);
        normalMocNhan.point.def = 0;
        normalMocNhan.point.dodge = 0;
        normalMocNhan.damageMode = "normal";
        normalMocNhan.damageCapValue = 0.0;

        normalMocNhan.injured(null, 500L, false);
        assertEquals(90L, normalMocNhan.point.hp, "normal mode MocNhan must still cap damage at maxHp / 10");
    }

    @Test
    void bossComputeDbDamageHandlesAllDamageTakenModesDefenseAndReduction() {
        long hpMax = 1_000_000L;

        // Mode 0 (Bình thường): trừ defense rồi giảm % ST
        BossTemplateMeta mode0 = new BossTemplateMeta(
                TEST_BOSS_ID, "TEST_M0", (byte) 0, 5.0, 1_000, 0, 20, (byte) 1, 1, "WORLD", true
        );
        assertEquals(7_200L, Boss.computeDbBossDamage(10_000L, hpMax, false, mode0));
        // Piercing bỏ qua defense nhưng vẫn áp dụng damageReductionPct
        assertEquals(8_000L, Boss.computeDbBossDamage(10_000L, hpMax, true, mode0));

        // damageReductionPct > 95 bị kẹp tối đa 95%
        BossTemplateMeta extremeRed = new BossTemplateMeta(
                TEST_BOSS_ID, "TEST_RED", (byte) 0, 0.0, 0, 0, 100, (byte) 1, 1, "WORLD", true
        );
        assertEquals(500L, Boss.computeDbBossDamage(10_000L, hpMax, false, extremeRed));

        // Mode 1 (Giới hạn tối đa theo % HP): cap = 5% của 1_000_000 = 50_000
        BossTemplateMeta mode1 = new BossTemplateMeta(
                TEST_BOSS_ID, "TEST_M1", (byte) 1, 5.0, 2_000, 0, 10, (byte) 1, 1, "WORLD", true
        );
        assertEquals(50_000L, Boss.computeDbBossDamage(200_000L, hpMax, false, mode1));
        assertEquals(16_200L, Boss.computeDbBossDamage(20_000L, hpMax, false, mode1));

        // Mode 2 (Cố định theo % HP): 3% của 1_000_000 = 30_000 (bỏ qua defense & damageReductionPct)
        BossTemplateMeta mode2 = new BossTemplateMeta(
                TEST_BOSS_ID, "TEST_M2", (byte) 2, 3.0, 50_000, 0, 50, (byte) 1, 1, "WORLD", true
        );
        assertEquals(30_000L, Boss.computeDbBossDamage(100L, hpMax, false, mode2));
        assertEquals(30_000L, Boss.computeDbBossDamage(500_000L, hpMax, false, mode2));

        // Mode 3 (Không nhận sát thương)
        BossTemplateMeta mode3 = new BossTemplateMeta(
                TEST_BOSS_ID, "TEST_M3", (byte) 3, 1.0, 0, 0, 0, (byte) 1, 1, "WORLD", true
        );
        assertEquals(0L, Boss.computeDbBossDamage(50_000L, hpMax, false, mode3));
    }
}
