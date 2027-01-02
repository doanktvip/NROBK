package nro.domain.boss;

import nro.consts.ConstPlayer;
import nro.domain.boss.world.others.DeathBeam;
import nro.domain.player.Player;
import nro.domain.skill.BossSkillDispatcher;
import nro.domain.skill.Skill;
import nro.domain.world.map.Map;
import nro.domain.world.map.Zone;
import nro.utils.SkillUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossOnlySkillTest {

    @Test
    void createSkillSupportsBossOnlyVirtualSkillsWithDefaults() {
        Skill beam = SkillUtil.createSkill(Skill.BOSS_DEATH_BEAM, 1);
        Skill eat = SkillUtil.createSkill(Skill.BOSS_MABU_EAT, 2);
        Skill mabuAtk = SkillUtil.createSkill(Skill.BOSS_MABU_ATTACK, 1);

        assertNotNull(beam);
        assertNotNull(beam.template);
        assertEquals(Skill.BOSS_DEATH_BEAM, beam.template.id);
        assertEquals(15_000, beam.coolDown);
        assertEquals(1, beam.point);

        assertNotNull(eat);
        assertNotNull(eat.template);
        assertEquals(Skill.BOSS_MABU_EAT, eat.template.id);
        assertEquals(10_000, eat.coolDown);
        assertEquals(2, eat.point);

        assertNotNull(mabuAtk);
        assertNotNull(mabuAtk.template);
        assertEquals(Skill.BOSS_MABU_ATTACK, mabuAtk.template.id);
        assertEquals(7_000, mabuAtk.coolDown);

        assertTrue(Skill.isBossOnlySkill(100));
        assertTrue(Skill.isBossOnlySkill(Skill.BOSS_DEATH_BEAM));
        assertFalse(Skill.isBossOnlySkill(Skill.MA_PHONG_BA));
    }

    @Test
    void initSkillLoadsCustomCooldownForBossOnlySkillsAndSkipsInvalidIds() throws Exception {
        BossData data = BossData.builder()
                .name("TestBoss")
                .gender(ConstPlayer.XAYDA)
                .outfit(new short[]{502, 503, 504, -1, -1, -1})
                .dame(1000)
                .hp(new long[]{100_000})
                .mapJoin(new int[]{6})
                .skillTemp(new int[][]{
                    {Skill.BOSS_DEATH_BEAM, 1, 12_345},
                    {Skill.BOSS_MABU_EAT, 1, 8_888},
                    {Skill.BOSS_MABU_ATTACK, 1, 5_555},
                    {99, 1, 1_000} // invalid regular skill ID -> createSkill returns null -> must be skipped safely
                })
                .secondsRest(60)
                .typeAppear(AppearType.DEFAULT_APPEAR)
                .build();

        Boss boss = new GenericDbBoss(-9991, new BossData[]{data});
        boss.currentLevel = 0;
        boss.initBase();

        assertEquals(3, boss.playerSkill.skills.size());
        assertEquals(12_345, boss.playerSkill.skills.get(0).coolDown);
        assertEquals(8_888, boss.playerSkill.skills.get(1).coolDown);
        assertEquals(5_555, boss.playerSkill.skills.get(2).coolDown);
    }

    @Test
    void dispatcherRespectsCooldownAndIgnoresNormalSkills() throws Exception {
        BossData data = BossData.builder()
                .name("DispatcherBoss")
                .gender(ConstPlayer.XAYDA)
                .outfit(new short[]{502, 503, 504, -1, -1, -1})
                .dame(1000)
                .hp(new long[]{100_000})
                .mapJoin(new int[]{6})
                .skillTemp(new int[][]{{Skill.BOSS_MABU_EAT, 1, 10_000}})
                .secondsRest(60)
                .typeAppear(AppearType.DEFAULT_APPEAR)
                .build();
        Boss boss = new GenericDbBoss(-9992, new BossData[]{data});
        Skill eatSkill = SkillUtil.createSkill(Skill.BOSS_MABU_EAT, 1);
        assertNotNull(eatSkill);

        // First call succeeds (even with boss.zone == null, executeMabuEat safely no-ops) and sets lastTimeUseThisSkill
        assertTrue(BossSkillDispatcher.tryExecute(boss, null, eatSkill));
        assertTrue(eatSkill.lastTimeUseThisSkill > 0);

        // Immediate second call is blocked by cooldown
        assertFalse(BossSkillDispatcher.tryExecute(boss, null, eatSkill));

        // Non-boss-only skill is not handled by dispatcher
        Skill normalSkill = SkillUtil.createSkillLevel0(Skill.KAMEJOKO);
        assertFalse(BossSkillDispatcher.tryExecute(boss, null, normalSkill));
    }

    @Test
    void deathBeamUpdatesMoveTimerHasNoDropAndCleansUpOnOwnerLeaveMap() throws Exception {
        BossData data = BossData.builder()
                .name("OwnerBoss")
                .gender(ConstPlayer.XAYDA)
                .outfit(new short[]{502, 503, 504, -1, -1, -1})
                .dame(1000)
                .hp(new long[]{100_000})
                .mapJoin(new int[]{6})
                .skillTemp(new int[][]{{Skill.BOSS_DEATH_BEAM, 1, 15_000}})
                .secondsRest(60)
                .typeAppear(AppearType.DEFAULT_APPEAR)
                .build();
        Boss owner = new GenericDbBoss(-9993, new BossData[]{data});
        owner.nPoint.hp = 100_000;
        owner.nPoint.hpMax = 100_000;

        Map dummyMap = new Map(
                6, "TestMap", (byte) 0, (byte) 1, (byte) 1, (byte) 1,
                (byte) 0, new int[][]{{0, 0}, {0, 0}}, new int[]{}, 1, 15, new java.util.ArrayList<>()
        );
        Zone zone = dummyMap.zones.get(0);
        owner.zone = zone;

        owner.triggerDeathBeam();
        DeathBeam[] beams = owner.getDeathBeams();
        assertNotNull(beams);
        assertEquals(5, beams.length);
        for (DeathBeam beam : beams) {
            assertNotNull(beam);
            assertEquals(BossStatus.RESPAWN, beam.bossStatus);
        }

        // Verify DeathBeam.reward() is a safe no-op (does not throw even with null zone/player)
        DeathBeam firstBeam = beams[0];
        assertDoesNotThrow(() -> firstBeam.reward(null));

        // Verify DeathBeam.attack() updates lastTimeMove when chasing a target
        firstBeam.zone = zone;
        firstBeam.location.x = 100;
        firstBeam.location.y = 300;
        Player target = new Player();
        target.zone = zone;
        target.nPoint.hp = 10_000;
        target.nPoint.hpMax = 10_000;
        target.location.x = 200;
        target.location.y = 300;
        java.lang.reflect.Field attField = DeathBeam.class.getDeclaredField("playerAtt");
        attField.setAccessible(true);
        attField.set(firstBeam, target);

        long beforeMove = firstBeam.getLastTimeMove();
        firstBeam.attack();
        assertTrue(firstBeam.getLastTimeMove() > beforeMove, "DeathBeam.attack() must update lastTimeMove");

        // Owner leaves map -> all beams must return to REST cleanly
        owner.leaveMap();
        for (DeathBeam beam : beams) {
            assertEquals(BossStatus.REST, beam.bossStatus);
        }
    }
}
