package nro.data.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Một bước con trong nhiệm vụ chính (`nrobakhi_common.task_sub_template`).
 */
public record TaskSubTemplate(
        int id,
        int taskMainId,
        int step,
        String name,
        String notifyText,
        String objectiveType,
        long maxCount,
        String byPlanetJson
) {

    public int npcId(int gender) {
        return resolveTargetInt("npc_id", gender, -1);
    }

    public int mapId(int gender) {
        return resolveTargetInt("map_id", gender, -1);
    }

    /**
     * Đọc khóa số nguyên từ JSON `by_planet` (hỗ trợ cả dạng `{"npc_id":{"0":0,"1":2,"2":1}}`
     * lẫn số nguyên trực tiếp `{"npc_id":3}`).
     */
    public int resolveTargetInt(String field, int gender, int fallback) {
        if (byPlanetJson == null || byPlanetJson.isBlank()) {
            return fallback;
        }
        try {
            JsonElement rootEl = JsonParser.parseString(byPlanetJson);
            if (rootEl == null || !rootEl.isJsonObject()) {
                return fallback;
            }
            JsonObject root = rootEl.getAsJsonObject();
            if (!root.has(field) || root.get(field).isJsonNull()) {
                return fallback;
            }
            JsonElement targetEl = root.get(field);
            if (targetEl.isJsonPrimitive()) {
                return targetEl.getAsInt();
            }
            if (targetEl.isJsonObject()) {
                JsonObject byGender = targetEl.getAsJsonObject();
                String key = String.valueOf(gender);
                if (byGender.has(key) && !byGender.get(key).isJsonNull()) {
                    return byGender.get(key).getAsInt();
                }
                if (byGender.has("0") && !byGender.get("0").isJsonNull()) {
                    return byGender.get("0").getAsInt();
                }
            }
            return fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
