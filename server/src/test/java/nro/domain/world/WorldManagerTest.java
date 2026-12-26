package nro.domain.world;

import nro.data.DataSnapshot;
import nro.data.model.MapTemplate;
import nro.data.model.MapWaypoint;
import nro.domain.player.BodyEquipment;
import nro.domain.player.Player;
import nro.domain.player.PlayerCurrency;
import nro.domain.player.PlayerLocation;
import nro.domain.player.PlayerStats;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldManagerTest {

    @Test
    void initializesMapsZonesSupportsEnterWaypointChangeAndDisconnectCleanup() {
        MapTemplate map0 = new MapTemplate(
                0, "Làng Aru", 2, 15, 0, 0, 1, 1, 1, 3, true, null, List.of(), List.of(), List.of()
        );
        MapTemplate map1 = new MapTemplate(
                1, "Đồi Hoa Cúc", 2, 15, 0, 0, 1, 1, 1, 3, true, null, List.of(), List.of(), List.of()
        );
        MapWaypoint wp0to1 = new MapWaypoint(
                1, 0, "Đồi Hoa Cúc", 900, 300, 960, 400, true, false, 1, 80, 336, true, null, 1
        );

        DataSnapshot snapshot = DataSnapshot.assemble(
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(),
                List.of(map0, map1),
                List.of(wp0to1),
                List.of(), List.of(), List.of(), List.of()
        );

        WorldManager world = new WorldManager(snapshot);
        assertEquals(2, world.mapCount());

        Player player = new Player(
                1001, 1, "goku01", 64, 0, -1, 0, 0,
                new PlayerLocation(0, 300, 336),
                PlayerStats.defaultForGender(0),
                PlayerCurrency.defaultNew(),
                new BodyEquipment()
        );

        Optional<Zone> entered = world.enterMap(player, 0, 300, 336);
        assertTrue(entered.isPresent());
        assertEquals(0, entered.get().mapId());
        assertEquals(1, entered.get().playerCount());

        // Move onto waypoint 0 -> 1 and request map change
        player.location().updatePosition(920, 350);
        Optional<Zone> nextZone = world.changeMapByWaypoint(player);
        assertTrue(nextZone.isPresent());
        assertEquals(1, nextZone.get().mapId());
        assertEquals(80, player.location().x());
        assertEquals(336, player.location().y());
        assertEquals(0, entered.get().playerCount());
        assertEquals(1, nextZone.get().playerCount());

        // Disconnect removes player from zone cleanly
        Zone leftZone = world.removePlayerFromWorld(player);
        assertEquals(nextZone.get(), leftZone);
        assertEquals(0, nextZone.get().playerCount());
        assertNull(player.zone());
    }
}
