package nro;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import nro.db.repository.common.GiftCodeRepository;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.trade.Trade;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AntiDupAndGoldSafetyTest {

    @Test
    void inventoryGoldHelpersGuardOverflowAndNegativeAmounts() {
        Inventory inv = new Inventory();
        long limit = inv.getLimitGold();
        assertEquals(Inventory.DEFAULT_LIMIT_GOLD, limit);

        inv.gold = 0;
        assertFalse(inv.canAddGold(-1));
        assertFalse(inv.canAddGold(Long.MIN_VALUE));
        assertTrue(inv.canAddGold(0));
        assertTrue(inv.canAddGold(limit));
        assertFalse(inv.canAddGold(limit + 1));
        assertFalse(inv.canAddGold(Long.MAX_VALUE));

        inv.gold = limit - 500;
        assertTrue(inv.canAddGold(500));
        assertFalse(inv.canAddGold(501));
        assertFalse(inv.canAddGold(Long.MAX_VALUE));

        // Clamped addition near ceiling and with Long.MAX_VALUE
        assertEquals(limit, inv.addGoldClamped(1_000));
        assertEquals(limit, inv.gold);
        assertEquals(limit, inv.addGoldClamped(Long.MAX_VALUE));
        assertEquals(limit, inv.gold);

        // Negative amount must not reduce or corrupt gold; negative starting gold is normalized to 0
        assertEquals(limit, inv.addGoldClamped(-500));
        inv.gold = -100;
        assertEquals(0L, inv.addGoldClamped(0));
        assertEquals(0L, inv.gold);
        inv.gold = -100;
        assertEquals(250L, inv.addGoldClamped(250));
    }

    @Test
    void tradeBlocksSamePlayerDoubleAcceptSpamAndCompletesOnlyOnce() {
        Player p1 = newPlayer(101, "Alice", 50_000L);
        Player p2 = newPlayer(202, "Bob", 10_000L);

        Trade trade = new Trade(p1, p2);
        try {
            trade.setGoldTrade(p1, 5_000);
            trade.setGoldTrade(p2, 2_000);

            // Spamming acceptTrade by player 1 multiple times must NOT start the trade
            trade.acceptTrade(p1);
            trade.acceptTrade(p1);
            trade.acceptTrade(p1);
            assertTrue(trade.hasPlayer1Accepted());
            assertFalse(trade.hasPlayer2Accepted());
            assertEquals(1, trade.accept);
            assertFalse(trade.isCompleted());
            assertEquals(50_000L, p1.inventory.gold);
            assertEquals(10_000L, p2.inventory.gold);

            // Player 2 accepts -> executes transfer exactly once
            trade.acceptTrade(p2);
            assertTrue(trade.isCompleted());
            assertEquals(2, trade.accept);
            assertEquals(47_000L, p1.inventory.gold);
            assertEquals(13_000L, p2.inventory.gold);

            // Extra accepts after completion are strict no-ops
            trade.acceptTrade(p1);
            trade.acceptTrade(p2);
            assertEquals(47_000L, p1.inventory.gold);
            assertEquals(13_000L, p2.inventory.gold);
        } finally {
            trade.dispose();
        }
    }

    @Test
    void tradeBlocksTransferWhenReceiverExceedsGoldCeiling() {
        Player p1 = newPlayer(301, "RichPlayer", Inventory.LIMIT_GOLD - 1_000L);
        Player p2 = newPlayer(302, "Sender", 50_000L);

        Trade trade = new Trade(p1, p2);
        try {
            trade.setGoldTrade(p2, 5_000); // Exceeds p1's remaining room of 1_000
            trade.acceptTrade(p1);
            trade.acceptTrade(p2);

            assertTrue(trade.isCompleted());
            assertEquals(Inventory.LIMIT_GOLD - 1_000L, p1.inventory.gold);
            assertEquals(50_000L, p2.inventory.gold);
        } finally {
            trade.dispose();
        }
    }

    @Test
    void tradeConcurrentAcceptFromBothPlayersExecutesAtomicallyWithoutDup() throws Exception {
        Player p1 = newPlayer(401, "P1", 100_000L);
        Player p2 = newPlayer(402, "P2", 100_000L);

        Trade trade = new Trade(p1, p2);
        trade.setGoldTrade(p1, 10_000);
        trade.setGoldTrade(p2, 25_000);

        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch ready = new CountDownLatch(4);
        CountDownLatch go = new CountDownLatch(1);
        try {
            for (int i = 0; i < 2; i++) {
                pool.submit(() -> {
                    ready.countDown();
                    try {
                        go.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    trade.acceptTrade(p1);
                });
                pool.submit(() -> {
                    ready.countDown();
                    try {
                        go.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    trade.acceptTrade(p2);
                });
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            go.countDown();
            pool.shutdown();
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));

            assertTrue(trade.isCompleted());
            assertEquals(115_000L, p1.inventory.gold);
            assertEquals(85_000L, p2.inventory.gold);
        } finally {
            pool.shutdownNow();
            trade.dispose();
        }
    }

    @Test
    void giftCodeRepositoryUsesAtomicDecrementSql() {
        assertEquals(
                "UPDATE giftcode SET count_left = count_left - 1 WHERE id = ? AND count_left > 0",
                GiftCodeRepository.DECREMENT_GIFTCODE_COUNT_ATOMIC
        );
    }

    private static Player newPlayer(long id, String name, long gold) {
        Player p = new Player();
        p.id = id;
        p.name = name;
        p.inventory.gold = gold;
        return p;
    }
}
