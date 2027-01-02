package nro.domain.boss;

/**
 * Boss groups aligned 1-1 with {@code nrobakhi_common.boss_template.boss_group}
 * (plus {@link #SKILL_SUMMONED} for runtime-only summoned skill entities).
 */
public enum BossType {
    // Auto-spawned via BossSyncService (WORLD / BROLY buckets)
    WORLD,
    MAIN_TASK,
    MINI,
    BROLY,

    // Yardart
    YARDART,

    // Clan Dungeons
    DOANH_TRAI,
    BDKB,
    CON_DUONG_RAN_DOC,
    KHI_GAS,

    // Mabu events (FINAL_BOSS bucket)
    MABU_12H,
    MABU_2H,

    // Tournaments & Training (OTHER bucket)
    DHVT,
    VO_DAI_BHM,
    THAP_KARIN,

    // Periodic & Seasonal Events
    EVENT,
    EVENT_CHUNHAT,
    EVENT_TRUNGTHU,
    EVENT_HALLOWEEN,
    EVENT_HUNGVUONG,
    EVENT_NOEL,
    EVENT_TET,
    EVENT_WOMENS_DAY,
    EVENT_NATIONAL_HOLIDAY,

    // Runtime-only summoned skill entities (e.g. DeathBeam)
    SKILL_SUMMONED;

    public static BossType fromDbGroup(String group) {
        if (group == null || group.isBlank()) {
            return WORLD;
        }
        try {
            return BossType.valueOf(group.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return WORLD;
        }
    }
}
