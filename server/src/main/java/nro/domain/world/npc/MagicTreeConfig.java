package nro.domain.world.npc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import nro.app.Manager;
import nro.consts.ConstItem;
import nro.consts.ConstNpc;
import nro.db.codec.JsonCodec;
import nro.domain.item.Item;
import nro.domain.player.system.Template.NpcTemplate;
import nro.utils.Logger;

/**
 * Bảng cấu hình tĩnh và helper thuần cho Đậu Thần 11 cấp (Single Source of Truth cho ảnh là {@code npc_template.icon_ids_json}).
 */
public final class MagicTreeConfig {

    public static final byte MAX_LEVEL = 11;

    public record LevelSpec(
            int days,
            int hours,
            int mins,
            long gold,
            int upgradeGem,
            int harvestGem,
            int minsPerPea,
            byte maxPeas) {

        public long upgradeDurationMillis() {
            return days * 24L * 60L * 60L * 1000L
                    + hours * 60L * 60L * 1000L
                    + mins * 60L * 1000L;
        }

        public int secondsPerPea() {
            return Math.max(1, minsPerPea) * 60;
        }
    }

    public static final short[] PEA_TEMP = {
        ConstItem.DAU_THAN_CAP_1,
        ConstItem.DAU_THAN_CAP_2,
        ConstItem.DAU_THAN_CAP_3,
        ConstItem.DAU_THAN_CAP_4,
        ConstItem.DAU_THAN_CAP_5,
        ConstItem.DAU_THAN_CAP_6,
        ConstItem.DAU_THAN_CAP_7,
        ConstItem.DAU_THAN_CAP_8,
        ConstItem.DAU_THAN_CAP_9,
        ConstItem.DAU_THAN_CAP_10,
        ConstItem.DAU_THAN_CAP_11
    };

    public static final byte[] IMAGE_STAGE_BY_LEVEL = {0, 1, 2, 3, 3, 4, 4, 5, 5, 6, 6};

    public static final int[][][] POS_PEAS = {
        {{19, 22}, {-1, 16}, {3, 10}, {19, 8}, {9, 0}},
        {{-1, 27}, {22, 35}, {15, 24}, {0, 17}, {-1, 7}, {26, 5}, {5, 0}},
        {{25, 41}, {-1, 40}, {25, 34}, {3, 32}, {25, 23}, {10, 19}, {2, 12}, {17, 10}, {4, 5}},
        {{3, 44}, {21, 49}, {25, 39}, {4, 30}, {29, 25}, {0, 18}, {21, 15}, {14, 39}, {18, 25}, {4, 7}, {15, 0}},
        {{21, 58}, {0, 56}, {18, 48}, {10, 0}, {25, 38}, {0, 26}, {14, 28}, {25, 16}, {1, 14}, {22, 7}, {10, 14}, {28, 23}, {15, 16}},
        {{25, 63}, {0, 66}, {21, 52}, {3, 55}, {14, 60}, {3, 45}, {22, 43}, {10, 35}, {22, 28}, {3, 28}, {18, 17}, {3, 14}, {17, 6}, {11, 22}, {6, 1}},
        {{32, 86}, {5, 77}, {25, 77}, {8, 89}, {29, 68}, {4, 63}, {18, 61}, {33, 53}, {8, 48}, {26, 39}, {11, 36}, {33, 23}, {18, 25}, {4, 20}, {26, 12}, {12, 7}, {19, 0}}
    };

    public static final LevelSpec[] LEVEL_SPECS = {
        new LevelSpec(0, 0, 10, 5_000_000L, 10, 1, 1, (byte) 5),
        new LevelSpec(0, 1, 40, 10_000_000L, 50, 2, 5, (byte) 7),
        new LevelSpec(0, 16, 40, 20_000_000L, 100, 5, 10, (byte) 9),
        new LevelSpec(1, 13, 0, 50_000_000L, 200, 7, 15, (byte) 10),
        new LevelSpec(2, 21, 0, 100_000_000L, 500, 9, 20, (byte) 11),
        new LevelSpec(4, 18, 0, 200_000_000L, 1_000, 12, 25, (byte) 12),
        new LevelSpec(7, 13, 0, 400_000_000L, 2_000, 15, 30, (byte) 13),
        new LevelSpec(12, 10, 0, 800_000_000L, 4_000, 20, 35, (byte) 14),
        new LevelSpec(21, 4, 0, 1_200_000_000L, 7_500, 25, 40, (byte) 15),
        new LevelSpec(30, 15, 0, 2_000_000_000L, 10_000, 30, 45, (byte) 16),
        new LevelSpec(0, 0, 0, 0L, 0, 35, 50, (byte) 17)
    };

    public static final short[][] POS_MAGIC_TREE = {{348, 336}, {372, 336}, {348, 336}};

    private static volatile short[] cachedTreeIcons;
    private static volatile String cachedTreeIconsRaw;

    private MagicTreeConfig() {
    }

    public static byte clampLevel(int rawLevel) {
        if (rawLevel < 1) {
            return 1;
        }
        if (rawLevel > MAX_LEVEL) {
            return MAX_LEVEL;
        }
        return (byte) rawLevel;
    }

    public static LevelSpec spec(int level) {
        return LEVEL_SPECS[clampLevel(level) - 1];
    }

    public static int[][] posPeasForLevel(byte level) {
        return POS_PEAS[IMAGE_STAGE_BY_LEVEL[clampLevel(level) - 1]];
    }

    public static short[] treePosForGender(byte gender) {
        int g = (gender >= 0 && gender <= 2) ? gender : 0;
        return POS_MAGIC_TREE[g];
    }

    public static void invalidateIconCache() {
        cachedTreeIcons = null;
        cachedTreeIconsRaw = null;
    }

    public static short resolveTreeIconId(byte gender, byte level) {
        int g = (gender >= 0 && gender <= 2) ? gender : 0;
        int lvl = clampLevel(level);
        short[] icons = getConfiguredTreeIcons();
        if (icons != null) {
            if (icons.length >= 3 * MAX_LEVEL) {
                return icons[g * MAX_LEVEL + (lvl - 1)];
            }
            if (icons.length >= 21) {
                return icons[g * 7 + IMAGE_STAGE_BY_LEVEL[lvl - 1]];
            }
        }
        Logger.error("MagicTree: npc_template id=4 icon_ids_json missing or invalid (len="
                + (icons == null ? 0 : icons.length) + ")\n");
        return 0;
    }

    private static short[] getConfiguredTreeIcons() {
        String raw = null;
        for (int i = 0; i < Manager.NPC_TEMPLATES.size(); i++) {
            NpcTemplate tpl = Manager.NPC_TEMPLATES.get(i);
            if (tpl != null && tpl.id == ConstNpc.DAU_THAN) {
                raw = tpl.iconIdsJson;
                break;
            }
        }
        if (raw == null || raw.isBlank()) {
            return null;
        }
        if (raw.equals(cachedTreeIconsRaw) && cachedTreeIcons != null) {
            return cachedTreeIcons;
        }
        JsonArray arr = JsonCodec.parseArray(raw);
        if (arr == null || arr.isEmpty()) {
            return null;
        }
        short[] parsed = new short[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            JsonElement el = arr.get(i);
            if (el != null && el.isJsonPrimitive()) {
                parsed[i] = (short) JsonCodec.getInt(el, 0);
            }
        }
        cachedTreeIconsRaw = raw;
        cachedTreeIcons = parsed;
        return parsed;
    }

    public static int getPeaLevel(int itemTemplateId) {
        for (int i = 0; i < PEA_TEMP.length; i++) {
            if (PEA_TEMP[i] == itemTemplateId) {
                return i + 1;
            }
        }
        return -1;
    }

    public static boolean isPeaItem(Item item) {
        return item != null
                && item.isNotNullItem()
                && (item.template.type == 6 || getPeaLevel(item.template.id) > 0);
    }

    public static String formatGoldShort(long gold) {
        if (gold >= 1_000_000_000L) {
            if (gold % 1_000_000_000L == 0) {
                return (gold / 1_000_000_000L) + " Tỷ";
            }
            if (gold % 100_000_000L == 0) {
                return (gold / 1_000_000_000L) + "." + ((gold % 1_000_000_000L) / 100_000_000L) + " Tỷ";
            }
        }
        if (gold >= 1_000_000L) {
            if (gold % 1_000_000L == 0) {
                return (gold / 1_000_000L) + " Tr";
            }
            if (gold % 100_000L == 0) {
                return (gold / 1_000_000L) + "." + ((gold % 1_000_000L) / 100_000L) + " Tr";
            }
        }
        if (gold >= 1_000L) {
            if (gold % 1_000L == 0) {
                return (gold / 1_000L) + " k";
            }
            if (gold % 100L == 0) {
                return (gold / 1_000L) + "." + ((gold % 1_000L) / 100L) + " k";
            }
        }
        return String.valueOf(gold);
    }
}
