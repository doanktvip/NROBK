package nro.domain.task;

import nro.data.DataRegistry;
import nro.data.DataSnapshot;
import nro.data.model.TaskMainTemplate;
import nro.data.model.TaskReward;
import nro.data.model.TaskSubTemplate;
import nro.domain.player.BodyEquipment;
import nro.domain.player.Player;
import nro.domain.player.PlayerCurrency;
import nro.domain.player.PlayerLocation;
import nro.domain.player.PlayerStats;
import nro.protocol.MapPresenter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskEngineTest {

    @Test
    void runsFullTask0LifecycleAppliesRewardsAndAdvancesToTask1() {
        TaskMainTemplate task0 = new TaskMainTemplate(0, "MAIN_00_FIRST", "Nhiệm vụ đầu tiên", "Detail 0", true, List.of());
        TaskMainTemplate task1 = new TaskMainTemplate(1, "MAIN_01_TRAIN", "Nhiệm vụ tập luyện", "Detail 1", true, List.of());

        List<TaskSubTemplate> subs = List.of(
                new TaskSubTemplate(1, 0, 0, "Di chuyển", "#Chào mừng", "MOVE_POINT", 1, null),
                new TaskSubTemplate(2, 0, 1, "Về nhà", "Tốt lắm", "ENTER_MAP", 1, "{\"npc_id\":{\"0\":0,\"1\":2,\"2\":1},\"map_id\":{\"0\":21,\"1\":22,\"2\":23}}"),
                new TaskSubTemplate(3, 0, 2, "Nói chuyện", "Chạm vào {elder}", "TALK_NPC", 1, "{\"npc_id\":{\"0\":0,\"1\":2,\"2\":1},\"map_id\":{\"0\":21,\"1\":22,\"2\":23}}"),
                new TaskSubTemplate(4, 0, 3, "Mở rương", "Mở rương", "OPEN_BOX", 1, "{\"npc_id\":3,\"map_id\":{\"0\":21,\"1\":22,\"2\":23}}"),
                new TaskSubTemplate(5, 0, 4, "Thu hoạch đậu", "Thu hoạch đậu", "HARVEST_BEAN", 1, "{\"npc_id\":4,\"map_id\":{\"0\":21,\"1\":22,\"2\":23}}"),
                new TaskSubTemplate(6, 0, 5, "Báo cáo", "Báo cáo {elder}", "TALK_NPC", 1, "{\"npc_id\":{\"0\":0,\"1\":2,\"2\":1},\"map_id\":{\"0\":21,\"1\":22,\"2\":23}}"),
                new TaskSubTemplate(7, 1, 0, "Đánh mộc nhân", "Đánh 5 mộc nhân", "KILL_MOB", 5, null)
        );
        List<TaskReward> rewards = List.of(
                new TaskReward(1, 0, "POWER", 500),
                new TaskReward(2, 0, "POTENTIAL", 500),
                new TaskReward(3, 0, "GOLD", 50_000),
                new TaskReward(4, 0, "GEM", 10),
                new TaskReward(5, 0, "RUBY", 1)
        );

        DataSnapshot snap = DataSnapshot.assemble(
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(task0, task1), subs, rewards
        );
        DataRegistry registry = new DataRegistry(snap);
        MapPresenter mapPresenter = new MapPresenter(registry);
        AtomicInteger saveCount = new AtomicInteger(0);
        TaskEngine engine = new TaskEngine(registry, mapPresenter, p -> saveCount.incrementAndGet());

        Player player = new Player(
                1001, 1, "goku01", 64, 0, -1, 0, 0,
                new PlayerLocation(39, 100, 384),
                PlayerStats.defaultForGender(0),
                PlayerCurrency.defaultNew(),
                new BodyEquipment()
        );
        long initialPower = player.stats().power();
        long initialTiemNang = player.stats().tiemNang();
        long initialGold = player.currency().gold();
        int initialGem = player.currency().gem();
        int initialRuby = player.currency().ruby();

        // Step 0: MOVE_POINT at map 39
        assertFalse(engine.onMove(null, player, 250, 384));
        assertEquals(0, player.subTask());
        assertTrue(engine.onMove(null, player, 320, 384));
        assertEquals(1, player.subTask());

        // Step 1: ENTER_MAP 21
        assertFalse(engine.onEnterMap(null, player, 0));
        player.location().relocate(21, 0, 100, 336);
        assertTrue(engine.onEnterMap(null, player, 21));
        assertEquals(2, player.subTask());

        // Step 2: TALK_NPC 0 (Ông Gôhan)
        assertFalse(engine.onTalkNpc(null, player, 2));
        assertTrue(engine.onTalkNpc(null, player, 0));
        assertEquals(3, player.subTask());

        // Step 3: OPEN_BOX
        assertTrue(engine.onOpenBox(null, player));
        assertEquals(4, player.subTask());

        // Step 4: HARVEST_BEAN
        assertTrue(engine.onHarvestBean(null, player));
        assertEquals(5, player.subTask());

        // Step 5: TALK_NPC 0 -> completes Task #0, applies rewards, advances to Task #1
        assertTrue(engine.onTalkNpc(null, player, 0));
        assertEquals(1, player.taskId());
        assertEquals(0, player.subTask());
        assertEquals(6, saveCount.get());

        assertEquals(initialPower + 500, player.stats().power());
        assertEquals(initialTiemNang + 500, player.stats().tiemNang());
        assertEquals(initialGold + 50_000, player.currency().gold());
        assertEquals(initialGem + 10, player.currency().gem());
        assertEquals(initialRuby + 1, player.currency().ruby());
    }
}
