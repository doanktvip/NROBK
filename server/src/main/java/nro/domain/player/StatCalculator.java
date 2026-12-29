package nro.domain.player;

import nro.domain.player.radar.Card;
import nro.domain.player.radar.OptionCard;
import nro.app.Manager;
import nro.db.repository.common.ItemRepository;
import nro.consts.ConstOption;
import nro.consts.ConstPlayer;
import nro.consts.ConstRatio;
import nro.domain.charm.CharmEffectService;
import nro.domain.player.intrinsic.Intrinsic;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.skill.Skill;
import nro.domain.skill.EffectSkillService;
import nro.domain.item.ItemService;
import nro.domain.world.map.MapService;
import nro.domain.common.Service;
import nro.domain.task.TaskService;
import nro.utils.Logger;
import nro.utils.SkillUtil;
import nro.utils.Util;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Setter;
import nro.domain.world.mob.Mob;
import nro.domain.player.badges.BagesTemplate;
import static nro.domain.player.badges.BagesTemplate.sendListItemOption;
import nro.utils.TimeUtil;

/**
 * Pure stat computation engine extracted from {@link NPoint}.
 */
public class StatCalculator {

    // ==================== TRẦN CHỈ SỐ TẬP TRUNG (STAT CAPS) ====================
    public static final int MAX_REDUCE_DAMAGE_PERCENT = 80;
    public static final int MAX_REDUCE_MOB_DAMAGE_PERCENT = 80;
    public static final int MAX_TRUE_DAMAGE_PERCENT = 100;
    public static final int MAX_DODGE_PERCENT = 90;
    public static final int MAX_CC_REDUCE_PERCENT = 80;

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
     * Pure helper: apply percentage bonus safely using {@code long} arithmetic.
     */
    public static long applyPercentBonus(long baseValue, int percent) {
        if (baseValue <= 0 || percent == 0) {
            return Math.max(0L, baseValue);
        }
        return Math.max(0L, baseValue + (baseValue * percent / 100L));
    }

    public void calPoint() {
        if (np.player.pet != null) {
            np.player.pet.nPoint.setPointWhenWearClothes();
        }
        this.setPointWhenWearClothes();
    }

    public int getRealTlNeDon() {
        int total = np.tlNeDon;
        if (np.tlNeDonBuffXinbato > 0) {
            total += np.tlNeDonBuffXinbato;
        }
        return Math.min(total, MAX_DODGE_PERCENT);
    }

    /**
     * Áp toàn bộ trần chỉ số (Stat Cap) tập trung cho tổng chỉ số cuối cùng
     * từ trang bị + cải trang + danh hiệu + radar + bùa + nội tại.
     */
    public static void applyStatCaps(NPoint np) {
        if (np == null) {
            return;
        }
        np.tlGiamSatThuong = (short) Math.min(Math.max(0, np.tlGiamSatThuong), MAX_REDUCE_DAMAGE_PERCENT);
        np.tlGiamSatThuongQuai = (short) Math.min(Math.max(0, np.tlGiamSatThuongQuai), MAX_REDUCE_MOB_DAMAGE_PERCENT);
        np.tlSatThuongChuan = (short) Math.min(Math.max(0, np.tlSatThuongChuan), MAX_TRUE_DAMAGE_PERCENT);
        np.tlNeDon = (short) Math.min(Math.max(0, np.tlNeDon), MAX_DODGE_PERCENT);
        np.tlGiamKhongChe = (short) Math.min(Math.max(0, np.tlGiamKhongChe), MAX_CC_REDUCE_PERCENT);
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
                int r5 = RewardBlackBall.getParamForStar(5, RewardBlackBall.R5S_1);
                np.tlDameCrit.add(r5);
                np.tlSDCM += r5;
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
        setDameTrainArmor();
        applyStatCaps(np);
        setBasePoint();
        setOutfitFusion();
        setSpeed();
    }

    /**
     * Áp toàn bộ option của một trang bị lên {@link NPoint}, kiểm tra cờ {@link ConstOption#ONLY_WHEN_FUSION} (64)
     * và hệ số thưởng {@link ConstOption#BONUS_STAT_PERCENT} (106).
     * <p>
     * Tự động bỏ qua các mốc Sao Pha Lê ({@code 45, 113, 114}) và cộng dồn cùng loại {@code optionId}
     * nằm ở cả hai phía trước/sau đường ngăn cách {@link ConstOption#CRYSTAL_STAR_SEPARATOR} (114)
     * trên cùng một trang bị để tránh nhân kép ngoài ý muốn trên các danh sách phần trăm.
     */
    public static void applyItemOptions(NPoint nPoint, List<ItemOption> itemOptions, boolean isFused) {
        if (nPoint == null || itemOptions == null || itemOptions.isEmpty()) {
            return;
        }
        boolean fusionOnly = false;
        int bonusStatPct = 0;
        for (ItemOption io : itemOptions) {
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            if (io.optionTemplate.id == ConstOption.ONLY_WHEN_FUSION) {
                fusionOnly = true;
            } else if (io.optionTemplate.id == ConstOption.BONUS_STAT_PERCENT && io.param > 0) {
                bonusStatPct += io.param;
            }
        }
        if (fusionOnly && !isFused) {
            return;
        }
        Map<Integer, Integer> aggregated = new LinkedHashMap<>();
        for (ItemOption io : itemOptions) {
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            int optId = io.optionTemplate.id;
            if (optId == ConstOption.CRYSTAL_STAR_MAX_SLOT
                    || optId == ConstOption.CRYSTAL_STAR_EQUIPPED
                    || optId == ConstOption.CRYSTAL_STAR_SEPARATOR) {
                continue;
            }
            int param = io.param;
            if (bonusStatPct > 0 && isScalableBonusOption(optId) && param > 0) {
                param = (int) Math.min(Integer.MAX_VALUE, param + ((long) param * bonusStatPct / 100L));
            }
            if (optId == ConstOption.AURA_ATTACK_PERCENT
                    || optId == ConstOption.AURA_HP_KI_PERCENT
                    || optId == ConstOption.XINBATO_DODGE_AROUND_10S) {
                aggregated.merge(optId, param, Math::max);
            } else {
                aggregated.merge(optId, param, Integer::sum);
            }
        }
        for (Map.Entry<Integer, Integer> entry : aggregated.entrySet()) {
            applyOptionIdParam(nPoint, entry.getKey(), entry.getValue());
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
                || optionId == ConstOption.SD_HP_KI_PERCENT;
    }

    public static void applyOptionIdParam(NPoint nPoint, int optionId, int param) {
        if (nPoint == null) {
            return;
        }
        switch (optionId) {
            // ==================== TYPE 0: CHỈ SỐ TĨNH ====================
            case ConstOption.ATTACK_FLAT -> nPoint.dameAdd += param;
            case ConstOption.ATTACK_PERCENT -> nPoint.tlDame.add(param);
            case ConstOption.CRIT_RATE -> nPoint.critAdd += param;
            case ConstOption.CRIT_DAMAGE_PERCENT -> {
                nPoint.tlDameCrit.add(param);
                nPoint.tlSDCM += param;
            }
            case ConstOption.ACCURACY_PERCENT -> nPoint.tlchinhxac += param;
            case ConstOption.ARMOR_PENETRATION_PERCENT -> {
                nPoint.tlXuyenGiap += param;
                nPoint.tlxgc += param;
                nPoint.tlxgcc += param;
            }
            case ConstOption.ATTACK_MOB_PERCENT -> nPoint.tlDameAttMob.add(param);
            case ConstOption.HP_FLAT -> nPoint.hpAdd += param;
            case ConstOption.HP_PERCENT -> nPoint.tlHp.add(param);
            case ConstOption.KI_FLAT -> nPoint.mpAdd += param;
            case ConstOption.KI_PERCENT -> nPoint.tlMp.add(param);
            case ConstOption.HP_KI_FLAT -> {
                nPoint.hpAdd += param;
                nPoint.mpAdd += param;
            }
            case ConstOption.HP_KI_PERCENT -> {
                nPoint.tlHp.add(param);
                nPoint.tlMp.add(param);
            }
            case ConstOption.DEFENSE_FLAT -> nPoint.defAdd += param;
            case ConstOption.DEFENSE_PERCENT -> {
                nPoint.tlGiap += param;
                nPoint.tlDef.add(param);
            }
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
                nPoint.tlDame.add(param);
                nPoint.tlHp.add(param);
                nPoint.tlMp.add(param);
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
            case ConstOption.TNSM_PERCENT -> nPoint.tlTNSM.add(param);
            case ConstOption.PET_TNSM_PERCENT -> nPoint.tlTNSMPet += param;
            case ConstOption.REDUCE_HALF_STAT_MOB_TNSM_PERCENT -> {
                nPoint.tlSubSD += 50;
                nPoint.isHalfStatMobTnsm = true;
                nPoint.tlTNSM.add(param);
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

    private void setSpeed() {
        if (np.player.isPl()) {
            np.speed = (byte) (8 + 8 * (np.tlSpeed / 100));
        }
    }

    private void setOutfitFusion() {
        if (np.player.inventory.itemsBody.size() < 6 || np.player.pet == null || np.player.pet.inventory.itemsBody.size() < 6) {
            return;
        }
        Item skin = np.player.inventory.itemsBody.get(5);
        Item pskin = np.player.pet.inventory.itemsBody.get(5);
        if (skin.isNotNullItem() && pskin.isNotNullItem()) {
            np.isGogeta = skin.template.id == 2133 && pskin.template.id == 2134 || skin.template.id == 2134 && pskin.template.id == 2133;
        } else {
            np.isGogeta = false;
        }
    }

    private void setDameTrainArmor() {
        if (!np.player.isPet && !np.player.isBot && !np.player.isBoss) {
            if (np.player.inventory.itemsBody.size() < 7) {
                return;
            }
            try {
                Item gtl = np.player.inventory.itemsBody.get(6);
                if (gtl.isNotNullItem()) {
                    np.wearingTrainArmor = true;
                    np.player.inventory.trainArmor = gtl;
                    np.tlSubSD += ItemService.gI().getPercentTrainArmor(gtl);
                } else {
                    if (np.player.inventory.trainArmor == null) {
                        gtl = np.player.inventory.itemsBag.stream().filter(item -> item.isNotNullItem() && item.template.type == 32 && item.itemOptions != null
                                && item.itemOptions.stream().filter(io -> io.optionTemplate != null && io.optionTemplate.id == ConstOption.DURABILITY && io.param > 0).findFirst().orElse(null) != null).findFirst().orElse(null);
                        if (gtl == null) {
                            return;
                        }
                        np.player.inventory.trainArmor = gtl;
                    }
                    np.wearingTrainArmor = false;
                    for (Item.ItemOption io : np.player.inventory.trainArmor.itemOptions) {
                        if (io.optionTemplate != null && io.optionTemplate.id == ConstOption.DURABILITY && io.param > 0) {
                            np.tlDame.add(ItemService.gI().getPercentTrainArmor(np.player.inventory.trainArmor));
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                Logger.error("Lỗi get giáp tập luyện " + np.player.name + "\n" + e + "\n");
            }
        }
    }

    public void setBasePoint() {
        setHpMax();
        setHp();
        setMpMax();
        setMp();
        setDame();
        setDef();
        setCrit();
        setHpHoi();
        setMpHoi();
        setLtdb();
        setThoBulma();
        setTinhNhatNguyetAn();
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
        np.hpHoi = Util.maxIntValue(np.hpMax / 100);
        np.hpHoi += np.hpHoiAdd;

        if (np.tlHpHoi > 100) {
            np.tlHpHoi = 100;
        } else if (np.tlHpHoi < 0) {
            np.tlHpHoi = 0;
        }

        np.hpHoi += ((long) np.hpMax * np.tlHpHoi / 100);

        if (np.tlHpHoiBanThanVaDongDoi > 100) {
            np.tlHpHoiBanThanVaDongDoi = 100;
        } else if (np.tlHpHoiBanThanVaDongDoi < 0) {
            np.tlHpHoiBanThanVaDongDoi = 0;
        }

        np.hpHoi += ((long) np.hpMax * np.tlHpHoiBanThanVaDongDoi / 100);
    }

    private void setMpHoi() {
        np.mpHoi = Util.maxIntValue(np.mpMax / 100);
        np.mpHoi += np.mpHoiAdd;

        if (np.tlMpHoi > 100) {
            np.tlMpHoi = 100;
        } else if (np.tlMpHoi < 0) {
            np.tlMpHoi = 0;
        }

        np.mpHoi += ((long) np.mpMax * np.tlMpHoi / 100);

        if (np.tlMpHoiBanThanVaDongDoi > 100) {
            np.tlMpHoiBanThanVaDongDoi = 100;
        } else if (np.tlMpHoiBanThanVaDongDoi < 0) {
            np.tlMpHoiBanThanVaDongDoi = 0;
        }

        np.mpHoi += (((long) np.mpMax * np.tlMpHoiBanThanVaDongDoi) / 100);
    }

    private void setHpMax() {
        long hpMax = np.hpg + np.hpAdd;

        if (np.tlHp != null) {
            for (Integer tl : new ArrayList<>(np.tlHp)) {
                if (tl != null) {
                    hpMax += (hpMax * tl / 100L);
                }
            }
        }

        // Xử lý set nappa
        if (np.player.setClothes != null && np.player.setClothes.nappa == 5) {
            int nappaPct = np.player.setClothes.nappaBonus > 0 ? np.player.setClothes.nappaBonus : 80;
            hpMax += (hpMax * nappaPct / 100L);
        }

        if (np.player.setClothes != null && np.player.setClothes.cadicM >= 2) {
            hpMax += (hpMax * 20L / 100L);

        }
        // Xử lý set worldcup
        if (np.player.setClothes != null && np.player.setClothes.worldcup == 2) {
            hpMax += (hpMax * 10 / 100L);
        }

        // Xử lý Aura HP, KI (ConstOption 66)
        int effectiveAuraHpKi = Math.max(np.auraHpKiPct, np.auraHpKiBuff);
        if (effectiveAuraHpKi > 0) {
            hpMax += (hpMax * effectiveAuraHpKi / 100L);
        }

        // Xử lý rồng xương
        if (np.player.itemTime != null && np.player.itemTime.isUseRX) {
            hpMax += (hpMax * 10L / 100L);
        }

        // Xử lý set nhật ấn
        if (np.isNhatAn) {
            hpMax += (hpMax * 15L / 100L);
        }

        // Xử lý ngọc rồng đen 2 sao
        if (np.player.rewardBlackBall != null && np.player.rewardBlackBall.timeOutOfDateReward != null
                && np.player.rewardBlackBall.timeOutOfDateReward[1] > System.currentTimeMillis()) {
            hpMax += (hpMax * RewardBlackBall.getParamForStar(2, RewardBlackBall.R2S_1) / 100L);
        }

        // Xử lý khỉ
        if (np.player.effectSkill != null && np.player.effectSkill.isMonkey) {
            if (!np.player.isPet || (np.player.isPet && ((Pet) np.player).status != Pet.FUSION)) {
                int percent = SkillUtil.getPercentHpMonkey(np.player.effectSkill.levelMonkey);
                hpMax += (hpMax * percent / 100L);
            }
        }
        // Xử lý pet mabư
        if (np.player.isPet && ((Pet) np.player).typePet == 1 && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            hpMax += (hpMax * 0 / 100L);
        }

        // Xử lý pet Uub
        if (np.player.isPet && ((Pet) np.player).typePet == 2 && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            hpMax += (hpMax * 20 / 100L);
        }
        // Xử lý pet vageta
        if (np.player.isPet && ((Pet) np.player).typePet == 3 && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            hpMax += (hpMax * 20 / 100L);
        }
        // Xử lý pet jiren
        if (np.player.isPet && ((Pet) np.player).typePet == 4 && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            hpMax += (hpMax * 20 / 100L);
        }

        // Xử lý phù
        if (np.player.zone != null && MapService.gI().isMapBlackBallWar(np.player.zone.map.mapId)) {
            hpMax *= np.player.effectSkin.xHPKI;
        }

        // Xử lý thức ăn 2
        if (np.player.itemTime != null && np.player.itemTime.isEatMeal2 && np.player.itemTime.iconMeal2 == 8062) {
            hpMax += (hpMax * 5 / 100L);
        }

        // Xử lý gogeta
        if (np.isGogeta) {
            hpMax += (hpMax * 10 / 100L);
        }

        // Phù map mabu
        if (np.player.isPhuHoMapMabu) {
            hpMax += 1_000_000;
        }

        // Xử lý +hp đệ
        if (np.player.fusion != null && np.player.fusion.typeFusion != ConstPlayer.NON_FUSION && np.player.pet != null) {
            hpMax += np.player.pet.nPoint.hpMax;
        }

        // Xử lý bổ huyết
        if (np.player.itemTime != null && np.player.itemTime.isUseBoHuyet && !np.player.itemTime.isUseBoHuyet2) {
            hpMax *= 2;
        }

        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia3) {
            hpMax += hpMax / 10;  // Tăng 10%
        }

        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia2) {
            hpMax += hpMax / 10;  // Tăng 10%
        }

        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia1) {
            hpMax += hpMax / 10;  // Tăng 10%
        }

        // Xử lý item sieu cap
        if (np.player.itemTime != null && np.player.itemTime.isUseBoHuyet2) {
            hpMax *= 2.2;
        }

        // Xử lý huýt sáo
        if (!np.player.isPet || (np.player.isPet && ((Pet) np.player).status != Pet.FUSION)) {
            if (np.player.effectSkill != null && np.player.effectSkill.tiLeHPHuytSao != 0) {
                hpMax += (hpMax * np.player.effectSkill.tiLeHPHuytSao / 100L);
            }
        }

        // Xử lý chibi
        if (np.player.effectSkill != null && np.player.effectSkill.isChibi && np.player.typeChibi == 3) {
            hpMax *= 2;
        }

        // Xử lý giảm 50% chỉ số (ConstOption 52)
        if (np.isHalfStatMobTnsm) {
            hpMax /= 2;
        }

        // Xử lý map lạnh
        if (np.player.zone != null && MapService.gI().isMapCold(np.player.zone.map) && !np.isKhongLanh) {
            hpMax /= 2;
        }

        np.hpMax = hpMax;
    }

    private void setHp() {
        np.hp = Math.min(np.hp, np.hpMax);
    }

    private void setMpMax() {
        // Tính toán giới hạn mpMax
        long mpMax = np.mpg + np.mpAdd;

        if (np.tlMp != null) {
            for (Integer tl : new ArrayList<>(np.tlMp)) {
                if (tl != null) {
                    mpMax += (mpMax * tl / 100L);
                }
            }
        }
        // Xử lý set Picolo (ConstOption 76/77)
        if (np.player.setClothes != null && np.player.setClothes.picolo == 5) {
            int picoloPct = np.player.setClothes.picoloBonus > 0 ? np.player.setClothes.picoloBonus : 100;
            mpMax += (mpMax * picoloPct / 100L);
        }
        // Xử lý Aura HP, KI (ConstOption 66)
        int effectiveAuraHpKi = Math.max(np.auraHpKiPct, np.auraHpKiBuff);
        if (effectiveAuraHpKi > 0) {
            mpMax += (mpMax * effectiveAuraHpKi / 100L);
        }
        if (np.isNguyetAn) {
            mpMax += (mpMax * 15L / 100L);
        }

        // Xử lý ngọc rồng đen 6 sao
        if (np.player.rewardBlackBall != null && np.player.rewardBlackBall.timeOutOfDateReward != null
                && np.player.rewardBlackBall.timeOutOfDateReward[5] > System.currentTimeMillis()) {
            mpMax += (mpMax * RewardBlackBall.getParamForStar(6, RewardBlackBall.R6S_1) / 100L);
        }

        // Xử lý set worldcup
        if (np.player.setClothes != null && np.player.setClothes.worldcup == 2) {
            mpMax += (np.mpMax * 10 / 100L);
            // xử lý pet mabu
            if (np.player.isPet && ((Pet) np.player).typePet == 1
                    && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
                mpMax += (np.mpMax * 0 / 100L);
            }
        }

        // Xử lý pet Uub
        if (np.player.isPet && ((Pet) np.player).typePet == 2
                && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            mpMax += (np.mpMax * 20 / 100L);
        }
        // xử lý pet beer
        if (np.player.isPet && ((Pet) np.player).typePet == 3
                && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            mpMax += (np.mpMax * 20 / 100L);
        }
        // Xử lý pet jiren
        if (np.player.isPet && ((Pet) np.player).typePet == 4
                && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            mpMax += (np.mpMax * 20 / 100L);
        }

        // Xử lý phù
        if (np.player.zone
                != null && MapService.gI()
                        .isMapBlackBallWar(np.player.zone.map.mapId)) {
            mpMax *= np.player.effectSkin.xHPKI;
        }

        // Xử lý gogeta
        if (np.isGogeta) {
            mpMax += (mpMax * 10 / 100L);
        }

        // Phù map mabu
        if (np.player.isPhuHoMapMabu) {
            mpMax += 1_000_000;
        }

        // Xử lý rồng xương
        if (np.player.itemTime != null && np.player.itemTime.isUseRX) {
            mpMax += (mpMax * 10L / 100L);
        }

        // Xử lý hợp thể
        if (np.player.fusion != null && np.player.fusion.typeFusion != 0 && np.player.pet != null) {
            mpMax += np.player.pet.nPoint.mpMax;
        }

        // Xử lý bổ khí
        if (np.player.itemTime != null && np.player.itemTime.isUseBoKhi && !np.player.itemTime.isUseBoKhi2) {
            mpMax *= 2;
        }

        // Xử lý item sieu cap
        if (np.player.itemTime != null && np.player.itemTime.isUseBoKhi2) {
            mpMax *= 2.2;
        }

        // Xử lý giảm 50% chỉ số (ConstOption 52)
        if (np.isHalfStatMobTnsm) {
            mpMax /= 2;
        }

        np.mpMax = mpMax;
    }

    private void setMp() {
        np.mp = Math.min(np.mp, np.mpMax);
    }

    private void setDame() {
        long dame = np.dameg + np.dameAdd;

        if (np.tlDame != null) {
            for (Integer tl : new ArrayList<>(np.tlDame)) {
                if (tl != null) {
                    dame += (dame * tl / 100L);
                }
            }
        }
        // Xử lý pet pic
        if (np.player.isPet && ((Pet) np.player).typePet == 3 && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            dame += (dame * 20 / 100L);
        }

        // Xử lý pet mabư
        if (np.player.isPet && ((Pet) np.player).typePet == 1 && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            dame += (dame * 0 / 100L);
        }

        // Xử lý pet Uub
        if (np.player.isPet && ((Pet) np.player).typePet == 2 && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            dame += (dame * 20 / 100L);
        }
        // Xử lý pet beer
        if (np.player.isPet && ((Pet) np.player).typePet == 3 && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            dame += (dame * 20 / 100L);
        }
        // Xử lý pet jiren
        if (np.player.isPet && ((Pet) np.player).typePet == 4 && (((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2 || ((Pet) np.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3)) {
            dame += (dame * 20 / 100L);
        }

        // Xử lý set tinh ấn
        if (np.isTinhAn) {
            dame += (dame * 15L / 100L);
        }

        // Xử lý thức ăn
        if (!np.player.isPet && np.player.itemTime != null && np.player.itemTime.isEatMeal || np.player.isPet && np.player.itemTime != null && ((Pet) np.player).master.itemTime.isEatMeal) {
            dame += (dame * 10 / 100L);
        }

        // Xử lý thức ăn 2
        if (np.player.itemTime != null && np.player.itemTime.isEatMeal2 && np.player.itemTime.iconMeal2 == 8060) {
            dame += (dame * 5 / 100L);
        }

        if (np.player.setClothes != null && np.player.setClothes.nail >= 2) {
            np.tlDameCrit.add(10);
        }
        // Xử lý thức ăn 2
        if (np.player.itemTime != null && np.player.itemTime.isEatMeal2 && np.player.itemTime.iconMeal2 == 8061) {
            np.tlDameCrit.add(5);
            np.tlSDCM += 5;
        }

        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia3) {
            np.tlDameCrit.add(10);
            np.tlSDCM += 10;
        }

        // Xử lý cuồng nộ
        if (np.player.itemTime != null && np.player.itemTime.isUseCuongNo && !np.player.itemTime.isUseCuongNo2) {
            dame *= 2;
        }
        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia3) {
            dame += dame / 10; // tăng 10%
        }
        if (np.player.itemTime != null && np.player.itemTime.isUseCuongNo2) {
            dame *= 2.2;
        }

        // Xử lý ngọc rồng đen 1 sao
        if (np.player.rewardBlackBall != null && np.player.rewardBlackBall.timeOutOfDateReward != null
                && np.player.rewardBlackBall.timeOutOfDateReward[0] > System.currentTimeMillis()) {
            dame += (dame * RewardBlackBall.getParamForStar(1, RewardBlackBall.R1S_2) / 100L);
        }

        // Xử lý set worldcup
        if (np.player.setClothes != null && np.player.setClothes.worldcup == 2) {
            dame += (dame * 10 / 100L);
        }

        // Xử lý gogeta
        if (np.isGogeta) {
            dame += (dame * 10 / 100L);
        }

        // Phù map mabu
        if (np.player.isPhuHoMapMabu) {
            dame += 10_000;
        }

        // Xử lý rồng xương
        if (np.player.itemTime != null && np.player.itemTime.isUseRX) {
            dame += (dame * 10L / 100L);
        }

        // Xử lý phù
        if (np.player.zone != null && MapService.gI().isMapBlackBallWar(np.player.zone.map.mapId)) {
            dame *= np.player.effectSkin.xDame;
        }

        // Xử lý hợp thể
        if (np.player.fusion != null && np.player.fusion.typeFusion != 0 && np.player.pet != null) {
            dame += np.player.pet.nPoint.dame;
        }

        // Xử lý khỉ
        if (np.player.effectSkill != null && np.player.effectSkill.isMonkey) {
            if (!np.player.isPet || (np.player.isPet && ((Pet) np.player).status != Pet.FUSION)) {
                int percent = SkillUtil.getPercentDameMonkey(np.player.effectSkill.levelMonkey);
                dame += (dame * percent / 100L);
            }
        }

        // Aura sức đánh cho bản thân & đồng đội (ConstOption 65)
        int effectiveAuraDame = Math.max(np.auraDamePct, Math.max(np.tlSexyDame, np.auraDameBuff));
        if (effectiveAuraDame > 0) {
            dame += (dame * effectiveAuraDame / 100L);
        }

        // Xử lý giảm dame
        dame -= (dame * np.tlSubSD / 100L);

        // Xử lý map cold
        if (np.player.zone != null && MapService.gI().isMapCold(np.player.zone.map) && !np.isKhongLanh) {
            dame /= 2;
        }

        np.dame = dame;
    }

    private void setDef() {
        long def = (long) np.defg * 4 + np.defAdd;
        if (np.tlDef != null) {
            for (Integer tl : new ArrayList<>(np.tlDef)) {
                if (tl != null) {
                    def += (def * tl / 100L);
                }
            }
        }
        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia3) {
            def += def * 10L / 100L;
        }
        np.def = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, def));
    }

    private void setCrit() {
        np.crit = np.critg;
        np.crit += np.critAdd;
        np.crit += np.critdragon;
        //biến khỉ
        if (np.player.effectSkill != null && np.player.effectSkill.isMonkey) {
            np.crit = 110;
        }
        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia2) {
            np.crit += 10;
        }

        if (np.player.setClothes != null && np.player.setClothes.thanVuTruKaio >= 1) {
            np.crit += 10 / 100;
        }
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
        np.tlHp.clear();
        np.tlMp.clear();
        np.tlDef.clear();
        np.tlDame.clear();
        np.tlDameCrit.clear();
        np.tlDameAttMob.clear();
        np.tlSDCM = 0;
        np.tlHpHoiBanThanVaDongDoi = 0;
        np.tlMpHoiBanThanVaDongDoi = 0;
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
        np.tlTNSM.clear();
        np.tlGold = 0;
        np.tlDropItem = 0;
        np.tlNeDon = 0;
        np.tlNeDonXinbato = 0;
        np.tlNeChiMang = 0;
        np.tlBom = 0;
        np.tlGiap = 0;
        np.tlXuyenGiap = 0;
        np.tlxgcc = 0;
        np.tlxgc = 0;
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
    }

}
