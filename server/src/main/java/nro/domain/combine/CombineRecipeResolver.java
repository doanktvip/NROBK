package nro.domain.combine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import nro.app.Manager;
import nro.db.codec.JsonCodec;
import nro.db.repository.common.CombineRepository;

/**
 * Pure, unit-testable resolver & validator for {@code combine_recipes} and {@code combine_recipe_tiers}.
 */
public final class CombineRecipeResolver {

    private CombineRecipeResolver() {
    }

    public record ValidationResult(boolean valid, String reason) {
        public static ValidationResult ok() {
            return new ValidationResult(true, "");
        }

        public static ValidationResult fail(String reason) {
            return new ValidationResult(false, reason);
        }
    }

    public static CombineRepository.CombineRecipeTemplate findByCode(String code) {
        return findByCode(Manager.COMBINE_RECIPES, code);
    }

    public static CombineRepository.CombineRecipeTemplate findByCode(
            List<CombineRepository.CombineRecipeTemplate> recipes,
            String code
    ) {
        if (recipes == null || code == null) {
            return null;
        }
        for (CombineRepository.CombineRecipeTemplate r : recipes) {
            if (r.active() && code.equalsIgnoreCase(r.code())) {
                return r;
            }
        }
        return null;
    }

    public static List<CombineRepository.CombineRecipeTemplate> findByNpcAndMap(
            List<CombineRepository.CombineRecipeTemplate> recipes,
            int npcId,
            int mapId,
            byte planet
    ) {
        List<CombineRepository.CombineRecipeTemplate> out = new ArrayList<>();
        if (recipes == null) {
            return out;
        }
        for (CombineRepository.CombineRecipeTemplate r : recipes) {
            if (!r.active()) {
                continue;
            }
            if (r.planetFilter() != -1 && r.planetFilter() != planet) {
                continue;
            }
            if (r.npcIds().length > 0 && !contains(r.npcIds(), npcId)) {
                continue;
            }
            if (r.mapIds().length > 0 && !contains(r.mapIds(), mapId)) {
                continue;
            }
            out.add(r);
        }
        return out;
    }

    public static CombineRepository.CombineRecipeTier findTier(
            CombineRepository.CombineRecipeTemplate recipe,
            int tierNumber
    ) {
        if (recipe == null || recipe.tiers() == null) {
            return null;
        }
        for (CombineRepository.CombineRecipeTier t : recipe.tiers()) {
            if (t.tier() == tierNumber) {
                return t;
            }
        }
        return recipe.tiers().isEmpty() ? null : recipe.tiers().get(0);
    }

    public static ValidationResult validateCurrency(
            CombineRepository.CombineRecipeTier tier,
            long playerGold,
            int playerGem,
            int playerRuby
    ) {
        if (tier == null) {
            return ValidationResult.fail("Không tìm thấy cấp công thức phù hợp");
        }
        if (playerGold < tier.goldCost()) {
            return ValidationResult.fail("Không đủ vàng");
        }
        if (playerGem < tier.gemCost()) {
            return ValidationResult.fail("Không đủ ngọc xanh");
        }
        if (playerRuby < tier.rubyCost()) {
            return ValidationResult.fail("Không đủ hồng ngọc");
        }
        return ValidationResult.ok();
    }

    public static CombineRepository.CombineRecipeTier resolveTier(String code, int tierNumber) {
        return resolveTier(Manager.COMBINE_RECIPES, code, tierNumber);
    }

    public static CombineRepository.CombineRecipeTier resolveTier(
            List<CombineRepository.CombineRecipeTemplate> recipes,
            String code,
            int tierNumber
    ) {
        CombineRepository.CombineRecipeTemplate recipe = findByCode(recipes, code);
        return recipe != null ? findTier(recipe, tierNumber) : null;
    }

    public static long goldCost(String code, int tierNumber, long fallback) {
        CombineRepository.CombineRecipeTier tier = resolveTier(code, tierNumber);
        return tier != null ? tier.goldCost() : fallback;
    }

    public static int gemCost(String code, int tierNumber, int fallback) {
        CombineRepository.CombineRecipeTier tier = resolveTier(code, tierNumber);
        return tier != null ? tier.gemCost() : fallback;
    }

    public static int rubyCost(String code, int tierNumber, int fallback) {
        CombineRepository.CombineRecipeTier tier = resolveTier(code, tierNumber);
        return tier != null ? tier.rubyCost() : fallback;
    }

    public static float successRate(String code, int tierNumber, float fallback) {
        CombineRepository.CombineRecipeTier tier = resolveTier(code, tierNumber);
        return tier != null ? (float) tier.successRate() : fallback;
    }

    public static int materialQty(String code, int tierNumber, int itemId, int fallback) {
        return materialField(resolveTier(code, tierNumber), itemId, "qty", fallback);
    }

    public static int materialFailQty(String code, int tierNumber, int itemId, int fallback) {
        return materialField(resolveTier(code, tierNumber), itemId, "fail_qty", fallback);
    }

    public static int materialField(
            CombineRepository.CombineRecipeTier tier,
            int itemId,
            String field,
            int fallback
    ) {
        if (tier == null || tier.materialsJson() == null || tier.materialsJson().isBlank()) {
            return fallback;
        }
        JsonArray arr = JsonCodec.parseArray(tier.materialsJson());
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject obj = el.getAsJsonObject();
            if (JsonCodec.getInt(obj.get("item_id"), -1) == itemId) {
                return JsonCodec.getInt(obj.get(field), fallback);
            }
        }
        return fallback;
    }

    public static int materialGroupQty(String code, int tierNumber, String group, int fallback) {
        return materialGroupField(resolveTier(code, tierNumber), group, "qty", fallback);
    }

    public static int materialGroupFailQty(String code, int tierNumber, String group, int fallback) {
        return materialGroupField(resolveTier(code, tierNumber), group, "fail_qty", fallback);
    }

    public static int materialGroupField(
            CombineRepository.CombineRecipeTier tier,
            String group,
            String field,
            int fallback
    ) {
        if (tier == null || group == null || tier.materialsJson() == null || tier.materialsJson().isBlank()) {
            return fallback;
        }
        JsonArray arr = JsonCodec.parseArray(tier.materialsJson());
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject obj = el.getAsJsonObject();
            String g = JsonCodec.getString(obj.get("group"), "");
            if (group.equalsIgnoreCase(g)) {
                return JsonCodec.getInt(obj.get(field), fallback);
            }
        }
        return fallback;
    }

    public static int resultQty(String code, int tierNumber, int itemId, int fallback) {
        CombineRepository.CombineRecipeTier tier = resolveTier(code, tierNumber);
        if (tier == null || tier.resultsJson() == null || tier.resultsJson().isBlank()) {
            return fallback;
        }
        JsonArray arr = JsonCodec.parseArray(tier.resultsJson());
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject obj = el.getAsJsonObject();
            if (JsonCodec.getInt(obj.get("item_id"), -1) == itemId) {
                return JsonCodec.getInt(obj.get("qty"), fallback);
            }
        }
        return fallback;
    }

    public static boolean rollSuccess(CombineRepository.CombineRecipeTier tier, double unitRoll) {
        if (tier == null) {
            return false;
        }
        return (unitRoll * 100.0) <= tier.successRate();
    }

    private static boolean contains(int[] arr, int target) {
        for (int v : arr) {
            if (v == target) {
                return true;
            }
        }
        return false;
    }
}
