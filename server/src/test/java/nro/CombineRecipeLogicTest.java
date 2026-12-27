package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import nro.db.repository.common.CombineRepository.CombineRecipeTemplate;
import nro.db.repository.common.CombineRepository.CombineRecipeTier;
import nro.domain.combine.CombineRecipeResolver;
import nro.domain.combine.CombineRecipeResolver.ValidationResult;
import org.junit.jupiter.api.Test;

class CombineRecipeLogicTest {

    private CombineRecipeTemplate sampleRecipe() {
        CombineRecipeTier tier1 = new CombineRecipeTier(
                1, 10, 1, "Cấp 1", 10_000_000L, 50, 10, 75.0, "[]", "[]", null, null
        );
        CombineRecipeTier tier2 = new CombineRecipeTier(
                2, 10, 2, "Cấp 2", 50_000_000L, 200, 0, 40.0, "[]", "[]", null, null
        );
        return new CombineRecipeTemplate(
                10, "PHA_LE_HOA", "equip", "tiered", "Pha lê hóa", "",
                new int[]{21}, new int[]{5}, (byte) -1, null, 1, true,
                List.of(tier1, tier2)
        );
    }

    @Test
    void findsRecipeByCodeNpcAndMap() {
        List<CombineRecipeTemplate> list = List.of(sampleRecipe());
        assertNotNull(CombineRecipeResolver.findByCode(list, "pha_le_hoa"));
        assertNull(CombineRecipeResolver.findByCode(list, "UNKNOWN"));

        assertEquals(1, CombineRecipeResolver.findByNpcAndMap(list, 21, 5, (byte) 0).size());
        assertEquals(0, CombineRecipeResolver.findByNpcAndMap(list, 99, 5, (byte) 0).size());
        assertEquals(0, CombineRecipeResolver.findByNpcAndMap(list, 21, 99, (byte) 0).size());
    }

    @Test
    void validatesCurrencyAndSuccessRateFromTier() {
        CombineRecipeTemplate recipe = sampleRecipe();
        CombineRecipeTier tier1 = CombineRecipeResolver.findTier(recipe, 1);
        assertNotNull(tier1);

        assertTrue(CombineRecipeResolver.validateCurrency(tier1, 10_000_000L, 50, 10).valid());
        ValidationResult lowGold = CombineRecipeResolver.validateCurrency(tier1, 9_999_999L, 50, 10);
        assertFalse(lowGold.valid());
        assertTrue(lowGold.reason().contains("vàng"));

        assertFalse(CombineRecipeResolver.validateCurrency(tier1, 20_000_000L, 10, 10).valid());
        assertFalse(CombineRecipeResolver.validateCurrency(tier1, 20_000_000L, 50, 5).valid());

        assertTrue(CombineRecipeResolver.rollSuccess(tier1, 0.74));
        assertFalse(CombineRecipeResolver.rollSuccess(tier1, 0.76));
    }
}
