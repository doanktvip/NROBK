package nro.db.repository.common;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nro.db.codec.JsonCodec;
import nro.domain.player.system.Template.AchievementTemplate;
import nro.domain.task.BadgesTaskTemplate;
import nro.domain.task.ClanTaskTemplate;
import nro.domain.task.SideTaskTemplate;
import nro.domain.task.SubTaskMain;
import nro.domain.task.TaskMain;

/**
 * Repository for task/achievement tables in {@code nrobakhi_common}:
 * {@code task_main_template}, {@code task_sub_template}, {@code task_reward},
 * {@code side_task_template}, {@code task_badges_template}, {@code clan_task_template},
 * {@code achievement_template} (plus Group B tables: {@code planet_terms},
 * {@code daily_task_reward}, {@code task_kol_template}, {@code kol_monthly_boxes}).
 */
public final class TaskRepository {

    private static final String SELECT_TASK_MAIN =
            "SELECT id, code, name, detail FROM task_main_template WHERE is_active = 1 ORDER BY id";

    private static final String SELECT_TASK_SUB =
            "SELECT id, task_main_id, step, name, notify, objective_type, max_count, by_planet "
            + "FROM task_sub_template ORDER BY task_main_id, step";

    private static final String SELECT_TASK_REWARD =
            "SELECT task_main_id, reward_type, amount FROM task_reward ORDER BY task_main_id, id";

    private static final String SELECT_SIDE_TASKS =
            "SELECT id, name, max_count_lv1, max_count_lv2, max_count_lv3, max_count_lv4, max_count_lv5 "
            + "FROM side_task_template WHERE is_active = 1 ORDER BY id";

    private static final String SELECT_BADGES_TASKS =
            "SELECT id, name, maxCount, id_item FROM task_badges_template ORDER BY id";

    private static final String SELECT_CLAN_TASKS =
            "SELECT id, name, max_count_lv1, max_count_lv2, max_count_lv3, max_count_lv4, max_count_lv5 "
            + "FROM clan_task_template WHERE is_active = 1 ORDER BY id";

    private static final String SELECT_ACHIEVEMENTS =
            "SELECT info1, info2, money, max_count FROM achievement_template ORDER BY id";

    private static final String SELECT_PLANET_TERMS =
            "SELECT planet, token, value FROM planet_terms ORDER BY planet, token";

    private static final String SELECT_DAILY_TASK_REWARDS =
            "SELECT id, task_kind, difficulty_level, reward_type, item_id, min_amount, max_amount, rate "
            + "FROM daily_task_reward ORDER BY task_kind, difficulty_level, id";

    private static final String SELECT_TASK_KOL =
            "SELECT id, sort_order, info, objective_type, params_json, max_count, normal_rewards_json, vip_rewards_json, is_active "
            + "FROM task_kol_template WHERE is_active = 1 ORDER BY sort_order, id";

    private static final String SELECT_KOL_MONTHLY_BOXES =
            "SELECT month, normal_box_item_id, vip_box_item_id FROM kol_monthly_boxes ORDER BY month";

    public record PlanetTerm(byte planet, String token, String value) {
    }

    public record DailyTaskRewardTemplate(
            int id,
            String taskKind,
            int difficultyLevel,
            String rewardType,
            Integer itemId,
            long minAmount,
            long maxAmount,
            double rate
    ) {
    }

    public record KolTaskTemplate(
            int id,
            int sortOrder,
            String info,
            String objectiveType,
            String paramsJson,
            int maxCount,
            String normalRewardsJson,
            String vipRewardsJson,
            boolean active
    ) {
    }

    public record KolMonthlyBox(
            int month,
            int normalBoxItemId,
            int vipBoxItemId
    ) {
    }

    private TaskRepository() {
    }

    public static List<TaskMain> loadMainTasks(Connection commonCon) throws SQLException {
        Map<Integer, TaskMain> taskMap = new LinkedHashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_TASK_MAIN);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                TaskMain task = new TaskMain();
                task.id = rs.getInt("id");
                task.code = rs.getString("code");
                task.name = rs.getString("name");
                task.detail = rs.getString("detail");
                taskMap.put(task.id, task);
            }
        }
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_TASK_SUB);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                TaskMain task = taskMap.get(rs.getInt("task_main_id"));
                if (task == null) {
                    continue;
                }
                SubTaskMain subTask = new SubTaskMain();
                subTask.step = rs.getInt("step");
                subTask.name = rs.getString("name");
                subTask.notify = rs.getString("notify");
                subTask.objectiveType = rs.getString("objective_type");
                long rawMaxCount = rs.getLong("max_count");
                subTask.maxCount = (short) Math.min(rawMaxCount, Short.MAX_VALUE);
                applyByPlanetJson(subTask, rs.getString("by_planet"));
                task.subTasks.add(subTask);
            }
        }
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_TASK_REWARD);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                TaskMain task = taskMap.get(rs.getInt("task_main_id"));
                if (task != null) {
                    task.rewards.add(new TaskMain.TaskReward(
                            rs.getString("reward_type"),
                            rs.getLong("amount")));
                }
            }
        }
        return new ArrayList<>(taskMap.values());
    }

    public static List<SideTaskTemplate> loadSideTasks(Connection commonCon) throws SQLException {
        List<SideTaskTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_SIDE_TASKS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                SideTaskTemplate sideTask = new SideTaskTemplate();
                sideTask.id = rs.getInt("id");
                sideTask.name = rs.getString("name");
                fillRange(sideTask.count[0], rs.getString("max_count_lv1"));
                fillRange(sideTask.count[1], rs.getString("max_count_lv2"));
                fillRange(sideTask.count[2], rs.getString("max_count_lv3"));
                fillRange(sideTask.count[3], rs.getString("max_count_lv4"));
                fillRange(sideTask.count[4], rs.getString("max_count_lv5"));
                list.add(sideTask);
            }
        }
        return list;
    }

    public static List<BadgesTaskTemplate> loadBadgesTasks(Connection commonCon) throws SQLException {
        List<BadgesTaskTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_BADGES_TASKS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BadgesTaskTemplate tpl = new BadgesTaskTemplate();
                tpl.id = rs.getInt("id");
                tpl.name = rs.getString("name");
                tpl.count = rs.getInt("maxCount");
                tpl.idbadgesReward = rs.getInt("id_item");
                list.add(tpl);
            }
        }
        return list;
    }

    public static List<ClanTaskTemplate> loadClanTasks(Connection commonCon) throws SQLException {
        List<ClanTaskTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_CLAN_TASKS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ClanTaskTemplate clanTask = new ClanTaskTemplate();
                clanTask.id = rs.getInt("id");
                clanTask.name = rs.getString("name");
                fillRange(clanTask.count[0], rs.getString("max_count_lv1"));
                fillRange(clanTask.count[1], rs.getString("max_count_lv2"));
                fillRange(clanTask.count[2], rs.getString("max_count_lv3"));
                fillRange(clanTask.count[3], rs.getString("max_count_lv4"));
                fillRange(clanTask.count[4], rs.getString("max_count_lv5"));
                list.add(clanTask);
            }
        }
        return list;
    }

    public static List<AchievementTemplate> loadAchievements(Connection commonCon) throws SQLException {
        List<AchievementTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_ACHIEVEMENTS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new AchievementTemplate(
                        rs.getString("info1"),
                        rs.getString("info2"),
                        rs.getInt("money"),
                        rs.getLong("max_count")));
            }
        }
        return list;
    }

    /**
     * Group B: Load {@code planet_terms} grouped by planet (0: TD, 1: NM, 2: XD).
     */
    public static Map<Byte, Map<String, String>> loadPlanetTerms(Connection commonCon) throws SQLException {
        Map<Byte, Map<String, String>> byPlanet = new LinkedHashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_PLANET_TERMS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                byte planet = rs.getByte("planet");
                String token = rs.getString("token");
                String value = rs.getString("value");
                byPlanet.computeIfAbsent(planet, k -> new LinkedHashMap<>()).put(token, value);
            }
        }
        return byPlanet;
    }

    /**
     * Group B: Load {@code daily_task_reward}.
     */
    public static List<DailyTaskRewardTemplate> loadDailyTaskRewards(Connection commonCon) throws SQLException {
        List<DailyTaskRewardTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_DAILY_TASK_REWARDS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int rawItemId = rs.getInt("item_id");
                Integer itemId = rs.wasNull() ? null : rawItemId;
                list.add(new DailyTaskRewardTemplate(
                        rs.getInt("id"),
                        rs.getString("task_kind"),
                        rs.getInt("difficulty_level"),
                        rs.getString("reward_type"),
                        itemId,
                        rs.getLong("min_amount"),
                        rs.getLong("max_amount"),
                        rs.getDouble("rate")
                ));
            }
        }
        return list;
    }

    /**
     * Group B: Load {@code task_kol_template}.
     */
    public static List<KolTaskTemplate> loadKolTasks(Connection commonCon) throws SQLException {
        List<KolTaskTemplate> list = new ArrayList<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_TASK_KOL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new KolTaskTemplate(
                        rs.getInt("id"),
                        rs.getInt("sort_order"),
                        rs.getString("info"),
                        rs.getString("objective_type"),
                        rs.getString("params_json"),
                        rs.getInt("max_count"),
                        rs.getString("normal_rewards_json"),
                        rs.getString("vip_rewards_json"),
                        rs.getBoolean("is_active")
                ));
            }
        }
        return list;
    }

    /**
     * Group B: Load {@code kol_monthly_boxes}.
     */
    public static Map<Integer, KolMonthlyBox> loadKolMonthlyBoxes(Connection commonCon) throws SQLException {
        Map<Integer, KolMonthlyBox> map = new LinkedHashMap<>();
        try (PreparedStatement ps = commonCon.prepareStatement(SELECT_KOL_MONTHLY_BOXES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                KolMonthlyBox box = new KolMonthlyBox(
                        rs.getInt("month"),
                        rs.getInt("normal_box_item_id"),
                        rs.getInt("vip_box_item_id")
                );
                map.put(box.month(), box);
            }
        }
        return map;
    }

    private static void fillRange(int[] target, String raw) {
        if (raw == null || !raw.contains("-")) {
            return;
        }
        String[] parts = raw.split("-");
        target[0] = Integer.parseInt(parts[0].trim());
        target[1] = Integer.parseInt(parts[1].trim());
    }

    private static void applyByPlanetJson(SubTaskMain subTask, String byPlanetJson) {
        subTask.byPlanetJson = byPlanetJson;
        if (byPlanetJson == null || byPlanetJson.isBlank()) {
            return;
        }
        JsonObject root = JsonCodec.parseObject(byPlanetJson);
        if (root.isEmpty()) {
            return;
        }
        fillPlanetValues(root.get("npc_id"), subTask.npcIdsByPlanet);
        fillPlanetValues(root.get("map_id"), subTask.mapIdsByPlanet);
        fillPlanetValues(root.get("target_id"), subTask.targetIdsByPlanet);
        fillPlanetValues(root.get("item_id"), subTask.itemIdsByPlanet);

        if (subTask.npcIdsByPlanet[0] >= 0) {
            subTask.npcId = (byte) subTask.npcIdsByPlanet[0];
        }
        if (subTask.mapIdsByPlanet[0] >= 0) {
            subTask.mapId = (short) subTask.mapIdsByPlanet[0];
        }
    }

    private static void fillPlanetValues(JsonElement rawValue, int[] targetByPlanet) {
        if (rawValue == null || rawValue.isJsonNull()) {
            return;
        }
        if (rawValue.isJsonObject()) {
            JsonObject obj = rawValue.getAsJsonObject();
            for (int p = 0; p < targetByPlanet.length; p++) {
                JsonElement val = obj.get(String.valueOf(p));
                if (val != null && !val.isJsonNull()) {
                    targetByPlanet[p] = JsonCodec.getInt(val, -1);
                }
            }
        } else {
            int single = JsonCodec.getInt(rawValue, -1);
            Arrays.fill(targetByPlanet, single);
        }
    }
}
