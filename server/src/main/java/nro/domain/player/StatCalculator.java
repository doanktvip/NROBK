package nro.domain.player;

import java.util.List;
import nro.consts.ConstOption;
import nro.consts.ConstPlayer;
import nro.domain.charm.CharmEffectService;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.item.ItemService;
import nro.domain.player.badges.BagesTemplate;
import nro.domain.player.radar.Card;
import nro.domain.player.radar.OptionCard;
import nro.domain.world.map.MapService;
import nro.utils.Logger;
import nro.utils.SkillUtil;
import nro.utils.Util;

/**
 * Pure stat computation engine extracted from {@link NPoint}.
 * <p>
 * Computes static stats (HP, KI, Attack, Defense) linearly with a single additive percentage total
 * followed by 3 ordered special layers (Fusion -> Consumable Multipliers -> Halving),
 * and enforces all stat caps centrally in {@link #applyStatCaps(NPoint)}.
 */
public class StatCalculator {

    // ==================== TRẦN CHỈ SỐ TẬP TRUNG (STAT CAPS) ====================
    public static final int MAX_DODGE_PERCENT = 75;
    public static final int MAX_REDUCE_DAMAGE_PERCENT = 80;
    public static final int MAX_REDUCE_MOB_DAMAGE_PERCENT = 80;
    public static final int MAX_CC_REDUCE_PERCENT = 80;

    public static final int MAX_CRIT_PERCENT = 100;
    public static final int MAX_CRIT_DODGE_PERCENT = 100;
    public static final int MAX_ARMOR_PENETRATION_PERCENT = 100;
    public static final int MAX_TRUE_DAMAGE_PERCENT = 100;
    public static final int MAX_REFLECT_PERCENT = 100;
    public static final int MAX_LIFESTEAL_PERCENT = 100;
    public static final int MAX_VO_HIEU_CHUONG_PERCENT = 100;
    public static final int MAX_REGEN_PERCENT = 100;
    public static final int MAX_BOM_PERCENT = 100;

    private final NPoint np;

    public StatCalculator(NPoint np) {
        this.np = np;
    }

    /**
     * Pure helper: safely add gold without overflowing or exceeding {@link Inventory#LIMIT_GOLD}.
     */
    public static long addGoldCapped(long currentGold, long delta, long limitGold) {
        if (delta <= 0) {
            return Math.max(0L, currentGold + delta);
        }
        long maxAdd = Math.max(0L, limitGold - currentGold);
        return currentGold + Math.min(delta, maxAdd);
    }

    /**
     * Pure helper: apply percentage bonus linearly using {@code long} arithmetic.
     */
    public static long applyPercentBonus(long baseValue, int percent) {
        return applyLinearPercent(baseValue, percent);
    }

    /**
     * Pure helper: apply total additive percentage bonus linearly using {@code long} arithmetic:
     * {@code max(0, baseValue * max(0, 100 + totalPercent) / 100)}.
     */
    public static long applyLinearPercent(long baseValue, long totalPercent) {
        if (baseValue <= 0L) {
            return 0L;
        }
        long factor = Math.max(0L, 100L + totalPercent);
        return baseValue * factor / 100L;
    }

    public void calPoint() {
        if (np.player.pet != null) {
            np.player.pet.nPoint.setPointWhenWearClothes();
        }
        this.setPointWhenWearClothes();
    }

    public int getRealTlNeDon() {
        return CombatFormula.calcEffectiveDodge(
                np.tlNeDon,
                np.xinbatoDodgePct,
                np.tlNeDonBuffXinbato,
                0,
                MAX_DODGE_PERCENT);
    }

    /**
     * Áp toàn bộ trần chỉ số (Stat Cap) tập trung cho tổng chỉ số cuối cùng
     * từ trang bị + cải trang + danh hiệu + radar + bùa + nội tại.
     */
    public static void applyStatCaps(NPoint np) {
        if (np == null) {
            return;
        }
        np.tlNeDon = (short) CombatFormula.clamp(np.tlNeDon, 0, MAX_DODGE_PERCENT);
        np.tlGiamSatThuong = (short) CombatFormula.clamp(np.tlGiamSatThuong, 0, MAX_REDUCE_DAMAGE_PERCENT);
        np.tlGiamSatThuongQuai = (short) CombatFormula.clamp(np.tlGiamSatThuongQuai, 0, MAX_REDUCE_MOB_DAMAGE_PERCENT);
        np.tlGiamKhongChe = (short) CombatFormula.clamp(np.tlGiamKhongChe, 0, MAX_CC_REDUCE_PERCENT);

        np.crit = CombatFormula.clamp(np.crit, 0, MAX_CRIT_PERCENT);
        np.tlNeChiMang = (short) CombatFormula.clamp(np.tlNeChiMang, 0, MAX_CRIT_DODGE_PERCENT);
        np.tlXuyenGiap = (short) CombatFormula.clamp(np.tlXuyenGiap, 0, MAX_ARMOR_PENETRATION_PERCENT);
        np.tlSatThuongChuan = (short) CombatFormula.clamp(np.tlSatThuongChuan, 0, MAX_TRUE_DAMAGE_PERCENT);
        np.tlPST = (short) CombatFormula.clamp(np.tlPST, 0, MAX_REFLECT_PERCENT);
        np.tlHutHp = (short) CombatFormula.clamp(np.tlHutHp, 0, MAX_LIFESTEAL_PERCENT);
        np.tlHutMp = (short) CombatFormula.clamp(np.tlHutMp, 0, MAX_LIFESTEAL_PERCENT);
        np.voHieuChuong = CombatFormula.clamp(np.voHieuChuong, 0, MAX_VO_HIEU_CHUONG_PERCENT);
        np.tlHpHoi = (short) CombatFormula.clamp(np.tlHpHoi, 0, MAX_REGEN_PERCENT);
        np.tlMpHoi = (short) CombatFormula.clamp(np.tlMpHoi, 0, MAX_REGEN_PERCENT);
        np.tlBom = (short) CombatFormula.clamp(np.tlBom, 0, MAX_BOM_PERCENT);

        np.tlHutHpMpXQ = (short) CombatFormula.clamp(np.tlHutHpMpXQ, 0, 100);
        np.cuteHealPct = CombatFormula.clamp(np.cuteHealPct, 0, 100);
        np.mpHoiCute = CombatFormula.clamp(np.mpHoiCute, 0, 100);
        np.tlHpGiamODo = (short) CombatFormula.clamp(np.tlHpGiamODo, 0, 100);
    }

    void setPointWhenWearClothes() {
        resetPoint();
        if (np.player == null) {
            return;
        }
        boolean isFused = np.player.fusion != null && np.player.fusion.typeFusion != ConstPlayer.NON_FUSION;

        if (np.player.rewardBlackBall != null && np.player.rewardBlackBall.timeOutOfDateReward != null) {
            long now = System.currentTimeMillis();
            if (np.player.rewardBlackBall.timeOutOfDateReward[2] > now) {
                np.tlHutHp += RewardBlackBall.getParamForStar(3, RewardBlackBall.R3S_1);
            }
            if (np.player.rewardBlackBall.timeOutOfDateReward[3] > now) {
                np.tlPST += RewardBlackBall.getParamForStar(4, RewardBlackBall.R4S_2);
            }
            if (np.player.rewardBlackBall.timeOutOfDateReward[4] > now) {
                np.tlSDCM += RewardBlackBall.getParamForStar(5, RewardBlackBall.R5S_1);
            }
            if (np.player.rewardBlackBall.timeOutOfDateReward[6] > now) {
                np.tlNeDon += RewardBlackBall.getParamForStar(7, RewardBlackBall.R7S_1);
            }
        }

        // Option danh hiệu (dùng chung bộ ánh xạ ConstOption)
        if (np.player.dataBadges != null && !np.player.dataBadges.isEmpty()) {
            List<ItemOption> badgeOptions = BagesTemplate.sendListItemOption(np.player);
            applyItemOptions(np, badgeOptions, isFused);
        }

        // Option thẻ radar đang dùng
        if (np.player.Cards != null) {
            Card card = np.player.Cards.stream().filter(r -> r != null && r.Used == 1).findFirst().orElse(null);
            if (card != null && card.Options != null) {
                for (OptionCard io : card.Options) {
                    if (io != null && (io.active == card.Level || (card.Level == -1 && io.active == 0))) {
                        applyOptionIdParam(np, io.id, io.param);
                    }
                }
            }
        }

        // Bông tai cấp 2 & cấp 3 trong hành trang khi hợp thể
        if (np.player.fusion != null && np.player.inventory != null && np.player.inventory.itemsBag != null) {
            if (np.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
                np.player.inventory.itemsBag.stream()
                        .filter(it -> it != null && it.isNotNullItem() && it.template.id == 921)
                        .findFirst()
                        .ifPresent(btc2 -> {
                            applyItemOptions(np, btc2.itemOptions, true);
                            int lv = btc2.getOptionParam(ConstOption.UPGRADE_LEVEL);
                            if (lv > 0) {
                                np.levelBT = lv;
                            }
                        });
            } else if (np.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3) {
                np.player.inventory.itemsBag.stream()
                        .filter(it -> it != null && it.isNotNullItem() && it.template.id == 1819)
                        .findFirst()
                        .ifPresent(btc3 -> {
                            applyItemOptions(np, btc3.itemOptions, true);
                            int lv = btc3.getOptionParam(ConstOption.UPGRADE_LEVEL);
                            if (lv > 0) {
                                np.levelBT = lv;
                            }
                        });
            }
        }

        if (np.player.setClothes != null) {
            np.player.setClothes.worldcup = 0;
        }
        if (np.player.inventory != null && np.player.inventory.itemsBody != null) {
            for (Item item : np.player.inventory.itemsBody) {
                if (item != null && item.isNotNullItem()) {
                    if (np.player.setClothes != null) {
                        switch (item.template.id) {
                            case 966, 982, 983, 883, 904 ->
                                np.player.setClothes.worldcup++;
                        }
                    }
                    if (item.template.id >= 592 && item.template.id <= 594) {
                        np.teleport = true;
                    }
                    applyItemOptions(np, item.itemOptions, isFused);
                }
            }
        }

        // Option từ toàn bộ bùa đang bật (cá nhân + bang hội)
        List<ItemOption> charmOptions = CharmEffectService.getActiveCharmOptions(np.player);
        if (!charmOptions.isEmpty()) {
            applyItemOptions(np, charmOptions, isFused);
        }

        // Sức đánh chí mạng từ Set Nail / Thức ăn 2 / Nước mía 3 (tính 1 lần để setBasePoint idempotent)
        if (np.player.setClothes != null && np.player.setClothes.nail >= 2) {
            np.tlSDCM += 10;
        }
        if (np.player.itemTime != null && np.player.itemTime.isEatMeal2 && np.player.itemTime.iconMeal2 == 8061) {
            np.tlSDCM += 5;
        }
        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia3) {
            np.tlSDCM += 10;
        }

        setDameTrainArmor();
        setOutfitFusion();
        applyStatCaps(np);
        setBasePoint();
        setSpeed();
    }

    /**
     * Áp toàn bộ option của một trang bị lên {@link NPoint}:
     * <ul>
     *   <li>Kiểm tra cờ {@link ConstOption#ONLY_WHEN_FUSION} (64) — bỏ qua cả món nếu chưa hợp thể.</li>
     *   <li>{@link ConstOption#BONUS_STAT_PERCENT} (106) chỉ nhân các chỉ số gốc nằm <b>trước</b>
     *       {@link ConstOption#CRYSTAL_STAR_SEPARATOR} (114), tuyệt đối không nhân chỉ số Sao Pha Lê phía sau.</li>
     *   <li>Bỏ qua metadata Sao Pha Lê ({@code 45, 113, 114}); Aura ({@code 65, 66, 101}) lấy {@code Math.max}.</li>
     * </ul>
     */
    public static void applyItemOptions(NPoint nPoint, List<ItemOption> itemOptions, boolean isFused) {
        if (nPoint == null || itemOptions == null || itemOptions.isEmpty()) {
            return;
        }
        boolean fusionOnly = false;
        int bonusStatPct = 0;
        boolean seenSeparatorInScan = false;
        for (ItemOption io : itemOptions) {
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            int optId = io.optionTemplate.id;
            if (optId == ConstOption.ONLY_WHEN_FUSION) {
                fusionOnly = true;
            } else if (optId == ConstOption.CRYSTAL_STAR_SEPARATOR) {
                seenSeparatorInScan = true;
            } else if (!seenSeparatorInScan && optId == ConstOption.BONUS_STAT_PERCENT && io.param > 0) {
                bonusStatPct += io.param;
            }
        }
        if (fusionOnly && !isFused) {
            return;
        }

        boolean afterCrystalSeparator = false;
        boolean countedTinhAn = false;
        boolean countedNguyetAn = false;
        boolean countedNhatAn = false;

        for (ItemOption io : itemOptions) {
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            int optId = io.optionTemplate.id;
            if (optId == ConstOption.CRYSTAL_STAR_SEPARATOR) {
                afterCrystalSeparator = true;
                continue;
            }
            if (optId == ConstOption.CRYSTAL_STAR_MAX_SLOT
                    || optId == ConstOption.CRYSTAL_STAR_EQUIPPED) {
                continue;
            }
            if (optId == ConstOption.SEAL_TINH_AN) {
                if (countedTinhAn) {
                    continue;
                }
                countedTinhAn = true;
            } else if (optId == ConstOption.SEAL_NGUYET_AN) {
                if (countedNguyetAn) {
                    continue;
                }
                countedNguyetAn = true;
            } else if (optId == ConstOption.SEAL_NHAT_AN) {
                if (countedNhatAn) {
                    continue;
                }
                countedNhatAn = true;
            }

            int param = io.param;
            if (!afterCrystalSeparator && bonusStatPct > 0 && isScalableBonusOption(optId) && param > 0) {
                param = (int) Math.min(Integer.MAX_VALUE, param + ((long) param * bonusStatPct / 100L));
            }
            applyOptionIdParam(nPoint, optId, param);
        }
    }

    /**
     * Hàm dùng chung duy nhất để áp một {@link ItemOption} theo chuẩn {@link ConstOption} (0..114).
     */
    public static void applyItemOption(NPoint nPoint, ItemOption io, boolean isFusionOnly) {
        if (nPoint == null || io == null || io.optionTemplate == null) {
            return;
        }
        if (isFusionOnly) {
            boolean isFused = nPoint.player != null
                    && nPoint.player.fusion != null
                    && nPoint.player.fusion.typeFusion != ConstPlayer.NON_FUSION;
            if (!isFused) {
                return;
            }
        }
        applyOptionIdParam(nPoint, io.optionTemplate.id, io.param);
    }

    private static boolean isScalableBonusOption(int optionId) {
        return (optionId >= ConstOption.ATTACK_FLAT && optionId <= ConstOption.KI_REGEN_PERCENT_30S)
                || optionId == ConstOption.RESTORE_HP_KI_FLAT
                || optionId == ConstOption.SD_HP_KI_PERCENT
                || optionId == ConstOption.REDUCE_MOB_DAMAGE_PERCENT;
    }

    public static void applyOptionIdParam(NPoint nPoint, int optionId, int param) {
        if (nPoint == null) {
            return;
        }
        switch (optionId) {
            // ==================== TYPE 0: CHỈ SỐ TĨNH ====================
            case ConstOption.ATTACK_FLAT -> nPoint.dameAdd += param;
            case ConstOption.ATTACK_PERCENT -> nPoint.tlDamePct += param;
            case ConstOption.CRIT_RATE -> nPoint.critAdd += param;
            case ConstOption.CRIT_DAMAGE_PERCENT -> nPoint.tlSDCM += param;
            case ConstOption.ACCURACY_PERCENT -> nPoint.tlchinhxac += param;
            case ConstOption.ARMOR_PENETRATION_PERCENT -> nPoint.tlXuyenGiap += param;
            case ConstOption.ATTACK_MOB_PERCENT -> nPoint.tlDameMobPct += param;
            case ConstOption.HP_FLAT -> nPoint.hpAdd += param;
            case ConstOption.HP_PERCENT -> nPoint.tlHpPct += param;
            case ConstOption.KI_FLAT -> nPoint.mpAdd += param;
            case ConstOption.KI_PERCENT -> nPoint.tlMpPct += param;
            case ConstOption.HP_KI_FLAT -> {
                nPoint.hpAdd += param;
                nPoint.mpAdd += param;
            }
            case ConstOption.HP_KI_PERCENT -> {
                nPoint.tlHpPct += param;
                nPoint.tlMpPct += param;
            }
            case ConstOption.DEFENSE_FLAT -> nPoint.defAdd += param;
            case ConstOption.DEFENSE_PERCENT -> nPoint.tlDefPct += param;
            case ConstOption.DODGE_PERCENT -> nPoint.tlNeDon += param;
            case ConstOption.CRIT_DODGE_PERCENT -> nPoint.tlNeChiMang += param;
            case ConstOption.HP_REGEN_FLAT_30S -> nPoint.hpHoiAdd += param;
            case ConstOption.KI_REGEN_FLAT_30S -> nPoint.mpHoiAdd += param;
            case ConstOption.HP_REGEN_PERCENT_30S -> nPoint.tlHpHoi += param;
            case ConstOption.KI_REGEN_PERCENT_30S -> nPoint.tlMpHoi += param;
            case ConstOption.RESTORE_HP_KI_FLAT -> {
                nPoint.hpHoiAdd += param;
                nPoint.mpHoiAdd += param;
            }
            case ConstOption.SD_HP_KI_PERCENT -> {
                nPoint.tlDamePct += param;
                nPoint.tlHpPct += param;
                nPoint.tlMpPct += param;
            }
            case ConstOption.REDUCE_MOB_DAMAGE_PERCENT -> nPoint.tlGiamSatThuongQuai += param;

            // ==================== TYPE 1: CHIẾN ĐẤU ====================
            case ConstOption.LIFESTEAL_HP_PERCENT -> nPoint.tlHutHp += param;
            case ConstOption.LIFESTEAL_KI_PERCENT -> nPoint.tlHutMp += param;
            case ConstOption.NULLIFY_BLAST_TO_HP_PERCENT -> nPoint.voHieuChuong += param;
            case ConstOption.DRAIN_HP_KI_AROUND_5S -> nPoint.tlHutHpMpXQ += param;
            case ConstOption.REFLECT_DAMAGE_PERCENT -> nPoint.tlPST += param;
            case ConstOption.REDUCE_DAMAGE_PERCENT -> nPoint.tlGiamSatThuong += param;
            case ConstOption.TRUE_DAMAGE_PERCENT -> nPoint.tlSatThuongChuan += param;
            case ConstOption.BOSS_DAMAGE_PERCENT -> nPoint.tlDameBoss += param;
            case ConstOption.MELEE_DAMAGE_PERCENT -> nPoint.tlDameCanChien += param;
            case ConstOption.BLAST_DAMAGE_PERCENT -> nPoint.tlDameChuong += param;
            case ConstOption.ULTIMATE_DAMAGE_PERCENT -> nPoint.tlDameChieuCuoi += param;
            case ConstOption.EGG_MINION_DAMAGE_PERCENT -> nPoint.tlDameDeTrung += param;
            case ConstOption.EXPLODE_ON_DEATH_CHANCE -> nPoint.tlBom += param;
            case ConstOption.PETRIFY_AROUND_30S -> nPoint.isHoaDa = true;
            case ConstOption.REDUCE_CC_DURATION_PERCENT -> nPoint.tlGiamKhongChe += param;

            // ==================== TYPE 2 & 3: ẤN & THƯỞNG ====================
            case ConstOption.SEAL_TINH_AN -> nPoint.setTinhAn += 1;
            case ConstOption.SEAL_NGUYET_AN -> nPoint.setNguyetAn += 1;
            case ConstOption.SEAL_NHAT_AN -> nPoint.setNhatAn += 1;
            case ConstOption.BONUS_STAT_PERCENT -> nPoint.tlBonusStat += param;

            // ==================== TYPE 4: TNSM, VÀNG, RỚT ĐỒ ====================
            case ConstOption.TNSM_PERCENT -> nPoint.tlTnsmPct += param;
            case ConstOption.PET_TNSM_PERCENT -> nPoint.tlTNSMPet += param;
            case ConstOption.REDUCE_HALF_STAT_MOB_TNSM_PERCENT -> {
                nPoint.isHalfStatMobTnsm = true;
                nPoint.tlMobOnlyTnsmPct += param;
            }
            case ConstOption.TNSM_MILLION_FLAT -> nPoint.tnsmMillionAdd += param;
            case ConstOption.MOB_GOLD_DROP_PERCENT -> nPoint.tlGold += param;
            case ConstOption.MOB_ITEM_DROP_PERCENT -> nPoint.tlDropItem += param;

            // ==================== TYPE 5: CỜ HÀNH VI, AURA, KHÁNG ====================
            case ConstOption.RESIST_COLD -> nPoint.isKhongLanh = true;
            case ConstOption.RESIST_HEAT -> nPoint.isKhangNong = true;
            case ConstOption.MOB_NON_AGGRESSIVE -> nPoint.isKhongBiQuaiDanh = true;
            case ConstOption.INVISIBLE_OUT_OF_COMBAT -> nPoint.wearingVoHinh = true;
            case ConstOption.DETECT_CRYSTAL_STAR -> nPoint.isDoSPL = true;
            case ConstOption.FLY_NO_KI_COST -> nPoint.isBayKhongTonKi = true;
            case ConstOption.FLY_REGEN_KI -> nPoint.isBayHoiKi = true;
            case ConstOption.FLY_REGEN_HP_KI -> nPoint.isBayHoiHpKi = true;
            case ConstOption.AURA_ATTACK_PERCENT -> {
                if (param > nPoint.auraDamePct) {
                    nPoint.auraDamePct = param;
                }
                if (param > nPoint.tlSexyDame) {
                    nPoint.tlSexyDame = param;
                }
            }
            case ConstOption.AURA_HP_KI_PERCENT -> {
                if (param > nPoint.auraHpKiPct) {
                    nPoint.auraHpKiPct = param;
                }
            }
            case ConstOption.INSTANT_TELEPORT -> nPoint.teleport = true;
            case ConstOption.PET_MELEE_DAMAGE_PERCENT -> nPoint.tlPetDameCanChien += param;
            case ConstOption.PET_BLAST_DAMAGE_PERCENT -> nPoint.tlPetDameChuong += param;
            case ConstOption.CARROT_AROUND_30S -> nPoint.isBienCaRot = true;
            case ConstOption.RESIST_SOLAR_FLARE -> nPoint.khangTDHS = true;
            case ConstOption.CUTE_HEAL_AROUND_PERCENT -> {
                nPoint.cuteHealPct += param;
                nPoint.mpHoiCute += param;
            }
            case ConstOption.CHOCOLATE_AROUND_30S -> nPoint.isBienSocola = true;
            case ConstOption.STINKY_DEBUFF_AROUND_PERCENT -> nPoint.tlHpGiamODo += param;
            case ConstOption.XINBATO_DODGE_AROUND_10S -> {
                if (param > nPoint.xinbatoDodgePct) {
                    nPoint.xinbatoDodgePct = param;
                }
            }
            case ConstOption.RESIST_CARROT -> nPoint.isKhangCaRot = true;
            case ConstOption.CRYSTAL_STAR_MAX_SLOT,
                    ConstOption.CRYSTAL_STAR_EQUIPPED,
                    ConstOption.CRYSTAL_STAR_SEPARATOR -> {
                // Metadata Sao Pha Lê (45, 113, 114): bỏ qua, không cộng chỉ số
            }
            default -> {
                // Metadata / Set Kích Hoạt (xử lý ở SetClothes, InventoryService, Item)
            }
        }
    }

    private static boolean isPorataFusedPet(Player p) {
        if (p == null || !p.isPet) {
            return false;
        }
        Pet pet = (Pet) p;
        if (pet.master == null || pet.master.fusion == null) {
            return false;
        }
        byte typeFusion = pet.master.fusion.typeFusion;
        return typeFusion == ConstPlayer.HOP_THE_PORATA
                || typeFusion == ConstPlayer.HOP_THE_PORATA2
                || typeFusion == ConstPlayer.HOP_THE_PORATA3;
    }

    private static int getPorataPetBonusPercent(Player p) {
        if (!isPorataFusedPet(p)) {
            return 0;
        }
        byte petType = ((Pet) p).typePet;
        if (petType == 2 || petType == 3 || petType == 4) {
            return 20;
        }
        return 0;
    }

    private void setSpeed() {
        if (np.player.isPl()) {
            np.speed = (byte) (8 + 8 * (np.tlSpeed / 100));
        }
    }

    private void setOutfitFusion() {
        if (np.player.inventory == null || np.player.inventory.itemsBody == null
                || np.player.inventory.itemsBody.size() < 6
                || np.player.pet == null
                || np.player.pet.inventory == null
                || np.player.pet.inventory.itemsBody == null
                || np.player.pet.inventory.itemsBody.size() < 6) {
            np.isGogeta = false;
            return;
        }
        Item skin = np.player.inventory.itemsBody.get(5);
        Item pskin = np.player.pet.inventory.itemsBody.get(5);
        if (skin != null && pskin != null && skin.isNotNullItem() && pskin.isNotNullItem()) {
            np.isGogeta = (skin.template.id == 2133 && pskin.template.id == 2134)
                    || (skin.template.id == 2134 && pskin.template.id == 2133);
        } else {
            np.isGogeta = false;
        }
    }

    private void setDameTrainArmor() {
        if (!np.player.isPet && !np.player.isBot && !np.player.isBoss) {
            if (np.player.inventory == null || np.player.inventory.itemsBody == null
                    || np.player.inventory.itemsBody.size() < 7) {
                return;
            }
            try {
                Item gtl = np.player.inventory.itemsBody.get(6);
                if (gtl != null && gtl.isNotNullItem()) {
                    np.wearingTrainArmor = true;
                    np.player.inventory.trainArmor = gtl;
                    np.tlSubSD += ItemService.gI().getPercentTrainArmor(gtl);
                } else {
                    if (np.player.inventory.trainArmor == null && np.player.inventory.itemsBag != null) {
                        gtl = np.player.inventory.itemsBag.stream()
                                .filter(item -> item != null && item.isNotNullItem()
                                        && item.template.type == 32
                                        && item.itemOptions != null
                                        && item.itemOptions.stream()
                                                .anyMatch(io -> io != null && io.optionTemplate != null
                                                        && io.optionTemplate.id == ConstOption.DURABILITY && io.param > 0))
                                .findFirst()
                                .orElse(null);
                        if (gtl == null) {
                            return;
                        }
                        np.player.inventory.trainArmor = gtl;
                    }
                    np.wearingTrainArmor = false;
                    if (np.player.inventory.trainArmor != null && np.player.inventory.trainArmor.itemOptions != null) {
                        for (Item.ItemOption io : np.player.inventory.trainArmor.itemOptions) {
                            if (io != null && io.optionTemplate != null
                                    && io.optionTemplate.id == ConstOption.DURABILITY && io.param > 0) {
                                np.tlDamePct += ItemService.gI().getPercentTrainArmor(np.player.inventory.trainArmor);
                                break;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Logger.error("Lỗi get giáp tập luyện " + np.player.name + "\n" + e + "\n");
            }
        }
    }

    public void setBasePoint() {
        setLtdb();
        setThoBulma();
        setTinhNhatNguyetAn();
        setHpMax();
        setHp();
        setMpMax();
        setMp();
        setDame();
        setDef();
        setCrit();
        setHpHoi();
        setMpHoi();
    }

    private void setLtdb() {
        np.islinhthuydanhbac = np.setltdb >= 5;
    }

    private void setThoBulma() {
        np.isThoBulma = (np.player.inventory != null && np.player.inventory.itemsBody != null
                && np.player.inventory.itemsBody.size() > 5
                && np.player.inventory.itemsBody.get(5) != null
                && np.player.inventory.itemsBody.get(5).isNotNullItem()
                && np.player.inventory.itemsBody.get(5).template.id == 584);
    }

    private void setTinhNhatNguyetAn() {
        np.isTinhAn = np.setTinhAn >= 5;
        np.isNhatAn = np.setNhatAn >= 5;
        np.isNguyetAn = np.setNguyetAn >= 5;
    }

    private void setHpHoi() {
        np.tlHpHoi = (short) CombatFormula.clamp(np.tlHpHoi, 0, MAX_REGEN_PERCENT);
        long regen = (np.hpMax / 100L) + np.hpHoiAdd + (np.hpMax * np.tlHpHoi / 100L);
        np.hpHoi = Util.maxIntValue(regen);
    }

    private void setMpHoi() {
        np.tlMpHoi = (short) CombatFormula.clamp(np.tlMpHoi, 0, MAX_REGEN_PERCENT);
        long regen = (np.mpMax / 100L) + np.mpHoiAdd + (np.mpMax * np.tlMpHoi / 100L);
        np.mpHoi = Util.maxIntValue(regen);
    }

    private void setHpMax() {
        long baseHp = np.hpg + np.hpAdd;
        long totalPct = np.tlHpPct;

        // Set kích hoạt & trang bị đặc biệt
        if (np.player.setClothes != null) {
            if (np.player.setClothes.nappa == 5) {
                totalPct += np.player.setClothes.nappaBonus > 0 ? np.player.setClothes.nappaBonus : 80;
            }
            if (np.player.setClothes.cadicM >= 2) {
                totalPct += 20;
            }
            if (np.player.setClothes.worldcup == 2) {
                totalPct += 10;
            }
        }

        // Aura HP, KI (ConstOption 66) — chỉ lấy giá trị cao nhất giữa tự đeo & đồng đội
        totalPct += Math.max(np.auraHpKiPct, np.auraHpKiBuff);

        // Set Nhật Ấn 5 món
        if (np.isNhatAn) {
            totalPct += 15;
        }

        // Ngọc Rồng Đen 2 sao
        if (np.player.rewardBlackBall != null && np.player.rewardBlackBall.timeOutOfDateReward != null
                && np.player.rewardBlackBall.timeOutOfDateReward[1] > System.currentTimeMillis()) {
            totalPct += RewardBlackBall.getParamForStar(2, RewardBlackBall.R2S_1);
        }

        // Biến khỉ & Huýt sáo (không áp cho pet đang hợp thể)
        boolean isFusedPet = np.player.isPet && ((Pet) np.player).status == Pet.FUSION;
        if (!isFusedPet && np.player.effectSkill != null) {
            if (np.player.effectSkill.isMonkey) {
                totalPct += SkillUtil.getPercentHpMonkey(np.player.effectSkill.levelMonkey);
            }
            if (np.player.effectSkill.tiLeHPHuytSao != 0) {
                totalPct += np.player.effectSkill.tiLeHPHuytSao;
            }
        }

        // Bonus đệ tử khi hợp thể Porata
        totalPct += getPorataPetBonusPercent(np.player);

        // Thức ăn / Rồng xương / Nước mía / Gogeta
        if (np.player.itemTime != null) {
            if (np.player.itemTime.isUseRX) {
                totalPct += 10;
            }
            if (np.player.itemTime.isEatMeal2 && np.player.itemTime.iconMeal2 == 8062) {
                totalPct += 5;
            }
            if (np.player.itemTime.isUseNuocMia1) {
                totalPct += 10;
            }
            if (np.player.itemTime.isUseNuocMia2) {
                totalPct += 10;
            }
            if (np.player.itemTime.isUseNuocMia3) {
                totalPct += 10;
            }
        }
        if (np.isGogeta) {
            totalPct += 10;
        }

        // 1 phép nhân tuyến tính duy nhất
        long hpMax = applyLinearPercent(baseHp, totalPct);

        // Phù hộ map Mabư (flat)
        if (np.player.isPhuHoMapMabu) {
            hpMax += 1_000_000L;
        }

        // Lớp đặc biệt 1 — Hợp thể: cộng HP của đệ tử
        if (np.player.fusion != null && np.player.fusion.typeFusion != ConstPlayer.NON_FUSION && np.player.pet != null) {
            hpMax += np.player.pet.nPoint.hpMax;
        }

        // Lớp đặc biệt 2 — Hệ số nhân tiêu hao (Bổ Huyết / Chibi / Phù NRD)
        if (np.player.itemTime != null) {
            if (np.player.itemTime.isUseBoHuyet2) {
                hpMax = hpMax * 22L / 10L;
            } else if (np.player.itemTime.isUseBoHuyet) {
                hpMax *= 2L;
            }
        }
        if (np.player.effectSkill != null && np.player.effectSkill.isChibi && np.player.typeChibi == 3) {
            hpMax *= 2L;
        }
        if (np.player.zone != null && np.player.effectSkin != null
                && MapService.gI().isMapBlackBallWar(np.player.zone.map.mapId)) {
            hpMax *= Math.max(1, np.player.effectSkin.xHPKI);
        }

        // Lớp đặc biệt 3 — Chia đôi (ConstOption 52 & Map Lạnh)
        if (np.isHalfStatMobTnsm) {
            hpMax /= 2L;
        }
        if (np.player.zone != null && MapService.gI().isMapCold(np.player.zone.map) && !np.isKhongLanh) {
            hpMax /= 2L;
        }

        np.hpMax = Math.max(0L, hpMax);
    }

    private void setHp() {
        np.hp = Math.min(np.hp, np.hpMax);
    }

    private void setMpMax() {
        long baseMp = np.mpg + np.mpAdd;
        long totalPct = np.tlMpPct;

        // Set Picolo (ConstOption 76/77) & Worldcup
        if (np.player.setClothes != null) {
            if (np.player.setClothes.picolo == 5) {
                totalPct += np.player.setClothes.picoloBonus > 0 ? np.player.setClothes.picoloBonus : 100;
            }
            if (np.player.setClothes.worldcup == 2) {
                totalPct += 10;
            }
        }

        // Aura HP, KI (ConstOption 66)
        totalPct += Math.max(np.auraHpKiPct, np.auraHpKiBuff);

        // Set Nguyệt Ấn 5 món
        if (np.isNguyetAn) {
            totalPct += 15;
        }

        // Ngọc Rồng Đen 6 sao
        if (np.player.rewardBlackBall != null && np.player.rewardBlackBall.timeOutOfDateReward != null
                && np.player.rewardBlackBall.timeOutOfDateReward[5] > System.currentTimeMillis()) {
            totalPct += RewardBlackBall.getParamForStar(6, RewardBlackBall.R6S_1);
        }

        // Bonus đệ tử khi hợp thể Porata
        totalPct += getPorataPetBonusPercent(np.player);

        // Gogeta & Rồng xương
        if (np.isGogeta) {
            totalPct += 10;
        }
        if (np.player.itemTime != null && np.player.itemTime.isUseRX) {
            totalPct += 10;
        }

        // 1 phép nhân tuyến tính duy nhất
        long mpMax = applyLinearPercent(baseMp, totalPct);

        // Phù hộ map Mabư (flat)
        if (np.player.isPhuHoMapMabu) {
            mpMax += 1_000_000L;
        }

        // Lớp đặc biệt 1 — Hợp thể: cộng KI của đệ tử
        if (np.player.fusion != null && np.player.fusion.typeFusion != ConstPlayer.NON_FUSION && np.player.pet != null) {
            mpMax += np.player.pet.nPoint.mpMax;
        }

        // Lớp đặc biệt 2 — Hệ số nhân tiêu hao (Bổ Khí / Phù NRD)
        if (np.player.itemTime != null) {
            if (np.player.itemTime.isUseBoKhi2) {
                mpMax = mpMax * 22L / 10L;
            } else if (np.player.itemTime.isUseBoKhi) {
                mpMax *= 2L;
            }
        }
        if (np.player.zone != null && np.player.effectSkin != null
                && MapService.gI().isMapBlackBallWar(np.player.zone.map.mapId)) {
            mpMax *= Math.max(1, np.player.effectSkin.xHPKI);
        }

        // Lớp đặc biệt 3 — Chia đôi (ConstOption 52)
        if (np.isHalfStatMobTnsm) {
            mpMax /= 2L;
        }

        np.mpMax = Math.max(0L, mpMax);
    }

    private void setMp() {
        np.mp = Math.min(np.mp, np.mpMax);
    }

    private void setDame() {
        long baseDame = np.dameg + np.dameAdd;
        long totalPct = np.tlDamePct;

        // Bonus đệ tử khi hợp thể Porata
        totalPct += getPorataPetBonusPercent(np.player);

        // Set Tinh Ấn 5 món
        if (np.isTinhAn) {
            totalPct += 15;
        }

        // Thức ăn / Nước mía / Rồng xương
        boolean ateMeal = (!np.player.isPet && np.player.itemTime != null && np.player.itemTime.isEatMeal)
                || (np.player.isPet && ((Pet) np.player).master != null
                        && ((Pet) np.player).master.itemTime != null
                        && ((Pet) np.player).master.itemTime.isEatMeal);
        if (ateMeal) {
            totalPct += 10;
        }
        if (np.player.itemTime != null) {
            if (np.player.itemTime.isEatMeal2 && np.player.itemTime.iconMeal2 == 8060) {
                totalPct += 5;
            }
            if (np.player.itemTime.isUseNuocMia3) {
                totalPct += 10;
            }
            if (np.player.itemTime.isUseRX) {
                totalPct += 10;
            }
        }

        // Ngọc Rồng Đen 1 sao
        if (np.player.rewardBlackBall != null && np.player.rewardBlackBall.timeOutOfDateReward != null
                && np.player.rewardBlackBall.timeOutOfDateReward[0] > System.currentTimeMillis()) {
            totalPct += RewardBlackBall.getParamForStar(1, RewardBlackBall.R1S_2);
        }

        // Set Worldcup & Gogeta
        if (np.player.setClothes != null && np.player.setClothes.worldcup == 2) {
            totalPct += 10;
        }
        if (np.isGogeta) {
            totalPct += 10;
        }

        // Biến khỉ (không áp cho pet đang hợp thể)
        boolean isFusedPet = np.player.isPet && ((Pet) np.player).status == Pet.FUSION;
        if (!isFusedPet && np.player.effectSkill != null && np.player.effectSkill.isMonkey) {
            totalPct += SkillUtil.getPercentDameMonkey(np.player.effectSkill.levelMonkey);
        }

        // Aura sức đánh (ConstOption 65) — chỉ lấy giá trị cao nhất giữa tự đeo & đồng đội
        totalPct += Math.max(np.auraDamePct, Math.max(np.tlSexyDame, np.auraDameBuff));

        // 1 phép nhân tuyến tính duy nhất
        long dame = applyLinearPercent(baseDame, totalPct);

        // Phù hộ map Mabư (flat)
        if (np.player.isPhuHoMapMabu) {
            dame += 10_000L;
        }

        // Lớp đặc biệt 1 — Hợp thể: cộng SĐ của đệ tử
        if (np.player.fusion != null && np.player.fusion.typeFusion != ConstPlayer.NON_FUSION && np.player.pet != null) {
            dame += np.player.pet.nPoint.dame;
        }

        // Lớp đặc biệt 2 — Hệ số nhân tiêu hao (Cuồng Nộ / Phù NRD)
        if (np.player.itemTime != null) {
            if (np.player.itemTime.isUseCuongNo2) {
                dame = dame * 22L / 10L;
            } else if (np.player.itemTime.isUseCuongNo) {
                dame *= 2L;
            }
        }
        if (np.player.zone != null && np.player.effectSkin != null
                && MapService.gI().isMapBlackBallWar(np.player.zone.map.mapId)) {
            dame *= Math.max(1, np.player.effectSkin.xDame);
        }

        // Giảm SĐ do đang mặc Giáp tập luyện
        if (np.tlSubSD > 0) {
            int subPct = Math.min(np.tlSubSD, 99);
            dame = dame * (100L - subPct) / 100L;
        }

        // Lớp đặc biệt 3 — Chia đôi (ConstOption 52 & Map Lạnh)
        if (np.isHalfStatMobTnsm) {
            dame /= 2L;
        }
        if (np.player.zone != null && MapService.gI().isMapCold(np.player.zone.map) && !np.isKhongLanh) {
            dame /= 2L;
        }

        np.dame = Math.max(0L, dame);
    }

    private void setDef() {
        long baseDef = (long) np.defg * 4L + np.defAdd;
        long totalPct = np.tlDefPct;
        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia3) {
            totalPct += 10;
        }
        long def = applyLinearPercent(baseDef, totalPct);
        np.def = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, def));
    }

    private void setCrit() {
        int crit = np.critg + np.critAdd + np.critdragon;
        if (np.player.effectSkill != null && np.player.effectSkill.isMonkey) {
            crit = MAX_CRIT_PERCENT;
        }
        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia2) {
            crit += 10;
        }
        if (np.player.setClothes != null && np.player.setClothes.thanVuTruKaio >= 1) {
            crit += 10;
        }
        np.crit = CombatFormula.clamp(crit, 0, MAX_CRIT_PERCENT);
    }

    private void resetPoint() {
        np.voHieuChuong = 0;
        np.hpAdd = 0;
        np.mpAdd = 0;
        np.dameAdd = 0;
        np.defAdd = 0;
        np.critAdd = 0;
        np.hpHoiAdd = 0;
        np.mpHoiAdd = 0;
        np.tlHpPct = 0;
        np.tlMpPct = 0;
        np.tlDefPct = 0;
        np.tlDamePct = 0;
        np.tlDameMobPct = 0;
        np.tlSDCM = 0;
        np.hpHoi = 0;
        np.mpHoi = 0;
        np.mpHoiCute = 0;
        np.cuteHealPct = 0;
        np.tlHpHoi = 0;
        np.tlMpHoi = 0;
        np.tlHutHp = 0;
        np.tlHutMp = 0;
        np.tlHutHpMob = 0;
        np.tlHutHpMpXQ = 0;
        np.tlPST = 0;
        np.tlTnsmPct = 0;
        np.tlMobOnlyTnsmPct = 0;
        np.tlGold = 0;
        np.tlDropItem = 0;
        np.tlNeDon = 0;
        np.tlNeChiMang = 0;
        np.tlBom = 0;
        np.tlXuyenGiap = 0;
        np.tlchinhxac = 0;
        np.tlGiamSatThuong = 0;
        np.tlGiamSatThuongQuai = 0;
        np.tlSatThuongChuan = 0;
        np.tlDameBoss = 0;
        np.tlDameCanChien = 0;
        np.tlDameChuong = 0;
        np.tlDameChieuCuoi = 0;
        np.tlDameDeTrung = 0;
        np.tlGiamKhongChe = 0;
        np.tlPetDameCanChien = 0;
        np.tlPetDameChuong = 0;
        np.tnsmMillionAdd = 0;
        np.tlBonusStat = 0;
        np.tlTNSMPet = 0;
        np.xChuong = 0;
        np.setltdb = 0;
        np.setTinhAn = 0;
        np.setNhatAn = 0;
        np.setNguyetAn = 0;
        np.isTinhAn = false;
        np.isNhatAn = false;
        np.isNguyetAn = false;
        np.tlSexyDame = 0;
        np.auraDamePct = 0;
        np.auraHpKiPct = 0;
        np.xinbatoDodgePct = 0;
        np.tlSubSD = 0;
        np.isHalfStatMobTnsm = false;
        np.tlHpGiamODo = 0;
        np.tlSpeed = 0;
        np.teleport = false;
        np.wearingVoHinh = false;
        np.isKhongLanh = false;
        np.isKhangNong = false;
        np.isKhongBiQuaiDanh = false;
        np.isKhangCaRot = false;
        np.isBienCaRot = false;
        np.isBienSocola = false;
        np.isBayKhongTonKi = false;
        np.isBayHoiKi = false;
        np.isBayHoiHpKi = false;
        np.khangTDHS = false;
        np.isTanHinh = false;
        np.isHoaDa = false;
        np.isLamCham = false;
        np.isDoSPL = false;
        np.isThoBulma = false;
        np.isGogeta = false;
    }
}
