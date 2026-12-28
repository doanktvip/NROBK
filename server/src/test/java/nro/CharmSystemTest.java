package nro;

import static org.junit.jupiter.api.Assertions.*;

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
import nro.domain.item.Item.ItemOption;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.system.Template.ItemOptionTemplate;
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

        // Từ chối gắn bùa CLAN vào holder PERSONAL
        assertFalse(personal.addMinutes(CharmType.CLAN_TRI_TUE, 60));
        assertFalse(personal.setExpireAt(CharmType.CLAN_SUC_DANH, System.currentTimeMillis() + 60_000L));
        assertFalse(personal.isActive(CharmType.CLAN_TRI_TUE));
        assertEquals(0L, personal.getExpireAt(CharmType.CLAN_SUC_DANH));

        // Từ chối gắn bùa PERSONAL vào holder CLAN
        assertFalse(clan.addMinutes(CharmType.TRI_TUE, 60));
        assertFalse(clan.setExpireAt(CharmType.BAT_TU, System.currentTimeMillis() + 60_000L));
        assertFalse(clan.isActive(CharmType.TRI_TUE));
        assertEquals(0L, clan.getExpireAt(CharmType.BAT_TU));

        // loadFromJson cũng phải bỏ qua ID khác scope và ID rác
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

        // Trường hợp bùa đã hết hạn -> cộng từ thời điểm hiện tại (now)
        long expiredTs = now - 120 * 60_000L;
        assertTrue(holder.setExpireAt(CharmType.TRI_TUE, expiredTs));
        assertFalse(holder.isActiveAt(CharmType.TRI_TUE, now));
        assertEquals(0L, holder.getRemainingMinutesAt(CharmType.TRI_TUE, now));

        assertTrue(holder.addMinutesAt(CharmType.TRI_TUE, 60, now));
        long expectedFirst = now + 60 * 60_000L;
        assertEquals(expectedFirst, holder.getExpireAt(CharmType.TRI_TUE));
        assertTrue(holder.isActiveAt(CharmType.TRI_TUE, now));
        assertEquals(60L, holder.getRemainingMinutesAt(CharmType.TRI_TUE, now));

        // Trường hợp bùa đang còn hạn -> cộng dồn nối tiếp vào mốc hiện tại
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

        // Mảng JSON cũ [...] hoặc chuỗi lỗi phải bị bỏ qua an toàn, giữ holder rỗng
        CharmHolder personal = new CharmHolder(CharmScope.PERSONAL);
        personal.loadFromJson("[100,200]");
        assertEquals("{}", personal.toJson());
        assertEquals(0L, personal.getExpireAt(CharmType.TRI_TUE));

        personal.loadFromJson("[]");
        assertEquals("{}", personal.toJson());

        personal.loadFromJson("not-json");
        assertEquals("{}", personal.toJson());

        // Định dạng JSON object chuẩn cho PERSONAL
        personal.loadFromJson("{\"213\":" + t1 + ",\"671\":" + t2 + ",\"672\":" + t3 + "}");
        assertEquals(t1, personal.getExpireAt(CharmType.TRI_TUE));
        assertEquals(t2, personal.getExpireAt(CharmType.DE_TU_X2));
        assertEquals(t3, personal.getExpireAt(CharmType.TRI_TUE_X2));

        String serializedPersonal = personal.toJson();
        assertTrue(serializedPersonal.startsWith("{") && serializedPersonal.endsWith("}"));
        CharmHolder reloadedPersonal = new CharmHolder(CharmScope.PERSONAL);
        reloadedPersonal.loadFromJson(serializedPersonal);
        assertEquals(t1, reloadedPersonal.getExpireAt(CharmType.TRI_TUE));
        assertEquals(t2, reloadedPersonal.getExpireAt(CharmType.DE_TU_X2));
        assertEquals(t3, reloadedPersonal.getExpireAt(CharmType.TRI_TUE_X2));

        // Định dạng JSON object chuẩn cho CLAN (và bỏ qua mảng cũ)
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
    void charmEffectServiceAppliesAll16CharmEffectsAccurately() {
        Player player = new Player();
        player.nPoint.hp = 1_000L;
        Clan clan = new Clan();
        player.clan = clan;
        Pet pet = new Pet(player);

        // Mặc định khi chưa bật bùa
        assertEquals(10_000L, CharmEffectService.applyHpBonus(player, 10_000L));
        assertEquals(5_000L, CharmEffectService.applyKiBonus(player, 5_000L));
        assertEquals(1_000L, CharmEffectService.applyDameBonus(player, 1_000L));
        assertEquals(0, CharmEffectService.getCritBonus(player));
        assertEquals(1_000L, CharmEffectService.applyPowerBonus(player, 1_000L));
        assertEquals(1_000L, CharmEffectService.applyPowerBonus(pet, 1_000L));
        assertEquals(1_000L, CharmEffectService.applyPetBaseDameBonus(pet, 1_000L));
        assertEquals(1_000L, CharmEffectService.applyMobAttackBonus(player, 1_000L));
        assertEquals(1_000L, CharmEffectService.applyMobIncomingDamageReduction(player, 1_000L));
        assertEquals(1_500L, CharmEffectService.applyImmortalClamp(player, true, 1_500L));
        assertFalse(CharmEffectService.isImmortalAtOneHp(player));
        assertFalse(CharmEffectService.hasUnlimitedStamina(player));
        assertFalse(CharmEffectService.hasUnlimitedStamina(pet));
        assertFalse(CharmEffectService.isLeaderMobFeared(player));
        assertFalse(CharmEffectService.canAutoLoot(player));
        assertFalse(CharmEffectService.canAutoLoot(pet));
        assertFalse(CharmEffectService.canPetAutoAttackWhenMasterIdle(player));

        // Bật đủ 6 bùa bang hội
        clan.clanCharms.addMinutes(CharmType.CLAN_SINH_LUC, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_NOI_LUC, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_SUC_DANH, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_CHI_MANG, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_TRI_TUE, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_DE_TU, 60);

        assertEquals(11_000L, CharmEffectService.applyHpBonus(player, 10_000L));
        assertEquals(5_500L, CharmEffectService.applyKiBonus(player, 5_000L));
        assertEquals(1_100L, CharmEffectService.applyDameBonus(player, 1_000L));
        assertEquals(5, CharmEffectService.getCritBonus(player));
        assertEquals(1_500L, CharmEffectService.applyPowerBonus(player, 1_000L));
        assertEquals(1_500L, CharmEffectService.applyPowerBonus(pet, 1_000L));

        // Cộng dồn TNSM cá nhân + bang hội
        player.charms.addMinutes(CharmType.TRI_TUE, 60);
        player.charms.addMinutes(CharmType.TRI_TUE_X2, 60);
        assertEquals(4_500L, CharmEffectService.applyPowerBonus(player, 1_000L));

        // Cộng dồn TNSM đệ tử + bang hội & hiệu ứng Bùa Đệ Tử
        player.charms.addMinutes(CharmType.DE_TU, 60);
        player.charms.addMinutes(CharmType.DE_TU_X2, 60);
        assertEquals(4_500L, CharmEffectService.applyPowerBonus(pet, 1_000L));
        assertEquals(2_000L, CharmEffectService.applyPetBaseDameBonus(pet, 1_000L));
        assertEquals(2_000L, CharmEffectService.applyMobAttackBonus(pet, 1_000L));
        assertEquals(500L, CharmEffectService.applyMobIncomingDamageReduction(pet, 1_000L));
        assertTrue(CharmEffectService.hasUnlimitedStamina(pet));
        assertTrue(CharmEffectService.canPetAutoAttackWhenMasterIdle(player));

        // Bùa Mạnh Mẽ (+150% đánh quái) & Da Trâu (-25% sát thương từ quái theo DB mặc định)
        player.charms.addMinutes(CharmType.MANH_ME, 60);
        player.charms.addMinutes(CharmType.DA_TRAU, 60);
        assertEquals(2_500L, CharmEffectService.applyMobAttackBonus(player, 1_000L));
        assertEquals(750L, CharmEffectService.applyMobIncomingDamageReduction(player, 1_000L));

        // Bùa Bất Tử: giữ tối thiểu 1 HP khi bị quái đánh, không chặn PvP
        player.charms.addMinutes(CharmType.BAT_TU, 60);
        assertEquals(999L, CharmEffectService.applyImmortalClamp(player, true, 1_500L));
        assertEquals(1_500L, CharmEffectService.applyImmortalClamp(player, false, 1_500L));
        player.nPoint.hp = 1L;
        assertEquals(0L, CharmEffectService.applyImmortalClamp(player, true, 500L));
        assertTrue(CharmEffectService.isImmortalAtOneHp(player));

        // Bùa Dẻo Dai, Oai Hùng, Thu Hút (cả player & pet qua master)
        player.charms.addMinutes(CharmType.DEO_DAI, 60);
        player.charms.addMinutes(CharmType.OAI_HUNG, 60);
        player.charms.addMinutes(CharmType.THU_HUT, 60);
        assertTrue(CharmEffectService.hasUnlimitedStamina(player));
        assertTrue(CharmEffectService.isLeaderMobFeared(player));
        assertTrue(CharmEffectService.canAutoLoot(player));
        assertTrue(CharmEffectService.canAutoLoot(pet));
    }

    @Test
    void clanAndPersonalCharmsApplyCorrectStatAndTnsmBonuses() {
        Manager.RATE_EXP_SERVER = 1;

        Player player = new Player();
        player.nPoint.hpg = 10_000L;
        player.nPoint.mpg = 5_000L;
        player.nPoint.dameg = 1_000L;
        player.nPoint.critg = 10;
        player.nPoint.power = 1_000L;
        player.nPoint.limitPower = 1;
        player.fusion.typeFusion = ConstPlayer.NON_FUSION;

        Clan clan = new Clan();
        clan.clanCharms.addMinutes(CharmType.CLAN_SINH_LUC, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_NOI_LUC, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_SUC_DANH, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_CHI_MANG, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_TRI_TUE, 60);
        clan.clanCharms.addMinutes(CharmType.CLAN_DE_TU, 60);

        // Chưa vào bang -> chỉ số gốc
        player.nPoint.calPoint();
        assertEquals(10_000L, player.nPoint.hpMax);
        assertEquals(5_000L, player.nPoint.mpMax);
        assertEquals(1_000L, player.nPoint.dame);
        assertEquals(10, player.nPoint.crit);
        assertEquals(0L, CharmService.gI().getRemainingMinutes(player, CharmType.CLAN_SINH_LUC.itemId));

        // Sau khi vào bang -> nhận đủ 4 bùa chỉ số (+10% HP, +10% KI, +10% SD, +5% Crit)
        player.clan = clan;
        player.nPoint.calPoint();
        assertEquals(11_000L, player.nPoint.hpMax);
        assertEquals(5_500L, player.nPoint.mpMax);
        assertEquals(1_100L, player.nPoint.dame);
        assertEquals(15, player.nPoint.crit);
        assertTrue(CharmService.gI().getRemainingMinutes(player, CharmType.CLAN_SINH_LUC.itemId) >= 59L);

        // Kiểm tra TNSM bản thân: 1000 gốc + 50% CLAN_TRI_TUE = 1500
        assertEquals(1_500L, player.nPoint.calSucManhTiemNang(1_000L));
        player.charms.addMinutes(CharmType.TRI_TUE, 60);
        assertEquals(2_500L, player.nPoint.calSucManhTiemNang(1_000L));
        player.charms.addMinutes(CharmType.TRI_TUE_X2, 60);
        assertEquals(4_500L, player.nPoint.calSucManhTiemNang(1_000L));

        // Kiểm tra TNSM đệ tử: DE_TU (+100%) + DE_TU_X2 (+200%) + CLAN_DE_TU (+50%)
        Pet pet = new Pet(player);
        pet.nPoint.power = 1_000L;
        pet.nPoint.limitPower = 1;
        assertEquals(1_500L, pet.nPoint.calSucManhTiemNang(1_000L));
        player.charms.addMinutes(CharmType.DE_TU, 60);
        assertEquals(2_500L, pet.nPoint.calSucManhTiemNang(1_000L));
        player.charms.addMinutes(CharmType.DE_TU_X2, 60);
        assertEquals(4_500L, pet.nPoint.calSucManhTiemNang(1_000L));

        // Rời bang -> mất toàn bộ bùa bang hội
        player.clan = null;
        player.nPoint.calPoint();
        assertEquals(10_000L, player.nPoint.hpMax);
        assertEquals(5_000L, player.nPoint.mpMax);
        assertEquals(1_000L, player.nPoint.dame);
        assertEquals(10, player.nPoint.crit);
    }

    @Test
    void charmEffectServiceReadsOptionsDynamicallyAndCapsMobDamageReduction() {
        Player player = new Player();
        Clan clan = new Clan();
        player.clan = clan;

        Map<Integer, List<ItemOption>> dynamicDb = new HashMap<>();
        dynamicDb.put(CharmType.DA_TRAU.itemId, List.of(opt(ConstOption.REDUCE_MOB_DAMAGE_PERCENT, 25)));
        dynamicDb.put(CharmType.OAI_HUNG.itemId, List.of(opt(ConstOption.HP_PERCENT, 15)));
        dynamicDb.put(CharmType.CLAN_SINH_LUC.itemId, List.of(opt(ConstOption.HP_PERCENT, 10)));
        CharmEffectService.setOptionProvider(dynamicDb::get);

        // 1. Bùa Da Trâu (215) đọc động 25% -> 1000 giảm còn 750
        player.charms.addMinutes(CharmType.DA_TRAU, 60);
        assertEquals(750L, CharmEffectService.applyMobIncomingDamageReduction(player, 1_000L));

        // Giả lập admin sửa param trong DB từ 25% -> 40% rồi reload -> cập nhật tức thì
        dynamicDb.put(CharmType.DA_TRAU.itemId, List.of(opt(ConstOption.REDUCE_MOB_DAMAGE_PERCENT, 40)));
        assertEquals(600L, CharmEffectService.applyMobIncomingDamageReduction(player, 1_000L));

        // 2. Gắn thêm HP_PERCENT = 15% cho bùa cơ chế đặc biệt (Oai Hùng 216) đang active
        player.charms.addMinutes(CharmType.OAI_HUNG, 60);
        assertEquals(11_500L, CharmEffectService.applyHpBonus(player, 10_000L));
        // Cộng dồn với Bùa Sinh Lực Bang Hội (+10%) -> tổng +25% HP
        clan.clanCharms.addMinutes(CharmType.CLAN_SINH_LUC, 60);
        assertEquals(12_500L, CharmEffectService.applyHpBonus(player, 10_000L));

        // 3. Giới hạn trần 90% cho giảm sát thương từ quái và giữ tối thiểu 1 sát thương khi dame > 0
        dynamicDb.put(CharmType.DA_TRAU.itemId, List.of(opt(ConstOption.REDUCE_MOB_DAMAGE_PERCENT, 60)));
        dynamicDb.put(CharmType.OAI_HUNG.itemId, List.of(opt(ConstOption.REDUCE_MOB_DAMAGE_PERCENT, 60)));
        assertEquals(120, CharmEffectService.sumActiveCharmOption(player, ConstOption.REDUCE_MOB_DAMAGE_PERCENT));
        assertEquals(100L, CharmEffectService.applyMobIncomingDamageReduction(player, 1_000L));
        assertEquals(1L, CharmEffectService.applyMobIncomingDamageReduction(player, 5L));
        assertEquals(0L, CharmEffectService.applyMobIncomingDamageReduction(player, 0L));
    }
}
