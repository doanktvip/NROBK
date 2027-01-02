package nro.domain.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;
import nro.db.codec.JsonCodec;
import nro.db.repository.common.BossRepository;
import nro.db.repository.common.ItemRepository;
import nro.db.repository.common.MobRepository;
import nro.domain.event.EventManager;
import nro.domain.item.Item.ItemOption;

/**
 * Pure, unit-testable drop resolver for {@code mob_drop_template},
 * {@code item_box_drop_template}, and {@code boss_drop_template}.
 */
public final class DropRateResolver {

    public static final String GROUP_FREE = "FREE";

    private DropRateResolver() {
    }

    public record RolledDrop(
            int rewardType,
            Integer itemId,
            long quantity,
            List<ItemOption> options,
            boolean ownerOnly,
            boolean broadcast,
            int dropCount
    ) {
    }

    /**
     * Resolve mob drops matching {@code mapId} and {@code mobId}.
     * Each active row rolls independently against {@code ratePct} (0..100).
     */
    public static List<RolledDrop> resolveMobDrops(
            List<MobRepository.MobDropTemplate> templates,
            int mapId,
            int mobId,
            DoubleSupplier unitRng
    ) {
        List<RolledDrop> drops = new ArrayList<>();
        if (templates == null || templates.isEmpty()) {
            return drops;
        }
        for (MobRepository.MobDropTemplate tpl : templates) {
            if (!tpl.active()) {
                continue;
            }
            if (tpl.eventCode() != null && !tpl.eventCode().isBlank() && !EventManager.isEventActive(tpl.eventCode())) {
                continue;
            }
            if (tpl.mapId() != null && tpl.mapId() != mapId) {
                continue;
            }
            if (tpl.mobId() != null && tpl.mobId() != mobId) {
                continue;
            }
            double roll = unitRng.getAsDouble() * 100.0;
            if (roll <= tpl.ratePct()) {
                long qty = randomRange(tpl.quantityMin(), tpl.quantityMax(), unitRng);
                List<ItemOption> opts = rollOptions(tpl.optionsJson(), unitRng);
                drops.add(new RolledDrop(0, tpl.itemId(), qty, opts, tpl.ownerOnly(), false, 1));
            }
        }
        return drops;
    }

    /**
     * Resolve item box drops:
     * - Group {@code FREE}: each matching row rolls independently against {@code ratePct}.
     * - Named groups (non-FREE): cumulative rate roll selecting at most 1 row per group.
     */
    public static List<RolledDrop> resolveBoxDrops(
            List<ItemRepository.ItemBoxDropTemplate> templates,
            byte playerGender,
            DoubleSupplier unitRng
    ) {
        List<RolledDrop> drops = new ArrayList<>();
        if (templates == null || templates.isEmpty()) {
            return drops;
        }

        Map<String, List<ItemRepository.ItemBoxDropTemplate>> grouped = new LinkedHashMap<>();
        for (ItemRepository.ItemBoxDropTemplate tpl : templates) {
            if (!tpl.active()) {
                continue;
            }
            if (tpl.gender() != -1 && tpl.gender() != playerGender) {
                continue;
            }
            String group = (tpl.groupCode() == null || tpl.groupCode().isBlank()) ? "MAIN" : tpl.groupCode().trim();
            if (GROUP_FREE.equalsIgnoreCase(group)) {
                if ((unitRng.getAsDouble() * 100.0) <= tpl.ratePct()) {
                    long qty = randomRange(tpl.quantityMin(), tpl.quantityMax(), unitRng);
                    drops.add(new RolledDrop(
                            tpl.rewardType(),
                            tpl.itemId(),
                            qty,
                            rollOptions(tpl.optionsJson(), unitRng),
                            true,
                            tpl.broadcast(),
                            1
                    ));
                }
            } else {
                grouped.computeIfAbsent(group, k -> new ArrayList<>()).add(tpl);
            }
        }

        for (List<ItemRepository.ItemBoxDropTemplate> groupRows : grouped.values()) {
            double roll = unitRng.getAsDouble() * 100.0;
            double acc = 0.0;
            for (ItemRepository.ItemBoxDropTemplate tpl : groupRows) {
                acc += tpl.ratePct();
                if (roll <= acc) {
                    long qty = randomRange(tpl.quantityMin(), tpl.quantityMax(), unitRng);
                    drops.add(new RolledDrop(
                            tpl.rewardType(),
                            tpl.itemId(),
                            qty,
                            rollOptions(tpl.optionsJson(), unitRng),
                            true,
                            tpl.broadcast(),
                            1
                    ));
                    break;
                }
            }
        }
        return drops;
    }

    /**
     * Resolve boss drops: {@code FREE} rolls independently, other groups roll cumulatively (at most 1 per group).
     */
    public static List<RolledDrop> resolveBossDrops(
            List<BossRepository.BossDropTemplate> templates,
            DoubleSupplier unitRng
    ) {
        List<RolledDrop> drops = new ArrayList<>();
        if (templates == null || templates.isEmpty()) {
            return drops;
        }
        Map<String, List<BossRepository.BossDropTemplate>> grouped = new LinkedHashMap<>();
        for (BossRepository.BossDropTemplate tpl : templates) {
            if (!tpl.active()) {
                continue;
            }
            String group = (tpl.groupCode() == null || tpl.groupCode().isBlank()) ? GROUP_FREE : tpl.groupCode().trim();
            if (GROUP_FREE.equalsIgnoreCase(group)) {
                if ((unitRng.getAsDouble() * 100.0) <= tpl.ratePct()) {
                    long qty = randomRange(tpl.quantityMin(), tpl.quantityMax(), unitRng);
                    drops.add(new RolledDrop(0, tpl.itemId(), qty, rollOptions(tpl.optionsJson(), unitRng),
                            tpl.ownerOnly(), false, Math.max(1, tpl.dropCount())));
                }
            } else {
                grouped.computeIfAbsent(group, k -> new ArrayList<>()).add(tpl);
            }
        }
        for (List<BossRepository.BossDropTemplate> groupRows : grouped.values()) {
            double roll = unitRng.getAsDouble() * 100.0;
            double acc = 0.0;
            for (BossRepository.BossDropTemplate tpl : groupRows) {
                acc += tpl.ratePct();
                if (roll <= acc) {
                    long qty = randomRange(tpl.quantityMin(), tpl.quantityMax(), unitRng);
                    drops.add(new RolledDrop(0, tpl.itemId(), qty, rollOptions(tpl.optionsJson(), unitRng),
                            tpl.ownerOnly(), false, Math.max(1, tpl.dropCount())));
                    break;
                }
            }
        }
        return drops;
    }

    public static List<ItemOption> rollOptions(String optionsJson, DoubleSupplier unitRng) {
        List<ItemOption> result = new ArrayList<>();
        if (optionsJson == null || optionsJson.isBlank()) {
            return result;
        }
        JsonArray arr = JsonCodec.parseArray(optionsJson);
        for (JsonElement el : arr) {
            if (!el.isJsonArray()) {
                continue;
            }
            JsonArray row = el.getAsJsonArray();
            if (row.size() < 2) {
                continue;
            }
            int optId = JsonCodec.getInt(row.get(0), -1);
            if (optId < 0) {
                continue;
            }
            int min = JsonCodec.getInt(row.get(1), 0);
            int max = row.size() >= 3 ? JsonCodec.getInt(row.get(2), min) : min;
            if (row.size() >= 4) {
                double optRate = row.get(3).getAsDouble();
                if ((unitRng.getAsDouble() * 100.0) > optRate) {
                    continue;
                }
            }
            int param = (int) randomRange(min, max, unitRng);
            result.add(new ItemOption(optId, param));
        }
        return result;
    }

    public static long randomRange(long min, long max, DoubleSupplier unitRng) {
        long lo = Math.min(min, max);
        long hi = Math.max(min, max);
        if (lo == hi) {
            return lo;
        }
        double r = Math.min(0.999999999, Math.max(0.0, unitRng.getAsDouble()));
        return lo + (long) (r * (hi - lo + 1));
    }
}
