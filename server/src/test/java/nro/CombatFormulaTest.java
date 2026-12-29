package nro;

import static org.junit.jupiter.api.Assertions.*;

import nro.app.Manager;
import nro.consts.ConstOption;
import nro.consts.ConstPlayer;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.player.CombatFormula;
import nro.domain.player.NPoint;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.StatCalculator;
import nro.domain.player.system.Template.ItemOptionTemplate;
import nro.domain.player.system.Template.ItemTemplate;
import org.junit.jupiter.api.Test;

class CombatFormulaTest {

    private static ItemOption opt(int id, int param) {
        ItemOptionTemplate tpl = new ItemOptionTemplate();
        tpl.id = id;
        tpl.name = "opt_" + id + "_#";
        return new ItemOption(tpl, param);
    }

    private static Item itemWithTemplate(short id, byte type) {
        Item item = new Item();
        ItemTemplate tpl = new ItemTemplate();
        tpl.id = id;
        tpl.type = type;
        tpl.name = "Item_" + id;
        item.template = tpl;
        return item;
    }

    @Test
    void linearPercentStatsAndOrderedSpecialLayers() {
        Player player = new Player();
        player.nPoint.hpg = 10_000L;
        player.nPoint.mpg = 5_000L;
        player.nPoint.dameg = 2_000L;
        player.fusion.typeFusion = ConstPlayer.NON_FUSION;

        // 2 món +% HP (+20% và +30%) + 5 món Nhật Ấn (+15% HP) -> tổng tuyến tính +65% (không lãi kép)
        Item armor = itemWithTemplate((short) 1, (byte) 0);
        armor.itemOptions.add(opt(ConstOption.HP_PERCENT, 20));
        armor.itemOptions.add(opt(ConstOption.SEAL_NHAT_AN, 0));

        Item pants = itemWithTemplate((short) 2, (byte) 1);
        pants.itemOptions.add(opt(ConstOption.HP_PERCENT, 30));
        pants.itemOptions.add(opt(ConstOption.SEAL_NHAT_AN, 0));

        for (int i = 0; i < 3; i++) {
            Item sealPiece = itemWithTemplate((short) (10 + i), (byte) 2);
            sealPiece.itemOptions.add(opt(ConstOption.SEAL_NHAT_AN, 0));
            player.inventory.itemsBody.add(sealPiece);
        }
        player.inventory.itemsBody.add(armor);
        player.inventory.itemsBody.add(pants);

        player.nPoint.calPoint();
        assertTrue(player.nPoint.isNhatAn, "Đủ 5 món Nhật Ấn phải bật ngay ở lần calPoint đầu tiên");
        assertEquals(16_500L, player.nPoint.hpMax, "10_000 * (100 + 20 + 30 + 15) / 100 = 16_500");

        // Lớp đặc biệt 1 (Hợp thể) -> Lớp 2 (Bổ Huyết x2) -> Lớp 3 (opt 52 chia đôi HP, KI, SĐ)
        Pet pet = new Pet(player);
        pet.nPoint.hpg = 3_500L;
        pet.nPoint.mpg = 1_000L;
        pet.nPoint.dameg = 500L;
        player.pet = pet;
        player.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA;
        player.itemTime.isUseBoHuyet = true;

        // Sau hợp thể: 16_500 + 3_500 = 20_000 -> Bổ Huyết x2 = 40_000
        player.nPoint.calPoint();
        assertEquals(40_000L, player.nPoint.hpMax);

        // Đeo thêm item có opt 52 (giảm 50% HP/KI/SĐ, +100% TNSM chỉ khi đánh quái)
        Item halfStatItem = itemWithTemplate((short) 50, (byte) 5);
        halfStatItem.itemOptions.add(opt(ConstOption.REDUCE_HALF_STAT_MOB_TNSM_PERCENT, 100));
        player.inventory.itemsBody.add(halfStatItem);
        player.nPoint.calPoint();

        // HP: 40_000 / 2 = 20_000; KI: (5_000 + 1_000) / 2 = 3_000; SĐ: (2_000 + 500) / 2 = 1_250
        assertEquals(20_000L, player.nPoint.hpMax);
        assertEquals(3_000L, player.nPoint.mpMax);
        assertEquals(1_250L, player.nPoint.dame);

        // opt 52 chỉ cộng TNSM khi đánh quái (isFromMob = true), không cộng khi PvP (isFromMob = false)
        Manager.RATE_EXP_SERVER = 1;
        player.nPoint.power = 1_000L;
        player.nPoint.limitPower = 1;
        assertEquals(2_000L, player.nPoint.calSucManhTiemNang(1_000L, true));
        assertEquals(1_000L, player.nPoint.calSucManhTiemNang(1_000L, false));
    }

    @Test
    void bonusStatPercentScalesOnlyBaseOptionsBeforeCrystalSeparator() {
        Player player = new Player();
        player.nPoint.hpg = 10_000L;
        player.nPoint.dameg = 1_000L;
        player.fusion.typeFusion = ConstPlayer.NON_FUSION;

        Item gear = itemWithTemplate((short) 200, (byte) 0);
        // Option gốc trước dòng 114 -> được nhân +50% từ opt 106
        gear.itemOptions.add(opt(ConstOption.HP_FLAT, 1_000));
        gear.itemOptions.add(opt(ConstOption.HP_PERCENT, 20));
        gear.itemOptions.add(opt(ConstOption.BONUS_STAT_PERCENT, 50));
        // Mốc Sao Pha Lê
        gear.itemOptions.add(opt(ConstOption.CRYSTAL_STAR_MAX_SLOT, 3));
        gear.itemOptions.add(opt(ConstOption.CRYSTAL_STAR_EQUIPPED, 2));
        gear.itemOptions.add(opt(ConstOption.CRYSTAL_STAR_SEPARATOR, 0));
        // Option Sao Pha Lê sau dòng 114 -> KHÔNG được nhân bởi opt 106
        gear.itemOptions.add(opt(ConstOption.HP_PERCENT, 10));
        gear.itemOptions.add(opt(ConstOption.ATTACK_FLAT, 200));

        player.inventory.itemsBody.add(gear);
        player.nPoint.calPoint();

        // HP_FLAT gốc: 1_000 * 1.5 = 1_500; HP_PERCENT: 20 * 1.5 (gốc) + 10 (SPL) = 40%
        assertEquals(1_500L, player.nPoint.hpAdd);
        assertEquals(40, player.nPoint.tlHpPct);
        assertEquals(16_100L, player.nPoint.hpMax, "(10_000 + 1_500) * 140 / 100 = 16_100");
        // ATTACK_FLAT sau dòng 114 giữ nguyên 200, không bị nhân lên 300
        assertEquals(200L, player.nPoint.dameAdd);
        assertEquals(1_200L, player.nPoint.dame);
    }

    @Test
    void defensePercentScalesOnlyDefAndArmorPenetrationReducesDefDirectly() {
        Player defender = new Player();
        defender.nPoint.defg = 100; // baseDef = 100 * 4 = 400
        Item shieldArmor = itemWithTemplate((short) 300, (byte) 0);
        shieldArmor.itemOptions.add(opt(ConstOption.DEFENSE_FLAT, 100));     // baseDef = 500
        shieldArmor.itemOptions.add(opt(ConstOption.DEFENSE_PERCENT, 50));   // def = 500 * 150 / 100 = 750
        defender.inventory.itemsBody.add(shieldArmor);
        defender.nPoint.calPoint();

        assertEquals(750, defender.nPoint.def);

        // Xuyên giáp 40% (opt 5) trên giáp 10_000 -> giáp hiệu dụng 6_000 -> 100_000 - 6_000 = 94_000 (không còn giảm % ngầm tlGiap)
        assertEquals(6_000L, CombatFormula.calcEffectiveDefense(10_000L, 40));
        assertEquals(94_000L, CombatFormula.applyArmorWithPenetration(100_000L, 10_000L, 40));
        // Xuyên giáp 100% -> bỏ qua hoàn toàn giáp
        assertEquals(100_000L, CombatFormula.applyArmorWithPenetration(100_000L, 50_000L, 100));
        // Giáp lớn hơn sát thương thường -> sàn tối thiểu 1; nhưng nếu sát thương thường == 0 thì trả 0
        assertEquals(1L, CombatFormula.applyArmorWithPenetration(500L, 10_000L, 0));
        assertEquals(0L, CombatFormula.applyArmorWithPenetration(0L, 10_000L, 0));
    }

    @Test
    void trueDamageConversionNeverExceedsRawDamage() {
        // Raw 100_000, trueDmg 30% -> 30_000 true + 70_000 normal
        // Normal qua giáp 10_000 (pen 40% -> defEff 6_000) -> 64_000
        // Normal qua giảm 30% ST chung -> 44_800
        // Tổng cuối = 44_800 + 30_000 = 74_800
        long actual = CombatFormula.computeDefenseDamage(
                100_000L, 10_000L, 40, 30, false, 30, 0, false);
        assertEquals(74_800L, actual);

        // True damage 100% (kể cả bị cấu hình 150%): chuyển đổi đúng 100% -> 100_000 (không bao giờ thành 200_000 hay 100_001)
        assertEquals(100_000L, CombatFormula.computeDefenseDamage(
                100_000L, 50_000L, 0, 100, false, 80, 80, true));
        assertEquals(100_000L, CombatFormula.computeDefenseDamage(
                100_000L, 50_000L, 0, 150, false, 80, 80, true));
        assertEquals(100_000L, CombatFormula.computeDefenseDamage(
                100_000L, 50_000L, 0, 0, true, 80, 80, true));

        // Mob attack áp dụng cả giảm ST chung (opt 26) và giảm ST quái (opt 111) lên phần thường
        // 100_000 * 0.5 (opt 26 = 50%) = 50_000 -> * 0.75 (opt 111 = 25%) = 37_500
        assertEquals(37_500L, CombatFormula.computeDefenseDamage(
                100_000L, 0L, 0, 0, false, 50, 25, true));
    }

    @Test
    void critDodgeSubtractsBeforeCritRollAndGuaranteedCritOverrides() {
        assertEquals(35, CombatFormula.calcEffectiveCrit(60, 25, false));
        assertEquals(0, CombatFormula.calcEffectiveCrit(40, 40, false));
        assertEquals(0, CombatFormula.calcEffectiveCrit(40, 90, false));
        assertEquals(100, CombatFormula.calcEffectiveCrit(10, 90, true),
                "Trạng thái tất chí mạng (DCTT / Ấn Trói / Nội tại 25) luôn đạt 100%");
        assertEquals(30_000L, CombatFormula.calcCritDamage(10_000L, 50));
    }

    @Test
    void singleRollDodgeCappedAt75AndReducedByAccuracy() {
        // Né gốc 60% + max(Xinbato tự đeo 30%, buff đồng đội 25%) = min(75, 90) = 75%
        assertEquals(75, CombatFormula.calcEffectiveDodge(60, 30, 25, 0, StatCalculator.MAX_DODGE_PERCENT));
        // Trừ chính xác 20% -> 55%
        assertEquals(55, CombatFormula.calcEffectiveDodge(60, 30, 25, 20, StatCalculator.MAX_DODGE_PERCENT));
        // Chính xác vượt né -> 0%
        assertEquals(0, CombatFormula.calcEffectiveDodge(30, 10, 0, 80, StatCalculator.MAX_DODGE_PERCENT));

        // Kiểm tra getRealTlNeDon() dùng Math.max(self, buff) và trần 75%
        Player player = new Player();
        player.nPoint.tlNeDon = 50;
        player.nPoint.xinbatoDodgePct = 20;
        player.nPoint.tlNeDonBuffXinbato = 15;
        assertEquals(70, player.nPoint.getRealTlNeDon(), "Không cộng đúp self (20) + buff (15): 50 + max(20,15) = 70");

        player.nPoint.tlNeDonBuffXinbato = 40;
        assertEquals(StatCalculator.MAX_DODGE_PERCENT, player.nPoint.getRealTlNeDon(),
                "50 + max(20, 40) = 90 phải bị chặn về trần 75%");
    }

    @Test
    void centralizedStatCapsAndCcMinimumFloor() {
        Player player = new Player();
        NPoint np = new NPoint(player);
        np.tlNeDon = 150;
        np.tlGiamSatThuong = 150;
        np.tlGiamSatThuongQuai = 150;
        np.tlGiamKhongChe = 150;
        np.crit = 150;
        np.tlNeChiMang = 150;
        np.tlXuyenGiap = 150;
        np.tlSatThuongChuan = 150;
        np.tlPST = 150;
        np.tlHutHp = 150;
        np.tlHutMp = 150;
        np.voHieuChuong = 150;
        np.tlHpHoi = 150;
        np.tlMpHoi = 150;
        np.tlBom = 150;

        StatCalculator.applyStatCaps(np);

        assertEquals(75, np.tlNeDon);
        assertEquals(80, np.tlGiamSatThuong);
        assertEquals(80, np.tlGiamSatThuongQuai);
        assertEquals(80, np.tlGiamKhongChe);
        assertEquals(100, np.crit);
        assertEquals(100, np.tlNeChiMang);
        assertEquals(100, np.tlXuyenGiap);
        assertEquals(100, np.tlSatThuongChuan);
        assertEquals(100, np.tlPST);
        assertEquals(100, np.tlHutHp);
        assertEquals(100, np.tlHutMp);
        assertEquals(100, np.voHieuChuong);
        assertEquals(100, np.tlHpHoi);
        assertEquals(100, np.tlMpHoi);
        assertEquals(100, np.tlBom);

        // Kiểm tra giảm thời gian khống chế (opt 35): trần 80%, sàn tối thiểu 500ms
        assertEquals(3_000, CombatFormula.applyCcReduction(6_000, 50));
        assertEquals(1_200, CombatFormula.applyCcReduction(6_000, 95));
        assertEquals(500, CombatFormula.applyCcReduction(1_000, 80));
        assertEquals(500, CombatFormula.applyCcReduction(600, 50));
    }

    @Test
    void longPrecisionAboveMaxIntAndFixedStatCalculatorBugs() {
        Player player = new Player();
        player.nPoint.def = 100_000;
        long bigDamage = 5_000_000_000L;

        // subDameInjureWithDeff trả về long, không tràn số âm khi > Integer.MAX_VALUE
        assertEquals(4_999_900_000L, player.nPoint.subDameInjureWithDeff(bigDamage));
        assertEquals(4_999_950_000L, player.nPoint.subDameInjureWithDeff(bigDamage, 50));

        // computeDefenseDamage bảo toàn chính xác long trên 5 tỷ sát thương
        assertEquals(4_999_900_000L, CombatFormula.computeDefenseDamage(
                bigDamage, 100_000L, 0, 0, false, 0, 0, false));

        // calSucManhTiemNang không ép kiểu (int) gây tràn số
        Manager.RATE_EXP_SERVER = 1;
        player.nPoint.power = 1_000L;
        player.nPoint.limitPower = 1;
        player.nPoint.tlTnsmPct = 50;
        assertEquals(4_500_000_000L, player.nPoint.calSucManhTiemNang(3_000_000_000L, true));

        // Sửa bug setCrit (10 / 100 = 0), setMpMax (stale np.mpMax) và setClothes.nail >= 2 (+10 tlSDCM idempotent)
        player.nPoint.mpg = 10_000L;
        player.nPoint.critg = 5;
        player.setClothes.thanVuTruKaio = 1;
        player.setClothes.nail = 2;
        Item wc1 = itemWithTemplate((short) 966, (byte) 0);
        Item wc2 = itemWithTemplate((short) 982, (byte) 1);
        player.inventory.itemsBody.add(wc1);
        player.inventory.itemsBody.add(wc2);

        player.nPoint.calPoint();
        assertEquals(15, player.nPoint.crit, "Set Thần Vũ Trụ Kaio phải cộng +10 chí mạng (không phải 10 / 100 = 0)");
        assertEquals(11_000L, player.nPoint.mpMax, "Set Worldcup == 2 phải tính +10% trên mpMax cục bộ ngay lần đầu");
        assertEquals(10, player.nPoint.tlSDCM, "Set Nail >= 2 phải cộng +10 vào tlSDCM");

        // Gọi setBasePoint() lặp lại không được cộng đúp tlSDCM
        player.nPoint.setBasePoint();
        assertEquals(10, player.nPoint.tlSDCM, "setBasePoint() phải idempotent, không cộng đúp tlSDCM");
    }
}
