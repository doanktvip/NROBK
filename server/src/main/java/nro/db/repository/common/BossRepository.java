package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nro.app.Manager;
import nro.domain.boss.AppearType;
import nro.db.codec.JsonCodec;
import nro.domain.boss.BossData;

/**
 * Repository for {@code boss_template} and {@code boss_drop_template} in {@code nrobakhi_common}.
 * Provides DB-backed {@link BossData} lookup with optional fallback.
 */
public final class BossRepository {

    private static final String SELECT_BOSS_TEMPLATES =
            "SELECT id, code, name, gender, outfit_json, damage, hp, damage_taken_type, damage_cap_pct, "
            + "defense, dodge_rate, damage_reduction_pct, map_join_json, zone_spawn_mode, skill_temp_json, "
            + "text_start_json, text_mid_json, text_end_json, seconds_rest, max_alive, type_appear, "
            + "appear_together_json, boss_group, is_active, is_notify, event_code "
            + "FROM boss_template ORDER BY id";

    private static final String SELECT_BOSS_DROPS =
            "SELECT id, boss_id, group_code, item_id, quantity_min, quantity_max, drop_count, "
            + "rate_pct, options_json, owner_only, note, is_active "
            + "FROM boss_drop_template WHERE is_active = 1 ORDER BY boss_id, id";

    private static volatile Map<Integer, List<BossData>> BOSS_DATA_CACHE = Map.of();
    private static volatile Map<Integer, BossTemplateMeta> BOSS_META_CACHE = Map.of();
    private static volatile Map<Integer, List<BossDropTemplate>> BOSS_DROP_CACHE = Map.of();

    private BossRepository() {
    }

    public record BossTemplateMeta(
            int id,
            String code,
            byte damageTakenType,
            double damageCapPct,
            int defense,
            int dodgeRate,
            int damageReductionPct,
            byte zoneSpawnMode,
            int maxAlive,
            String bossGroup,
            boolean active,
            AppearType typeAppear,
            boolean isNotify,
            String eventCode
    ) {
        public BossTemplateMeta(
                int id,
                String code,
                byte damageTakenType,
                double damageCapPct,
                int defense,
                int dodgeRate,
                int damageReductionPct,
                byte zoneSpawnMode,
                int maxAlive,
                String bossGroup,
                boolean active
        ) {
            this(id, code, damageTakenType, damageCapPct, defense, dodgeRate, damageReductionPct,
                    zoneSpawnMode, maxAlive, bossGroup, active, AppearType.DEFAULT_APPEAR, true, null);
        }

        public BossTemplateMeta(
                int id,
                String code,
                byte damageTakenType,
                double damageCapPct,
                int defense,
                int dodgeRate,
                int damageReductionPct,
                byte zoneSpawnMode,
                int maxAlive,
                String bossGroup,
                boolean active,
                AppearType typeAppear
        ) {
            this(id, code, damageTakenType, damageCapPct, defense, dodgeRate, damageReductionPct,
                    zoneSpawnMode, maxAlive, bossGroup, active, typeAppear, true, null);
        }

        public BossTemplateMeta(
                int id,
                String code,
                byte damageTakenType,
                double damageCapPct,
                int defense,
                int dodgeRate,
                int damageReductionPct,
                byte zoneSpawnMode,
                int maxAlive,
                String bossGroup,
                boolean active,
                AppearType typeAppear,
                boolean isNotify
        ) {
            this(id, code, damageTakenType, damageCapPct, defense, dodgeRate, damageReductionPct,
                    zoneSpawnMode, maxAlive, bossGroup, active, typeAppear, isNotify, null);
        }
    }

    public record BossDropTemplate(
            int id,
            int bossId,
            String groupCode,
            int itemId,
            int quantityMin,
            int quantityMax,
            int dropCount,
            double ratePct,
            String optionsJson,
            boolean ownerOnly,
            String note,
            boolean active
    ) {
    }

    /**
     * Group D: Load {@code boss_template} into multi-phase {@link BossData} lists keyed by {@code boss_id}.
     * Rows referenced via {@code appear_together_json} with {@code type_appear = 2 (ANOTHER_LEVEL)}
     * are assembled in order as phase 2, phase 3, ... of the primary boss, while companion bosses
     * ({@code type_appear = 1 / 3}) remain in {@code bossesAppearTogether}.
     */
    public static Map<Integer, List<BossData>> loadBossTemplates(Connection commonCon) throws SQLException {
        Map<Integer, BossData> rawById = new LinkedHashMap<>();
        Map<Integer, BossTemplateMeta> nextMeta = new LinkedHashMap<>();

        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_BOSS_TEMPLATES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                byte gender = rs.getByte("gender");
                short[] outfit = JsonCodec.parseShortArray(rs.getString("outfit_json"));
                long damage = rs.getLong("damage");
                long hp = rs.getLong("hp");
                int[] mapJoin = JsonCodec.parseIntArray(rs.getString("map_join_json"));
                int[][] skillTemp = JsonCodec.parseIntMatrix(rs.getString("skill_temp_json"));
                String[] textS = JsonCodec.parseStringArray(rs.getString("text_start_json"));
                String[] textM = JsonCodec.parseStringArray(rs.getString("text_mid_json"));
                String[] textE = JsonCodec.parseStringArray(rs.getString("text_end_json"));
                int secondsRest = rs.getInt("seconds_rest");
                AppearType appearType = mapAppearType(rs.getByte("type_appear"));
                int[] appearTogether = JsonCodec.parseIntArray(rs.getString("appear_together_json"));
                boolean active = rs.getBoolean("is_active");
                boolean isNotify = rs.getBoolean("is_notify");
                String eventCode = rs.getString("event_code");

                BossTemplateMeta meta = new BossTemplateMeta(
                        id,
                        rs.getString("code"),
                        rs.getByte("damage_taken_type"),
                        rs.getDouble("damage_cap_pct"),
                        rs.getInt("defense"),
                        rs.getInt("dodge_rate"),
                        rs.getInt("damage_reduction_pct"),
                        rs.getByte("zone_spawn_mode"),
                        rs.getInt("max_alive"),
                        rs.getString("boss_group"),
                        active,
                        appearType,
                        isNotify,
                        eventCode
                );
                nextMeta.put(id, meta);

                if (!active) {
                    continue;
                }

                BossData data = BossData.builder()
                        .name(name)
                        .gender(gender)
                        .outfit(outfit)
                        .dame(damage)
                        .hp(new long[]{hp})
                        .mapJoin(mapJoin)
                        .skillTemp(skillTemp)
                        .textS(textS)
                        .textM(textM)
                        .textE(textE)
                        .secondsRest(secondsRest)
                        .typeAppear(appearType)
                        .bossesAppearTogether(appearTogether.length > 0 ? appearTogether : null)
                        .build();

                rawById.put(id, data);
            }
        }

        Map<Integer, List<BossData>> nextData = new LinkedHashMap<>();
        for (Map.Entry<Integer, BossData> entry : rawById.entrySet()) {
            int bossId = entry.getKey();
            BossData primary = entry.getValue();
            List<BossData> phases = new ArrayList<>();
            phases.add(primary);

            int[] refs = primary.getBossesAppearTogether();
            if (refs != null && refs.length > 0) {
                List<Integer> companions = new ArrayList<>();
                for (int refId : refs) {
                    BossData refData = rawById.get(refId);
                    if (refData != null && refData.getTypeAppear() == AppearType.ANOTHER_LEVEL) {
                        phases.add(refData);
                    } else {
                        companions.add(refId);
                    }
                }
                if (companions.isEmpty()) {
                    primary.setBossesAppearTogether(null);
                } else if (companions.size() != refs.length) {
                    primary.setBossesAppearTogether(companions.stream().mapToInt(Integer::intValue).toArray());
                }
            }

            nextData.put(bossId, List.copyOf(phases));
        }

        Map<Integer, List<BossData>> immutableData = Collections.unmodifiableMap(nextData);
        Map<Integer, BossTemplateMeta> immutableMeta = Collections.unmodifiableMap(nextMeta);
        // Atomic swap: readers never observe an empty intermediate state during hot-reload.
        BOSS_META_CACHE = immutableMeta;
        BOSS_DATA_CACHE = immutableData;
        return immutableData;
    }

    /**
     * Group D: Load {@code boss_drop_template} grouped by {@code boss_id}.
     */
    public static Map<Integer, List<BossDropTemplate>> loadBossDropTemplates(Connection commonCon) throws SQLException {
        Map<Integer, List<BossDropTemplate>> mutableByBoss = new LinkedHashMap<>();

        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_BOSS_DROPS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BossDropTemplate tpl = new BossDropTemplate(
                        rs.getInt("id"),
                        rs.getInt("boss_id"),
                        rs.getString("group_code"),
                        rs.getInt("item_id"),
                        rs.getInt("quantity_min"),
                        rs.getInt("quantity_max"),
                        rs.getInt("drop_count"),
                        rs.getDouble("rate_pct"),
                        rs.getString("options_json"),
                        rs.getBoolean("owner_only"),
                        rs.getString("note"),
                        rs.getBoolean("is_active")
                );
                mutableByBoss.computeIfAbsent(tpl.bossId(), k -> new ArrayList<>()).add(tpl);
            }
        }

        Map<Integer, List<BossDropTemplate>> nextDrops = new LinkedHashMap<>();
        for (Map.Entry<Integer, List<BossDropTemplate>> e : mutableByBoss.entrySet()) {
            nextDrops.put(e.getKey(), List.copyOf(e.getValue()));
        }
        Map<Integer, List<BossDropTemplate>> immutableDrops = Collections.unmodifiableMap(nextDrops);
        BOSS_DROP_CACHE = immutableDrops;
        return immutableDrops;
    }

    /**
     * Atomically replaces the in-memory boss caches (used by tests or synthetic reloads).
     */
    public static void replaceCachesAtomic(
            Map<Integer, List<BossData>> dataMap,
            Map<Integer, BossTemplateMeta> metaMap,
            Map<Integer, List<BossDropTemplate>> dropMap
    ) {
        if (metaMap != null) {
            BOSS_META_CACHE = Collections.unmodifiableMap(new LinkedHashMap<>(metaMap));
        }
        if (dataMap != null) {
            BOSS_DATA_CACHE = Collections.unmodifiableMap(new LinkedHashMap<>(dataMap));
        }
        if (dropMap != null) {
            BOSS_DROP_CACHE = Collections.unmodifiableMap(new LinkedHashMap<>(dropMap));
        }
    }

    /**
     * Resolve a boss's primary {@link BossData} from DB cache with optional fallback.
     */
    public static BossData resolveBossData(int bossId, BossData fallback) {
        List<BossData> fromDb = BOSS_DATA_CACHE.get(bossId);
        return (fromDb != null && !fromDb.isEmpty()) ? fromDb.get(0) : fallback;
    }

    /**
     * Resolve all phases of a boss from DB cache.
     */
    public static List<BossData> resolveBossPhases(int bossId) {
        return BOSS_DATA_CACHE.getOrDefault(bossId, List.of());
    }

    public static List<BossData> getBossData(int bossId) {
        return BOSS_DATA_CACHE.getOrDefault(bossId, List.of());
    }

    /**
     * Returns all DB-loaded phases for {@code templateId}, throwing if missing.
     * Checks {@link Manager#BOSS_TEMPLATES} first so unit tests and hot-reloads
     * are always respected.
     */
    public static BossData[] requireBossData(int templateId) {
        List<BossData> phases = Manager.BOSS_TEMPLATES.get(templateId);
        if (phases == null || phases.isEmpty()) {
            phases = BOSS_DATA_CACHE.get(templateId);
        }
        if (phases == null || phases.isEmpty()) {
            throw new IllegalStateException("Missing boss_template in DB for id=" + templateId);
        }
        return phases.toArray(BossData[]::new);
    }

    public static BossData requireFirstBossData(int templateId) {
        return requireBossData(templateId)[0];
    }

    public static BossTemplateMeta getBossMeta(int bossId) {
        return BOSS_META_CACHE.get(bossId);
    }

    public static Collection<BossTemplateMeta> getAllBossMeta() {
        return BOSS_META_CACHE.values();
    }

    public static List<BossDropTemplate> getBossDrops(int bossId) {
        return BOSS_DROP_CACHE.getOrDefault(bossId, List.of());
    }

    private static AppearType mapAppearType(byte raw) {
        return switch (raw) {
            case 1 -> AppearType.APPEAR_WITH_ANOTHER;
            case 2 -> AppearType.ANOTHER_LEVEL;
            case 3 -> AppearType.CALL_BY_ANOTHER;
            default -> AppearType.DEFAULT_APPEAR;
        };
    }
}
