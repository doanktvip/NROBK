package nro.domain.world.npc;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import nro.app.Manager;
import nro.consts.ConstNpc;
import nro.consts.ConstPlayer;
import nro.db.repository.common.TaskRepository;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.task.DailyTaskRewardService;
import nro.domain.world.map.Map;
import nro.domain.world.map.Zone;
import nro.domain.world.npc.scripts.QuaTrung;
import org.junit.jupiter.api.Test;

class MabuEggTest {

    private static Zone createTestZone(int mapId) {
        Map map = new Map(mapId, "Home-" + mapId, (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                new int[0][0], new int[0], 0, 10, new ArrayList<>());
        return new Zone(map, 0, 10);
    }

    private static Player createHomePlayer(byte gender) {
        Player player = new Player();
        player.gender = gender;
        player.zone = createTestZone(21 + gender);
        player.location.x = 200;
        player.location.y = 200;
        return player;
    }

    @Test
    void subTimeDoneDoesNotOverflowIntFor25DaysAndClampsAtZero() {
        Player player = createHomePlayer(ConstPlayer.TRAI_DAT);
        long thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L;
        MabuEgg egg = new MabuEgg(player, System.currentTimeMillis(), thirtyDaysMs);

        // 25 ngày trong int sẽ tràn số (25 * 86_400_000 = 2_160_000_000 > Integer.MAX_VALUE)
        egg.subTimeDone(25, 0, 0, 0);
        long fiveDaysMs = 5L * 24L * 60L * 60L * 1000L;
        assertEquals(fiveDaysMs, egg.timeDone, "Trừ 25 ngày phải dùng long và còn đúng 5 ngày");

        // Trừ vượt quá phần còn lại -> clamp về 0
        egg.subTimeDone(10, 0, 0, 0);
        assertEquals(0L, egg.timeDone, "timeDone phải được clamp >= 0");
    }

    @Test
    void getSecondDoneReturnsZeroWhenExpiredAndDoesNotOverflowForLargeTimeDone() {
        Player player = createHomePlayer(ConstPlayer.TRAI_DAT);
        long now = System.currentTimeMillis();

        MabuEgg expiredEgg = new MabuEgg(player, now - 10_000L, 5_000L);
        assertEquals(0, expiredEgg.getSecondDone());
        assertTrue(expiredEgg.isReadyToOpen());

        MabuEgg zeroTimeEgg = new MabuEgg(player, now, 0L);
        assertEquals(0, zeroTimeEgg.getSecondDone());
        assertTrue(zeroTimeEgg.isReadyToOpen());

        // Giá trị timeDone rất lớn (> Integer.MAX_VALUE giây) không được tràn sang số âm
        MabuEgg hugeEgg = new MabuEgg(player, now, 3_000_000_000L * 1000L);
        assertEquals(Integer.MAX_VALUE, hugeEgg.getSecondDone());
        assertFalse(hugeEgg.isReadyToOpen());
    }

    @Test
    void quaTrungOpenBaseMenuDoesNotThrowWhenMabuEggIsNull() {
        Player player = createHomePlayer(ConstPlayer.TRAI_DAT);
        player.mabuEgg = null;
        QuaTrung npc = new QuaTrung(21, 1, 200, 200, ConstNpc.QUA_TRUNG, 0);

        assertDoesNotThrow(() -> npc.openBaseMenu(player));
        assertNull(player.idMark.getActiveMenu(), "Chưa có trứng thì không mở menu quả trứng");
    }

    @Test
    void fastHatchDoesNotChargeRubyWhenEggIsAlreadyReady() {
        Player player = createHomePlayer(ConstPlayer.TRAI_DAT);
        player.inventory.ruby = 20_000;
        MabuEgg egg = new MabuEgg(player, System.currentTimeMillis(), 60_000L);
        player.mabuEgg = egg;

        QuaTrung npc = new QuaTrung(21, 1, 200, 200, ConstNpc.QUA_TRUNG, 0);
        npc.openBaseMenu(player);

        ActiveMenu menu = player.idMark.getActiveMenu();
        assertNotNull(menu, "Phải đăng ký ActiveMenu khi trứng đang ấp");
        Consumer<Player> fastHatchAction = menu.getAction(1);
        assertNotNull(fastHatchAction, "Nút index 1 phải là Ấp nhanh");

        // Giả lập trứng vừa hết giờ trước khi người chơi bấm xác nhận Ấp nhanh
        egg.timeDone = 0L;
        assertTrue(egg.isReadyToOpen());

        fastHatchAction.accept(player);

        assertEquals(20_000, player.inventory.ruby,
                "Không được trừ hồng ngọc khi trứng đã sẵn sàng nở");
    }

    @Test
    void fastHatchRubyCostScalesProRataWithRemainingTime() {
        Player player = createHomePlayer(ConstPlayer.TRAI_DAT);
        long now = System.currentTimeMillis();
        long oneDayMs = 24L * 60L * 60L * 1000L;

        // Mới nhận (10 ngày) -> 10.000 hồng ngọc
        MabuEgg fullEgg = new MabuEgg(player, now, MabuEgg.DEFAULT_TIME_DONE);
        assertEquals(10_000, fullEgg.getRemainingFastHatchRubyCost());

        // Còn 5 ngày -> 5.000 hồng ngọc
        MabuEgg halfEgg = new MabuEgg(player, now, 5L * oneDayMs);
        assertEquals(5_000, halfEgg.getRemainingFastHatchRubyCost());

        // Còn 1 ngày -> 1.000 hồng ngọc
        MabuEgg oneDayEgg = new MabuEgg(player, now, oneDayMs);
        assertEquals(1_000, oneDayEgg.getRemainingFastHatchRubyCost());

        // Còn 1 giây -> tối thiểu 1 hồng ngọc
        MabuEgg oneSecEgg = new MabuEgg(player, now, 1_000L);
        assertEquals(1, oneSecEgg.getRemainingFastHatchRubyCost());

        // Hết giờ -> 0 hồng ngọc
        MabuEgg doneEgg = new MabuEgg(player, now - 1_000L, 0L);
        assertEquals(0, doneEgg.getRemainingFastHatchRubyCost());

        // Bấm ấp nhanh khi còn 1 ngày -> trừ đúng ~1.000 hồng ngọc và hoàn tất ấp
        player.inventory.ruby = 5_000;
        player.mabuEgg = new MabuEgg(player, System.currentTimeMillis(), oneDayMs);
        QuaTrung npc = new QuaTrung(21, 1, 200, 200, ConstNpc.QUA_TRUNG, 0);
        npc.openBaseMenu(player);
        player.idMark.getActiveMenu().getAction(1).accept(player);

        assertEquals(4_000, player.inventory.ruby, "Ấp nhanh khi còn 1 ngày phải trừ đúng 1.000 hồng ngọc");
        assertEquals(0L, player.mabuEgg.timeDone, "Sau khi ấp nhanh timeDone phải về 0");
    }

    @Test
    void openEggRejectsWhenNoPetOrNotReadyWithoutDestroyingEgg() {
        Player player = createHomePlayer(ConstPlayer.TRAI_DAT);

        // Trường hợp 1: chưa có đệ tử (pet == null) dù trứng đã sẵn sàng nở
        MabuEgg readyEgg = new MabuEgg(player, System.currentTimeMillis() - 5_000L, 0L);
        player.mabuEgg = readyEgg;
        player.pet = null;

        readyEgg.openEgg(ConstPlayer.TRAI_DAT);
        assertSame(readyEgg, player.mabuEgg, "Không có đệ tử thì không được hủy trứng");

        // Trường hợp 2: có đệ tử nhưng trứng chưa hết thời gian ấp
        MabuEgg incubatingEgg = new MabuEgg(player, System.currentTimeMillis(), 600_000L);
        player.mabuEgg = incubatingEgg;
        player.pet = new Pet(player);

        incubatingEgg.openEgg(ConstPlayer.NAMEC);
        assertSame(incubatingEgg, player.mabuEgg, "Trứng chưa đủ thời gian thì không được hủy trứng");
    }

    @Test
    void dailyTaskRewardMabuEggTimeReducesEggHatchTimeInMinutes() {
        List<TaskRepository.DailyTaskRewardTemplate> saved = new ArrayList<>(Manager.DAILY_TASK_REWARDS);
        try {
            Manager.DAILY_TASK_REWARDS.clear();
            Manager.DAILY_TASK_REWARDS.add(new TaskRepository.DailyTaskRewardTemplate(
                    999, "SIDE", 3, "MABU_EGG_TIME", null, 60L, 60L, 100.0
            ));

            Player player = createHomePlayer(ConstPlayer.TRAI_DAT);
            long initialTimeDone = 24L * 60L * 60L * 1000L; // 1 ngày
            player.mabuEgg = new MabuEgg(player, System.currentTimeMillis(), initialTimeDone);

            DailyTaskRewardService.gI().applyDailyTaskRewards(player, "SIDE", 3);
            assertEquals(initialTimeDone - (60L * 60L * 1000L), player.mabuEgg.timeDone,
                    "MABU_EGG_TIME=60 phải giảm đúng 60 phút thời gian nở trứng");

            // Không có trứng vẫn an toàn, không ném NPE
            player.mabuEgg = null;
            assertDoesNotThrow(() -> DailyTaskRewardService.gI().applyDailyTaskRewards(player, "SIDE", 3));
        } finally {
            Manager.DAILY_TASK_REWARDS.clear();
            Manager.DAILY_TASK_REWARDS.addAll(saved);
        }
    }
}
