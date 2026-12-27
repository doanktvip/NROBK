package nro.db.repository.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nro.db.codec.JsonCodec;

/**
 * Repository for {@code combine_recipes} and {@code combine_recipe_tiers} in {@code nrobakhi_common}.
 */
public final class CombineRepository {

    private static final String SELECT_RECIPES =
            "SELECT id, code, group_code, recipe_type, name, description, npc_ids_json, map_ids_json, "
            + "planet_filter, requirements_json, sort_order, is_active "
            + "FROM combine_recipes WHERE is_active = 1 ORDER BY sort_order, id";

    private static final String SELECT_TIERS =
            "SELECT id, recipe_id, tier, label, gold_cost, gem_cost, ruby_cost, success_rate, "
            + "materials_json, results_json, fail_penalty_json, extra_json "
            + "FROM combine_recipe_tiers ORDER BY recipe_id, tier, id";

    private CombineRepository() {
    }

    public record CombineRecipeTier(
            int id,
            int recipeId,
            int tier,
            String label,
            long goldCost,
            int gemCost,
            int rubyCost,
            double successRate,
            String materialsJson,
            String resultsJson,
            String failPenaltyJson,
            String extraJson
    ) {
    }

    public record CombineRecipeTemplate(
            int id,
            String code,
            String groupCode,
            String recipeType,
            String name,
            String description,
            int[] npcIds,
            int[] mapIds,
            byte planetFilter,
            String requirementsJson,
            int sortOrder,
            boolean active,
            List<CombineRecipeTier> tiers
    ) {
    }

    /**
     * Group C: Load {@code combine_recipes} and {@code combine_recipe_tiers}.
     */
    public static List<CombineRecipeTemplate> loadCombineRecipes(Connection commonCon) throws SQLException {
        Map<Integer, List<CombineRecipeTier>> tiersByRecipe = new LinkedHashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_TIERS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CombineRecipeTier tier = new CombineRecipeTier(
                        rs.getInt("id"),
                        rs.getInt("recipe_id"),
                        rs.getInt("tier"),
                        rs.getString("label"),
                        rs.getLong("gold_cost"),
                        rs.getInt("gem_cost"),
                        rs.getInt("ruby_cost"),
                        rs.getDouble("success_rate"),
                        rs.getString("materials_json"),
                        rs.getString("results_json"),
                        rs.getString("fail_penalty_json"),
                        rs.getString("extra_json")
                );
                tiersByRecipe.computeIfAbsent(tier.recipeId(), k -> new ArrayList<>()).add(tier);
            }
        }

        List<CombineRecipeTemplate> recipes = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_RECIPES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                recipes.add(new CombineRecipeTemplate(
                        id,
                        rs.getString("code"),
                        rs.getString("group_code"),
                        rs.getString("recipe_type"),
                        rs.getString("name"),
                        rs.getString("description"),
                        JsonCodec.parseIntArray(rs.getString("npc_ids_json")),
                        JsonCodec.parseIntArray(rs.getString("map_ids_json")),
                        rs.getByte("planet_filter"),
                        rs.getString("requirements_json"),
                        rs.getInt("sort_order"),
                        rs.getBoolean("is_active"),
                        List.copyOf(tiersByRecipe.getOrDefault(id, List.of()))
                ));
            }
        }
        return recipes;
    }
}
