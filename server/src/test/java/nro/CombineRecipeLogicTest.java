package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import nro.app.Manager;
import nro.db.repository.common.CombineRepository.CombineRecipeTemplate;
import nro.db.repository.common.CombineRepository.CombineRecipeTier;
import nro.domain.combine.CombineRecipeResolver;
import nro.domain.combine.CombineRecipeResolver.ValidationResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class CombineRecipeLogicTest {

    @AfterEach
    void cleanup() {
        Manager.COMBINE_RECIPES.clear();
    }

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

    @Test
    void resolvesRealRecipeCodesWithTiersAndSafeFallback() {
        List<CombineRecipeTemplate> recipes = new ArrayList<>();
        recipes.add(new CombineRecipeTemplate(
                1, "nang_cap_bong_tai_c2", "bong_tai", "single", "Nâng cấp BT C2", "",
                new int[]{21}, new int[]{42}, (byte) -1, null, 1, true,
                List.of(new CombineRecipeTier(
                        1, 1, 1, "C1->C2", 250_000_000L, 1200, 0, 60.0,
                        "[{\"item_id\":933,\"qty\":9999,\"fail_qty\":99}]", "[]", null, null
                ))
        ));
        recipes.add(new CombineRecipeTemplate(
                5, "pha_le_hoa_trang_bi", "sao_pha_le", "tiered", "Pha lê hóa", "",
                new int[]{21}, new int[]{5}, (byte) -1, null, 10, true,
                List.of(
                        new CombineRecipeTier(10, 5, 1, "Ô 1", 5_000_000L, 10, 0, 50.0, "[]", "[]", null, null),
                        new CombineRecipeTier(11, 5, 2, "Ô 2", 10_000_000L, 20, 0, 25.0, "[]", "[]", null, null)
                )
        ));
        recipes.add(new CombineRecipeTemplate(
                17, "nang_cap_vat_pham", "trang_bi", "tiered", "Nâng cấp vật phẩm", "",
                new int[]{21}, new int[]{42}, (byte) -1, null, 20, true,
                List.of(new CombineRecipeTier(
                        20, 17, 1, "+1", 1_000_000L, 0, 0, 80.0,
                        "[{\"item_id\":223,\"qty\":10},{\"item_id\":987,\"qty\":1}]", "[]", null, null
                ))
        ));
        recipes.add(new CombineRecipeTemplate(
                30, "nhap_ngoc_rong", "ngoc_rong", "tiered", "Nhập Ngọc Rồng", "",
                new int[]{21}, new int[]{42}, (byte) -1, null, 30, true,
                List.of(new CombineRecipeTier(
                        30, 30, 1, "7s->6s", 0L, 0, 0, 100.0,
                        "[{\"item_id\":20,\"qty\":7,\"fail_qty\":1}]", "[]", null, null
                ))
        ));
        Manager.COMBINE_RECIPES.clear();
        Manager.COMBINE_RECIPES.addAll(recipes);

        // nang_cap_bong_tai_c2
        assertEquals(250_000_000L, CombineRecipeResolver.goldCost("nang_cap_bong_tai_c2", 1, 200_000_000L));
        assertEquals(1200, CombineRecipeResolver.gemCost("nang_cap_bong_tai_c2", 1, 1000));
        assertEquals(60.0f, CombineRecipeResolver.successRate("nang_cap_bong_tai_c2", 1, 50f));
        assertEquals(9999, CombineRecipeResolver.materialQty("nang_cap_bong_tai_c2", 1, 933, 5000));
        assertEquals(99, CombineRecipeResolver.materialFailQty("nang_cap_bong_tai_c2", 1, 933, 50));

        // pha_le_hoa_trang_bi (tier 2)
        assertEquals(10_000_000L, CombineRecipeResolver.goldCost("pha_le_hoa_trang_bi", 2, 1L));
        assertEquals(25.0f, CombineRecipeResolver.successRate("pha_le_hoa_trang_bi", 2, 1f));

        // nang_cap_vat_pham (tier 1)
        assertEquals(10, CombineRecipeResolver.materialQty("nang_cap_vat_pham", 1, 223, 5));
        assertEquals(1, CombineRecipeResolver.materialQty("nang_cap_vat_pham", 1, 987, 2));

        // nhap_ngoc_rong (tier 1)
        assertEquals(7, CombineRecipeResolver.materialQty("nhap_ngoc_rong", 1, 20, 5));
        assertEquals(100.0f, CombineRecipeResolver.successRate("nhap_ngoc_rong", 1, 50f));

        // Fallback an toàn khi mã không tồn tại
        assertEquals(123_456L, CombineRecipeResolver.goldCost("khong_ton_tai", 1, 123_456L));
        assertEquals(777, CombineRecipeResolver.gemCost("khong_ton_tai", 1, 777));
        assertEquals(42.5f, CombineRecipeResolver.successRate("khong_ton_tai", 1, 42.5f));
        assertEquals(9, CombineRecipeResolver.materialQty("khong_ton_tai", 1, 999, 9));
    }
}
