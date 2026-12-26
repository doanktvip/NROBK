package nro.domain.world;

import nro.data.model.MapTemplate;
import nro.data.model.MapWaypoint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Bản đồ trong thế giới game chứa danh sách các Zone khởi tạo từ `MapTemplate`.
 */
public final class GameMap {

    private static final int WAYPOINT_TOLERANCE_PX = 24;

    private final MapTemplate template;
    private final List<Zone> zones;

    public GameMap(MapTemplate template) {
        this.template = Objects.requireNonNull(template, "template must not be null");
        int zoneCount = Math.max(1, template.zones());
        int maxPlayers = Math.max(1, template.maxPlayer());
        List<Zone> created = new ArrayList<>(zoneCount);
        for (int i = 0; i < zoneCount; i++) {
            created.add(new Zone(this, i, maxPlayers));
        }
        this.zones = Collections.unmodifiableList(created);
    }

    public int id() {
        return template.id();
    }

    public MapTemplate template() {
        return template;
    }

    public List<Zone> zones() {
        return zones;
    }

    public Optional<Zone> zone(int zoneId) {
        if (zoneId < 0 || zoneId >= zones.size()) {
            return Optional.empty();
        }
        return Optional.of(zones.get(zoneId));
    }

    public Zone findAvailableZone() {
        for (Zone z : zones) {
            if (!z.isFull()) {
                return z;
            }
        }
        return zones.get(0);
    }

    public Optional<MapWaypoint> findWaypointAt(int x, int y) {
        for (MapWaypoint wp : template.waypoints()) {
            if (!wp.active()) {
                continue;
            }
            if (x >= wp.minX() - WAYPOINT_TOLERANCE_PX
                    && x <= wp.maxX() + WAYPOINT_TOLERANCE_PX
                    && y >= wp.minY() - WAYPOINT_TOLERANCE_PX
                    && y <= wp.maxY() + WAYPOINT_TOLERANCE_PX) {
                return Optional.of(wp);
            }
        }
        return Optional.empty();
    }
}
