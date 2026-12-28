package nro.domain.player;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nro.app.Manager;
import nro.db.codec.JsonCodec;
import nro.db.repository.common.TaskRepository;

/**
 * Player monthly KOL quest progress backed dynamically by {@code Manager.KOL_TASKS_TEMPLATE}
 * and {@code Manager.KOL_MONTHLY_BOXES}, while retaining full backward compatibility with
 * legacy {@code player.kol_task_data} JSON fields.
 *
 * @author By Mr Blue
 */
public class KOLProgressData {

    // Dynamic monthly state (persisted in player.kol_task_data JSON)
    public String month;
    public Map<Integer, Long> progressByTaskId;
    public Set<Integer> claimedNormalIds;
    public Set<Integer> claimedVipIds;
    public boolean vipUnlocked;
    public int vipPurchaseCount;

    // Legacy counters retained for backward compatibility with older player.kol_task_data rows
    public int kolQuestStage;
    public int kolVIPQuestStage;
    public long destronGas70CompletionCount;
    public long martialArtsTournamentWins;
    public long dailySuperHardQuestCompletionCount;
    public long bossBabyDefeatParticipationCount;
    public long monsterKillCountAutoTrain;

    public KOLProgressData() {
        this.month = null;
        this.progressByTaskId = new LinkedHashMap<>();
        this.claimedNormalIds = new LinkedHashSet<>();
        this.claimedVipIds = new LinkedHashSet<>();
        this.vipUnlocked = false;
        this.vipPurchaseCount = 0;
        this.kolQuestStage = 1;
        this.kolVIPQuestStage = 1;
        this.destronGas70CompletionCount = 0;
        this.martialArtsTournamentWins = 0;
        this.dailySuperHardQuestCompletionCount = 0;
        this.bossBabyDefeatParticipationCount = 0;
        this.monsterKillCountAutoTrain = 0;
    }

    public void ensureInitialized() {
        if (this.progressByTaskId == null) {
            this.progressByTaskId = new LinkedHashMap<>();
        }
        if (this.claimedNormalIds == null) {
            this.claimedNormalIds = new LinkedHashSet<>();
        }
        if (this.claimedVipIds == null) {
            this.claimedVipIds = new LinkedHashSet<>();
        }
        if (this.kolQuestStage < 1) {
            this.kolQuestStage = 1;
        }
        if (this.kolVIPQuestStage < 1) {
            this.kolVIPQuestStage = 1;
        }
    }

    public void ensureCurrentMonth() {
        ensureCurrentMonth(YearMonth.now());
    }

    public void ensureCurrentMonth(YearMonth now) {
        ensureInitialized();
        String currentMonth = (now != null ? now : YearMonth.now()).toString();
        if (this.month == null || this.month.isBlank()) {
            this.month = currentMonth;
            migrateLegacyClaimsIfNeeded();
            return;
        }
        if (!currentMonth.equals(this.month)) {
            resetForMonth(currentMonth);
        }
    }

    public void resetForMonth(String targetMonth) {
        ensureInitialized();
        this.month = (targetMonth != null && !targetMonth.isBlank()) ? targetMonth : YearMonth.now().toString();
        this.progressByTaskId.clear();
        this.claimedNormalIds.clear();
        this.claimedVipIds.clear();
        this.vipUnlocked = false;
        this.kolQuestStage = 1;
        this.kolVIPQuestStage = 1;
        this.destronGas70CompletionCount = 0;
        this.martialArtsTournamentWins = 0;
        this.dailySuperHardQuestCompletionCount = 0;
        this.bossBabyDefeatParticipationCount = 0;
        this.monsterKillCountAutoTrain = 0;
    }

    public void unlockVip() {
        ensureCurrentMonth();
        this.vipUnlocked = true;
    }

    public void onObjectiveProgress(String objectiveType, Map<String, Object> context, long delta) {
        onObjectiveProgress(Manager.KOL_TASKS_TEMPLATE, objectiveType, context, delta, YearMonth.now());
    }

    public void onObjectiveProgress(
            List<TaskRepository.KolTaskTemplate> templates,
            String objectiveType,
            Map<String, Object> context,
            long delta,
            YearMonth now
    ) {
        if (delta <= 0 || objectiveType == null || objectiveType.isBlank()) {
            return;
        }
        ensureCurrentMonth(now);
        updateLegacyMirrors(objectiveType, context, delta);

        if (templates == null || templates.isEmpty()) {
            return;
        }
        for (TaskRepository.KolTaskTemplate tpl : templates) {
            if (tpl == null || !tpl.active()) {
                continue;
            }
            if (!objectiveType.equalsIgnoreCase(tpl.objectiveType())) {
                continue;
            }
            if (matchesParams(tpl.paramsJson(), context)) {
                long prev = this.progressByTaskId.getOrDefault(tpl.id(), 0L);
                this.progressByTaskId.put(tpl.id(), prev + delta);
            }
        }
    }

    public long getProgress(int taskId) {
        ensureCurrentMonth();
        return this.progressByTaskId.getOrDefault(taskId, 0L);
    }

    public boolean isClaimed(int taskId, boolean vip) {
        ensureCurrentMonth();
        return vip ? this.claimedVipIds.contains(taskId) : this.claimedNormalIds.contains(taskId);
    }

    public void markClaimed(int taskId, boolean vip) {
        ensureCurrentMonth();
        if (vip) {
            this.claimedVipIds.add(taskId);
            this.kolVIPQuestStage = Math.max(this.kolVIPQuestStage, taskId + 1);
        } else {
            this.claimedNormalIds.add(taskId);
            this.kolQuestStage = Math.max(this.kolQuestStage, taskId + 1);
        }
    }

    public List<TaskRepository.KolTaskTemplate> getTemplates() {
        return Manager.KOL_TASKS_TEMPLATE;
    }

    public TaskRepository.KolTaskTemplate getCurrentTemplate(boolean vip) {
        return getNextUnclaimedTemplate(Manager.KOL_TASKS_TEMPLATE, vip);
    }

    public TaskRepository.KolTaskTemplate getNextUnclaimedTemplate(List<TaskRepository.KolTaskTemplate> templates, boolean vip) {
        ensureCurrentMonth();
        if (templates == null || templates.isEmpty()) {
            return null;
        }
        Set<Integer> claimed = vip ? this.claimedVipIds : this.claimedNormalIds;
        return templates.stream()
                .filter(t -> t != null && t.active())
                .sorted(Comparator.comparingInt(TaskRepository.KolTaskTemplate::sortOrder)
                        .thenComparingInt(TaskRepository.KolTaskTemplate::id))
                .filter(t -> !claimed.contains(t.id()))
                .findFirst()
                .orElse(null);
    }

    public int getMonthlyBoxItemId(int monthValue, boolean vip) {
        TaskRepository.KolMonthlyBox box = Manager.KOL_MONTHLY_BOXES.get(monthValue);
        if (box == null) {
            return -1;
        }
        return vip ? box.vipBoxItemId() : box.normalBoxItemId();
    }

    public int getCurrentMonthBoxItemId(boolean vip) {
        return getMonthlyBoxItemId(LocalDate.now().getMonthValue(), vip);
    }

    public void copyFrom(KOLProgressData src) {
        ensureInitialized();
        if (src == null) {
            return;
        }
        src.ensureInitialized();
        this.month = src.month;
        this.progressByTaskId.clear();
        this.progressByTaskId.putAll(src.progressByTaskId);
        this.claimedNormalIds.clear();
        this.claimedNormalIds.addAll(src.claimedNormalIds);
        this.claimedVipIds.clear();
        this.claimedVipIds.addAll(src.claimedVipIds);
        this.vipUnlocked = src.vipUnlocked;
        this.vipPurchaseCount = src.vipPurchaseCount;
        this.kolQuestStage = src.kolQuestStage;
        this.kolVIPQuestStage = src.kolVIPQuestStage;
        this.destronGas70CompletionCount = src.destronGas70CompletionCount;
        this.martialArtsTournamentWins = src.martialArtsTournamentWins;
        this.dailySuperHardQuestCompletionCount = src.dailySuperHardQuestCompletionCount;
        this.bossBabyDefeatParticipationCount = src.bossBabyDefeatParticipationCount;
        this.monsterKillCountAutoTrain = src.monsterKillCountAutoTrain;
    }

    public KOLProgressData snapshot() {
        ensureCurrentMonth();
        KOLProgressData copy = new KOLProgressData();
        copy.copyFrom(this);
        return copy;
    }

    private void migrateLegacyClaimsIfNeeded() {
        if (this.claimedNormalIds.isEmpty() && this.kolQuestStage > 1) {
            for (int id = 1; id < this.kolQuestStage; id++) {
                this.claimedNormalIds.add(id);
            }
        }
        if (this.claimedVipIds.isEmpty() && this.kolVIPQuestStage > 1) {
            for (int id = 1; id < this.kolVIPQuestStage; id++) {
                this.claimedVipIds.add(id);
            }
        }
    }

    private void updateLegacyMirrors(String objectiveType, Map<String, Object> context, long delta) {
        String normalized = objectiveType.toUpperCase();
        switch (normalized) {
            case "KILL_MOB" -> this.monsterKillCountAutoTrain += delta;
            case "PVP_WIN" -> {
                String mode = contextString(context, "mode");
                if (mode.isEmpty() || "DHVT".equalsIgnoreCase(mode)) {
                    this.martialArtsTournamentWins += delta;
                }
            }
            case "COMPLETE_TASK" -> {
                String taskKind = contextString(context, "task_kind");
                int level = contextInt(context, "level", 0);
                if ("SIDE".equalsIgnoreCase(taskKind) && level >= 4) {
                    this.dailySuperHardQuestCompletionCount += delta;
                }
            }
            case "CLEAR_DUNGEON" -> {
                String dungeon = normalizeDungeon(contextString(context, "dungeon"));
                int level = contextInt(context, "level", 0);
                if ("KHI_GAS".equals(dungeon) && level >= 70) {
                    this.destronGas70CompletionCount += delta;
                }
            }
            case "KILL_BOSS" -> {
                String bossCode = contextString(context, "boss_code");
                if ("BABY".equalsIgnoreCase(bossCode)) {
                    this.bossBabyDefeatParticipationCount += delta;
                }
            }
            default -> {
            }
        }
    }

    public static boolean matchesParams(String paramsJson, Map<String, Object> context) {
        if (paramsJson == null || paramsJson.isBlank()) {
            return true;
        }
        JsonObject params = JsonCodec.parseObject(paramsJson);
        if (params.isEmpty()) {
            return true;
        }
        for (Map.Entry<String, JsonElement> entry : params.entrySet()) {
            String key = entry.getKey();
            JsonElement expected = entry.getValue();
            if (expected == null || expected.isJsonNull()) {
                continue;
            }
            switch (key) {
                case "task_kind" -> {
                    String want = JsonCodec.getString(expected, "");
                    if (!want.isEmpty() && !want.equalsIgnoreCase(contextString(context, "task_kind"))) {
                        return false;
                    }
                }
                case "min_level" -> {
                    int minLevel = JsonCodec.getInt(expected, 0);
                    if (contextInt(context, "level", 0) < minLevel) {
                        return false;
                    }
                }
                case "dungeon" -> {
                    String want = normalizeDungeon(JsonCodec.getString(expected, ""));
                    String actual = normalizeDungeon(contextString(context, "dungeon"));
                    if (!want.isEmpty() && !want.equals(actual)) {
                        return false;
                    }
                }
                case "require_win" -> {
                    if (JsonCodec.getBoolean(expected, false) && !contextBool(context, "win", true)) {
                        return false;
                    }
                }
                case "boss_group" -> {
                    String want = JsonCodec.getString(expected, "");
                    String actual = contextString(context, "boss_group");
                    if (!want.isEmpty() && !want.equalsIgnoreCase(actual)) {
                        return false;
                    }
                }
                case "boss_id" -> {
                    int want = JsonCodec.getInt(expected, 0);
                    if (contextInt(context, "boss_id", Integer.MIN_VALUE) != want) {
                        return false;
                    }
                }
                case "mode" -> {
                    String want = JsonCodec.getString(expected, "");
                    if (!want.isEmpty() && !want.equalsIgnoreCase(contextString(context, "mode"))) {
                        return false;
                    }
                }
                case "mob_id" -> {
                    int want = JsonCodec.getInt(expected, -1);
                    if (want >= 0 && contextInt(context, "mob_id", Integer.MIN_VALUE) != want) {
                        return false;
                    }
                }
                case "map_id" -> {
                    int want = JsonCodec.getInt(expected, -1);
                    if (want >= 0 && contextInt(context, "map_id", Integer.MIN_VALUE) != want) {
                        return false;
                    }
                }
                default -> {
                    // Ignore unknown descriptive metadata keys safely
                }
            }
        }
        return true;
    }

    private static String normalizeDungeon(String raw) {
        if (raw == null) {
            return "";
        }
        String up = raw.trim().toUpperCase();
        return switch (up) {
            case "BAN_DO_KHO_BAU", "BDKB" -> "BDKB";
            case "KHI_GAS", "KHI_GAS_HUY_DIET", "DESTRON_GAS" -> "KHI_GAS";
            case "CON_DUONG_RAN_DOC", "CDRD", "SNAKE_WAY" -> "CON_DUONG_RAN_DOC";
            case "DOANH_TRAI", "DOANH_TRAI_DOC_NHAN", "RED_RIBBON_HQ" -> "DOANH_TRAI";
            default -> up;
        };
    }

    private static String contextString(Map<String, Object> context, String key) {
        if (context == null) {
            return "";
        }
        Object val = context.get(key);
        return val != null ? String.valueOf(val).trim() : "";
    }

    private static int contextInt(Map<String, Object> context, String key, int fallback) {
        if (context == null) {
            return fallback;
        }
        Object val = context.get(key);
        if (val instanceof Number n) {
            return n.intValue();
        }
        if (val instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static boolean contextBool(Map<String, Object> context, String key, boolean fallback) {
        if (context == null) {
            return fallback;
        }
        Object val = context.get(key);
        if (val instanceof Boolean b) {
            return b;
        }
        if (val instanceof Number n) {
            return n.intValue() != 0;
        }
        if (val instanceof String s) {
            return Boolean.parseBoolean(s.trim());
        }
        return fallback;
    }
}
