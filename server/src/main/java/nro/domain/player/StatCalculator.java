package nro.domain.player;

import nro.domain.player.radar.Card;
import nro.domain.player.radar.OptionCard;
import nro.app.Manager;
import nro.db.repository.common.ItemRepository;
import nro.consts.ConstPlayer;
import nro.consts.ConstRatio;
import nro.domain.player.intrinsic.Intrinsic;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.skill.Skill;
import nro.app.Manager;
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
import java.util.List;
import lombok.Setter;
import nro.domain.world.mob.Mob;
import nro.domain.player.badges.BagesTemplate;
import static nro.domain.player.badges.BagesTemplate.sendListItemOption;
import nro.utils.TimeUtil;

/**
 * Pure stat computation engine extracted from {@link NPoint}.
 */
public class StatCalculator {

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
        return Math.min(total, 90);
    }

    void setPointWhenWearClothes() {
        resetPoint();
        if (np.player.rewardBlackBall.timeOutOfDateReward[2] > System.currentTimeMillis()) {
            np.tlHutHp += RewardBlackBall.getParamForStar(3, RewardBlackBall.R3S_1);
        }
        if (np.player.rewardBlackBall.timeOutOfDateReward[3] > System.currentTimeMillis()) {
            np.tlPST += RewardBlackBall.getParamForStar(4, RewardBlackBall.R4S_2);
        }
        if (np.player.rewardBlackBall.timeOutOfDateReward[4] > System.currentTimeMillis()) {
            int r5 = RewardBlackBall.getParamForStar(5, RewardBlackBall.R5S_1);
            np.tlDameCrit.add(r5);
            np.tlSDCM += r5;
        }
        if (np.player.rewardBlackBall.timeOutOfDateReward[6] > System.currentTimeMillis()) {
            np.tlNeDon += RewardBlackBall.getParamForStar(7, RewardBlackBall.R7S_1);
        }
        // Lấy tất cả option danh hiệu
        List<Item.ItemOption> options = BagesTemplate.sendListItemOption(np.player);

        for (Item.ItemOption opt : options) {
            if (opt.optionTemplate.id == 108) {
                np.tlNeDon += (np.tlNeDon * opt.param / 100L);
            }
        }

        Card card = np.player.Cards.stream().filter(r -> r != null && r.Used == 1).findFirst().orElse(null);
        if (card != null) {
            for (OptionCard io : card.Options) {
                if (io.active == card.Level || (card.Level == -1 && io.active == 0)) {
                    switch (io.id) {
                        case 0: //Tấn công +#
                            np.dameAdd += io.param;
                            break;
                        case 2: //HP, KI+#000
                            np.hpAdd += io.param * 1000;
                            np.mpAdd += io.param * 1000;
                            break;
                        case 3:// vô hiệu chưởng
                            np.voHieuChuong += io.param;
                            break;
                        case 5: //+#% sức đánh chí mạng
                            np.tlDameCrit.add(io.param);
                            np.tlSDCM += io.param;
                            break;
                        case 6: //HP+#
                            np.hpAdd += io.param;
                            break;
                        case 7: //KI+#
                            np.mpAdd += io.param;
                            break;
                        case 8: //Hút #% HP, KI xung quanh mỗi 5 giây
                            np.tlHutHpMpXQ += io.param;
                            break;
                        case 14: //Chí mạng+#%
                            np.critAdd += io.param;
                            break;
                        case 16: // Speed
                        case 114:
                        case 148:
                            np.tlSpeed += io.param;
                            break;
                        case 18: //Chinh xac
                            np.tlchinhxac += io.param;
                            break;
                        case 19: //Tấn công+#% khi đánh quái
                            np.tlDameAttMob.add(io.param);
                            break;
                        case 22: //HP+#K
                            np.hpAdd += io.param * 1000;
                            break;
                        case 23: //MP+#K
                            np.mpAdd += io.param * 1000;
                            break;
                        case 27: //+# HP/30s
                            np.hpHoiAdd += io.param;
                            break;
                        case 28: //+# KI/30s
                            np.mpHoiAdd += io.param;
                            break;
                        case 33: //dịch chuyển tức thời
                            np.teleport = true;
                            break;
                        case 34:
                            np.setTinhAn += 1;
                            break;
                        case 35:
                            np.setNguyetAn += 1;
                            break;
                        case 36:
                            np.setNhatAn += 1;
                            break;
                        case 47: //Giáp+#
                            np.defAdd += io.param;
                            break;
                        case 48: //HP/KI+#
                            np.hpAdd += io.param;
                            np.mpAdd += io.param;
                            break;
                        case 49: //Tấn công+#%
                        case 50: //Sức đánh+#%
                            np.tlDame.add(io.param);
                            break;
                        case 77: //HP+#%
                            np.tlHp.add(io.param);
                            break;
                        case 80: //HP+#%/30s
                            np.tlHpHoi += io.param;
                            break;
                        case 81: //MP+#%/30s
                            np.tlMpHoi += io.param;
                            break;
                        case 88: //Cộng #% exp khi đánh quái
                            np.tlTNSM.add(io.param);
                            break;
                        case 94: //Giáp #%
                            np.tlGiap += io.param;
                            break;
                        case 95: //Biến #% tấn công thành HP
                            np.tlHutHp += io.param;
                            break;
                        case 96: //Biến #% tấn công thành MP
                            np.tlHutMp += io.param;
                            break;
                        case 97: //Phản #% sát thương
                            np.tlPST += io.param;
                            break;
                        case 98: //Xuyen giap chuong
                            np.tlxgc += io.param;
                            break;
                        case 99: //Xuyen giap can chien
                            np.tlxgcc += io.param;
                            break;
                        case 100: //+#% vàng từ quái
                            np.tlGold += io.param;
                            break;
                        case 101: //+#% TN,SM
                            np.tlTNSM.add(io.param);
                            break;
                        case 103: //KI +#%
                            np.tlMp.add(io.param);
                            break;
                        case 104: //Biến #% tấn công quái thành HP
                            np.tlHutHpMob += io.param;
                            break;
                        case 105: //Vô hình khi không đánh quái và boss
                            np.wearingVoHinh = true;
                            break;
                        case 106: //Không ảnh hưởng bởi cái lạnh
                            np.isKhongLanh = true;
                            break;
                        case 111:
                        case 108: //#% Né đòn
                            np.tlNeDon += io.param;
                            break;
                        case 109: //Hôi, giảm #% HP
                            np.tlHpGiamODo += io.param;
                            break;
                        case 116: //Kháng thái dương hạ san
                            np.khangTDHS = true;
                            break;
                        case 226:
                        case 117: //Đẹp +#% SĐ cho mình và người xung quanh
                            if (io.param > np.tlSexyDame) {
                                np.tlSexyDame = io.param;
                            }
                            break;
                        case 147: //+#% sức đánh
                            np.tlDame.add(io.param);
                            break;
                        case 156: //Giảm 50% sức đánh, HP, KI và +#% SM, TN, vàng từ quái
                            np.tlSubSD += 50;
                            np.tlTNSM.add(io.param);
                            np.tlGold += io.param;
                            break;
                        case 162: //Cute hồi #% KI/s bản thân và xung quanh
                            np.mpHoiCute += io.param;
                            break;
                        case 173: //Phục hồi #% HP và KI cho đồng đội
                            np.tlHpHoiBanThanVaDongDoi += io.param;
                            np.tlMpHoiBanThanVaDongDoi += io.param;
                            break;
                        case 211:
                            np.setltdb += 1;
                            break;
                        case 153: //% phát nổ sau khi chết
                            np.tlBom += io.param;
                            break;
                    }
                }
            }
        }

        // Bông tai cấp 2
        if (np.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            np.player.inventory.itemsBag.stream()
                    .filter(it -> it.isNotNullItem() && it.template.id == 921)
                    .findFirst()
                    .ifPresent(btc2 -> {
                        for (ItemOption io : btc2.itemOptions) {
                            addOption(io);
                            if (io.optionTemplate.id == 72) {
                                np.levelBT = io.param;
                            }
                        }
                    });
        }
        if (np.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3) {
            np.player.inventory.itemsBag.stream()
                    .filter(it -> it.isNotNullItem() && it.template.id == 1819)
                    .findFirst()
                    .ifPresent(btc3 -> {
                        for (ItemOption io : btc3.itemOptions) {
                            addOption(io);
                            if (io.optionTemplate.id == 72) {
                                np.levelBT = io.param;
                            }
                        }
                    });
        }

        np.player.setClothes.worldcup = 0;
        for (Item item : np.player.inventory.itemsBody) {
            if (item.isNotNullItem()) {
                switch (item.template.id) {
                    case 966:
                    case 982:
                    case 983:
                    case 883:
                    case 904:
                        np.player.setClothes.worldcup++;
                }
                if (item.template.id >= 592 && item.template.id <= 594) {
                    np.teleport = true;
                }
                for (ItemOption io : item.itemOptions) {
                    addOption(io);
                }
            }
        }
        setDameTrainArmor();
        setBasePoint();
        setOutfitFusion();
        setSpeed();
    }

    private void addOption(ItemOption io) {
        switch (io.optionTemplate.id) {
            case 0: //Tấn công +#
                np.dameAdd += io.param;
                break;
            case 2: //HP, KI+#000
                np.hpAdd += io.param * 1000;
                np.mpAdd += io.param * 1000;
                break;
            case 3:// vô hiệu chưởng
                np.voHieuChuong += io.param;
                break;
            case 5: //+#% sức đánh chí mạng
                np.tlDameCrit.add(io.param);
                np.tlSDCM += io.param;
                break;
            case 6: //HP+#
                np.hpAdd += io.param;
                break;
            case 7: //KI+#
                np.mpAdd += io.param;
                break;
            case 8: //Hút #% HP, KI xung quanh mỗi 5 giây
                np.tlHutHpMpXQ += io.param;
                break;
            case 14: //Chí mạng+#%
                np.critAdd += io.param;
                break;
            case 16: // Speed
            case 114:
            case 148:
                np.tlSpeed += io.param;
                break;
            case 18: //Chinh xac
                np.tlchinhxac += io.param;
                break;
            case 19: //Tấn công+#% khi đánh quái
                np.tlDameAttMob.add(io.param);
                break;
            case 22: //HP+#K
                np.hpAdd += io.param * 1000;
                break;
            case 23: //MP+#K
                np.mpAdd += io.param * 1000;
                break;
            case 24: //Làm chậm
                np.isLamCham = true;
                break;
            case 25: //Tàn hình
                np.isTanHinh = true;
                break;
            case 26: //Hóa đá
                np.isHoaDa = true;
                break;
            case 27: //+# HP/30s
                np.hpHoiAdd += io.param;
                break;
            case 28: //+# KI/30s
                np.mpHoiAdd += io.param;
                break;
            case 33: //dịch chuyển tức thời
                np.teleport = true;
                break;
            case 34:
                np.setTinhAn += 1;
                break;
            case 35:
                np.setNguyetAn += 1;
                break;
            case 36:
                np.setNhatAn += 1;
                break;
            case 47: //Giáp+#
                np.defAdd += io.param;
                break;
            case 48: //HP/KI+#
                np.hpAdd += io.param;
                np.mpAdd += io.param;
                break;
            case 49: //Tấn công+#%
            case 50: //Sức đánh+#%
                np.tlDame.add(io.param);
                break;
            case 77: //HP+#%
                np.tlHp.add(io.param);
                break;
            case 80: //HP+#%/30s
                np.tlHpHoi += io.param;
                break;
            case 81: //MP+#%/30s
                np.tlMpHoi += io.param;
                break;
            case 88: //Cộng #% exp khi đánh quái
                np.tlTNSM.add(io.param);
                break;
            case 94: //Giáp #%
                np.tlGiap += io.param;
                break;
            case 95: //Biến #% tấn công thành HP
                np.tlHutHp += io.param;
                break;
            case 96: //Biến #% tấn công thành MP
                np.tlHutMp += io.param;
                break;
            case 97: //Phản #% sát thương
                np.tlPST += io.param;
                break;
            case 98: //Xuyen giap chuong
                np.tlxgc += io.param;
                break;
            case 99: //Xuyen giap can chien
                np.tlxgcc += io.param;
                break;
            case 100: //+#% vàng từ quái
                np.tlGold += io.param;
                break;
            case 101: //+#% TN,SM
                np.tlTNSM.add(io.param);
                break;
            case 103: //KI +#%
                np.tlMp.add(io.param);
                break;
            case 104: //Biến #% tấn công quái thành HP
                np.tlHutHpMob += io.param;
                break;
            case 105: //Vô hình khi không đánh quái và boss
                np.wearingVoHinh = true;
                break;
            case 106: //Không ảnh hưởng bởi cái lạnh
                np.isKhongLanh = true;
                break;
            case 111:
            case 108: //#% Né đòn
                np.tlNeDon += io.param;
                break;
            case 109: //Hôi, giảm #% HP
                np.tlHpGiamODo += io.param;
                break;
            case 110: //Do spl
                np.isDoSPL = true;
                break;
            case 116: //Kháng thái dương hạ san
                np.khangTDHS = true;
                break;
            case 226:
            case 117: //Đẹp +#% SĐ cho mình và người xung quanh
                if (io.param > np.tlSexyDame) {
                    np.tlSexyDame = io.param;
                }
                break;
            case 147: //+#% sức đánh
                np.tlDame.add(io.param);
                break;
            case 156: //Giảm 50% sức đánh, HP, KI và +#% SM, TN, vàng từ quái
                np.tlSubSD += 50;
                np.tlTNSM.add(io.param);
                np.tlGold += io.param;
                break;
            case 162: //Cute hồi #% KI/s bản thân và xung quanh
                np.mpHoiCute += io.param;
                break;
            case 159: // x chưởng
                np.xChuong = (short) io.param;
                break;
            case 160: // TNSM PET;
                np.tlTNSMPet += io.param;
                break;
            case 173: //Phục hồi #% HP và KI cho đồng đội
                np.tlHpHoiBanThanVaDongDoi += io.param;
                np.tlMpHoiBanThanVaDongDoi += io.param;
                break;
            case 211:
                np.setltdb += 1;
                break;
            case 153: //% phát nổ sau khi chết
                np.tlBom += io.param;
                break;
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
                                && item.itemOptions.stream().filter(io -> io.optionTemplate.id == 9 && io.param > 0).findFirst().orElse(null) != null).findFirst().orElse(null);
                        if (gtl == null) {
                            return;
                        }
                        np.player.inventory.trainArmor = gtl;
                    }
                    np.wearingTrainArmor = false;
                    for (Item.ItemOption io : np.player.inventory.trainArmor.itemOptions) {
                        if (io.optionTemplate.id == 9 && io.param > 0) {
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
                && np.player.inventory.itemsBody.size() >= 5 && np.player.inventory.itemsBody.get(5).isNotNullItem()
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
        if (np.player.setClothes.nappa == 5) {
            hpMax += (hpMax * 80L / 100L);
        }

        if (np.player.setClothes.cadicM >= 2) {
            hpMax += (hpMax * 20L / 100L);

        }
        // Xử lý set worldcup
        if (np.player.setClothes.worldcup == 2) {
            hpMax += (hpMax * 10 / 100L);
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
        if (np.player.rewardBlackBall.timeOutOfDateReward[1] > System.currentTimeMillis()) {
            hpMax += (hpMax * RewardBlackBall.getParamForStar(2, RewardBlackBall.R2S_1) / 100L);
        }

        // Xử lý khỉ
        if (np.player.effectSkill.isMonkey) {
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
        if (np.player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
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
            if (np.player.effectSkill.tiLeHPHuytSao != 0) {
                hpMax += (hpMax * np.player.effectSkill.tiLeHPHuytSao / 100L);
            }
        }

        // Xử lý chibi
        if (np.player.effectSkill != null && np.player.effectSkill.isChibi && np.player.typeChibi == 3) {
            hpMax *= 2;
        }

        // Xử lý map lạnh
        if (np.player.zone != null && MapService.gI().isMapCold(np.player.zone.map) && !np.isKhongLanh) {
            hpMax /= 2;
        }

        // Lấy tất cả option danh hiệu
        List<Item.ItemOption> options = BagesTemplate.sendListItemOption(np.player);

        for (Item.ItemOption opt : options) {
            if (opt.optionTemplate.id == 77) {
                hpMax += (hpMax * opt.param / 100L);
            }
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
        if (np.isNguyetAn) {
            mpMax += (mpMax * 15L / 100L);
        }

        // Xử lý ngọc rồng đen 6 sao
        if (np.player.rewardBlackBall.timeOutOfDateReward[5] > System.currentTimeMillis()) {
            mpMax += (mpMax * RewardBlackBall.getParamForStar(6, RewardBlackBall.R6S_1) / 100L);
        }

        // Xử lý set worldcup
        if (np.player.setClothes.worldcup
                == 2) {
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
        if (np.player.fusion.typeFusion
                != 0) {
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

        // Lấy tất cả option danh hiệu
        List<Item.ItemOption> options = BagesTemplate.sendListItemOption(np.player);

        for (Item.ItemOption opt : options) {
            if (opt.optionTemplate.id == 103) {
                mpMax += (mpMax * opt.param / 100L);
            }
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

        if (np.player.setClothes.nail >= 2) {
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
        if (np.player.rewardBlackBall.timeOutOfDateReward[0] > System.currentTimeMillis()) {
            dame += (dame * RewardBlackBall.getParamForStar(1, RewardBlackBall.R1S_2) / 100L);
        }

        // Xử lý set worldcup
        if (np.player.setClothes.worldcup == 2) {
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
        if (np.player.fusion.typeFusion != 0) {
            dame += np.player.pet.nPoint.dame;
        }

        // Lấy tất cả option danh hiệu
        List<Item.ItemOption> options = BagesTemplate.sendListItemOption(np.player);

        for (Item.ItemOption opt : options) {
            if (opt.optionTemplate.id == 50) {
                dame += (dame * opt.param / 100L);
            }
        }

        // Xử lý khỉ
        if (np.player.effectSkill.isMonkey) {
            if (!np.player.isPet || (np.player.isPet && ((Pet) np.player).status != Pet.FUSION)) {
                int percent = SkillUtil.getPercentDameMonkey(np.player.effectSkill.levelMonkey);
                dame += (dame * percent / 100L);
            }
        }
        int totalPercent = 0;
        for (Item.ItemOption opt : options) {
            if (opt.optionTemplate.id == 117) {
                np.tlSexyDame += opt.param;
            }
        }

        dame += (dame * np.tlSexyDame / 100L);

        //Sức đánh đẹp
        dame += (dame * np.tlSexyDame / 100L);

        // Xử lý giảm dame
        dame -= (dame * np.tlSubSD / 100L);

        // Xử lý map cold
        if (np.player.zone != null && MapService.gI().isMapCold(np.player.zone.map) && !np.isKhongLanh) {
            dame /= 2;
        }

        np.dame = dame;
    }

    private void setDef() {
        np.def = (int) Math.min(Integer.MAX_VALUE, (long) np.defg * 4 + np.defAdd);

        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia3) {
            np.def += np.def * 10 / 100;
        }
    }

    private void setCrit() {
        np.crit = np.critg;
        np.crit += np.critAdd;
        np.crit += np.critdragon;
        //biến khỉ
        if (np.player.effectSkill.isMonkey) {
            np.crit = 110;
        }
        if (np.player.itemTime != null && np.player.itemTime.isUseNuocMia2) {
            np.crit += 10;
        }

        if (np.player.setClothes.thanVuTruKaio >= 1) {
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
        np.tlHpHoi = 0;
        np.tlMpHoi = 0;
        np.tlHutHp = 0;
        np.tlHutMp = 0;
        np.tlHutHpMob = 0;
        np.tlHutHpMpXQ = 0;
        np.tlPST = 0;
        np.tlTNSM.clear();
        np.tlDameAttMob.clear();
        np.tlGold = 0;
        np.tlNeDon = 0;
        np.tlNeDonXinbato = 0;
        np.tlBom = 0;
        np.tlGiap = 0;
        np.tlxgcc = 0;
        np.tlxgc = 0;
        np.tlchinhxac = 0;
        np.tlTNSMPet = 0;
        np.xChuong = 0;
        np.setltdb = 0;
        np.setTinhAn = 0;
        np.setNhatAn = 0;
        np.setNguyetAn = 0;
        np.tlSexyDame = 0;
        np.tlSubSD = 0;
        np.tlHpGiamODo = 0;
        np.tlSpeed = 0;
        np.teleport = false;
        np.wearingVoHinh = false;
        np.isKhongLanh = false;
        np.khangTDHS = false;
        np.isTanHinh = false;
        np.isHoaDa = false;
        np.isLamCham = false;
        np.isDoSPL = false;
        np.isThoBulma = false;
    }

}
