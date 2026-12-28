package nro.domain.charm;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import nro.consts.ConstOption;
import nro.domain.item.Item.ItemOption;
import nro.domain.item.ItemService;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.system.Template.ItemOptionTemplate;
import nro.domain.player.system.Template.ItemTemplate;

/**
 * Single Source of Truth Data-Driven cho toàn bộ tác dụng của 16 loại Bùa ({@code type = 20}).
 * <p>
 * Toàn bộ chỉ số phần trăm / cộng thẳng được đọc động từ {@code item_template_option}
 * ({@link ItemTemplate#itemOptions}); các hằng số fallback chỉ dùng khi template chưa nạp (unit test không có DB).
 */
public final class CharmEffectService {

    // ==================== HẰNG SỐ FALLBACK (KHI CHƯA NẠP DB TEMPLATE) ====================
    /** Bùa Trí Tuệ (213): +100% TNSM bản thân (option 50) */
    public static final int TRI_TUE_POWER_PCT = 100;
    /** Bùa Trí Tuệ x2 (672): +200% TNSM bản thân (option 50) */
    public static final int TRI_TUE_X2_POWER_PCT = 200;
    /** Bùa Đệ Tử (522): +100% TNSM cho đệ tử (option 51) */
    public static final int DE_TU_POWER_PCT = 100;
    /** Bùa Đệ Tử x2 (671): +200% TNSM cho đệ tử (option 51) */
    public static final int DE_TU_X2_POWER_PCT = 200;
    /** Bùa Mạnh Mẽ (214): +150% sức đánh khi đánh quái (option 6) */
    public static final int MANH_ME_MOB_DAME_PCT = 150;
    /** Bùa Da Trâu (215): -25% sát thương nhận vào từ quái (option 111) */
    public static final int DA_TRAU_REDUCE_PCT = 25;
    /** Trần tối đa giảm % sát thương nhận vào từ quái */
    public static final int MAX_MOB_DAMAGE_REDUCE_PCT = 90;
    /** Hệ số nhân sát thương đệ tử đánh quái khi sư phụ bật Bùa Đệ Tử (522/671) */
    public static final int PET_DAME_MULTIPLIER = 2;
    /** Giảm % sát thương quái đánh đệ tử khi sư phụ bật Bùa Đệ Tử (522/671) */
    public static final int PET_INCOMING_REDUCE_PCT = 50;

    /** Bùa Trí Tuệ Bang Hội (797): +50% TNSM (option 50) */
    public static final int CLAN_TRI_TUE_POWER_PCT = 50;
    /** Bùa Đệ Tử Bang Hội (1522): +50% TNSM đệ tử (option 51) */
    public static final int CLAN_DE_TU_POWER_PCT = 50;
    /** Bùa Sức Đánh Bang Hội (798): +10% sức đánh (option 1) */
    public static final int CLAN_SUC_DANH_PCT = 10;
    /** Bùa Sinh Lực Bang Hội (799): +10% HP (option 8) */
    public static final int CLAN_SINH_LUC_PCT = 10;
    /** Bùa Nội Lực Bang Hội (1691): +10% KI (option 10) */
    public static final int CLAN_NOI_LUC_PCT = 10;
    /** Bùa Chí Mạng Bang Hội (1692): +5% chí mạng (option 2) */
    public static final int CLAN_CHI_MANG_ADD = 5;

    private static final Map<Integer, List<ItemOption>> FALLBACK_OPTIONS = buildFallbackOptions();

    private static final Function<Integer, List<ItemOption>> DEFAULT_OPTION_PROVIDER = itemId -> {
        ItemTemplate tpl = ItemService.gI().getTemplate(itemId.shortValue());
        if (tpl == null) {
            return null;
        }
        return tpl.itemOptions != null ? tpl.itemOptions : Collections.emptyList();
    };

    private static volatile Function<Integer, List<ItemOption>> optionProvider = DEFAULT_OPTION_PROVIDER;

    private CharmEffectService() {
    }

    /**
     * Ghi đè nguồn đọc {@code ItemTemplate.itemOptions} phục vụ unit test.
     * Nếu hàm trả về {@code null} cho một {@code itemId}, hệ thống sẽ fallback về bảng mặc định.
     */
    public static void setOptionProvider(Function<Integer, List<ItemOption>> provider) {
        optionProvider = (provider != null) ? provider : DEFAULT_OPTION_PROVIDER;
    }

    public static void resetOptionProvider() {
        optionProvider = DEFAULT_OPTION_PROVIDER;
    }

    /**
     * Cộng dồn giá trị {@code param} của {@code optionId} từ toàn bộ các bùa ({@code PERSONAL} và {@code CLAN})
     * đang có hiệu lực trên {@code player}.
     */
    public static int sumActiveCharmOption(Player player, int optionId) {
        if (player == null) {
            return 0;
        }
        int total = 0;
        for (CharmType type : CharmType.values()) {
            boolean active = (type.scope == CharmScope.PERSONAL)
                    ? CharmService.gI().hasPersonalCharm(player, type)
                    : CharmService.gI().hasClanCharm(player, type);
            if (!active) {
                continue;
            }
            List<ItemOption> options = resolveOptionsForCharm(type.itemId);
            for (ItemOption opt : options) {
                if (opt != null && opt.optionTemplate != null && opt.optionTemplate.id == optionId) {
                    total += opt.param;
                }
            }
        }
        return total;
    }

    /** 1. Cộng % HP từ các bùa đang bật (option {@link ConstOption#HP_PERCENT}). */
    public static long applyHpBonus(Player player, long hpMax) {
        int pct = sumActiveCharmOption(player, ConstOption.HP_PERCENT);
        if (pct > 0) {
            hpMax += (hpMax * pct / 100L);
        }
        return hpMax;
    }

    /** 2. Cộng % KI từ các bùa đang bật (option {@link ConstOption#KI_PERCENT}). */
    public static long applyKiBonus(Player player, long mpMax) {
        int pct = sumActiveCharmOption(player, ConstOption.KI_PERCENT);
        if (pct > 0) {
            mpMax += (mpMax * pct / 100L);
        }
        return mpMax;
    }

    /** 3. Cộng % Sức đánh từ các bùa đang bật (option {@link ConstOption#ATTACK_PERCENT}). */
    public static long applyDameBonus(Player player, long dame) {
        int pct = sumActiveCharmOption(player, ConstOption.ATTACK_PERCENT);
        if (pct > 0) {
            dame += (dame * pct / 100L);
        }
        return dame;
    }

    /** 4. Trả về chí mạng cộng thêm từ các bùa đang bật (option {@link ConstOption#CRIT_RATE}). */
    public static int getCritBonus(Player player) {
        return sumActiveCharmOption(player, ConstOption.CRIT_RATE);
    }

    /**
     * 5. Cộng dồn % TNSM từ các bùa đang bật:
     * <ul>
     *   <li>Nhân vật thường: tổng {@link ConstOption#TNSM_PERCENT} (50) của bản thân + bang hội.</li>
     *   <li>Đệ tử: tổng {@link ConstOption#PET_TNSM_PERCENT} (51) của sư phụ + bang hội.</li>
     * </ul>
     */
    public static long applyPowerBonus(Player player, long baseTiemNang) {
        if (player == null || baseTiemNang <= 0L) {
            return baseTiemNang;
        }
        int pct = !player.isPet
                ? sumActiveCharmOption(player, ConstOption.TNSM_PERCENT)
                : sumActiveCharmOption(((Pet) player).master, ConstOption.PET_TNSM_PERCENT);
        if (pct <= 0) {
            return baseTiemNang;
        }
        return baseTiemNang + (baseTiemNang * pct / 100L);
    }

    /** 6. Nhân sát thương cơ bản khi đệ tử đánh quái nếu sư phụ bật Bùa Đệ Tử (522/671). */
    public static long applyPetBaseDameBonus(Player player, long dameAttack) {
        if (player != null && player.isPet && ((Pet) player).master != null
                && CharmService.gI().hasPetCharm(((Pet) player).master)) {
            return dameAttack * PET_DAME_MULTIPLIER;
        }
        return dameAttack;
    }

    /** 7. Cộng % sát thương đánh quái ({@link ConstOption#ATTACK_MOB_PERCENT}) cho người chơi và x2 cho Pet. */
    public static long applyMobAttackBonus(Player plAtt, long dame) {
        if (plAtt == null) {
            return dame;
        }
        if (!plAtt.isPet) {
            int pct = sumActiveCharmOption(plAtt, ConstOption.ATTACK_MOB_PERCENT);
            if (pct > 0) {
                dame += (dame * pct / 100L);
            }
        } else {
            Pet pet = (Pet) plAtt;
            if (pet.master != null && CharmService.gI().hasPetCharm(pet.master)) {
                dame *= PET_DAME_MULTIPLIER;
            }
        }
        return dame;
    }

    /**
     * 8. Giảm % sát thương nhận vào từ quái ({@link ConstOption#REDUCE_MOB_DAMAGE_PERCENT}, trần 90%,
     * giữ tối thiểu 1 nếu {@code dame > 0}) cho người chơi và -50% cho Pet có Bùa Đệ Tử.
     */
    public static long applyMobIncomingDamageReduction(Player target, long dame) {
        if (target == null || dame <= 0L) {
            return dame;
        }
        if (!target.isPet) {
            int pct = Math.min(MAX_MOB_DAMAGE_REDUCE_PCT,
                    Math.max(0, sumActiveCharmOption(target, ConstOption.REDUCE_MOB_DAMAGE_PERCENT)));
            if (pct > 0) {
                dame = Math.max(1L, dame - (dame * pct / 100L));
            }
        } else {
            Pet pet = (Pet) target;
            if (pet.master != null && CharmService.gI().hasPetCharm(pet.master)) {
                dame = Math.max(1L, dame * (100 - PET_INCOMING_REDUCE_PCT) / 100L);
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

    private static List<ItemOption> resolveOptionsForCharm(int itemId) {
        List<ItemOption> provided = optionProvider.apply(itemId);
        if (provided != null) {
            return provided;
        }
        return FALLBACK_OPTIONS.getOrDefault(itemId, Collections.emptyList());
    }

    private static Map<Integer, List<ItemOption>> buildFallbackOptions() {
        Map<Integer, List<ItemOption>> map = new HashMap<>();
        map.put(CharmType.TRI_TUE.itemId, List.of(fallbackOption(ConstOption.TNSM_PERCENT, TRI_TUE_POWER_PCT)));
        map.put(CharmType.MANH_ME.itemId, List.of(fallbackOption(ConstOption.ATTACK_MOB_PERCENT, MANH_ME_MOB_DAME_PCT)));
        map.put(CharmType.DA_TRAU.itemId, List.of(fallbackOption(ConstOption.REDUCE_MOB_DAMAGE_PERCENT, DA_TRAU_REDUCE_PCT)));
        map.put(CharmType.DE_TU.itemId, List.of(fallbackOption(ConstOption.PET_TNSM_PERCENT, DE_TU_POWER_PCT)));
        map.put(CharmType.DE_TU_X2.itemId, List.of(fallbackOption(ConstOption.PET_TNSM_PERCENT, DE_TU_X2_POWER_PCT)));
        map.put(CharmType.TRI_TUE_X2.itemId, List.of(fallbackOption(ConstOption.TNSM_PERCENT, TRI_TUE_X2_POWER_PCT)));
        map.put(CharmType.CLAN_TRI_TUE.itemId, List.of(fallbackOption(ConstOption.TNSM_PERCENT, CLAN_TRI_TUE_POWER_PCT)));
        map.put(CharmType.CLAN_SUC_DANH.itemId, List.of(fallbackOption(ConstOption.ATTACK_PERCENT, CLAN_SUC_DANH_PCT)));
        map.put(CharmType.CLAN_SINH_LUC.itemId, List.of(fallbackOption(ConstOption.HP_PERCENT, CLAN_SINH_LUC_PCT)));
        map.put(CharmType.CLAN_DE_TU.itemId, List.of(fallbackOption(ConstOption.PET_TNSM_PERCENT, CLAN_DE_TU_POWER_PCT)));
        map.put(CharmType.CLAN_NOI_LUC.itemId, List.of(fallbackOption(ConstOption.KI_PERCENT, CLAN_NOI_LUC_PCT)));
        map.put(CharmType.CLAN_CHI_MANG.itemId, List.of(fallbackOption(ConstOption.CRIT_RATE, CLAN_CHI_MANG_ADD)));
        return Collections.unmodifiableMap(map);
    }

    private static ItemOption fallbackOption(int optionId, int param) {
        ItemOptionTemplate tpl = new ItemOptionTemplate();
        tpl.id = optionId;
        tpl.name = "Option " + optionId + " +#";
        return new ItemOption(tpl, param);
    }
}
