package nro.consts;

/**
 * Single Source of Truth cho toàn bộ 115 Item Option (ID {@code 0..114})
 * khớp 1-1 với bảng {@code nrobakhi_common.item_option_template}.
 */
public final class ConstOption {

    public static final int TOTAL_OPTIONS = 115;

    // ==================== TYPE 0: CHỈ SỐ TĨNH (24) ====================
    /** Sức đánh +# */
    public static final int ATTACK_FLAT = 0;
    /** Sức đánh +#% */
    public static final int ATTACK_PERCENT = 1;
    /** Chí mạng +#% */
    public static final int CRIT_RATE = 2;
    /** Sức đánh chí mạng +#% */
    public static final int CRIT_DAMAGE_PERCENT = 3;
    /** Chính xác +#% */
    public static final int ACCURACY_PERCENT = 4;
    /** Xuyên giáp +#% */
    public static final int ARMOR_PENETRATION_PERCENT = 5;
    /** +#% sức đánh khi đánh quái */
    public static final int ATTACK_MOB_PERCENT = 6;
    /** HP +# */
    public static final int HP_FLAT = 7;
    /** HP +#% */
    public static final int HP_PERCENT = 8;
    /** KI +# */
    public static final int KI_FLAT = 9;
    /** KI +#% */
    public static final int KI_PERCENT = 10;
    /** HP, KI +# */
    public static final int HP_KI_FLAT = 11;
    /** HP, KI +#% */
    public static final int HP_KI_PERCENT = 12;
    /** Giáp +# */
    public static final int DEFENSE_FLAT = 13;
    /** Giáp +#% */
    public static final int DEFENSE_PERCENT = 14;
    /** Né đòn +#% */
    public static final int DODGE_PERCENT = 15;
    /** Né chí mạng +#% */
    public static final int CRIT_DODGE_PERCENT = 16;
    /** Hồi phục +# HP/30s */
    public static final int HP_REGEN_FLAT_30S = 17;
    /** Hồi phục +# KI/30s */
    public static final int KI_REGEN_FLAT_30S = 18;
    /** Hồi phục +#% HP/30s */
    public static final int HP_REGEN_PERCENT_30S = 19;
    /** Hồi phục +#% KI/30s */
    public static final int KI_REGEN_PERCENT_30S = 20;
    /** Phục hồi # HP, KI */
    public static final int RESTORE_HP_KI_FLAT = 109;
    /** SD, HP, KI +#% */
    public static final int SD_HP_KI_PERCENT = 110;
    /** Giảm #% sát thương từ quái */
    public static final int REDUCE_MOB_DAMAGE_PERCENT = 111;

    // ==================== TYPE 1: CHIẾN ĐẤU (15) ====================
    /** Biến #% tấn công thành HP */
    public static final int LIFESTEAL_HP_PERCENT = 21;
    /** Biến #% tấn công thành KI */
    public static final int LIFESTEAL_KI_PERCENT = 22;
    /** Vô hiệu và biến #% sát thương chưởng thành HP */
    public static final int NULLIFY_BLAST_TO_HP_PERCENT = 23;
    /** Hút #% HP, KI xung quanh mỗi 5 giây */
    public static final int DRAIN_HP_KI_AROUND_5S = 24;
    /** Phản #% sát thương */
    public static final int REFLECT_DAMAGE_PERCENT = 25;
    /** Giảm #% sát thương */
    public static final int REDUCE_DAMAGE_PERCENT = 26;
    /** Sát thương chuẩn +#% */
    public static final int TRUE_DAMAGE_PERCENT = 27;
    /** Tấn công +#% lên Boss */
    public static final int BOSS_DAMAGE_PERCENT = 28;
    /** +#% sát thương cận chiến */
    public static final int MELEE_DAMAGE_PERCENT = 29;
    /** +#% sát thương chưởng */
    public static final int BLAST_DAMAGE_PERCENT = 30;
    /** +#% sát thương chiêu cuối */
    public static final int ULTIMATE_DAMAGE_PERCENT = 31;
    /** +#% sát thương đệ từ Đẻ Trứng */
    public static final int EGG_MINION_DAMAGE_PERCENT = 32;
    /** #% tỉ lệ phát nổ sau khi chết */
    public static final int EXPLODE_ON_DEATH_CHANCE = 33;
    /** Hóa đá mọi người xung quanh mỗi 30 giây */
    public static final int PETRIFY_AROUND_30S = 34;
    /** Giảm #% thời gian bị khống chế */
    public static final int REDUCE_CC_DURATION_PERCENT = 35;

    // ==================== TYPE 2: METADATA, HẠN DÙNG, GIAO DỊCH, NÂNG CẤP (22) ====================
    /** Hạn sử dụng # ngày */
    public static final int EXPIRE_DAYS = 36;
    /** Hạn sử dụng # giờ */
    public static final int EXPIRE_HOURS = 37;
    /** Hạn sử dụng # phút */
    public static final int EXPIRE_MINUTES = 38;
    /** Không thể giao dịch */
    public static final int NO_TRADE = 39;
    /** Không thể bán hoặc vứt bỏ */
    public static final int NO_SELL_OR_DROP = 40;
    /** Không thể giao dịch, bán hoặc vứt bỏ */
    public static final int NO_TRADE_SELL_OR_DROP = 41;
    /** Ký gửi bằng vàng */
    public static final int CONSIGN_GOLD = 42;
    /** Ký gửi bằng ngọc */
    public static final int CONSIGN_GEM = 43;
    /** Cấp # */
    public static final int UPGRADE_LEVEL = 44;
    /** # Sao Pha Lê (tổng số lỗ đã đục) */
    public static final int CRYSTAL_STAR_MAX_SLOT = 45;
    /** Độ bền #/1000 */
    public static final int DURABILITY = 46;
    /** Yêu cầu sức mạnh # tỉ */
    public static final int REQUIRE_POWER_BILLION = 47;
    /** Yêu cầu sức mạnh # */
    public static final int REQUIRE_POWER = 48;
    /** # Kilis */
    public static final int KILIS = 49;
    /** Thời gian sử dụng # phút */
    public static final int USE_DURATION_MINUTES = 92;
    /** Chưa có */
    public static final int EMPTY_OPTION = 102;
    /** Còn lại # phút */
    public static final int REMAINING_MINUTES = 103;
    /** Còn lại # giờ */
    public static final int REMAINING_HOURS = 104;
    /** Còn lại # ngày */
    public static final int REMAINING_DAYS = 105;
    /** Chỉ số thưởng +#% */
    public static final int BONUS_STAT_PERCENT = 106;
    /** Đã ép # Sao Pha Lê (số sao đã ép vào lỗ) */
    public static final int CRYSTAL_STAR_EQUIPPED = 113;
    /** -------------------- (đường kẻ ngăn cách option gốc và option từ Sao Pha Lê) */
    public static final int CRYSTAL_STAR_SEPARATOR = 114;

    // ==================== TYPE 3: SET KÍCH HOẠT & ẤN (25) ====================
    /** Set Songoku */
    public static final int SET_SONGOKU = 70;
    /** $(5 món +#% sát thương Kamejoko) */
    public static final int SET_SONGOKU_BONUS = 71;
    /** Set Kaioken */
    public static final int SET_KAIOKEN = 72;
    /** $(5 món +#% sát thương Kaioken) */
    public static final int SET_KAIOKEN_BONUS = 73;
    /** Set Kirin */
    public static final int SET_KIRIN = 74;
    /** $(5 món +#% sát thương Quả Cầu Kênh Khi) */
    public static final int SET_KIRIN_BONUS = 75;
    /** Set Picolo */
    public static final int SET_PICOLO = 76;
    /** $(5 món +#% KI) */
    public static final int SET_PICOLO_BONUS = 77;
    /** Set Ốc tiêu */
    public static final int SET_OC_TIEU = 78;
    /** $(5 món +#% sát thương Liên hoàn) */
    public static final int SET_OC_TIEU_BONUS = 79;
    /** Set Pikkoro Daimao */
    public static final int SET_PIKKORO_DAIMAO = 80;
    /** $(5 món +#% sát thương và bất tử đệ từ Đẻ Trứng) */
    public static final int SET_PIKKORO_DAIMAO_BONUS = 81;
    /** Set Kakarot */
    public static final int SET_KAKAROT = 82;
    /** $(5 món +#% sát thương đấm Galick) */
    public static final int SET_KAKAROT_BONUS = 83;
    /** Set Ca Đíc */
    public static final int SET_CADIC = 84;
    /** $(5 món x# thời gian hóa khỉ) */
    public static final int SET_CADIC_BONUS = 85;
    /** Set Nappa */
    public static final int SET_NAPPA = 86;
    /** $(5 món +#% HP) */
    public static final int SET_NAPPA_BONUS = 87;
    /** Set Gohan */
    public static final int SET_GOHAN = 88;
    /** $(5 món +#% vàng rơi từ quái) */
    public static final int SET_GOHAN_BONUS = 89;
    /** Set Goten */
    public static final int SET_GOTEN = 90;
    /** $(5 món +#% tiềm năng, sức mạnh) */
    public static final int SET_GOTEN_BONUS = 91;
    /** Tinh ấn */
    public static final int SEAL_TINH_AN = 98;
    /** Nguyệt ấn */
    public static final int SEAL_NGUYET_AN = 99;
    /** Nhật ấn */
    public static final int SEAL_NHAT_AN = 100;

    // ==================== TYPE 4: TNSM, VÀNG, RỚT ĐỒ (6) ====================
    /** +#% tiềm năng, sức mạnh */
    public static final int TNSM_PERCENT = 50;
    /** +#% tiềm năng, sức mạnh cho đệ tử */
    public static final int PET_TNSM_PERCENT = 51;
    /** Giảm 50% chỉ số và +#% TN, SM từ quái */
    public static final int REDUCE_HALF_STAT_MOB_TNSM_PERCENT = 52;
    /** +# triệu tiềm năng, sức mạnh */
    public static final int TNSM_MILLION_FLAT = 53;
    /** +#% vàng rơi từ quái */
    public static final int MOB_GOLD_DROP_PERCENT = 54;
    /** +#% tỉ lệ rơi vật phẩm từ quái */
    public static final int MOB_ITEM_DROP_PERCENT = 55;

    // ==================== TYPE 5: CỜ HÀNH VI, AURA, KHÁNG, SÁCH (23) ====================
    /** Không ảnh hưởng bởi cái lạnh */
    public static final int RESIST_COLD = 56;
    /** Không ảnh hưởng bởi cái nóng */
    public static final int RESIST_HEAT = 57;
    /** Không bị quái chủ động tấn công */
    public static final int MOB_NON_AGGRESSIVE = 58;
    /** Vô hình khi không đánh quái và boss */
    public static final int INVISIBLE_OUT_OF_COMBAT = 59;
    /** Dò sao pha lê */
    public static final int DETECT_CRYSTAL_STAR = 60;
    /** Bay không tốn KI */
    public static final int FLY_NO_KI_COST = 61;
    /** Bay và phục hồi KI */
    public static final int FLY_REGEN_KI = 62;
    /** Bay và phục hồi HP, KI */
    public static final int FLY_REGEN_HP_KI = 63;
    /** Chỉ có tác dụng khi hợp thể */
    public static final int ONLY_WHEN_FUSION = 64;
    /** Aura: +#% sức đánh cho bản thân và đồng đội */
    public static final int AURA_ATTACK_PERCENT = 65;
    /** Aura: +#% HP, KI cho bản thân và đồng đội */
    public static final int AURA_HP_KI_PERCENT = 66;
    /** Dịch chuyển tức thời */
    public static final int INSTANT_TELEPORT = 67;
    /** +#% sát thương cận chiến cho đệ tử */
    public static final int PET_MELEE_DAMAGE_PERCENT = 68;
    /** +#% sát thương chưởng cho đệ tử */
    public static final int PET_BLAST_DAMAGE_PERCENT = 69;
    /** Biến Cà rốt mọi người xung quanh mỗi 30 giây */
    public static final int CARROT_AROUND_30S = 93;
    /** Kháng thái dương hạ san */
    public static final int RESIST_SOLAR_FLARE = 94;
    /** Cute: Hồi #% HP, KI cho bản thân và xung quanh */
    public static final int CUTE_HEAL_AROUND_PERCENT = 95;
    /** Biến Sôcôla mọi người xung quanh mỗi 30 giây */
    public static final int CHOCOLATE_AROUND_30S = 96;
    /** Hôi, giảm #% HP của mọi người xung quanh */
    public static final int STINKY_DEBUFF_AROUND_PERCENT = 97;
    /** Xinbato: Tăng #% né đòn cho bản thân và xung quanh mỗi 10 giây */
    public static final int XINBATO_DODGE_AROUND_10S = 101;
    /** - Chưa giám định */
    public static final int UNIDENTIFIED = 107;
    /** Số lần tẩy # */
    public static final int RESET_COUNT = 108;
    /** Kháng biến Cà rốt */
    public static final int RESIST_CARROT = 112;

    private ConstOption() {
    }

    public static boolean isSetKichHoat(int optionId) {
        return optionId >= SET_SONGOKU && optionId <= SET_GOTEN_BONUS;
    }

    public static boolean isNoTrade(int optionId) {
        return optionId == NO_TRADE || optionId == NO_TRADE_SELL_OR_DROP;
    }

    public static boolean isNoSellOrDrop(int optionId) {
        return optionId == NO_SELL_OR_DROP || optionId == NO_TRADE_SELL_OR_DROP;
    }

    public static boolean isConsignableOption(int optionId) {
        return optionId == CONSIGN_GOLD || optionId == CONSIGN_GEM;
    }

    public static boolean isExpiryOption(int optionId) {
        return optionId == EXPIRE_DAYS
                || optionId == EXPIRE_HOURS
                || optionId == EXPIRE_MINUTES
                || optionId == USE_DURATION_MINUTES
                || optionId == REMAINING_MINUTES
                || optionId == REMAINING_HOURS
                || optionId == REMAINING_DAYS;
    }

    /**
     * Bảo vệ các option metadata / khóa / hạn dùng (type = 2: 36..49, 92, 102..106),
     * cờ sách (107, 108), Set Kích Hoạt (70..91) và Ấn (98..100) khỏi bị xóa nhầm
     * khi Tẩy Sao Pha Lê nếu chúng nằm phía sau {@link #CRYSTAL_STAR_SEPARATOR}.
     */
    public static boolean isProtectedMetadataOption(int optionId) {
        return (optionId >= EXPIRE_DAYS && optionId <= KILIS)
                || optionId == USE_DURATION_MINUTES
                || (optionId >= EMPTY_OPTION && optionId <= BONUS_STAT_PERCENT)
                || optionId == UNIDENTIFIED
                || optionId == RESET_COUNT
                || isSetKichHoat(optionId)
                || (optionId >= SEAL_TINH_AN && optionId <= SEAL_NHAT_AN);
    }
}
