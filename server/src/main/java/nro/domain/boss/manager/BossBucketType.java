package nro.domain.boss.manager;

import nro.domain.boss.BossType;

public enum BossBucketType {
    WORLD("boss-world-loop", 1500L, 50L, true),
    BROLY("boss-broly-loop", 1500L, 50L, true),
    FINAL_BOSS("boss-final-loop", 1500L, 50L, false),
    YARDART("boss-yardart-loop", 1500L, 50L, false),
    CHRISTMAS("boss-christmas-loop", 1500L, 50L, false),
    HALLOWEEN("boss-halloween-loop", 1500L, 50L, false),
    HUNG_VUONG("boss-hungvuong-loop", 1500L, 50L, false),
    LUNAR_NEW_YEAR("boss-lunarnewyear-loop", 1500L, 50L, false),
    TRUNG_THU("boss-trungthu-loop", 1500L, 50L, false),
    WOMENS_DAY("boss-womensday-loop", 1500L, 50L, false),
    NATIONAL_HOLIDAY("boss-nationalholiday-loop", 1500L, 50L, false),
    OTHER("boss-other-loop", 150L, 10L, false),
    RED_RIBBON_HQ("boss-redribbon-loop", 150L, 10L, false),
    TREASURE_UNDER_SEA("boss-treasure-loop", 150L, 10L, false),
    SNAKE_WAY("boss-snakeway-loop", 150L, 10L, false),
    GAS_DESTROY("boss-gasdestroy-loop", 150L, 10L, false),
    SKILL_SUMMONED("boss-skillsummoned-loop", 150L, 10L, false);

    private final String threadName;
    private final long tickIntervalMs;
    private final long minSleepMs;
    private final boolean autoSpawnTracked;

    BossBucketType(String threadName, long tickIntervalMs, long minSleepMs, boolean autoSpawnTracked) {
        this.threadName = threadName;
        this.tickIntervalMs = tickIntervalMs;
        this.minSleepMs = minSleepMs;
        this.autoSpawnTracked = autoSpawnTracked;
    }

    public String getThreadName() {
        return threadName;
    }

    public long getTickIntervalMs() {
        return tickIntervalMs;
    }

    public long getMinSleepMs() {
        return minSleepMs;
    }

    public boolean isAutoSpawnTracked() {
        return autoSpawnTracked;
    }

    public static BossBucketType fromBossType(BossType type) {
        if (type == null) {
            return WORLD;
        }
        return switch (type) {
            case WORLD, MAIN_TASK, MINI, EVENT, EVENT_CHUNHAT -> WORLD;
            case YARDART -> YARDART;
            case MABU_12H, MABU_2H -> FINAL_BOSS;
            case SKILL_SUMMONED -> SKILL_SUMMONED;
            case BROLY -> BROLY;
            case DHVT, VO_DAI_BHM, THAP_KARIN -> OTHER;
            case DOANH_TRAI -> RED_RIBBON_HQ;
            case BDKB -> TREASURE_UNDER_SEA;
            case CON_DUONG_RAN_DOC -> SNAKE_WAY;
            case KHI_GAS -> GAS_DESTROY;
            case EVENT_TRUNGTHU -> TRUNG_THU;
            case EVENT_HALLOWEEN -> HALLOWEEN;
            case EVENT_HUNGVUONG -> HUNG_VUONG;
            case EVENT_NOEL -> CHRISTMAS;
            case EVENT_TET -> LUNAR_NEW_YEAR;
            case EVENT_WOMENS_DAY -> WOMENS_DAY;
            case EVENT_NATIONAL_HOLIDAY -> NATIONAL_HOLIDAY;
        };
    }
}
