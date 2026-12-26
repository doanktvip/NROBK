package nro.domain.world;

import nro.data.DataSnapshot;
import nro.data.model.MapTemplate;
import nro.data.model.MapWaypoint;
import nro.domain.player.Player;
import nro.network.GameSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Quản lý toàn bộ bản đồ/khu vực khởi tạo từ DataSnapshot và ánh xạ phiên online theo accountId.
 */
public final class WorldManager {

    private static final Logger LOG = LoggerFactory.getLogger(WorldManager.class);

    private final Map<Integer, GameMap> maps;
    private final ConcurrentMap<Integer, GameSession> onlineByAccountId = new ConcurrentHashMap<>();

    public WorldManager(DataSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        Map<Integer, GameMap> built = new LinkedHashMap<>();
        for (MapTemplate tpl : snapshot.maps().values()) {
            built.put(tpl.id(), new GameMap(tpl));
        }
        this.maps = Collections.unmodifiableMap(built);
        LOG.info("WorldManager initialized {} maps", this.maps.size());
    }

    public Optional<GameMap> findMap(int mapId) {
        return Optional.ofNullable(maps.get(mapId));
    }

    public int mapCount() {
        return maps.size();
    }

    /**
     * Đăng ký session cho accountId; nếu tài khoản đã có session cũ thì trả về session cũ để ngắt kết nối.
     */
    public GameSession registerAccountSession(int accountId, GameSession newSession) {
        return onlineByAccountId.put(accountId, newSession);
    }

    public void unregisterAccountSession(int accountId, GameSession session) {
        if (accountId > 0 && session != null) {
            onlineByAccountId.remove(accountId, session);
        }
    }

    public Optional<Zone> enterMap(Player player, int mapId, int x, int y) {
        if (player == null) {
            return Optional.empty();
        }
        GameMap targetMap = maps.get(mapId);
        if (targetMap == null) {
            int fallbackId = Player.defaultStartMapForGender(player.gender());
            targetMap = maps.get(fallbackId);
            if (targetMap == null && !maps.isEmpty()) {
                targetMap = maps.values().iterator().next();
            }
        }
        if (targetMap == null) {
            return Optional.empty();
        }

        Zone previous = player.zone();
        if (previous != null) {
            previous.leave(player);
        }

        Zone targetZone = targetMap.findAvailableZone();
        if (!targetZone.tryEnter(player)) {
            return Optional.empty();
        }
        player.location().relocate(targetMap.id(), targetZone.zoneId(), x, y);
        return Optional.of(targetZone);
    }

    public Optional<Zone> changeMapByWaypoint(Player player) {
        if (player == null || player.zone() == null) {
            return Optional.empty();
        }
        GameMap currentMap = player.zone().map();
        Optional<MapWaypoint> optWp = currentMap.findWaypointAt(player.location().x(), player.location().y());
        if (optWp.isEmpty()) {
            return Optional.empty();
        }
        MapWaypoint wp = optWp.get();
        return enterMap(player, wp.goMap(), wp.goX(), wp.goY());
    }

    public Zone removePlayerFromWorld(Player player) {
        if (player == null) {
            return null;
        }
        Zone current = player.zone();
        if (current != null) {
            current.leave(player);
        }
        return current;
    }
}
