package nro.domain.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import nro.db.repository.common.BossRepository;
import nro.db.repository.common.EventRepository.EventTemplate;
import nro.db.repository.common.MobRepository;
import nro.domain.boss.AppearType;
import nro.domain.boss.BossType;
import nro.domain.boss.manager.BossBucketType;
import nro.domain.boss.manager.BossSyncService;
import nro.domain.item.DropRateResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class EventSystemTest {

    @AfterEach
    void resetEvents() {
        EventManager.syncFromDb(List.of());
    }

    @Test
    void eventManagerSyncsAll7FixedEventsIncludingNationalHoliday() {
        assertEquals(7, EventManager.FIXED_EVENT_CODES.size());
        assertTrue(EventManager.FIXED_EVENT_CODES.contains("national_holiday"));

        EventManager.syncFromDb(List.of(
                new EventTemplate(1, "luna_new_year", "Tết Nguyên Đán", false),
                new EventTemplate(2, "international_womens_day", "Quốc Tế Phụ Nữ", false),
                new EventTemplate(3, "hung_vuong", "Giỗ Tổ Hùng Vương", false),
                new EventTemplate(4, "national_holiday", "Mừng Đại Lễ", true),
                new EventTemplate(5, "trung_thu", "Trung Thu", false),
                new EventTemplate(6, "halloween", "Halloween", false),
                new EventTemplate(7, "christ_mas", "Giáng Sinh Noel", false)
        ));

        assertTrue(EventManager.NATIONAL_HOLIDAY);
        assertTrue(EventManager.isEventActive("national_holiday"));
        assertFalse(EventManager.LUNNAR_NEW_YEAR);
        assertFalse(EventManager.isEventActive("trung_thu"));
    }

    @Test
    void bossSyncServiceAllowsEventBossOnlyWhenEventIsActive() {
        BossRepository.BossTemplateMeta eventBoss = new BossRepository.BossTemplateMeta(
                -9001, "BOSS_DAI_LE", (byte) 0, 1.0, 0, 0, 0, (byte) 2, 1,
                "EVENT_NATIONAL_HOLIDAY", true, AppearType.DEFAULT_APPEAR, true, "national_holiday"
        );

        EventManager.syncFromDb(List.of(
                new EventTemplate(4, "national_holiday", "Mừng Đại Lễ", false)
        ));
        assertFalse(BossSyncService.isAutoSpawnEligible(eventBoss),
                "Event boss must NOT auto-spawn when its event is inactive");

        EventManager.syncFromDb(List.of(
                new EventTemplate(4, "national_holiday", "Mừng Đại Lễ", true)
        ));
        assertTrue(BossSyncService.isAutoSpawnEligible(eventBoss),
                "Event boss MUST auto-spawn when its event is active regardless of AUTO_SPAWN_GROUPS");

        assertEquals(BossBucketType.WOMENS_DAY, BossBucketType.fromBossType(BossType.EVENT_WOMENS_DAY));
        assertEquals(BossBucketType.NATIONAL_HOLIDAY, BossBucketType.fromBossType(BossType.EVENT_NATIONAL_HOLIDAY));
    }

    @Test
    void dropRateResolverFiltersMobDropsByEventCode() {
        MobRepository.MobDropTemplate alwaysDrop = new MobRepository.MobDropTemplate(
                1, null, null, "FREE", 457, 1, 1, 100.0, "[]", false, null, true, null
        );
        MobRepository.MobDropTemplate eventDrop = new MobRepository.MobDropTemplate(
                2, null, null, "FREE", 757, 1, 1, 100.0, "[]", false, null, true, "national_holiday"
        );

        EventManager.syncFromDb(List.of(
                new EventTemplate(4, "national_holiday", "Mừng Đại Lễ", false)
        ));
        List<DropRateResolver.RolledDrop> whenInactive = DropRateResolver.resolveMobDrops(
                List.of(alwaysDrop, eventDrop), 0, 1, () -> 0.0
        );
        assertEquals(1, whenInactive.size());
        assertEquals(457, whenInactive.get(0).itemId());

        EventManager.syncFromDb(List.of(
                new EventTemplate(4, "national_holiday", "Mừng Đại Lễ", true)
        ));
        List<DropRateResolver.RolledDrop> whenActive = DropRateResolver.resolveMobDrops(
                List.of(alwaysDrop, eventDrop), 0, 1, () -> 0.0
        );
        assertEquals(2, whenActive.size());
    }
}
