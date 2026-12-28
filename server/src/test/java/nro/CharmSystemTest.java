package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import nro.app.Manager;
import nro.consts.ConstPlayer;
import nro.domain.charm.CharmHolder;
import nro.domain.charm.CharmScope;
import nro.domain.charm.CharmService;
import nro.domain.charm.CharmType;
import nro.domain.clan.Clan;
import nro.domain.player.Pet;
import nro.domain.player.Player;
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
    }

    @Test
    void charmTypeCoversAll16DatabaseCharmsWithoutDuplicates() {
        CharmType[] all = CharmType.values();
        assertEquals(16, all.length, "Phải có đúng 16 bùa (10 PERSONAL + 6 CLAN)");

        int personalCount = 0;
        int clanCount = 0;
        Set<Integer> itemIds = new HashSet<>();
        Set<Integer> legacyIndices = new HashSet<>();

        for (CharmType type : all) {
            assertTrue(itemIds.add(type.itemId), "Trùng itemId: " + type.itemId);
            assertTrue(CharmType.fromItemId(type.itemId).isPresent());
            assertEquals(type, CharmType.fromItemId(type.itemId).get());

            if (type.scope == CharmScope.PERSONAL) {
                personalCount++;
                assertTrue(type.legacyIndex >= 0 && type.legacyIndex <= 9,
                        "Legacy index của bùa PERSONAL phải nằm trong 0..9: " + type);
                assertTrue(legacyIndices.add(type.legacyIndex), "Trùng legacyIndex: " + type.legacyIndex);
                assertEquals(type, CharmType.fromLegacyIndex(type.legacyIndex));
            } else {
                clanCount++;
                assertEquals(-1, type.legacyIndex, "Bùa CLAN phải có legacyIndex = -1: " + type);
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
    void charmHolderLoadsLegacyArrayAndObjectJsonWithLosslessRoundTrip() {
        long t0 = 1_800_000_000_000L;
        long t1 = 1_800_000_060_000L;
        long t2 = 1_800_000_120_000L;
        long t3 = 1_800_000_180_000L;
        long t4 = 1_800_000_240_000L;
        long t5 = 1_800_000_300_000L;
        long t6 = 1_800_000_360_000L;
        long t7 = 1_800_000_420_000L;
        long t8 = 1_800_000_480_000L;
        long t9 = 1_800_000_540_000L;

        // 1. Nạp mảng JSON legacy 10 phần tử
        String legacyArray = "[" + t0 + "," + t1 + "," + t2 + "," + t3 + "," + t4 + ","
                + t5 + "," + t6 + "," + t7 + "," + t8 + "," + t9 + "]";
        CharmHolder personal = new CharmHolder(CharmScope.PERSONAL);
        personal.loadFromJson(legacyArray);

        assertEquals(t0, personal.getExpireAt(CharmType.TRI_TUE));
        assertEquals(t1, personal.getExpireAt(CharmType.MANH_ME));
        assertEquals(t2, personal.getExpireAt(CharmType.DA_TRAU));
        assertEquals(t3, personal.getExpireAt(CharmType.OAI_HUNG));
        assertEquals(t4, personal.getExpireAt(CharmType.BAT_TU));
        assertEquals(t5, personal.getExpireAt(CharmType.DEO_DAI));
        assertEquals(t6, personal.getExpireAt(CharmType.THU_HUT));
        assertEquals(t7, personal.getExpireAt(CharmType.DE_TU));
        assertEquals(t8, personal.getExpireAt(CharmType.DE_TU_X2));
        assertEquals(t9, personal.getExpireAt(CharmType.TRI_TUE_X2));

        // 2. Round-trip sang JSON object mới và nạp lại
        String serializedPersonal = personal.toJson();
        assertTrue(serializedPersonal.startsWith("{") && serializedPersonal.endsWith("}"));
        assertTrue(serializedPersonal.contains("\"213\":" + t0));
        assertTrue(serializedPersonal.contains("\"671\":" + t8));
        assertTrue(serializedPersonal.contains("\"672\":" + t9));

        CharmHolder reloadedPersonal = new CharmHolder(CharmScope.PERSONAL);
        reloadedPersonal.loadFromJson(serializedPersonal);
        for (CharmType type : CharmType.values()) {
            if (type.scope == CharmScope.PERSONAL) {
                assertEquals(personal.getExpireAt(type), reloadedPersonal.getExpireAt(type),
                        "Sai lệch giá trị sau round-trip cho " + type);
            }
        }

        // 3. Round-trip JSON object cho CLAN (và bỏ qua mảng legacy nếu có)
        CharmHolder clan = new CharmHolder(CharmScope.CLAN);
        clan.loadFromJson(legacyArray);
        assertEquals("{}", clan.toJson());

        String clanJson = "{\"797\":" + t0 + ",\"798\":" + t1 + ",\"799\":" + t2
                + ",\"1522\":" + t3 + ",\"1691\":" + t4 + ",\"1692\":" + t5 + "}";
        clan.loadFromJson(clanJson);
        assertEquals(t0, clan.getExpireAt(CharmType.CLAN_TRI_TUE));
        assertEquals(t1, clan.getExpireAt(CharmType.CLAN_SUC_DANH));
        assertEquals(t2, clan.getExpireAt(CharmType.CLAN_SINH_LUC));
        assertEquals(t3, clan.getExpireAt(CharmType.CLAN_DE_TU));
        assertEquals(t4, clan.getExpireAt(CharmType.CLAN_NOI_LUC));
        assertEquals(t5, clan.getExpireAt(CharmType.CLAN_CHI_MANG));

        CharmHolder reloadedClan = new CharmHolder(CharmScope.CLAN);
        reloadedClan.loadFromJson(clan.toJson());
        for (CharmType type : CharmType.values()) {
            if (type.scope == CharmScope.CLAN) {
                assertEquals(clan.getExpireAt(type), reloadedClan.getExpireAt(type));
            }
        }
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
        // Bật thêm TRI_TUE (+100%) -> 1000 + 1000 + 500 = 2500
        player.charms.addMinutes(CharmType.TRI_TUE, 60);
        assertEquals(2_500L, player.nPoint.calSucManhTiemNang(1_000L));
        // Bật thêm TRI_TUE_X2 (+200%) -> 1000 + 1000 + 2000 + 500 = 4500
        player.charms.addMinutes(CharmType.TRI_TUE_X2, 60);
        assertEquals(4_500L, player.nPoint.calSucManhTiemNang(1_000L));

        // Kiểm tra TNSM đệ tử: DE_TU (+100%) + DE_TU_X2 (+200%) + CLAN_DE_TU (+50%)
        Pet pet = new Pet(player);
        pet.nPoint.power = 1_000L;
        pet.nPoint.limitPower = 1;
        assertEquals(1_500L, pet.nPoint.calSucManhTiemNang(1_000L)); // CLAN_DE_TU (+50%)
        player.charms.addMinutes(CharmType.DE_TU, 60);
        assertEquals(2_500L, pet.nPoint.calSucManhTiemNang(1_000L)); // + DE_TU (+100%)
        player.charms.addMinutes(CharmType.DE_TU_X2, 60);
        assertEquals(4_500L, pet.nPoint.calSucManhTiemNang(1_000L)); // + DE_TU_X2 (+200%)

        // Rời bang -> mất toàn bộ bùa bang hội
        player.clan = null;
        player.nPoint.calPoint();
        assertEquals(10_000L, player.nPoint.hpMax);
        assertEquals(5_000L, player.nPoint.mpMax);
        assertEquals(1_000L, player.nPoint.dame);
        assertEquals(10, player.nPoint.crit);
    }
}
