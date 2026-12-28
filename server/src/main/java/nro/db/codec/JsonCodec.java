package nro.db.codec;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.List;
import nro.domain.clan.Clan;
import nro.domain.clan.ClanMember;
import nro.domain.item.Item.ItemOption;
import nro.utils.Logger;

/**
 * Centralized Gson-based JSON codec for database JSON columns (player, clan, templates).
 */
public final class JsonCodec {

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private JsonCodec() {
    }

    public static Gson gson() {
        return GSON;
    }

    public static String toJson(Object value) {
        return GSON.toJson(value);
    }

    public static JsonElement parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return JsonParser.parseString(raw);
        } catch (JsonSyntaxException ex) {
            Logger.logException(JsonCodec.class, ex, "Invalid JSON payload");
            return null;
        }
    }

    public static JsonArray parseArray(String raw) {
        JsonElement el = parse(raw);
        return (el != null && el.isJsonArray()) ? el.getAsJsonArray() : new JsonArray();
    }

    public static JsonObject parseObject(String raw) {
        JsonElement el = parse(raw);
        return (el != null && el.isJsonObject()) ? el.getAsJsonObject() : new JsonObject();
    }

    public static int[] parseIntArray(String raw) {
        JsonArray arr = parseArray(raw);
        int[] out = new int[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            out[i] = getInt(arr.get(i), 0);
        }
        return out;
    }

    public static short[] parseShortArray(String raw) {
        JsonArray arr = parseArray(raw);
        short[] out = new short[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            out[i] = (short) getInt(arr.get(i), -1);
        }
        return out;
    }

    public static String[] parseStringArray(String raw) {
        JsonArray arr = parseArray(raw);
        String[] out = new String[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            JsonElement e = arr.get(i);
            out[i] = (e != null && !e.isJsonNull()) ? e.getAsString() : "";
        }
        return out;
    }

    public static int[][] parseIntMatrix(String raw) {
        JsonArray outer = parseArray(raw);
        int[][] out = new int[outer.size()][];
        for (int i = 0; i < outer.size(); i++) {
            JsonElement rowEl = outer.get(i);
            if (rowEl != null && rowEl.isJsonArray()) {
                JsonArray row = rowEl.getAsJsonArray();
                out[i] = new int[row.size()];
                for (int j = 0; j < row.size(); j++) {
                    out[i][j] = getInt(row.get(j), 0);
                }
            } else {
                out[i] = new int[0];
            }
        }
        return out;
    }

    public static List<ItemOption> parseItemOptions(String raw) {
        List<ItemOption> list = new ArrayList<>();
        JsonArray arr = parseArray(raw);
        for (JsonElement entry : arr) {
            if (entry.isJsonObject()) {
                JsonObject obj = entry.getAsJsonObject();
                if (obj.has("id") && obj.has("param")) {
                    list.add(new ItemOption(getInt(obj.get("id"), 0), getInt(obj.get("param"), 0)));
                }
            } else if (entry.isJsonArray()) {
                JsonArray optArr = entry.getAsJsonArray();
                if (optArr.size() >= 2) {
                    list.add(new ItemOption(getInt(optArr.get(0), 0), getInt(optArr.get(1), 0)));
                }
            }
        }
        return list;
    }

    public static void decodeClanMembers(Clan clan, String membersJson) {
        JsonArray arr = parseArray(membersJson);
        for (JsonElement el : arr) {
            JsonObject obj = null;
            if (el.isJsonObject()) {
                obj = el.getAsJsonObject();
            } else if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
                obj = parseObject(el.getAsString());
            }
            if (obj == null || obj.isEmpty()) {
                continue;
            }
            ClanMember cm = new ClanMember();
            cm.clan = clan;
            cm.id = getInt(obj.get("id"), 0);
            cm.name = getString(obj.get("name"), "");
            cm.head = (short) getInt(obj.get("head"), -1);
            cm.body = (short) getInt(obj.get("body"), -1);
            cm.leg = (short) getInt(obj.get("leg"), -1);
            cm.role = (byte) getInt(obj.get("role"), 0);
            cm.donate = getInt(obj.get("donate"), 0);
            cm.receiveDonate = getInt(obj.get("receive_donate"), 0);
            cm.memberPoint = getInt(obj.get("member_point"), 0);
            cm.clanPoint = getInt(obj.get("clan_point"), 0);
            cm.joinTime = getInt(obj.get("join_time"), 0);
            cm.timeAskPea = getLong(obj.get("ask_pea_time"), 0L);
            cm.powerPoint = getLong(obj.get("power"), 0L);
            clan.addClanMember(cm);
        }
    }

    public static void decodeClanLeaderInfo(Clan clan, String leaderJson) {
        if (clan == null || leaderJson == null || leaderJson.isBlank()) {
            return;
        }
        JsonArray arr = parseArray(leaderJson);
        if (arr.size() >= 5) {
            clan.leaderId = getInt(arr.get(0), 0);
            clan.leaderName = getString(arr.get(1), "");
            clan.leaderHead = (short) getInt(arr.get(2), 102);
            clan.leaderBody = (short) getInt(arr.get(3), 103);
            clan.leaderLeg = (short) getInt(arr.get(4), 104);
        }
    }

    public static void decodeClanDungeonData(Clan clan, String dungeonJson) {
        JsonObject root = parseObject(dungeonJson);
        if (root.has("doanhtrai") && root.get("doanhtrai").isJsonObject()) {
            JsonObject dt = root.getAsJsonObject("doanhtrai");
            clan.lastTimeOpenDoanhTrai = getLong(dt.get("last_time_open"), 0L);
        }
        if (root.has("bdkb") && root.get("bdkb").isJsonObject()) {
            JsonObject bdkb = root.getAsJsonObject("bdkb");
            clan.levelDoneBanDoKhoBau = getInt(bdkb.get("level_done"), 0);
            clan.thoiGianHoanThanhBDKB = getLong(bdkb.get("time_done"), 0L);
        }
        if (root.has("khigas") && root.get("khigas").isJsonObject()) {
            JsonObject khigas = root.getAsJsonObject("khigas");
            clan.levelDoneKhiGas = getInt(khigas.get("level_done"), 0);
            clan.thoiGianHoanThanhKhiGas = getLong(khigas.get("time_done"), 0L);
        }
        if (root.has("cdrd") && root.get("cdrd").isJsonObject()) {
            JsonObject cdrd = root.getAsJsonObject("cdrd");
            clan.levelDoneCDRD = getInt(cdrd.get("level_done"), 0);
            clan.thoiGianHoanThanhCDRD = getLong(cdrd.get("time_done"), 0L);
        }
    }

    public static int getInt(JsonElement el, int fallback) {
        if (el == null || el.isJsonNull()) {
            return fallback;
        }
        try {
            return el.getAsInt();
        } catch (Exception ex) {
            try {
                return (int) Double.parseDouble(el.getAsString());
            } catch (Exception ignored) {
                return fallback;
            }
        }
    }

    public static long getLong(JsonElement el, long fallback) {
        if (el == null || el.isJsonNull()) {
            return fallback;
        }
        try {
            return el.getAsLong();
        } catch (Exception ex) {
            try {
                return (long) Double.parseDouble(el.getAsString());
            } catch (Exception ignored) {
                return fallback;
            }
        }
    }

    public static double getDouble(JsonElement el, double fallback) {
        if (el == null || el.isJsonNull()) {
            return fallback;
        }
        try {
            return el.getAsDouble();
        } catch (Exception e) {
            try {
                return Double.parseDouble(el.getAsString());
            } catch (Exception ignored) {
                return fallback;
            }
        }
    }

    public static boolean getBoolean(JsonElement el, boolean fallback) {
        if (el == null || el.isJsonNull()) {
            return fallback;
        }
        try {
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isBoolean()) {
                return el.getAsBoolean();
            }
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
                return el.getAsInt() != 0;
            }
            String s = el.getAsString().trim();
            if ("true".equalsIgnoreCase(s) || "1".equals(s)) {
                return true;
            }
            if ("false".equalsIgnoreCase(s) || "0".equals(s)) {
                return false;
            }
            return fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    public static String getString(JsonElement el, String fallback) {
        if (el == null || el.isJsonNull()) {
            return fallback;
        }
        return el.isJsonPrimitive() ? el.getAsString() : el.toString();
    }

    public static String asString(JsonElement el) {
        return getString(el, "");
    }

    public static void addAny(JsonArray arr, Object val) {
        if (val == null) {
            arr.add(com.google.gson.JsonNull.INSTANCE);
        } else if (val instanceof JsonElement je) {
            arr.add(je);
        } else if (val instanceof Number num) {
            arr.add(num);
        } else if (val instanceof Boolean b) {
            arr.add(b);
        } else if (val instanceof Character c) {
            arr.add(c);
        } else {
            arr.add(String.valueOf(val));
        }
    }

    /**
     * Gson-backed mutable list compatible with legacy array-of-mixed-values player JSON columns.
     */
    public static final class JsonList extends ArrayList<Object> {
        public String toJSONString() {
            return GSON.toJson(this);
        }

        @Override
        public String toString() {
            return GSON.toJson(this);
        }
    }

    /**
     * Gson-backed mutable map compatible with legacy object player JSON columns.
     */
    public static final class JsonMap extends java.util.LinkedHashMap<String, Object> {
        public String toJSONString() {
            return GSON.toJson(this);
        }

        @Override
        public String toString() {
            return GSON.toJson(this);
        }
    }

    /**
     * Parse any JSON string via Gson into {@link JsonList}, {@link JsonMap}, or Java primitives.
     */
    public static Object parseDynamic(String raw) {
        JsonElement el = parse(raw);
        return toJavaObject(el);
    }

    public static JsonList parseList(String raw) {
        Object parsed = parseDynamic(raw);
        return (parsed instanceof JsonList list) ? list : new JsonList();
    }

    public static JsonMap parseMap(String raw) {
        Object parsed = parseDynamic(raw);
        return (parsed instanceof JsonMap map) ? map : new JsonMap();
    }

    private static Object toJavaObject(JsonElement el) {
        if (el == null || el.isJsonNull()) {
            return null;
        }
        if (el.isJsonArray()) {
            JsonList list = new JsonList();
            for (JsonElement child : el.getAsJsonArray()) {
                list.add(toJavaObject(child));
            }
            return list;
        }
        if (el.isJsonObject()) {
            JsonMap map = new JsonMap();
            for (java.util.Map.Entry<String, JsonElement> entry : el.getAsJsonObject().entrySet()) {
                map.put(entry.getKey(), toJavaObject(entry.getValue()));
            }
            return map;
        }
        if (el.isJsonPrimitive()) {
            var p = el.getAsJsonPrimitive();
            if (p.isBoolean()) {
                return p.getAsBoolean();
            }
            if (p.isNumber()) {
                String numStr = p.getAsString();
                if (numStr.contains(".") || numStr.contains("e") || numStr.contains("E")) {
                    return p.getAsDouble();
                }
                try {
                    return Long.parseLong(numStr);
                } catch (NumberFormatException ex) {
                    return p.getAsDouble();
                }
            }
            return p.getAsString();
        }
        return null;
    }
}
