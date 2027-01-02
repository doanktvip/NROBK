package nro.domain.world.npc;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import nro.consts.ConstMap;
import nro.consts.ConstNpc;
import nro.domain.player.Player;
import nro.domain.world.map.Map;
import nro.domain.world.map.Zone;
import nro.domain.world.npc.scripts.TrungLinhThu;
import org.junit.jupiter.api.Test;

class LinhThuEggTest {

    @Test
    void countdownAndReadyStateWorkAccurately() {
        Player player = new Player();
        long now = System.currentTimeMillis();

        LinhThuEgg egg = new LinhThuEgg(player, now, LinhThuEgg.DEFAULT_TIME_DONE);
        int sec = egg.getSecondDone();
        assertTrue(sec >= 86_398 && sec <= 86_400, "24h egg must have ~86400s remaining, got " + sec);
        assertFalse(egg.isReadyToOpen());

        // Subtract 1 hour (Ngọc Hồn)
        egg.subTimeDone(LinhThuEgg.NGOC_HON_REDUCE_MS);
        int afterNgocHon = egg.getSecondDone();
        assertTrue(afterNgocHon >= 82_798 && afterNgocHon <= 82_800,
                "After -1h must have ~82800s remaining, got " + afterNgocHon);

        // Finish now -> ready immediately
        egg.finishNow();
        assertEquals(0, egg.getSecondDone());
        assertTrue(egg.isReadyToOpen());
    }

    @Test
    void fastHatchRubyCostScalesWithRemainingTimeAndReturnsZeroWhenReady() {
        Player player = new Player();
        long now = System.currentTimeMillis();

        // Full 24h -> 5,000 ruby
        LinhThuEgg fullEgg = new LinhThuEgg(player, now, LinhThuEgg.DEFAULT_TIME_DONE);
        int fullCost = fullEgg.getRemainingFastHatchRubyCost();
        assertTrue(fullCost >= 4_999 && fullCost <= LinhThuEgg.FAST_HATCH_FULL_RUBY_COST,
                "Full 24h cost should be ~5000, got " + fullCost);

        // Half time (12h) -> ~2,500 ruby
        LinhThuEgg halfEgg = new LinhThuEgg(player, now, LinhThuEgg.DEFAULT_TIME_DONE / 2L);
        int halfCost = halfEgg.getRemainingFastHatchRubyCost();
        assertTrue(halfCost >= 2_499 && halfCost <= 2_501,
                "Half 24h cost should be ~2500, got " + halfCost);

        // Ready -> 0 ruby
        LinhThuEgg readyEgg = new LinhThuEgg(player, now - 10_000L, 5_000L);
        assertEquals(0, readyEgg.getRemainingFastHatchRubyCost());
    }

    @Test
    void trungLinhThuOpenBaseMenuAndNpcManagerFilterWorkSafelyPerPlayer() {
        Map sieuThi = new Map(
                LinhThuEgg.MAP_ID, "Siêu Thị", (byte) 0, (byte) 1, (byte) 1, (byte) 1,
                ConstMap.MAP_NORMAL, new int[][]{{0, 0}, {0, 0}}, new int[]{}, 1, 15, new ArrayList<>()
        );
        TrungLinhThu npc = new TrungLinhThu(LinhThuEgg.MAP_ID, 1, 200, 200, ConstNpc.TRUNG_LINH_THU, 0);
        sieuThi.npcs.add(npc);
        Zone zone = sieuThi.zones.get(0);

        Player withoutEgg = new Player();
        withoutEgg.zone = zone;
        withoutEgg.location.x = 200;
        withoutEgg.location.y = 200;
        withoutEgg.linhThuEgg = null;

        // Player without egg must NOT see NPC #118 in Siêu Thị
        List<Npc> npcsForWithout = NpcManager.getNpcsByMapPlayer(withoutEgg);
        assertTrue(npcsForWithout.isEmpty(), "Player without LinhThuEgg must not receive NPC #118");

        // openBaseMenu when linhThuEgg == null must not throw
        assertDoesNotThrow(() -> npc.openBaseMenu(withoutEgg));

        // Player with egg MUST see NPC #118
        Player withEgg = new Player();
        withEgg.zone = zone;
        LinhThuEgg.createLinhThuEgg(withEgg);
        assertNotNull(withEgg.linhThuEgg);
        List<Npc> npcsForWith = NpcManager.getNpcsByMapPlayer(withEgg);
        assertEquals(1, npcsForWith.size(), "Player with LinhThuEgg must see NPC #118");

        // destroyEgg clears reference cleanly
        withEgg.linhThuEgg.destroyEgg();
        assertNull(withEgg.linhThuEgg);
    }
}
