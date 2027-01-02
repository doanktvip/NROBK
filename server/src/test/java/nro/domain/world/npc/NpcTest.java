package nro.domain.world.npc;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import nro.app.Manager;
import nro.app.MenuController;
import nro.consts.ConstNpc;
import nro.db.repository.common.EventRepository.EventTemplate;
import nro.domain.event.EventManager;
import nro.domain.player.Player;
import nro.domain.player.system.Template.NpcTemplate;
import nro.domain.task.TaskMain;
import nro.domain.world.map.Map;
import nro.domain.world.map.Zone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NpcTest {

    private List<NpcTemplate> savedTemplates;
    private List<Npc> savedNpcs;
    private List<EventTemplate> savedEvents;

    private static final class StubNpc extends Npc {
        StubNpc(int mapId, int cx, int cy, int tempId) {
            super(mapId, 1, cx, cy, tempId, 0);
        }

        @Override
        public void confirmMenu(Player player, int select) {
        }
    }

    @BeforeEach
    void snapshotState() {
        savedTemplates = new ArrayList<>(Manager.NPC_TEMPLATES);
        savedNpcs = new ArrayList<>(Manager.NPCS);
        savedEvents = new ArrayList<>(EventManager.getEventTemplates());
        Manager.NPC_TEMPLATES.clear();
    }

    @AfterEach
    void restoreState() {
        Manager.NPC_TEMPLATES.clear();
        Manager.NPC_TEMPLATES.addAll(savedTemplates);
        Manager.NPCS.clear();
        Manager.NPCS.addAll(savedNpcs);
        EventManager.syncFromDb(savedEvents);
    }

    private static Zone createTestZone(int mapId) {
        Map map = new Map(mapId, "TestMap-" + mapId, (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                new int[0][0], new int[0], 0, 10, new ArrayList<>());
        return new Zone(map, 0, 10);
    }

    @Test
    void isActiveForEventRespectsUnusedScopeAndMapNpcEventCode() {
        EventManager.syncFromDb(List.of(
                new EventTemplate(1, "halloween", "Halloween", true),
                new EventTemplate(2, "trung_thu", "Trung Thu", false)
        ));

        // 1. spawnScope = "unused" -> luôn false kể cả khi eventCode rỗng
        NpcTemplate unusedTpl = new NpcTemplate();
        unusedTpl.id = 90;
        unusedTpl.spawnScope = "unused";
        Manager.NPC_TEMPLATES.add(unusedTpl);

        StubNpc unusedNpc = new StubNpc(0, 100, 100, 90);
        assertFalse(unusedNpc.isActiveForEvent(), "spawnScope='unused' phải luôn ẩn");

        // 2. NPC không gắn map_npcs.event_code -> luôn hiển thị quanh năm
        NpcTemplate normalTpl = new NpcTemplate();
        normalTpl.id = 92;
        normalTpl.spawnScope = "event";
        Manager.NPC_TEMPLATES.add(normalTpl);

        StubNpc placementNpc = new StubNpc(0, 100, 100, 92);
        assertTrue(placementNpc.isActiveForEvent(), "map_npcs.event_code rỗng -> hiển thị quanh năm");

        // 3. map_npcs.event_code đang bật -> true; đang tắt -> false
        placementNpc.eventCode = "halloween";
        assertTrue(placementNpc.isActiveForEvent(), "map_npcs.eventCode='halloween' đang bật phải hiện");

        placementNpc.eventCode = "trung_thu";
        assertFalse(placementNpc.isActiveForEvent(), "map_npcs.eventCode='trung_thu' đang tắt phải ẩn");
    }

    @Test
    void canOpenNpcGuardsNullBlocksUnusedAndSetsNpcChoseOnAllValidBranches() {
        StubNpc normalNpc = new StubNpc(5, 200, 200, 10);
        assertFalse(normalNpc.canOpenNpc(null), "player == null phải trả false an toàn");

        Player noZonePlayer = new Player();
        assertFalse(normalNpc.canOpenNpc(noZonePlayer), "player.zone == null phải trả false an toàn");

        // Chặn NPC unused
        NpcTemplate unusedTpl = new NpcTemplate();
        unusedTpl.id = 93;
        unusedTpl.spawnScope = "unused";
        Manager.NPC_TEMPLATES.add(unusedTpl);
        StubNpc unusedNpc = new StubNpc(5, 200, 200, 93);

        Player player = new Player();
        player.zone = createTestZone(5);
        player.location.x = 200;
        player.location.y = 200;
        assertFalse(unusedNpc.canOpenNpc(player), "NPC spawnScope='unused' phải bị chặn mở");
        assertNull(player.idMark.getNpcChose());

        // Nhánh 1: NPC thường cùng map
        assertTrue(normalNpc.canOpenNpc(player));
        assertSame(normalNpc, player.idMark.getNpcChose());

        // Nhánh 2: LY_TIEU_NUONG (mở ở mọi map)
        StubNpc lyTieuNuong = new StubNpc(99, 0, 0, ConstNpc.LY_TIEU_NUONG);
        assertTrue(lyTieuNuong.canOpenNpc(player));
        assertSame(lyTieuNuong, player.idMark.getNpcChose());

        // Nhánh 3: DAU_THAN ở map 21
        player.zone = createTestZone(21);
        StubNpc dauThan = new StubNpc(21, 348, 336, ConstNpc.DAU_THAN);
        assertTrue(dauThan.canOpenNpc(player));
        assertSame(dauThan, player.idMark.getNpcChose());
    }

    @Test
    void npcChatDoesNotThrowWhenMapIsNull() {
        StubNpc globalNpc = new StubNpc(-1, 0, 0, ConstNpc.CON_MEO);
        globalNpc.map = null;
        assertDoesNotThrow(() -> globalNpc.npcChat("Hello"));
        assertDoesNotThrow(() -> globalNpc.npcChat((Player) null, "Hello"));
        assertDoesNotThrow(() -> globalNpc.npcChat((Zone) null, "Hello"));
    }

    @Test
    void npcServiceGetAvatarAndManagerGetTemplateByIdHandleNonContiguousIds() {
        NpcTemplate tpl50 = new NpcTemplate();
        tpl50.id = 50;
        tpl50.avatar = 4321;
        Manager.NPC_TEMPLATES.add(tpl50); // index 0, id = 50 (nhảy cóc)

        assertSame(tpl50, NpcManager.getTemplateById(50), "Phải tra đúng theo tpl.id kể cả khi ID nhảy cóc");
        assertNull(NpcManager.getTemplateById(0));

        // Không cần nằm trong Manager.NPCS vẫn lấy đúng avatar từ NPC_TEMPLATES
        assertEquals(4321, NpcService.gI().getAvatar(50));
        // Không tồn tại trong cả NPC_TEMPLATES lẫn NPCS -> fallback 1139
        assertEquals(1139, NpcService.gI().getAvatar(9999));
    }

    @Test
    void menuControllerHandlesNullPlayerAndNullZoneSafely() {
        Player noZonePlayer = new Player();
        assertDoesNotThrow(() -> MenuController.gI().openMenuNPC(null, ConstNpc.ONG_GOHAN, null));
        assertDoesNotThrow(() -> MenuController.gI().openMenuNPC(null, ConstNpc.ONG_GOHAN, noZonePlayer));
        assertDoesNotThrow(() -> MenuController.gI().openMenuNPC(null, ConstNpc.CALICK, noZonePlayer));
        assertDoesNotThrow(() -> MenuController.gI().doSelectMenu(null, ConstNpc.ONG_GOHAN, 0));
        assertDoesNotThrow(() -> MenuController.gI().doSelectMenu(noZonePlayer, ConstNpc.ONG_GOHAN, 0));
        assertDoesNotThrow(() -> MenuController.gI().doSelectMenu(noZonePlayer, ConstNpc.CALICK, 0));
    }

    @Test
    void planetShopNpcsAppearStartingAtMain05RescueStep2() {
        List<TaskMain> savedTasks = new ArrayList<>(Manager.TASKS);
        try {
            Manager.TASKS.clear();
            TaskMain rescueTask = new TaskMain();
            rescueTask.id = 5;
            rescueTask.code = "MAIN_05_RESCUE";
            Manager.TASKS.add(rescueTask);

            Zone villageZone = createTestZone(0);
            StubNpc bulma = new StubNpc(0, 228, 432, ConstNpc.BUNMA);
            StubNpc dende = new StubNpc(0, 300, 432, ConstNpc.DENDE);
            StubNpc appule = new StubNpc(0, 396, 408, ConstNpc.APPULE);
            villageZone.map.npcs.add(bulma);
            villageZone.map.npcs.add(dende);
            villageZone.map.npcs.add(appule);

            Player player = new Player();
            player.zone = villageZone;
            player.playerTask.taskMain = new TaskMain();

            // NV #4 -> ẩn
            player.playerTask.taskMain.id = 4;
            player.playerTask.taskMain.index = 0;
            assertTrue(NpcManager.getNpcsByMapPlayer(player).isEmpty());

            // NV #5 Bước 1 (chưa xong đánh quái bay) -> vẫn ẩn
            player.playerTask.taskMain.id = 5;
            player.playerTask.taskMain.index = 1;
            assertTrue(NpcManager.getNpcsByMapPlayer(player).isEmpty());

            // NV #5 Bước 2 (Nói chuyện với {shop_npc}) -> hiện cả 3
            player.playerTask.taskMain.id = 5;
            player.playerTask.taskMain.index = 2;
            assertEquals(3, NpcManager.getNpcsByMapPlayer(player).size());

            // NV #6 trở đi -> luôn hiện
            player.playerTask.taskMain.id = 6;
            player.playerTask.taskMain.index = 0;
            assertEquals(3, NpcManager.getNpcsByMapPlayer(player).size());
        } finally {
            Manager.TASKS.clear();
            Manager.TASKS.addAll(savedTasks);
        }
    }
}
