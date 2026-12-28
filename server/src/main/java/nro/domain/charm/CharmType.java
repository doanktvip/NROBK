package nro.domain.charm;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Single Source of Truth cho 16 vật phẩm Bùa ({@code item_template.type = 20})
 * gồm 10 Bùa cá nhân ({@link CharmScope#PERSONAL}) và 6 Bùa bang hội ({@link CharmScope#CLAN}).
 */
public enum CharmType {

    // ==================== 10 BÙA CÁ NHÂN (PERSONAL) ====================
    /** +100% TNSM cho bản thân */
    TRI_TUE(213, CharmScope.PERSONAL, 0, "Bùa Trí Tuệ"),
    /** +150% sức đánh khi đánh quái */
    MANH_ME(214, CharmScope.PERSONAL, 1, "Bùa Mạnh Mẽ"),
    /** -50% sát thương nhận vào từ quái */
    DA_TRAU(215, CharmScope.PERSONAL, 2, "Bùa Da Trâu"),
    /** Quái Thủ Lĩnh sợ và đánh yếu như quái thường */
    OAI_HUNG(216, CharmScope.PERSONAL, 3, "Bùa Oai Hùng"),
    /** Không bị quái đánh chết, giữ tối thiểu 1 HP */
    BAT_TU(217, CharmScope.PERSONAL, 4, "Bùa Bất Tử"),
    /** Không giảm thể lực */
    DEO_DAI(218, CharmScope.PERSONAL, 5, "Bùa Dẻo Dai"),
    /** Tự nhặt vật phẩm rơi thuộc về bản thân */
    THU_HUT(219, CharmScope.PERSONAL, 6, "Bùa Thu Hút"),
    /** +100% TNSM cho đệ tử */
    DE_TU(522, CharmScope.PERSONAL, 7, "Bùa Đệ Tử"),
    /** +200% TNSM cho đệ tử */
    DE_TU_X2(671, CharmScope.PERSONAL, 8, "Bùa Đệ Tử x2"),
    /** +200% TNSM cho bản thân */
    TRI_TUE_X2(672, CharmScope.PERSONAL, 9, "Bùa Trí Tuệ x2"),

    // ==================== 6 BÙA BANG HỘI (CLAN) ====================
    /** +50% TNSM cho toàn bộ thành viên bang hội */
    CLAN_TRI_TUE(797, CharmScope.CLAN, -1, "Bùa Trí Tuệ Bang Hội"),
    /** +10% sức đánh cho toàn bộ thành viên bang hội */
    CLAN_SUC_DANH(798, CharmScope.CLAN, -1, "Bùa Sức Đánh Bang Hội"),
    /** +10% HP cho toàn bộ thành viên bang hội */
    CLAN_SINH_LUC(799, CharmScope.CLAN, -1, "Bùa Sinh Lực Bang Hội"),
    /** +50% TNSM cho đệ tử của toàn bộ thành viên bang hội */
    CLAN_DE_TU(1522, CharmScope.CLAN, -1, "Bùa Đệ Tử Bang Hội"),
    /** +10% KI cho toàn bộ thành viên bang hội */
    CLAN_NOI_LUC(1691, CharmScope.CLAN, -1, "Bùa Nội Lực Bang Hội"),
    /** +5% chí mạng cho toàn bộ thành viên bang hội */
    CLAN_CHI_MANG(1692, CharmScope.CLAN, -1, "Bùa Chí Mạng Bang Hội");

    public static final Map<Integer, CharmType> BY_ITEM_ID;
    private static final Map<Integer, CharmType> BY_LEGACY_INDEX;

    static {
        Map<Integer, CharmType> byId = new HashMap<>();
        Map<Integer, CharmType> byLegacy = new HashMap<>();
        for (CharmType type : values()) {
            byId.put(type.itemId, type);
            if (type.legacyIndex >= 0) {
                byLegacy.put(type.legacyIndex, type);
            }
        }
        BY_ITEM_ID = Collections.unmodifiableMap(byId);
        BY_LEGACY_INDEX = Collections.unmodifiableMap(byLegacy);
    }

    public final int itemId;
    public final CharmScope scope;
    public final int legacyIndex;
    public final String displayName;

    CharmType(int itemId, CharmScope scope, int legacyIndex, String displayName) {
        this.itemId = itemId;
        this.scope = scope;
        this.legacyIndex = legacyIndex;
        this.displayName = displayName;
    }

    public static Optional<CharmType> fromItemId(int itemId) {
        return Optional.ofNullable(BY_ITEM_ID.get(itemId));
    }

    public static CharmType fromLegacyIndex(int index) {
        return BY_LEGACY_INDEX.get(index);
    }
}
