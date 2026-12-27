package nro;

import static org.junit.jupiter.api.Assertions.*;

import nro.domain.player.Inventory;
import nro.domain.player.StatCalculator;
import org.junit.jupiter.api.Test;

class StatCalculatorTest {

    @Test
    void addGoldCappedPreventsOverflowAndNegativeUnderflow() {
        long limit = Inventory.LIMIT_GOLD;

        // Normal add
        assertEquals(1_500_000L, StatCalculator.addGoldCapped(1_000_000L, 500_000L, limit));

        // Capped at LIMIT_GOLD without overflowing to negative
        assertEquals(limit, StatCalculator.addGoldCapped(limit - 100L, Long.MAX_VALUE / 2, limit));

        // Subtraction floors at 0
        assertEquals(0L, StatCalculator.addGoldCapped(500L, -1000L, limit));
    }

    @Test
    void applyPercentBonusComputesInLongPrecision() {
        long baseHp = 5_000_000_000L;
        assertEquals(6_000_000_000L, StatCalculator.applyPercentBonus(baseHp, 20));
        assertEquals(baseHp, StatCalculator.applyPercentBonus(baseHp, 0));
        assertEquals(0L, StatCalculator.applyPercentBonus(1000L, -200));
    }
}
