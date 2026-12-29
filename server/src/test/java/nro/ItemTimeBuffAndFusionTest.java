package nro;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nro.consts.ConstOption;
import nro.consts.ConstPlayer;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.item.ItemBuffTemplate;
import nro.domain.item.ItemTime;
import nro.domain.item.ItemTimeEffectService;
import nro.domain.player.CombatFormula;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.StatCalculator;
import nro.domain.player.system.Template.ItemOptionTemplate;
import nro.domain.player.system.Template.ItemTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ItemTimeBuffAndFusionTest {

    private Map<Integer, ItemBuffTemplate> buffTemplates;
    private Map<Integer, List<ItemOption>> buffOptions;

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

    @BeforeEach
    void setUpProviders() {
        buffTemplates = new HashMap<>();
        buffTemplates.put(379, new ItemBuffTemplate((short) 379, "NONE", 1800, true));
        buffTemplates.put(381, new ItemBuffTemplate((short) 381, "NONE", 600, true));
        buffTemplates.put(382, new ItemBuffTemplate((short) 382, "NONE", 600, true));
        buffTemplates.put(384, new ItemBuffTemplate((short) 384, "NONE", 600, true));
        buffTemplates.put(666, new ItemBuffTemplate((short) 666, "MEAL", 600, true));
        buffTemplates.put(667, new ItemBuffTemplate((short) 667, "MEAL", 600, true));
        buffTemplates.put(757, new ItemBuffTemplate((short) 757, "NONE", 600, true));
        buffTemplates.put(1152, new ItemBuffTemplate((short) 1152, "NONE", 600, true));
        buffTemplates.put(1153, new ItemBuffTemplate((short) 1153, "NONE", 600, true));
        buffTemplates.put(1635, new ItemBuffTemplate((short) 1635, "NONE", 1800, true));

        buffOptions = new HashMap<>();
        buffOptions.put(379, Collections.emptyList()); // Máy dò Capsule (tiện ích)
        buffOptions.put(381, List.of(opt(ConstOption.ATTACK_PERCENT, 100)));
        buffOptions.put(382, List.of(opt(ConstOption.HP_PERCENT, 100)));
        buffOptions.put(384, List.of(
                opt(ConstOption.REDUCE_DAMAGE_PERCENT, 20),
                opt(ConstOption.REDUCE_MOB_DAMAGE_PERCENT, 30)));
        buffOptions.put(666, List.of(opt(ConstOption.SD_HP_KI_PERCENT, 10)));
        buffOptions.put(667, List.of(opt(ConstOption.SD_HP_KI_PERCENT, 10)));
        buffOptions.put(757, List.of(opt(ConstOption.TNSM_PERCENT, 50)));
        buffOptions.put(1152, List.of(opt(ConstOption.HP_PERCENT, 150)));
        buffOptions.put(1153, List.of(
                opt(ConstOption.REDUCE_DAMAGE_PERCENT, 40),
                opt(ConstOption.REDUCE_MOB_DAMAGE_PERCENT, 60)));
        buffOptions.put(1635, Collections.emptyList()); // Cỏ bốn lá (tiện ích)

        ItemTimeEffectService.setBuffTemplateProvider(buffTemplates::get);
        ItemTimeEffectService.setOptionProvider(id -> buffOptions.getOrDefault(id, Collections.emptyList()));
        ItemTimeEffectService.setIconProvider(id -> id + 1000);
    }

    @AfterEach
    void tearDownProviders() {
        ItemTimeEffectService.resetProviders();
    }

    @Test
    void dataItemTimeTwoBranchJsonFreezesOfflineFiltersExpiredAndFallsBackFromLegacyArray() {
        Player player = new Player();
        long t0 = 1_700_000_000_000L;

        // Nạp JSON Object 2 nhánh
        String json = "{\"buffs\":{\"379\":1500000,\"381\":480000,\"1152\":0},\"sys\":{\"open_power\":3600000,\"tdlt\":1200000,\"kilis\":2400000,\"gtpt\":600000}}";
        player.itemTime.loadFromJson(json, t0);

        assertEquals(1_500_000L, player.itemTime.getBuffRemainingMs(379, t0));
        assertEquals(480_000L, player.itemTime.getBuffRemainingMs(381, t0));
        assertEquals(0L, player.itemTime.getBuffRemainingMs(1152, t0), "Mục remainingMs <= 0 không được nạp");
        assertEquals(3_600_000L, player.itemTime.getSystemTimerRemainingMs(ItemTime.SYS_OPEN_POWER, t0));
        assertEquals(1_200_000L, player.itemTime.getSystemTimerRemainingMs(ItemTime.SYS_TDLT, t0));
        assertEquals(2_400_000L, player.itemTime.getSystemTimerRemainingMs(ItemTime.SYS_KILIS, t0));
        assertEquals(600_000L, player.itemTime.getSystemTimerRemainingMs(ItemTime.SYS_GTPT, t0));

        // Sau 500_000 ms (500s): 381 (480s) đã hết hạn -> tự lọc bỏ khi serialize; 379 còn 1_000_000 ms
        long t1 = t0 + 500_000L;
        String saved = player.itemTime.toJson(t1);
        JsonObject root = JsonParser.parseString(saved).getAsJsonObject();
        JsonObject savedBuffs = root.getAsJsonObject("buffs");
        JsonObject savedSys = root.getAsJsonObject("sys");

        assertEquals(1_000_000L, savedBuffs.get("379").getAsLong());
        assertFalse(savedBuffs.has("381"), "Buff đã hết hạn phải bị lọc bỏ khi lưu");
        assertEquals(3_100_000L, savedSys.get("open_power").getAsLong());
        assertEquals(100_000L, savedSys.get("gtpt").getAsLong());

        // Đóng băng thời gian khi offline: đăng nhập lại 1 giờ sau -> vẫn giữ đúng remainingMs lúc thoát
        long tRelogin = t1 + 3_600_000L;
        Player reloaded = new Player();
        reloaded.itemTime.loadFromJson(saved, tRelogin);
        assertEquals(1_000_000L, reloaded.itemTime.getBuffRemainingMs(379, tRelogin));
        assertEquals(3_100_000L, reloaded.itemTime.getSystemTimerRemainingMs(ItemTime.SYS_OPEN_POWER, tRelogin));

        // Khi tất cả hết hạn -> serialize ra "{}"
        assertEquals("{}", player.itemTime.toJson(t0 + 10_000_000L));

        // Fallback an toàn khi gặp chuỗi mảng cũ [...] và chuỗi rác
        String legacyArray = "[300000,200000,0,0,0,0,0,0,0,0,900000,600000,0,0,0,0,15,0,120000]";
        Player legacyPlayer = new Player();
        legacyPlayer.itemTime.loadFromJson(legacyArray, t0);
        assertEquals(300_000L, legacyPlayer.itemTime.getBuffRemainingMs(382, t0));
        assertEquals(200_000L, legacyPlayer.itemTime.getBuffRemainingMs(1152, t0));
        assertEquals(600_000L, legacyPlayer.itemTime.getBuffRemainingMs(379, t0));
        assertEquals(900_000L, legacyPlayer.itemTime.getSystemTimerRemainingMs(ItemTime.SYS_OPEN_POWER, t0));
        assertEquals(900_000L, legacyPlayer.itemTime.getSystemTimerRemainingMs(ItemTime.SYS_TDLT, t0));
        assertEquals(120_000L, legacyPlayer.itemTime.getSystemTimerRemainingMs(ItemTime.SYS_GTPT, t0));

        assertDoesNotThrow(() -> legacyPlayer.itemTime.loadFromJson("not-valid-json", t0));
        assertEquals("{}", legacyPlayer.itemTime.toJson(t0));
    }

    @Test
    void parallelTier1AndTier2BuffsAddLinearlyToTotalPct() {
        Player player = new Player();
        player.nPoint.hpg = 100_000L;
        player.fusion.typeFusion = ConstPlayer.NON_FUSION;

        assertTrue(ItemTimeEffectService.gI().activateBuff(player, 382, false));
        assertTrue(ItemTimeEffectService.gI().activateBuff(player, 1152, false));

        player.nPoint.calPoint();
        assertEquals(250, player.nPoint.tlHpPct, "Bổ huyết 1 (+100%) + Bổ huyết 2 (+150%) = +250% tuyến tính");
        assertEquals(350_000L, player.nPoint.hpMax, "100_000 * (100 + 250) / 100 = 350_000 (không nhân x2/x2.2 ngoài)");
    }

    @Test
    void exclusiveBuffGroupReplacesOldBuffWithoutStacking() {
        Player player = new Player();
        player.nPoint.hpg = 10_000L;
        player.nPoint.mpg = 5_000L;
        player.nPoint.dameg = 1_000L;
        player.fusion.typeFusion = ConstPlayer.NON_FUSION;

        assertTrue(ItemTimeEffectService.gI().activateBuff(player, 667, false)); // Sushi (MEAL)
        assertTrue(player.itemTime.hasBuff(667));

        assertTrue(ItemTimeEffectService.gI().activateBuff(player, 666, false)); // Mì ly (MEAL) -> thay thế Sushi
        assertFalse(player.itemTime.hasBuff(667), "Buff cũ cùng nhóm MEAL phải bị gỡ");
        assertTrue(player.itemTime.hasBuff(666), "Buff mới cùng nhóm MEAL phải đang bật");

        player.nPoint.calPoint();
        assertEquals(10, player.nPoint.tlHpPct);
        assertEquals(11_000L, player.nPoint.hpMax, "Chỉ cộng +10% của 1 món MEAL, không cộng dồn thành +20%");
        assertEquals(5_500L, player.nPoint.mpMax);
        assertEquals(1_100L, player.nPoint.dame);
    }

    @Test
    void utilityBuffItems379And1635LiveInBuffsBranchWithoutBreakingStats() {
        Player player = new Player();
        player.nPoint.hpg = 10_000L;
        player.nPoint.dameg = 1_000L;
        player.fusion.typeFusion = ConstPlayer.NON_FUSION;

        assertTrue(ItemTimeEffectService.gI().activateBuff(player, 379, false));
        assertTrue(ItemTimeEffectService.gI().activateBuff(player, 1635, false));

        assertTrue(player.itemTime.hasBuff(379));
        assertTrue(player.itemTime.hasBuff(1635));

        JsonObject saved = JsonParser.parseString(player.itemTime.toJson()).getAsJsonObject();
        assertTrue(saved.has("buffs"));
        assertTrue(saved.getAsJsonObject("buffs").has("379"));
        assertTrue(saved.getAsJsonObject("buffs").has("1635"));
        assertFalse(saved.has("sys"));

        assertDoesNotThrow(() -> player.nPoint.calPoint());
        assertEquals(10_000L, player.nPoint.hpMax);
        assertEquals(1_000L, player.nPoint.dame);
    }

    @Test
    void giapXenTier1AndTier2ClampAt80PercentInCombatFormula() {
        Player defender = new Player();
        defender.nPoint.hpg = 100_000L;
        defender.fusion.typeFusion = ConstPlayer.NON_FUSION;

        assertTrue(ItemTimeEffectService.gI().activateBuff(defender, 384, false));  // 20% chung, 30% quái
        assertTrue(ItemTimeEffectService.gI().activateBuff(defender, 1153, false)); // 40% chung, 60% quái
        defender.nPoint.calPoint();

        assertEquals(60, defender.nPoint.tlGiamSatThuong);
        assertEquals(StatCalculator.MAX_REDUCE_MOB_DAMAGE_PERCENT, defender.nPoint.tlGiamSatThuongQuai,
                "30% + 60% = 90% phải bị khóa về trần 80%");

        // PvP: 100_000 * (100 - 60)% = 40_000
        assertEquals(40_000L, CombatFormula.computeDefenseDamage(
                100_000L, 0L, 0, 0, false,
                defender.nPoint.tlGiamSatThuong, defender.nPoint.tlGiamSatThuongQuai, false));

        // Quái: 100_000 * (100 - 60)% = 40_000 -> * (100 - 80)% = 8_000
        assertEquals(8_000L, CombatFormula.computeDefenseDamage(
                100_000L, 0L, 0, 0, false,
                defender.nPoint.tlGiamSatThuong, defender.nPoint.tlGiamSatThuongQuai, true));
    }

    @Test
    void petHasPermanent20PercentInnateBonusAndSharesPorataAndStatsBuffsOnFusion() {
        Player master = new Player();
        master.nPoint.hpg = 100_000L;
        master.nPoint.mpg = 20_000L;
        master.nPoint.dameg = 5_000L;
        master.fusion.typeFusion = ConstPlayer.NON_FUSION;

        Item masterArmor = itemWithTemplate((short) 1, (byte) 0);
        masterArmor.itemOptions.add(opt(ConstOption.HP_PERCENT, 50));
        master.inventory.itemsBody.add(masterArmor);

        Pet pet = new Pet(master);
        pet.typePet = 2; // Uub (+20% nội tại vĩnh viễn)
        pet.status = Pet.FOLLOW;
        pet.nPoint.hpg = 50_000L;
        pet.nPoint.mpg = 10_000L;
        pet.nPoint.dameg = 2_000L;
        Item petArmor = itemWithTemplate((short) 2, (byte) 0);
        petArmor.itemOptions.add(opt(ConstOption.HP_PERCENT, 20));
        pet.inventory.itemsBody.add(petArmor);
        master.pet = pet;

        // 1. Khi đệ đứng ngoài (FOLLOW, chưa hợp thể): vẫn nhận đủ +20% nội tại
        master.nPoint.calPoint();
        assertEquals(70_000L, pet.nPoint.hpMax, "50_000 * (100 + 20 đồ + 20 nội tại) / 100 = 70_000");
        assertEquals(12_000L, pet.nPoint.mpMax, "10_000 * (100 + 20 nội tại) / 100 = 12_000");
        assertEquals(2_400L, pet.nPoint.dame, "2_000 * (100 + 20 nội tại) / 100 = 2_400");

        // 2. Đệ Mabư (typePet = 1) giữ nội tại 0%
        Pet mabuPet = new Pet(master);
        mabuPet.typePet = 1;
        mabuPet.status = Pet.FOLLOW;
        mabuPet.nPoint.hpg = 50_000L;
        mabuPet.nPoint.calPoint();
        assertEquals(50_000L, mabuPet.nPoint.hpMax);

        // 3. Hợp thể Bông tai C3 (1819, +30% HP) + Bổ Huyết 1 (+100%) + Bổ Huyết 2 (+150%) + Mì ly (+10%) + Chuột phát tài (+50% TNSM)
        Item porata3 = itemWithTemplate((short) 1819, (byte) 16);
        porata3.itemOptions.add(opt(ConstOption.HP_PERCENT, 30));
        master.inventory.itemsBag.add(porata3);

        assertTrue(ItemTimeEffectService.gI().activateBuff(master, 382, false));
        assertTrue(ItemTimeEffectService.gI().activateBuff(master, 1152, false));
        assertTrue(ItemTimeEffectService.gI().activateBuff(master, 666, false));
        assertTrue(ItemTimeEffectService.gI().activateBuff(master, 757, false)); // TNSM -> không chia sẻ sang đệ

        master.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA3;
        pet.status = Pet.FUSION;
        master.nPoint.calPoint();

        // Đệ: 50_000 * (100 + 20 đồ + 20 nội tại + 30 BT3 + 100 BH1 + 150 BH2 + 10 Mì ly) / 100 = 215_000
        assertEquals(215_000L, pet.nPoint.hpMax);
        assertEquals(0, pet.nPoint.tlTnsmPct, "Option TNSM (50) từ #757 không chia sẻ sang đệ khi hợp thể");

        // Sư phụ: 100_000 * (100 + 50 đồ + 30 BT3 + 100 BH1 + 150 BH2 + 10 Mì ly) / 100 + 215_000 = 655_000
        assertEquals(655_000L, master.nPoint.hpMax);
        assertEquals(50, master.nPoint.tlTnsmPct);
    }
}
