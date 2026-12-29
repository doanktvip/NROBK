package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;
import nro.consts.ConstOption;
import nro.consts.ConstPlayer;
import nro.domain.combine.EpSaoTrangBi;
import nro.domain.combine.TaySaoTrangBi;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.player.Player;
import nro.domain.player.system.Template.ItemOptionTemplate;
import nro.domain.player.system.Template.ItemTemplate;
import org.junit.jupiter.api.Test;

class ConstOptionAndStatTest {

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
    void constOptionCoversAll115DatabaseIdsAccurately() throws Exception {
        assertEquals(115, ConstOption.TOTAL_OPTIONS);

        // Kiểm chứng đúng ID cho các option trọng yếu theo item_option_template (0..114)
        assertEquals(21, ConstOption.LIFESTEAL_HP_PERCENT);
        assertEquals(24, ConstOption.DRAIN_HP_KI_AROUND_5S);
        assertEquals(25, ConstOption.REFLECT_DAMAGE_PERCENT);
        assertEquals(34, ConstOption.PETRIFY_AROUND_30S);
        assertEquals(39, ConstOption.NO_TRADE);
        assertEquals(40, ConstOption.NO_SELL_OR_DROP);
        assertEquals(41, ConstOption.NO_TRADE_SELL_OR_DROP);
        assertEquals(42, ConstOption.CONSIGN_GOLD);
        assertEquals(43, ConstOption.CONSIGN_GEM);
        assertEquals(44, ConstOption.UPGRADE_LEVEL);
        assertEquals(45, ConstOption.CRYSTAL_STAR_MAX_SLOT);
        assertEquals(46, ConstOption.DURABILITY);
        assertEquals(47, ConstOption.REQUIRE_POWER_BILLION);
        assertEquals(48, ConstOption.REQUIRE_POWER);
        assertEquals(49, ConstOption.KILIS);
        assertEquals(64, ConstOption.ONLY_WHEN_FUSION);
        assertEquals(70, ConstOption.SET_SONGOKU);
        assertEquals(91, ConstOption.SET_GOTEN_BONUS);
        assertEquals(95, ConstOption.CUTE_HEAL_AROUND_PERCENT);
        assertEquals(97, ConstOption.STINKY_DEBUFF_AROUND_PERCENT);
        assertEquals(98, ConstOption.SEAL_TINH_AN);
        assertEquals(99, ConstOption.SEAL_NGUYET_AN);
        assertEquals(100, ConstOption.SEAL_NHAT_AN);
        assertEquals(101, ConstOption.XINBATO_DODGE_AROUND_10S);
        assertEquals(107, ConstOption.UNIDENTIFIED);
        assertEquals(110, ConstOption.SD_HP_KI_PERCENT);
        assertEquals(112, ConstOption.RESIST_CARROT);
        assertEquals(113, ConstOption.CRYSTAL_STAR_EQUIPPED);
        assertEquals(114, ConstOption.CRYSTAL_STAR_SEPARATOR);

        // Xác nhận toàn bộ 115 ID 0..114 đều được khai báo đủ, không thiếu hoặc thừa ID nào
        Set<Integer> ids = new HashSet<>();
        for (Field f : ConstOption.class.getDeclaredFields()) {
            if (Modifier.isPublic(f.getModifiers())
                    && Modifier.isStatic(f.getModifiers())
                    && Modifier.isFinal(f.getModifiers())
                    && f.getType() == int.class
                    && !"TOTAL_OPTIONS".equals(f.getName())) {
                int val = f.getInt(null);
                assertTrue(val >= 0 && val < ConstOption.TOTAL_OPTIONS,
                        "Option ID out of range 0..114: " + f.getName() + "=" + val);
                assertTrue(ids.add(val), "Duplicate option ID: " + f.getName() + "=" + val);
            }
        }
        assertEquals(ConstOption.TOTAL_OPTIONS, ids.size(), "ConstOption must define every ID from 0..114");
    }

    @Test
    void statCalculatorAppliesConstOptionsAndRespectsFusionOnlyFlag() {
        Player player = new Player();
        player.nPoint.hpg = 10_000L;
        player.nPoint.mpg = 5_000L;
        player.nPoint.dameg = 1_000L;
        player.nPoint.defg = 100;
        player.nPoint.critg = 5;
        player.fusion.typeFusion = ConstPlayer.NON_FUSION;

        Item mainArmor = itemWithTemplate((short) 1, (byte) 0);
        mainArmor.itemOptions.add(opt(ConstOption.ATTACK_FLAT, 500));
        mainArmor.itemOptions.add(opt(ConstOption.ATTACK_PERCENT, 20));
        mainArmor.itemOptions.add(opt(ConstOption.CRIT_RATE, 10));
        mainArmor.itemOptions.add(opt(ConstOption.HP_FLAT, 2_000));
        mainArmor.itemOptions.add(opt(ConstOption.HP_PERCENT, 10));
        mainArmor.itemOptions.add(opt(ConstOption.LIFESTEAL_HP_PERCENT, 15));
        mainArmor.itemOptions.add(opt(ConstOption.REFLECT_DAMAGE_PERCENT, 12));
        mainArmor.itemOptions.add(opt(ConstOption.BOSS_DAMAGE_PERCENT, 30));
        mainArmor.itemOptions.add(opt(ConstOption.PETRIFY_AROUND_30S, 0));
        mainArmor.itemOptions.add(opt(ConstOption.SD_HP_KI_PERCENT, 10));

        Item fusionOnlyItem = itemWithTemplate((short) 2, (byte) 4);
        fusionOnlyItem.itemOptions.add(opt(ConstOption.ONLY_WHEN_FUSION, 0));
        fusionOnlyItem.itemOptions.add(opt(ConstOption.ATTACK_FLAT, 9_999));
        fusionOnlyItem.itemOptions.add(opt(ConstOption.HP_FLAT, 50_000));

        player.inventory.itemsBody.add(mainArmor);
        player.inventory.itemsBody.add(fusionOnlyItem);

        // Khi chưa hợp thể -> bỏ qua toàn bộ option của fusionOnlyItem (ConstOption 64)
        player.nPoint.calPoint();

        assertEquals(500L, player.nPoint.dameAdd);
        assertEquals(2_000L, player.nPoint.hpAdd);
        assertEquals(15, player.nPoint.crit);
        assertEquals(15, player.nPoint.tlHutHp);
        assertEquals(12, player.nPoint.tlPST);
        assertEquals(30, player.nPoint.tlDameBoss);
        assertTrue(player.nPoint.isHoaDa);

        // HP: (10_000 + 2_000) * (100 + 10 [ID 8] + 10 [ID 110]) / 100 = 14_400 (tuyến tính, không lãi kép)
        assertEquals(14_400L, player.nPoint.hpMax);
        // KI: 5_000 * (100 + 10 [ID 110]) / 100 = 5_500
        assertEquals(5_500L, player.nPoint.mpMax);
        // SD: (1_000 + 500) * (100 + 20 [ID 1] + 10 [ID 110]) / 100 = 1_950 (tuyến tính, không lãi kép)
        assertEquals(1_950L, player.nPoint.dame);

        // Khi đã hợp thể -> áp thêm option từ fusionOnlyItem
        player.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA;
        player.nPoint.calPoint();

        assertEquals(10_499L, player.nPoint.dameAdd);
        assertEquals(52_000L, player.nPoint.hpAdd);
    }

    @Test
    void itemRecognizesTradeSellDropConsignExpiryAndSetKichHoat() {
        Item noTrade = itemWithTemplate((short) 100, (byte) 0);
        noTrade.itemOptions.add(opt(ConstOption.NO_TRADE, 0));
        assertTrue(noTrade.isNoTrade());
        assertFalse(noTrade.isNoSellOrDrop());
        assertFalse(noTrade.isDoKyGui());

        Item noSellOrDrop = itemWithTemplate((short) 101, (byte) 0);
        noSellOrDrop.itemOptions.add(opt(ConstOption.NO_SELL_OR_DROP, 0));
        assertFalse(noSellOrDrop.isNoTrade());
        assertTrue(noSellOrDrop.isNoSellOrDrop());
        assertFalse(noSellOrDrop.isDoKyGui());

        Item lockedAll = itemWithTemplate((short) 102, (byte) 0);
        lockedAll.itemOptions.add(opt(ConstOption.NO_TRADE_SELL_OR_DROP, 0));
        assertTrue(lockedAll.isNoTrade());
        assertTrue(lockedAll.isNoSellOrDrop());
        assertFalse(lockedAll.isDoKyGui());

        Item consignGold = itemWithTemplate((short) 103, (byte) 0);
        consignGold.itemOptions.add(opt(ConstOption.CONSIGN_GOLD, 0));
        assertTrue(consignGold.isConsignGold());
        assertFalse(consignGold.isConsignGem());
        assertTrue(consignGold.isDoKyGui());

        Item consignGem = itemWithTemplate((short) 104, (byte) 0);
        consignGem.itemOptions.add(opt(ConstOption.CONSIGN_GEM, 0));
        assertTrue(consignGem.isConsignGem());
        assertFalse(consignGem.isConsignGold());
        assertTrue(consignGem.isDoKyGui());

        // Khóa giao dịch phải chặn ký gửi ngay cả khi có option ký gửi
        consignGold.itemOptions.add(opt(ConstOption.NO_TRADE, 0));
        assertFalse(consignGold.isDoKyGui());

        // Set kích hoạt (70..91), hạn dùng (36..38), yêu cầu sức mạnh (47/48)
        Item skhItem = itemWithTemplate((short) 105, (byte) 0);
        skhItem.itemOptions.add(opt(ConstOption.SET_SONGOKU, 0));
        skhItem.itemOptions.add(opt(ConstOption.EXPIRE_DAYS, 7));
        skhItem.itemOptions.add(opt(ConstOption.REQUIRE_POWER_BILLION, 80));
        assertTrue(skhItem.isSKH());
        assertTrue(skhItem.hasExpiry());
        assertEquals(80_000_000_000L, skhItem.getRequiredPower());
    }

    @Test
    void crystalStarSocketAndCleanPreserveOriginalAndMetadataOptions() {
        // Giáp luyện tập có sẵn option gốc HP +10% (8), KI +10% (10) và 3 lỗ đục (45 = 3)
        Item trainArmor = itemWithTemplate((short) 1716, (byte) 32);
        trainArmor.itemOptions.add(opt(ConstOption.HP_PERCENT, 10));
        trainArmor.itemOptions.add(opt(ConstOption.KI_PERCENT, 10));
        trainArmor.itemOptions.add(opt(ConstOption.CRYSTAL_STAR_MAX_SLOT, 3));

        // Ép 2 viên Sao Pha Lê HP +5% (8)
        assertTrue(EpSaoTrangBi.applyCrystalStarOption(trainArmor, opt(ConstOption.HP_PERCENT, 5), false));
        assertTrue(EpSaoTrangBi.applyCrystalStarOption(trainArmor, opt(ConstOption.HP_PERCENT, 5), false));

        // Kiểm tra cấu trúc: [HP 10%, KI 10%, 45=3, 113=2, 114=0, HP 10%]
        assertEquals(6, trainArmor.itemOptions.size());
        assertEquals(ConstOption.HP_PERCENT, trainArmor.itemOptions.get(0).optionTemplate.id);
        assertEquals(10, trainArmor.itemOptions.get(0).param, "Option gốc HP +10% trước 114 không được bị thay đổi");
        assertEquals(ConstOption.KI_PERCENT, trainArmor.itemOptions.get(1).optionTemplate.id);
        assertEquals(10, trainArmor.itemOptions.get(1).param);
        assertEquals(ConstOption.CRYSTAL_STAR_MAX_SLOT, trainArmor.itemOptions.get(2).optionTemplate.id);
        assertEquals(3, trainArmor.itemOptions.get(2).param);
        assertEquals(ConstOption.CRYSTAL_STAR_EQUIPPED, trainArmor.itemOptions.get(3).optionTemplate.id);
        assertEquals(2, trainArmor.itemOptions.get(3).param);
        assertEquals(ConstOption.CRYSTAL_STAR_SEPARATOR, trainArmor.itemOptions.get(4).optionTemplate.id);
        assertEquals(0, trainArmor.itemOptions.get(4).param);
        assertEquals(ConstOption.HP_PERCENT, trainArmor.itemOptions.get(5).optionTemplate.id);
        assertEquals(10, trainArmor.itemOptions.get(5).param, "2 viên SPL HP +5% phải gộp thành +10% sau dòng 114");

        // StatCalculator bỏ qua 45/113/114 và tính tổng đúng +20% HP, +10% KI
        Player player = new Player();
        player.nPoint.hpg = 10_000L;
        player.nPoint.mpg = 5_000L;
        player.nPoint.dameg = 1_000L;
        player.fusion.typeFusion = ConstPlayer.NON_FUSION;
        player.inventory.itemsBody.add(trainArmor);
        player.nPoint.calPoint();

        assertEquals(12_000L, player.nPoint.hpMax, "Tổng HP phải đúng +20% (10% gốc + 10% SPL)");
        assertEquals(5_500L, player.nPoint.mpMax, "Tổng KI phải đúng +10% gốc");

        // Thêm option Không thể giao dịch (39) ở cuối danh sách rồi chạy Tẩy Sao Pha Lê
        trainArmor.itemOptions.add(opt(ConstOption.NO_TRADE, 0));
        assertTrue(TaySaoTrangBi.canCleanCrystalStars(trainArmor));
        assertTrue(TaySaoTrangBi.cleanCrystalStarOptions(trainArmor));

        // Kiểm tra sau khi tẩy: 113, 114 và SPL HP +10% bị xóa sạch; gốc + 45=3 + 39 còn nguyên
        assertFalse(TaySaoTrangBi.canCleanCrystalStars(trainArmor));
        assertEquals(4, trainArmor.itemOptions.size());
        assertEquals(ConstOption.HP_PERCENT, trainArmor.itemOptions.get(0).optionTemplate.id);
        assertEquals(10, trainArmor.itemOptions.get(0).param);
        assertEquals(ConstOption.KI_PERCENT, trainArmor.itemOptions.get(1).optionTemplate.id);
        assertEquals(10, trainArmor.itemOptions.get(1).param);
        assertEquals(ConstOption.CRYSTAL_STAR_MAX_SLOT, trainArmor.itemOptions.get(2).optionTemplate.id);
        assertEquals(3, trainArmor.itemOptions.get(2).param);
        assertEquals(ConstOption.NO_TRADE, trainArmor.itemOptions.get(3).optionTemplate.id);
        assertTrue(trainArmor.isNoTrade());
        assertFalse(trainArmor.isHaveOption(ConstOption.CRYSTAL_STAR_EQUIPPED));
        assertFalse(trainArmor.isHaveOption(ConstOption.CRYSTAL_STAR_SEPARATOR));

        // Tính lại chỉ số sau khi tẩy sao -> quay về đúng +10% HP gốc
        player.nPoint.calPoint();
        assertEquals(11_000L, player.nPoint.hpMax, "Sau khi tẩy SPL phải giữ nguyên +10% HP gốc");
        assertEquals(5_500L, player.nPoint.mpMax);
    }
}
