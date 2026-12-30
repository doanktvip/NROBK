package nro.db.codec;

import nro.consts.ConstItem;
import nro.consts.ConstPlayer;

/**
 * Cấu hình bất biến cho toàn bộ thông số khởi tạo nhân vật mới (không magic number).
 */
public final class NewPlayerConfig {

    private NewPlayerConfig() {
    }

    // Tiền tệ khởi tạo: môi trường thường = 0, môi trường test = 2 tỷ cho cả 6 loại
    public static final long NORMAL_INITIAL_GOLD = 0L;
    public static final int NORMAL_INITIAL_CURRENCY = 0;
    public static final long TEST_INITIAL_GOLD = 2_000_000_000L;
    public static final int TEST_INITIAL_CURRENCY = 2_000_000_000;

    // Chỉ số gốc mặc định (chung cho cả 3 hành tinh Trái Đất, Namếc, Xayda)
    public static final int INITIAL_LIMIT_POWER = 0;
    public static final long INITIAL_POWER = 2_000L;
    public static final long INITIAL_TIEM_NANG = 2_000L;
    public static final int INITIAL_STAMINA = 1_000;
    public static final int INITIAL_MAX_STAMINA = 1_000;
    public static final long INITIAL_HP = 100L;
    public static final long INITIAL_MP = 100L;
    public static final long INITIAL_DAME = 10L;
    public static final int INITIAL_DEF = 0;
    public static final int INITIAL_CRIT = 0;
    public static final int INITIAL_CRIT_DRAGON = 0;
    public static final int INITIAL_NANG_DONG = 0;

    // Vị trí xuất phát (map 39 + gender)
    public static final int BASE_START_MAP_ID = 39;
    public static final int START_X = 100;
    public static final int START_Y = 384;

    // Hộp quà tân thủ đặt sẵn ở ô 0 trong rương đồ (items_box)
    public static final int STARTER_BOX_ITEM_ID = ConstItem.HOP_QUA_TAN_THU;
    public static final int STARTER_BOX_ITEM_QUANTITY = 1;

    // Cây đậu thần ban đầu
    public static final int INITIAL_MAGIC_TREE_LEVEL = 1;
    public static final int INITIAL_MAGIC_TREE_PEAS = 5;
    public static final int INITIAL_MAGIC_TREE_UPGRADE_FLAG = 0;

    // Kỹ năng khởi tạo theo hành tinh
    public static final int SHORTCUT_SLOT_COUNT = 10;
    public static final int EMPTY_SHORTCUT_VALUE = -1;
    private static final int[] TRAI_DAT_SKILLS = {0, 1, 6, 9, 10, 20, 22, 19};
    private static final int[] NAMEC_SKILLS = {2, 3, 7, 11, 12, 17, 18, 19};
    private static final int[] XAYDA_SKILLS = {4, 5, 8, 13, 14, 21, 23, 19};

    public static int[] getStarterSkillIds(byte gender) {
        return switch (gender) {
            case ConstPlayer.TRAI_DAT -> TRAI_DAT_SKILLS;
            case ConstPlayer.NAMEC -> NAMEC_SKILLS;
            default -> XAYDA_SKILLS;
        };
    }

    public static int getPrimarySkillId(byte gender) {
        return getStarterSkillIds(gender)[0];
    }
}
