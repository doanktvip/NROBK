package nro.domain.player;

/**
 * 17 vị trí trang bị trên cơ thể nhân vật (items_body), gồm slot 16 BONG_MO (item_template.type = 31).
 */
public enum BodySlot {
    AO(0, "Áo"),
    QUAN(1, "Quần"),
    GANG(2, "Găng"),
    GIAY(3, "Giày"),
    RADA(4, "Rada"),
    CAI_TRANG(5, "Cải trang"),
    AVATAR(6, "Avatar"),
    GIAP_TAP_LUYEN(7, "Giáp tập luyện"),
    DEO_LUNG(8, "Đeo lưng"),
    THU_CUOI(9, "Thú cưỡi"),
    LINH_THU(10, "Linh thú"),
    PET_THEO_SAU(11, "Pet theo sau"),
    SACH_TUYET_KY(12, "Sách tuyệt kỹ"),
    DANH_HIEU(13, "Danh hiệu"),
    NGOC_BOI(14, "Ngọc bội"),
    CHAN_THIEN_TU(15, "Chân thiên tử"),
    BONG_MO(16, "Bóng mờ");

    private final int slot;
    private final String label;

    BodySlot(int slot, String label) {
        this.slot = slot;
        this.label = label;
    }

    public int slot() {
        return slot;
    }

    public String label() {
        return label;
    }

    public static BodySlot fromItemType(int itemType) {
        return switch (itemType) {
            case 0 -> AO;
            case 1 -> QUAN;
            case 2 -> GANG;
            case 3 -> GIAY;
            case 4 -> RADA;
            case 5 -> CAI_TRANG;
            case 6 -> AVATAR;
            case 7 -> GIAP_TAP_LUYEN;
            case 8 -> DEO_LUNG;
            case 9 -> THU_CUOI;
            case 10 -> LINH_THU;
            case 11 -> PET_THEO_SAU;
            case 12 -> SACH_TUYET_KY;
            case 13 -> DANH_HIEU;
            case 14 -> NGOC_BOI;
            case 15 -> CHAN_THIEN_TU;
            case 31 -> BONG_MO;
            default -> null;
        };
    }
}
