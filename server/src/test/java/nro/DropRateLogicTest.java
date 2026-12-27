package nro;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import nro.db.repository.common.BossRepository.BossDropTemplate;
import nro.db.repository.common.ItemRepository.ItemBoxDropTemplate;
import nro.db.repository.common.MobRepository.MobDropTemplate;
import nro.domain.item.DropRateResolver;
import nro.domain.item.DropRateResolver.RolledDrop;
import org.junit.jupiter.api.Test;

class DropRateLogicTest {

    @Test
    void boxDropsSeparateFreeIndependentRollsFromCumulativeNamedGroup() {
        List<ItemBoxDropTemplate> templates = List.of(
                new ItemBoxDropTemplate(1, 500, "FREE", 1, null, (byte) -1, 1000, 1000, 100.0, null, false, 1, null, true),
                new ItemBoxDropTemplate(2, 500, "MAIN", 0, 457, (byte) -1, 1, 1, 30.0, null, false, 2, null, true),
                new ItemBoxDropTemplate(3, 500, "MAIN", 0, 458, (byte) -1, 2, 2, 70.0, null, true, 3, null, true),
                new ItemBoxDropTemplate(4, 500, "MAIN", 0, 999, (byte) 1, 1, 1, 100.0, null, false, 4, null, true) // Namek only
        );

        // Roll = 0.50 -> 50.0% => FREE (100%) hits; MAIN: 30% missed, 30+70=100% hits item 458! Gender=0 skips item 999.
        List<RolledDrop> drops = DropRateResolver.resolveBoxDrops(templates, (byte) 0, () -> 0.50);
        assertEquals(2, drops.size());
        assertEquals(1, drops.get(0).rewardType());
        assertEquals(1000L, drops.get(0).quantity());
        assertEquals(458, drops.get(1).itemId());
        assertTrue(drops.get(1).broadcast());
    }

    @Test
    void mobDropsFilterByMapAndMobWithNullWildcards() {
        List<MobDropTemplate> templates = List.of(
                new MobDropTemplate(1, null, null, "COMMON", 190, 10, 10, 100.0, "[]", true, "", true),
                new MobDropTemplate(2, 5, 12, "RARE", 457, 1, 1, 50.0, "[]", true, "", true),
                new MobDropTemplate(3, 99, 12, "RARE", 458, 1, 1, 100.0, "[]", true, "", true),
                new MobDropTemplate(4, 5, 12, "RARE", 459, 1, 1, 100.0, "[]", true, "", false) // inactive
        );

        List<RolledDrop> drops = DropRateResolver.resolveMobDrops(templates, 5, 12, () -> 0.25);
        assertEquals(2, drops.size());
        assertEquals(190, drops.get(0).itemId());
        assertEquals(457, drops.get(1).itemId());
    }

    @Test
    void bossDropsRespectDropCountAndGroupSelection() {
        List<BossDropTemplate> templates = List.of(
                new BossDropTemplate(1, -10, "FREE", 457, 1, 1, 3, 100.0, null, true, null, true),
                new BossDropTemplate(2, -10, "EQUIP", 555, 1, 1, 1, 40.0, null, true, null, true),
                new BossDropTemplate(3, -10, "EQUIP", 556, 1, 1, 1, 60.0, null, true, null, true)
        );

        List<RolledDrop> drops = DropRateResolver.resolveBossDrops(templates, () -> 0.20);
        assertEquals(2, drops.size());
        assertEquals(3, drops.get(0).dropCount());
        assertEquals(555, drops.get(1).itemId());
    }
}
