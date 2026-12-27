package nro.domain.combine;

import java.util.ArrayList;
import java.util.List;
import nro.app.Manager;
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
