package nro.domain.world.npc;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import nro.app.MenuController;
import nro.consts.ConstNpc;
import nro.domain.player.Player;
import nro.domain.world.map.Map;
import nro.domain.world.map.Zone;
import org.junit.jupiter.api.Test;

class NpcMenuTest {

    private static Player createTestPlayer() {
        Player player = new Player();
        player.id = 1001L;
        player.isPet = false;
        player.isBoss = false;
        player.isNewPet = false;
        player.isBot = false;
        return player;
    }

    private static Npc createTestWorldNpc(int tempId, AtomicInteger legacyConfirmCalls, AtomicInteger lastLegacySelect) {
        return new Npc(0, 1, 100, 100, tempId, 0) {
            @Override
            public boolean canOpenNpc(Player player) {
                return true;
            }

            @Override
            public void confirmMenu(Player player, int select) {
                legacyConfirmCalls.incrementAndGet();
                lastLegacySelect.set(select);
            }
        };
    }

    @Test
    void dynamicAddIfAndAddShopIfNeverShiftSelectIndices() throws Exception {
        Player player = createTestPlayer();
        List<String> triggered = new ArrayList<>();

        // Kịch bản 1: có Bùa 1h, KHÔNG có BT2, có BT3, kèm addShopIf(false, ...) ở giữa
        NpcMenu.conMeo(-1, "Ngươi tìm ta có việc gì?")
                .addIf(true, "Thưởng Bùa 1h", () -> triggered.add("DAILY_CHARM"))
                .add("Sách Tuyệt Kỹ", () -> triggered.add("SKILL_BOOK"))
                .addShopIf(false, "Shop ẩn", "HIDDEN_SHOP", true)
                .add("Nâng cấp Vật phẩm", () -> triggered.add("UPGRADE"))
                .addIf(false, "Bông tai C2", () -> triggered.add("BT2"))
                .add("Nhập đá", () -> triggered.add("NHAP_DA"))
                .addIf(true, "Bông tai C3", () -> triggered.add("BT3"))
                .send(player);

        ActiveMenu active = player.idMark.getActiveMenu();
        assertNotNull(active);
        assertEquals(5, active.size(), "addIf(false) và addShopIf(false) không được chèn nút");

        // Bấm select 4 (cuối danh sách) -> phải chạy đúng BT3, không lệch index
        MenuController.gI().doSelectMenu(player, ConstNpc.CON_MEO, 4);
        assertEquals(List.of("BT3"), triggered);

        // Kịch bản 2: KHÔNG có Bùa 1h, có BT2, KHÔNG có BT3 -> select 2 phải là BT2
        triggered.clear();
        NpcMenu.conMeo(-1, "Ngươi tìm ta có việc gì?")
                .addIf(false, "Thưởng Bùa 1h", () -> triggered.add("DAILY_CHARM"))
                .add("Sách Tuyệt Kỹ", () -> triggered.add("SKILL_BOOK"))
                .add("Nâng cấp Vật phẩm", () -> triggered.add("UPGRADE"))
                .addIf(true, "Bông tai C2", () -> triggered.add("BT2"))
                .addIf(false, "Bông tai C3", () -> triggered.add("BT3"))
                .send(player);

        assertEquals(3, player.idMark.getActiveMenu().size());
        MenuController.gI().doSelectMenu(player, ConstNpc.CON_MEO, 2);
        assertEquals(List.of("BT2"), triggered);
    }

    @Test
    void oneShotConsumePreventsDoubleClickAndPacketSpam() throws Exception {
        Player player = createTestPlayer();
        AtomicInteger counter = new AtomicInteger(0);

        NpcMenu.conMeo(-1, "Xác nhận")
                .add("Đồng ý", p -> counter.incrementAndGet())
                .addClose("Hủy")
                .send(player);

        MenuController.gI().doSelectMenu(player, ConstNpc.CON_MEO, 0);
        assertEquals(1, counter.get());
        assertNull(player.idMark.getActiveMenu(), "ActiveMenu phải bị xóa ngay sau lần click đầu tiên");

        // Gửi lặp lần 2 cùng (npcId, select) -> không chạy lại action
        MenuController.gI().doSelectMenu(player, ConstNpc.CON_MEO, 0);
        assertEquals(1, counter.get(), "Spam packet không được thực thi action lần 2");
    }

    @Test
    void submenuChainingReplacesActiveMenuCleanly() throws Exception {
        Player player = createTestPlayer();
        List<String> log = new ArrayList<>();

        NpcMenu.conMeo(-1, "Menu Cha")
                .add("Mở Menu Con", p -> {
                    log.add("PARENT");
                    NpcMenu.conMeo(-1, "Menu Con")
                            .add("Hành động Con", child -> log.add("CHILD"))
                            .addClose("Đóng")
                            .send(p);
                })
                .send(player);

        MenuController.gI().doSelectMenu(player, ConstNpc.CON_MEO, 0);
        assertEquals(List.of("PARENT"), log);
        assertNotNull(player.idMark.getActiveMenu(), "Menu con mở trong action phải thay thế ActiveMenu");
        assertEquals(2, player.idMark.getActiveMenu().size());

        MenuController.gI().doSelectMenu(player, ConstNpc.CON_MEO, 0);
        assertEquals(List.of("PARENT", "CHILD"), log);
        assertNull(player.idMark.getActiveMenu());
    }

    @Test
    void antiSpoofRejectsInvalidSelectAndMismatchedNpcId() throws Exception {
        Player player = createTestPlayer();
        AtomicInteger executed = new AtomicInteger(0);

        NpcMenu.conMeo(-1, "Menu An Toàn")
                .add("Action 0", p -> executed.incrementAndGet())
                .send(player);

        assertDoesNotThrow(() -> MenuController.gI().doSelectMenu(player, ConstNpc.CON_MEO, -1));
        assertEquals(0, executed.get());
        assertNull(player.idMark.getActiveMenu());

        NpcMenu.conMeo(-1, "Menu An Toàn")
                .add("Action 0", p -> executed.incrementAndGet())
                .send(player);

        assertDoesNotThrow(() -> MenuController.gI().doSelectMenu(player, ConstNpc.CON_MEO, 99));
        assertEquals(0, executed.get());
        assertNull(player.idMark.getActiveMenu());

        NpcMenu.conMeo(-1, "Menu An Toàn")
                .add("Action 0", p -> executed.incrementAndGet())
                .send(player);

        // Sai npcId -> xóa ActiveMenu cũ và không thực thi action
        assertDoesNotThrow(() -> MenuController.gI().doSelectMenu(player, ConstNpc.BA_HAT_MIT, 0));
        assertEquals(0, executed.get());
        assertNull(player.idMark.getActiveMenu());
    }

    @Test
    void legacyMenuRemainsBackwardCompatibleAndClearsStaleActiveMenu() throws Exception {
        Player player = createTestPlayer();
        AtomicInteger fluentCalls = new AtomicInteger(0);
        AtomicInteger legacyCalls = new AtomicInteger(0);
        AtomicInteger lastLegacySelect = new AtomicInteger(-1);

        Npc legacyNpc = createTestWorldNpc(ConstNpc.BA_HAT_MIT, legacyCalls, lastLegacySelect);
        Map testMap = new Map(0, "TestMap", (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                new int[0][0], new int[0], 1, 15, List.of());
        testMap.npcs.add(legacyNpc);
        Zone testZone = new Zone(testMap, 0, 15);
        player.zone = testZone;
        player.location.x = 100;
        player.location.y = 100;

        // Mở 1 NpcMenu mới trước
        NpcMenu.of(legacyNpc, "Fluent Menu")
                .add("Fluent Action", p -> fluentCalls.incrementAndGet())
                .send(player);
        assertNotNull(player.idMark.getActiveMenu());

        // Sau đó mở menu legacy -> phải tự clearActiveMenu() để không bị chặn
        legacyNpc.createOtherMenu(player, ConstNpc.BASE_MENU, "Legacy Menu", "OK");
        assertNull(player.idMark.getActiveMenu(), "createOtherMenu phải xóa ActiveMenu cũ");
        assertEquals(ConstNpc.BASE_MENU, player.idMark.getIndexMenu());

        MenuController.gI().doSelectMenu(player, ConstNpc.BA_HAT_MIT, 0);
        assertEquals(0, fluentCalls.get());
        assertEquals(1, legacyCalls.get(), "Khi activeMenu == null phải fallback sang confirmMenu cũ");
        assertEquals(0, lastLegacySelect.get());
    }

    @Test
    void disposeClearsActiveMenuAndEmptyMenuAddsSafeCloseButton() {
        Player player = createTestPlayer();

        // Menu rỗng tự thêm nút Đóng để tránh treo client
        NpcMenu.conMeo(-1, "Empty").send(player);
        assertNotNull(player.idMark.getActiveMenu());
        assertEquals(1, player.idMark.getActiveMenu().size());

        // dispose() phải xóa sạch activeMenu
        player.idMark.dispose();
        assertNull(player.idMark.getActiveMenu());
    }
}
