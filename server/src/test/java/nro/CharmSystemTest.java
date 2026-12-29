package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nro.app.Manager;
import nro.consts.ConstOption;
import nro.consts.ConstPlayer;
import nro.domain.charm.CharmEffectService;
import nro.domain.charm.CharmHolder;
import nro.domain.charm.CharmScope;
import nro.domain.charm.CharmService;
import nro.domain.charm.CharmType;
import nro.domain.clan.Clan;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.player.NPoint;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.StatCalculator;
import nro.domain.player.system.Template.ItemOptionTemplate;
import nro.domain.player.system.Template.ItemTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CharmSystemTest {

    private byte savedRateExpServer;

    @BeforeEach
    void saveRate() {
        savedRateExpServer = Manager.RATE_EXP_SERVER;
    }

    @AfterEach
    void restoreRate() {
        Manager.RATE_EXP_SERVER = savedRateExpServer;
        CharmEffectService.resetOptionProvider();
    }

    private static ItemOption opt(int optionId, int param) {
        ItemOptionTemplate tpl = new ItemOptionTemplate();
        tpl.id = optionId;
        tpl.name = "Option_" + optionId + "_#";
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

    private static Map<Integer, List<ItemOption>> sampleDbCharmOptions() {
        Map<Integer, List<ItemOption>> db = new HashMap<>();
        db.put(CharmType.TRI_TUE.itemId, List.of(opt(ConstOption.TNSM_PERCENT, 100), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.MANH_ME.itemId, List.of(opt(ConstOption.ATTACK_MOB_PERCENT, 150), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.DA_TRAU.itemId, List.of(opt(ConstOption.REDUCE_MOB_DAMAGE_PERCENT, 25), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.OAI_HUNG.itemId, List.of(opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.BAT_TU.itemId, List.of(opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.DEO_DAI.itemId, List.of(opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.THU_HUT.itemId, List.of(opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.DE_TU.itemId, List.of(opt(ConstOption.PET_TNSM_PERCENT, 100), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.DE_TU_X2.itemId, List.of(opt(ConstOption.PET_TNSM_PERCENT, 200), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.TRI_TUE_X2.itemId, List.of(opt(ConstOption.TNSM_PERCENT, 200), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.CLAN_TRI_TUE.itemId, List.of(opt(ConstOption.TNSM_PERCENT, 50), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.CLAN_SUC_DANH.itemId, List.of(opt(ConstOption.ATTACK_PERCENT, 10), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.CLAN_SINH_LUC.itemId, List.of(opt(ConstOption.HP_PERCENT, 10), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.CLAN_DE_TU.itemId, List.of(opt(ConstOption.PET_TNSM_PERCENT, 50), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.CLAN_NOI_LUC.itemId, List.of(opt(ConstOption.KI_PERCENT, 10), opt(ConstOption.EMPTY_OPTION, 0)));
        db.put(CharmType.CLAN_CHI_MANG.itemId, List.of(opt(ConstOption.CRIT_RATE, 5), opt(ConstOption.EMPTY_OPTION, 0)));
        return db;
    }

    @Test
    void charmTypeCoversAll16DatabaseCharmsWithoutDuplicates() {
        CharmType[] all = CharmType.values();
        assertEquals(16, all.length, "Phải có đúng 16 bùa (10 PERSONAL + 6 CLAN)");

        int personalCount = 0;
        int clanCount = 0;
        Set<Integer> itemIds = new HashSet<>();

        for (CharmType type : all) {
            assertTrue(itemIds.add(type.itemId), "Trùng itemId: " + type.itemId);
            assertTrue(CharmType.fromItemId(type.itemId).isPresent());
            assertEquals(type, CharmType.fromItemId(type.itemId).get());

            if (type.scope == CharmScope.PERSONAL) {
                personalCount++;
            } else {
                clanCount++;
            }
        }

        assertEquals(10, personalCount);
        assertEquals(6, clanCount);
        assertEquals(16, CharmType.BY_ITEM_ID.size());

        // Đảm bảo đúng ánh xạ 671 = Bùa Đệ Tử x2 và 672 = Bùa Trí Tuệ x2
        assertEquals(CharmType.DE_TU_X2, CharmType.fromItemId(671).orElseThrow());
        assertEquals(CharmType.TRI_TUE_X2, CharmType.fromItemId(672).orElseThrow());

        // Đảm bảo 7 ID rác đã bị loại bỏ hoàn toàn
        int[] garbageIds = {2025, 2076, 1387, 3000, 3001, 3002, 3003};
        for (int garbageId : garbageIds) {
            assertTrue(CharmType.fromItemId(garbageId).isEmpty(),
                    "ID rác không được tồn tại trong CharmType: " + garbageId);
        }
    }

    @Test
    void charmHolderEnforcesScopeIsolation() {
        CharmHolder personal = new CharmHolder(CharmScope.PERSONAL);
        CharmHolder clan = new CharmHolder(CharmScope.CLAN);

        assertFalse(personal.addMinutes(CharmType.CLAN_TRI_TUE, 60));
        assertFalse(personal.setExpireAt(CharmType.CLAN_SUC_DANH, System.currentTimeMillis() + 60_000L));
        assertFalse(personal.isActive(CharmType.CLAN_TRI_TUE));
        assertEquals(0L, personal.getExpireAt(CharmType.CLAN_SUC_DANH));

        assertFalse(clan.addMinutes(CharmType.TRI_TUE, 60));
        assertFalse(clan.setExpireAt(CharmType.BAT_TU, System.currentTimeMillis() + 60_000L));
        assertFalse(clan.isActive(CharmType.TRI_TUE));
        assertEquals(0L, clan.getExpireAt(CharmType.BAT_TU));

        long future = System.currentTimeMillis() + 3_600_000L;
        personal.loadFromJson("{\"213\":" + future + ",\"797\":" + future + ",\"3000\":" + future + "}");
        assertTrue(personal.isActive(CharmType.TRI_TUE));
        assertEquals(0L, personal.getExpireAt(CharmType.CLAN_TRI_TUE));

        clan.loadFromJson("{\"797\":" + future + ",\"213\":" + future + ",\"2025\":" + future + "}");
        assertTrue(clan.isActive(CharmType.CLAN_TRI_TUE));
        assertEquals(0L, clan.getExpireAt(CharmType.TRI_TUE));
    }

    @Test
    void charmHolderStacksActiveDurationAndResetsExpiredDuration() {
        CharmHolder holder = new CharmHolder(CharmScope.PERSONAL);
        long now = 1_750_000_000_000L;

        long expiredTs = now - 120 * 60_000L;
        assertTrue(holder.setExpireAt(CharmType.TRI_TUE, expiredTs));
        assertFalse(holder.isActiveAt(CharmType.TRI_TUE, now));
        assertEquals(0L, holder.getRemainingMinutesAt(CharmType.TRI_TUE, now));

        assertTrue(holder.addMinutesAt(CharmType.TRI_TUE, 60, now));
        long expectedFirst = now + 60 * 60_000L;
        assertEquals(expectedFirst, holder.getExpireAt(CharmType.TRI_TUE));
        assertTrue(holder.isActiveAt(CharmType.TRI_TUE, now));
        assertEquals(60L, holder.getRemainingMinutesAt(CharmType.TRI_TUE, now));

        assertTrue(holder.addMinutesAt(CharmType.TRI_TUE, 30, now + 10 * 60_000L));
        long expectedStacked = expectedFirst + 30 * 60_000L;
        assertEquals(expectedStacked, holder.getExpireAt(CharmType.TRI_TUE));
        assertEquals(80L, holder.getRemainingMinutesAt(CharmType.TRI_TUE, now + 10 * 60_000L));
    }

    @Test
    void charmHolderRejectsLegacyArrayAndRoundTripsJsonObject() {
        long t1 = 1_800_000_000_000L;
        long t2 = 1_800_000_120_000L;
        long t3 = 1_800_000_240_000L;

        CharmHolder personal = new CharmHolder(CharmScope.PERSONAL);
        personal.loadFromJson("[100,200]");
        assertEquals("{}", personal.toJson());
        assertEquals(0L, personal.getExpireAt(CharmType.TRI_TUE));

        personal.loadFromJson("[]");
        assertEquals("{}", personal.toJson());

        personal.loadFromJson("not-json");
        assertEquals("{}", personal.toJson());

        personal.loadFromJson("{\"213\":" + t1 + ",\"671\":" + t2 + ",\"672\":" + t3 + "}");
        CharmHolder reloadedPersonal = new CharmHolder(CharmScope.PERSONAL);
        reloadedPersonal.loadFromJson(personal.toJson());
        assertEquals(t1, reloadedPersonal.getExpireAt(CharmType.TRI_TUE));
        assertEquals(t2, reloadedPersonal.getExpireAt(CharmType.DE_TU_X2));
        assertEquals(t3, reloadedPersonal.getExpireAt(CharmType.TRI_TUE_X2));

        CharmHolder clan = new CharmHolder(CharmScope.CLAN);
        clan.loadFromJson("[100,200]");
        assertEquals("{}", clan.toJson());

        clan.loadFromJson("{\"797\":" + t1 + ",\"798\":" + t2 + ",\"799\":" + t3
                + ",\"1522\":" + t1 + ",\"1691\":" + t2 + ",\"1692\":" + t3 + "}");
        CharmHolder reloadedClan = new CharmHolder(CharmScope.CLAN);
        reloadedClan.loadFromJson(clan.toJson());
        assertEquals(t1, reloadedClan.getExpireAt(CharmType.CLAN_TRI_TUE));
        assertEquals(t2, reloadedClan.getExpireAt(CharmType.CLAN_SUC_DANH));
        assertEquals(t3, reloadedClan.getExpireAt(CharmType.CLAN_SINH_LUC));
        assertEquals(t1, reloadedClan.getExpireAt(CharmType.CLAN_DE_TU));
        assertEquals(t2, reloadedClan.getExpireAt(CharmType.CLAN_NOI_LUC));
        assertEquals(t3, reloadedClan.getExpireAt(CharmType.CLAN_CHI_MANG));
    }

    @Test
    void activeCharmOptionsCollectsPersonalAndClanOptionsAndFiltersEmpty() {
        Map<Integer, List<ItemOption>> db = sampleDbCharmOptions();
        CharmEffectService.setOptionProvider(id -> db.getOrDefault(id, Collections.emptyList()));

        Player player = new Player();
        player.nPoint.hp = 1_000L;
        Clan clan = new Clan();
        player.clan = clan;
        Pet pet = new Pet(player);

        // Chưa bật bùa -> rỗng, kể cả với null và Pet
        assertTrue(CharmEffectService.getActiveCharmOptions(null).isEmpty());
        assertTrue(CharmEffectService.getActiveCharmOptions(player).isEmpty());
        assertTrue(CharmEffectService.getActiveCharmOptions(pet).isEmpty());

        // Bật bùa cá nhân + bùa bang hội (đều có kèm EMPTY_OPTION 102 trong DB)
        player.charms.addMinutes(CharmType.DA_TRAU, 60);
        player.charms.addMinutes(CharmType.OAI_HUNG, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_SINH_LUC, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_CHI_MANG, 60);

        List<ItemOption> collected = CharmEffectService.getActiveCharmOptions(player);
        assertEquals(3, collected.size(), "Phải gom 3 option hợp lệ và tự lọc bỏ EMPTY_OPTION (102)");
        assertTrue(collected.stream().noneMatch(o -> o.optionTemplate.id == ConstOption.EMPTY_OPTION));
        assertTrue(collected.stream().anyMatch(o -> o.optionTemplate.id == ConstOption.REDUCE_MOB_DAMAGE_PERCENT && o.param == 25));
        assertTrue(collected.stream().anyMatch(o -> o.optionTemplate.id == ConstOption.HP_PERCENT && o.param == 10));
        assertTrue(collected.stream().anyMatch(o -> o.optionTemplate.id == ConstOption.CRIT_RATE && o.param == 5));

        // Pet luôn trả về rỗng dù sư phụ đang bật bùa
        assertTrue(CharmEffectService.getActiveCharmOptions(pet).isEmpty());

        // Kiểm tra các hàm cơ chế boolean đặc biệt
        assertTrue(CharmEffectService.isLeaderMobFeared(player));
        assertFalse(CharmEffectService.hasUnlimitedStamina(player));
        assertFalse(CharmEffectService.hasUnlimitedStamina(pet));
        assertFalse(CharmEffectService.canAutoLoot(player));
        assertFalse(CharmEffectService.canAutoLoot(pet));
        assertFalse(CharmEffectService.canPetAutoAttackWhenMasterIdle(player));

        player.charms.addMinutes(CharmType.BAT_TU, 60);
        player.charms.addMinutes(CharmType.DEO_DAI, 60);
        player.charms.addMinutes(CharmType.THU_HUT, 60);
        player.charms.addMinutes(CharmType.DE_TU_X2, 60);

        assertEquals(999L, CharmEffectService.applyImmortalClamp(player, true, 1_500L));
        assertEquals(1_500L, CharmEffectService.applyImmortalClamp(player, false, 1_500L));
        player.nPoint.hp = 1L;
        assertEquals(0L, CharmEffectService.applyImmortalClamp(player, true, 500L));
        assertTrue(CharmEffectService.isImmortalAtOneHp(player));
        assertTrue(CharmEffectService.hasUnlimitedStamina(player));
        assertTrue(CharmEffectService.hasUnlimitedStamina(pet));
        assertTrue(CharmEffectService.canAutoLoot(player));
        assertTrue(CharmEffectService.canAutoLoot(pet));
        assertTrue(CharmEffectService.canPetAutoAttackWhenMasterIdle(player));
    }

    @Test
    void statCalculatorPipelineAppliesCharmOptionsAndStatCaps() {
        Map<Integer, List<ItemOption>> db = sampleDbCharmOptions();
        CharmEffectService.setOptionProvider(id -> db.getOrDefault(id, Collections.emptyList()));

        Player player = new Player();
        player.nPoint.hpg = 10_000L;
        player.nPoint.mpg = 5_000L;
        player.nPoint.dameg = 1_000L;
        player.nPoint.critg = 10;
        player.fusion.typeFusion = ConstPlayer.NON_FUSION;

        Clan clan = new Clan();
        clan.clanCharms.addMinutes(CharmType.CLAN_SINH_LUC, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_NOI_LUC, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_SUC_DANH, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_CHI_MANG, 60);

        // Chưa vào bang -> chỉ số gốc
        player.nPoint.calPoint();
        assertEquals(10_000L, player.nPoint.hpMax);
        assertEquals(5_000L, player.nPoint.mpMax);
        assertEquals(1_000L, player.nPoint.dame);
        assertEquals(10, player.nPoint.crit);
        assertEquals(0L, CharmService.gI().getRemainingMinutes(player, CharmType.CLAN_SINH_LUC.itemId));

        // Vào bang -> nhận đủ 4 bùa chỉ số qua pipeline StatCalculator
        player.clan = clan;
        player.nPoint.calPoint();
        assertEquals(11_000L, player.nPoint.hpMax);
        assertEquals(5_500L, player.nPoint.mpMax);
        assertEquals(1_100L, player.nPoint.dame);
        assertEquals(15, player.nPoint.crit);
        assertTrue(CharmService.gI().getRemainingMinutes(player, CharmType.CLAN_SINH_LUC.itemId) >= 59L);

        // Gắn động thêm HP_PERCENT = 15% vào Bùa Oai Hùng (216) -> tự cộng với CLAN_SINH_LUC (+10%) = +25% HP
        db.put(CharmType.OAI_HUNG.itemId, List.of(opt(ConstOption.HP_PERCENT, 15)));
        player.charms.addMinutes(CharmType.OAI_HUNG, 60);
        player.nPoint.calPoint();
        assertEquals(12_500L, player.nPoint.hpMax);

        // Kiểm tra Bùa Mạnh Mẽ (opt 6) & Bùa Da Trâu (opt 111) nạp vào NPoint + cap trần 80% khi cộng trang bị
        player.charms.addMinutes(CharmType.MANH_ME, 60);
        player.charms.addMinutes(CharmType.DA_TRAU, 60);
        Item mobResistArmor = itemWithTemplate((short) 1, (byte) 0);
        mobResistArmor.itemOptions.add(opt(ConstOption.REDUCE_MOB_DAMAGE_PERCENT, 65));
        player.inventory.itemsBody.add(mobResistArmor);

        player.nPoint.calPoint();
        assertEquals(List.of(150), player.nPoint.tlDameAttMob);
        assertEquals((short) StatCalculator.MAX_REDUCE_MOB_DAMAGE_PERCENT, player.nPoint.tlGiamSatThuongQuai,
                "Tổng trang bị (65%) + Bùa Da Trâu (25%) = 90% phải bị cap về trần 80% bởi StatCalculator.applyStatCaps");

        // Kiểm tra trực tiếp StatCalculator.applyStatCaps(nPoint)
        NPoint raw = new NPoint(player);
        raw.tlGiamSatThuong = 120;
        raw.tlGiamSatThuongQuai = 135;
        raw.tlSatThuongChuan = 150;
        raw.tlNeDon = 110;
        raw.tlGiamKhongChe = 95;
        StatCalculator.applyStatCaps(raw);
        assertEquals((short) StatCalculator.MAX_REDUCE_DAMAGE_PERCENT, raw.tlGiamSatThuong);
        assertEquals((short) StatCalculator.MAX_REDUCE_MOB_DAMAGE_PERCENT, raw.tlGiamSatThuongQuai);
        assertEquals((short) StatCalculator.MAX_TRUE_DAMAGE_PERCENT, raw.tlSatThuongChuan);
        assertEquals((short) StatCalculator.MAX_DODGE_PERCENT, raw.tlNeDon);
        assertEquals((short) StatCalculator.MAX_CC_REDUCE_PERCENT, raw.tlGiamKhongChe);

        // Rời bang -> mất toàn bộ bùa bang hội
        player.clan = null;
        player.inventory.itemsBody.clear();
        player.charms.clear();
        player.nPoint.calPoint();
        assertEquals(10_000L, player.nPoint.hpMax);
        assertEquals(5_000L, player.nPoint.mpMax);
        assertEquals(1_000L, player.nPoint.dame);
        assertEquals(10, player.nPoint.crit);
        assertEquals(0, player.nPoint.tlGiamSatThuongQuai);
    }

    @Test
    void petAndPlayerTnsmFormulasUsePipelineAndFixedTlTnsmPet() {
        Manager.RATE_EXP_SERVER = 1;
        Map<Integer, List<ItemOption>> db = sampleDbCharmOptions();
        CharmEffectService.setOptionProvider(id -> db.getOrDefault(id, Collections.emptyList()));

        Player master = new Player();
        master.nPoint.power = 1_000L;
        master.nPoint.limitPower = 1;
        Clan clan = new Clan();
        master.clan = clan;

        Pet pet = new Pet(master);
        pet.nPoint.power = 1_000L;
        pet.nPoint.limitPower = 1;

        // 1. TNSM nhân vật qua pipeline tlTNSM (opt 50)
        clan.clanCharms.addMinutes(CharmType.CLAN_TRI_TUE, 60);
        master.nPoint.calPoint();
        assertEquals(1_500L, master.nPoint.calSucManhTiemNang(1_000L));

        master.charms.addMinutes(CharmType.TRI_TUE, 60);
        master.nPoint.calPoint();
        assertEquals(2_500L, master.nPoint.calSucManhTiemNang(1_000L));

        master.charms.addMinutes(CharmType.TRI_TUE_X2, 60);
        master.nPoint.calPoint();
        assertEquals(4_500L, master.nPoint.calSucManhTiemNang(1_000L));

        // 2. TNSM đệ tử qua master.nPoint.tlTNSMPet (opt 51) — kiểm chứng đã sửa bug +100% cũ
        master.charms.clear();
        clan.clanCharms.clear();

        // Bùa Đệ Tử (522): +100% -> 1000 thành 2000
        master.charms.addMinutes(CharmType.DE_TU, 60);
        master.nPoint.calPoint();
        assertEquals(100, master.nPoint.tlTNSMPet);
        assertEquals(2_000L, pet.nPoint.calSucManhTiemNang(1_000L));

        // Bùa Đệ Tử x2 (671): +200% -> 1000 thành 3000
        master.charms.clear();
        master.charms.addMinutes(CharmType.DE_TU_X2, 60);
        master.nPoint.calPoint();
        assertEquals(200, master.nPoint.tlTNSMPet);
        assertEquals(3_000L, pet.nPoint.calSucManhTiemNang(1_000L));

        // Bùa Đệ Tử Bang Hội (1522): +50% -> 1000 thành 1500
        master.charms.clear();
        clan.clanCharms.addMinutes(CharmType.CLAN_DE_TU, 60);
        master.nPoint.calPoint();
        assertEquals(50, master.nPoint.tlTNSMPet);
        assertEquals(1_500L, pet.nPoint.calSucManhTiemNang(1_000L));

        // Cộng dồn cả 3 bùa đệ tử (522 + 671 + 1522 = +350%) -> 1000 thành 4500
        master.charms.addMinutes(CharmType.DE_TU, 60);
        master.charms.addMinutes(CharmType.DE_TU_X2, 60);
        master.nPoint.calPoint();
        assertEquals(350, master.nPoint.tlTNSMPet);
        assertEquals(4_500L, pet.nPoint.calSucManhTiemNang(1_000L));
    }
}
