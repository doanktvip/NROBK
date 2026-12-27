package nro.models.consts;

public class ConstTaskBadges {

    public static final byte DAI_GIA_MOI_NHU = 1;       // DB #1: Hạ gục 200 boss tại Hành tinh Cold
    public static final byte TRUM_UOC_RONG = 2;         // DB #2: Nạp tích lũy 5.000.000
    public static final byte TRUM_SAN_BOSS = 3;         // DB #3: Ước Rồng Thần 1 sao 200 lần
    public static final byte THANH_DAP_DO_7 = 4;        // DB #4: Hạ gục 500 Boss có HP lớn hơn 500M
    public static final byte CAO_THU_SIEU_HANG = 5;     // DB #5: Đập 50 trang bị +7
    public static final byte NONG_DAN_CHAM_CHI = 6;     // DB #6: Hoàn thành 100 nhiệm vụ siêu khó tại Bò Mộng
    public static final byte KE_THAO_TUNG_SOI = 7;      // DB #7: Nhặt đồ 10.000 lần
    public static final byte NUOC_ANH_BAO = 8;          // DB #8: Tiêu diệt 300 boss Ăn Trộm
    public static final byte ONG_THAN_VE_CHAI = 9;      // DB #9: Hoàn thành 30 nhiệm vụ KOL
    public static final byte BI_MOC_SACH_TUI = 10;      // DB #10: Sử dụng 150 bình Siêu thần thủy
    public static final byte O_DO = 11;                 // DB #11: Mở 50 rương gỗ cấp 12
    public static final byte GO_DAU_TRE = 12;           // DB #12: Mở 300 hộp quà Giáng sinh
    public static final byte GO_DAU_TRE1 = 13;          // DB #13: Sở hữu 30 cải trang vĩnh viễn khác nhau
    public static final byte GO_DAU_TRE2 = 14;          // DB #14: Đập trang bị thất bại 1.000 lần
    public static final byte XSMAX = 15;                // DB #15: Sở hữu 7 rồng nhí vĩnh viễn

    /** Chưa có trong task_badges_template (chỉ có id 1..15); BadgesTaskService bỏ qua an toàn. */
    @Deprecated
    public static final byte EM_XINH_EM_DEP = 16;
    /** Chưa có trong task_badges_template (chỉ có id 1..15); BadgesTaskService bỏ qua an toàn. */
    @Deprecated
    public static final byte ME_RONG = 17;
    /** Chưa có trong task_badges_template (chỉ có id 1..15); BadgesTaskService bỏ qua an toàn. */
    @Deprecated
    public static final byte KOL = 18;

    public static String getNameById(int id) {
        return switch (id) {
            case DAI_GIA_MOI_NHU ->
                "Đại Gia Mới Nhú";
            case TRUM_UOC_RONG ->
                "Trùm Ước Rồng";
            case TRUM_SAN_BOSS ->
                "Trùm Săn Boss";
            case THANH_DAP_DO_7 ->
                "Thánh Đập Đồ +7";
            case CAO_THU_SIEU_HANG ->
                "Cao Thủ Siêu Hạng";
            case NONG_DAN_CHAM_CHI ->
                "Nông Dân Chăm Chỉ";
            case KE_THAO_TUNG_SOI ->
                "Kẻ Tháo Tung Sói";
            case NUOC_ANH_BAO ->
                "Nước Anh Bao";
            case ONG_THAN_VE_CHAI ->
                "Ông Thần Ve Chai";
            case BI_MOC_SACH_TUI ->
                "Bị Móc Sạch Túi";
            case O_DO ->
                "Thánh ở dơ";
            case GO_DAU_TRE ->
                "Gõ Đầu Trẻ";
            case GO_DAU_TRE1 ->
                "Gõ Đầu Trẻ";
            case GO_DAU_TRE2 ->
                "Gõ Đầu Trẻ";
            case XSMAX ->
                "XSMAX";
            case EM_XINH_EM_DEP ->
                "Em Xinh Em Đẹp";
            case ME_RONG ->
                "Mẹ Rồng";
            case KOL ->
                "KOL";
            default ->
                "Danh hiệu không xác định";
        };
    }
}
