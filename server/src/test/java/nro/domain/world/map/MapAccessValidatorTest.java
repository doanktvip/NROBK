package nro.domain.world.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import nro.consts.ConstMap;
import nro.consts.ConstPlayer;
import nro.db.repository.common.EventRepository.EventTemplate;
import nro.domain.event.EventManager;
import nro.domain.item.ItemTime;
import nro.domain.player.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MapAccessValidatorTest {

    @AfterEach
    void resetEvents() {
        EventManager.syncFromDb(List.of());
    }

    private static Map createTestMap(int mapId, String eventCode) {
        Map map = new Map(
                mapId,
                "AccessMap-" + mapId,
                (byte) 0,
                (byte) 1,
                (byte) 1,
                (byte) 1,
                ConstMap.MAP_NORMAL,
                new int[][]{{0, 0}, {0, 0}},
                new int[]{},
                1,
                15,
                new ArrayList<>()
        );
        map.eventCode = eventCode;
        return map;
    }

    @Test
    void changeZoneCooldownUsesFastTimerWhenActive() {
        Player player = new Player();
        assertEquals(MapAccessValidator.NORMAL_CHANGE_ZONE_COOLDOWN_MS,
                MapAccessValidator.getChangeZoneCooldownMs(player));
        assertEquals(ChangeMapService.NORMAL_CHANGE_ZONE_COOLDOWN_MS,
                ChangeMapService.gI().getChangeZoneCooldownMs(player));

        player.itemTime.setSystemTimer(ItemTime.SYS_FAST_CHANGE_ZONE, 60_000L);
        assertEquals(MapAccessValidator.FAST_CHANGE_ZONE_COOLDOWN_MS,
                MapAccessValidator.getChangeZoneCooldownMs(player));
        assertEquals(ChangeMapService.FAST_CHANGE_ZONE_COOLDOWN_MS,
                ChangeMapService.gI().getChangeZoneCooldownMs(player));
    }

    @Test
    void map111PowerLimitBlocksAtOrAbove150MillionOnly() {
        Player player = new Player();
        player.nPoint.power = MapAccessValidator.MAP_111_POWER_LIMIT - 1L;
        assertFalse(MapAccessValidator.isBlockedByMap111PowerLimit(player, 111));

        player.nPoint.power = MapAccessValidator.MAP_111_POWER_LIMIT;
        assertTrue(MapAccessValidator.isBlockedByMap111PowerLimit(player, 111));
        assertTrue(ChangeMapService.gI().isBlockedByMap111PowerLimit(player, 111));

        // Other maps are never blocked by Map 111 rule
        assertFalse(MapAccessValidator.isBlockedByMap111PowerLimit(player, 0));
    }

    @Test
    void checkMapCanJoinEnforcesEventCodeAndGenderHomeRules() {
        Player player = new Player();
        player.gender = ConstPlayer.TRAI_DAT;

        Map eventMap = createTestMap(174, "halloween");
        Zone eventZone = eventMap.zones.get(0);

        EventManager.syncFromDb(List.of(
                new EventTemplate(6, "halloween", "Halloween", false)
        ));
        assertNull(MapAccessValidator.checkMapCanJoin(player, eventZone),
                "Inactive event map must be blocked for regular players");

        EventManager.syncFromDb(List.of(
                new EventTemplate(6, "halloween", "Halloween", true)
        ));
        assertSame(eventZone, MapAccessValidator.checkMapCanJoin(player, eventZone),
                "Active event map must be accessible");

        // Earth player cannot enter Namek home (#22)
        Map namekHome = createTestMap(22, null);
        assertNull(MapAccessValidator.checkMapCanJoin(player, namekHome.zones.get(0)));

        // Earth player can enter Earth home (#21)
        Map earthHome = createTestMap(21, null);
        assertSame(earthHome.zones.get(0), MapAccessValidator.checkMapCanJoin(player, earthHome.zones.get(0)));
    }
}
