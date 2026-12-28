package nro.domain.charm;

import nro.domain.player.Pet;
import nro.domain.player.Player;

/**
 * Single Source of Truth cho toàn bộ tác dụng và hằng số % / hệ số của 16 loại Bùa
 * (10 Bùa cá nhân + 6 Bùa bang hội).
 */
public final class CharmEffectService {

    // ==================== HẰNG SỐ BÙA CÁ NHÂN ====================
    /** Bùa Trí Tuệ (213): +100% TNSM cho bản thân */
    public static final int TRI_TUE_POWER_PCT = 100;
    /** Bùa Trí Tuệ x2 (672): +200% TNSM cho bản thân */
    public static final int TRI_TUE_X2_POWER_PCT = 200;
    /** Bùa Đệ Tử (522): +100% TNSM cho đệ tử */
    public static final int DE_TU_POWER_PCT = 100;
    /** Bùa Đệ Tử x2 (671): +200% TNSM cho đệ tử */
    public static final int DE_TU_X2_POWER_PCT = 200;
    /** Bùa Mạnh Mẽ (214): +150% sức đánh khi đánh quái */
    public static final int MANH_ME_MOB_DAME_PCT = 150;
    /** Bùa Da Trâu (215): -50% sát thương nhận vào từ quái */
    public static final int DA_TRAU_REDUCE_PCT = 50;
    /** Hệ số nhân sát thương đệ tử đánh quái khi sư phụ bật Bùa Đệ Tử (522/671) */
    public static final int PET_DAME_MULTIPLIER = 2;
    /** Giảm % sát thương quái đánh đệ tử khi sư phụ bật Bùa Đệ Tử (522/671) */
    public static final int PET_INCOMING_REDUCE_PCT = 50;

    // ==================== HẰNG SỐ BÙA BANG HỘI ====================
    /** Bùa Trí Tuệ Bang Hội (797): +50% TNSM cho toàn bộ thành viên */
    public static final int CLAN_TRI_TUE_POWER_PCT = 50;
    /** Bùa Đệ Tử Bang Hội (1522): +50% TNSM cho đệ tử của toàn bộ thành viên */
    public static final int CLAN_DE_TU_POWER_PCT = 50;
    /** Bùa Sức Đánh Bang Hội (798): +10% sức đánh cho toàn bộ thành viên */
    public static final int CLAN_SUC_DANH_PCT = 10;
    /** Bùa Sinh Lực Bang Hội (799): +10% HP cho toàn bộ thành viên */
    public static final int CLAN_SINH_LUC_PCT = 10;
    /** Bùa Nội Lực Bang Hội (1691): +10% KI cho toàn bộ thành viên */
    public static final int CLAN_NOI_LUC_PCT = 10;
    /** Bùa Chí Mạng Bang Hội (1692): +5% chí mạng cho toàn bộ thành viên */
    public static final int CLAN_CHI_MANG_ADD = 5;

    private CharmEffectService() {
    }

    /** 1. Cộng Bùa Sinh Lực Bang Hội (799): +10% HP. */
    public static long applyHpBonus(Player player, long hpMax) {
        if (CharmService.gI().hasClanCharm(player, CharmType.CLAN_SINH_LUC)) {
            hpMax += (hpMax * CLAN_SINH_LUC_PCT / 100L);
        }
        return hpMax;
    }

    /** 2. Cộng Bùa Nội Lực Bang Hội (1691): +10% KI. */
    public static long applyKiBonus(Player player, long mpMax) {
        if (CharmService.gI().hasClanCharm(player, CharmType.CLAN_NOI_LUC)) {
            mpMax += (mpMax * CLAN_NOI_LUC_PCT / 100L);
        }
        return mpMax;
    }

    /** 3. Cộng Bùa Sức Đánh Bang Hội (798): +10% Sức đánh. */
    public static long applyDameBonus(Player player, long dame) {
        if (CharmService.gI().hasClanCharm(player, CharmType.CLAN_SUC_DANH)) {
            dame += (dame * CLAN_SUC_DANH_PCT / 100L);
        }
        return dame;
    }

    /** 4. Trả về chỉ số chí mạng cộng thêm từ Bùa Chí Mạng Bang Hội (1692): +5%. */
    public static int getCritBonus(Player player) {
        return CharmService.gI().hasClanCharm(player, CharmType.CLAN_CHI_MANG) ? CLAN_CHI_MANG_ADD : 0;
    }

    /**
     * 5. Cộng dồn TNSM từ bùa theo đúng đối tượng:
     * <ul>
     *   <li>Nhân vật thường: {@code TRI_TUE} (+100%), {@code TRI_TUE_X2} (+200%), {@code CLAN_TRI_TUE} (+50%).</li>
     *   <li>Đệ tử: lấy {@code master}, cộng {@code DE_TU} (+100%), {@code DE_TU_X2} (+200%), {@code CLAN_DE_TU} (+50%).</li>
     * </ul>
     */
    public static long applyPowerBonus(Player player, long baseTiemNang) {
        if (player == null || baseTiemNang <= 0L) {
            return baseTiemNang;
        }
        long total = baseTiemNang;
        if (!player.isPet) {
            if (CharmService.gI().hasPersonalCharm(player, CharmType.TRI_TUE)) {
                total += (baseTiemNang * TRI_TUE_POWER_PCT / 100L);
            }
            if (CharmService.gI().hasPersonalCharm(player, CharmType.TRI_TUE_X2)) {
                total += (baseTiemNang * TRI_TUE_X2_POWER_PCT / 100L);
            }
            if (CharmService.gI().hasClanCharm(player, CharmType.CLAN_TRI_TUE)) {
                total += (baseTiemNang * CLAN_TRI_TUE_POWER_PCT / 100L);
            }
        } else {
            Player master = ((Pet) player).master;
            if (CharmService.gI().hasPersonalCharm(master, CharmType.DE_TU)) {
                total += (baseTiemNang * DE_TU_POWER_PCT / 100L);
            }
            if (CharmService.gI().hasPersonalCharm(master, CharmType.DE_TU_X2)) {
                total += (baseTiemNang * DE_TU_X2_POWER_PCT / 100L);
            }
            if (CharmService.gI().hasClanCharm(master, CharmType.CLAN_DE_TU)) {
                total += (baseTiemNang * CLAN_DE_TU_POWER_PCT / 100L);
            }
        }
        return total;
    }

    /** 6. Nhân sát thương cơ bản khi đệ tử đánh quái nếu sư phụ có Bùa Đệ Tử (522/671). */
    public static long applyPetBaseDameBonus(Player player, long dameAttack) {
        if (player != null && player.isPet && ((Pet) player).master != null
                && CharmService.gI().hasPetCharm(((Pet) player).master)) {
            return dameAttack * PET_DAME_MULTIPLIER;
        }
        return dameAttack;
    }

    /** 7. Cộng sát thương đánh quái từ Bùa Mạnh Mẽ (214) cho người chơi và Bùa Đệ Tử (522/671) cho Pet. */
    public static long applyMobAttackBonus(Player plAtt, long dame) {
        if (plAtt == null) {
            return dame;
        }
        if (CharmService.gI().hasPersonalCharm(plAtt, CharmType.MANH_ME)) {
            dame += (dame * MANH_ME_MOB_DAME_PCT / 100L);
        }
        if (plAtt.isPet) {
            Pet pet = (Pet) plAtt;
            if (pet.master != null && CharmService.gI().hasPetCharm(pet.master)) {
                dame *= PET_DAME_MULTIPLIER;
            }
        }
        return dame;
    }

    /** 8. Giảm sát thương nhận vào từ quái nhờ Bùa Da Trâu (215) và Bùa Đệ Tử (522/671) cho Pet. */
    public static long applyMobIncomingDamageReduction(Player target, long dame) {
        if (target == null) {
            return dame;
        }
        if (CharmService.gI().hasPersonalCharm(target, CharmType.DA_TRAU)) {
            dame = dame * (100 - DA_TRAU_REDUCE_PCT) / 100L;
        }
        if (target.isPet) {
            Pet pet = (Pet) target;
            if (pet.master != null && CharmService.gI().hasPetCharm(pet.master)) {
                dame = dame * (100 - PET_INCOMING_REDUCE_PCT) / 100L;
            }
        }
        return dame;
    }

    /** 9. Giới hạn sát thương từ quái để Bùa Bất Tử (217) giữ lại tối thiểu 1 HP. */
    public static long applyImmortalClamp(Player target, boolean isMobAttack, long damage) {
        if (isMobAttack && target != null && target.nPoint != null
                && CharmService.gI().hasPersonalCharm(target, CharmType.BAT_TU)
                && damage >= target.nPoint.hp) {
            return Math.max(0L, target.nPoint.hp - 1L);
        }
        return damage;
    }

    /** 10. Kiểm tra đang ở trạng thái 1 HP được bảo vệ bởi Bùa Bất Tử (217). */
    public static boolean isImmortalAtOneHp(Player plAtt) {
        return plAtt != null && plAtt.nPoint != null
                && CharmService.gI().hasPersonalCharm(plAtt, CharmType.BAT_TU)
                && plAtt.nPoint.hp <= 1L;
    }

    /** 11. Kiểm tra giảm/không tốn thể lực: Pet dùng Bùa Đệ Tử (522/671), Player dùng Bùa Dẻo Dai (218). */
    public static boolean hasUnlimitedStamina(Player player) {
        if (player == null) {
            return false;
        }
        if (player.isPet) {
            return CharmService.gI().hasPetCharm(((Pet) player).master);
        }
        return CharmService.gI().hasPersonalCharm(player, CharmType.DEO_DAI);
    }

    /** 12. Kiểm tra Bùa Oai Hùng (216): Quái Thủ Lĩnh sợ, đánh yếu như quái thường. */
    public static boolean isLeaderMobFeared(Player player) {
        return CharmService.gI().hasPersonalCharm(player, CharmType.OAI_HUNG);
    }

    /** 13. Kiểm tra Bùa Thu Hút (219): tự lấy {@code master} nếu là {@link Pet}. */
    public static boolean canAutoLoot(Player player) {
        if (player == null) {
            return false;
        }
        Player owner = player.isPet ? ((Pet) player).master : player;
        return CharmService.gI().hasPersonalCharm(owner, CharmType.THU_HUT);
    }

    /** 14. Kiểm tra đệ tử được phép tự đánh khi sư phụ đứng yên nhờ Bùa Đệ Tử (522/671). */
    public static boolean canPetAutoAttackWhenMasterIdle(Player master) {
        return CharmService.gI().hasPetCharm(master);
    }
}
