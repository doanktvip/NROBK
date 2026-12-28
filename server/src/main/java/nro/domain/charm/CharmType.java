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
    TRI_TUE(213, CharmScope.PERSONAL, "Bùa Trí Tuệ"),
    /** +150% sức đánh khi đánh quái */
    MANH_ME(214, CharmScope.PERSONAL, "Bùa Mạnh Mẽ"),
    /** -50% sát thương nhận vào từ quái */
    DA_TRAU(215, CharmScope.PERSONAL, "Bùa Da Trâu"),
    /** Quái Thủ Lĩnh sợ và đánh yếu như quái thường */
    OAI_HUNG(216, CharmScope.PERSONAL, "Bùa Oai Hùng"),
    /** Không bị quái đánh chết, giữ tối thiểu 1 HP */
    BAT_TU(217, CharmScope.PERSONAL, "Bùa Bất Tử"),
    /** Không giảm thể lực */
    DEO_DAI(218, CharmScope.PERSONAL, "Bùa Dẻo Dai"),
    /** Tự nhặt vật phẩm rơi thuộc về bản thân */
    THU_HUT(219, CharmScope.PERSONAL, "Bùa Thu Hút"),
    /** +100% TNSM cho đệ tử */
    DE_TU(522, CharmScope.PERSONAL, "Bùa Đệ Tử"),
    /** +200% TNSM cho đệ tử */
    DE_TU_X2(671, CharmScope.PERSONAL, "Bùa Đệ Tử x2"),
    /** +200% TNSM cho bản thân */
    TRI_TUE_X2(672, CharmScope.PERSONAL, "Bùa Trí Tuệ x2"),

    // ==================== 6 BÙA BANG HỘI (CLAN) ====================
    /** +50% TNSM cho toàn bộ thành viên bang hội */
    CLAN_TRI_TUE(797, CharmScope.CLAN, "Bùa Trí Tuệ Bang Hội"),
    /** +10% sức đánh cho toàn bộ thành viên bang hội */
    CLAN_SUC_DANH(798, CharmScope.CLAN, "Bùa Sức Đánh Bang Hội"),
    /** +10% HP cho toàn bộ thành viên bang hội */
    CLAN_SINH_LUC(799, CharmScope.CLAN, "Bùa Sinh Lực Bang Hội"),
    /** +50% TNSM cho đệ tử của toàn bộ thành viên bang hội */
    CLAN_DE_TU(1522, CharmScope.CLAN, "Bùa Đệ Tử Bang Hội"),
    /** +10% KI cho toàn bộ thành viên bang hội */
    CLAN_NOI_LUC(1691, CharmScope.CLAN, "Bùa Nội Lực Bang Hội"),
    /** +5% chí mạng cho toàn bộ thành viên bang hội */
    CLAN_CHI_MANG(1692, CharmScope.CLAN, "Bùa Chí Mạng Bang Hội");

    public static final Map<Integer, CharmType> BY_ITEM_ID;

    static {
        Map<Integer, CharmType> byId = new HashMap<>();
        for (CharmType type : values()) {
            byId.put(type.itemId, type);
        }
        BY_ITEM_ID = Collections.unmodifiableMap(byId);
    }

    public final int itemId;
    public final CharmScope scope;
    public final String displayName;

    CharmType(int itemId, CharmScope scope, String displayName) {
        this.itemId = itemId;
        this.scope = scope;
        this.displayName = displayName;
    }

    public static Optional<CharmType> fromItemId(int itemId) {
        return Optional.ofNullable(BY_ITEM_ID.get(itemId));
    }
}
