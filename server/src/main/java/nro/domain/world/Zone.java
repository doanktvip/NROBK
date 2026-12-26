package nro.domain.world;

import nro.domain.player.Player;
import nro.network.GameSession;
import nro.network.Message;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;

/**
 * Một khu vực (Zone) trong GameMap, quản lý tập Player thread-safe và hỗ trợ broadcast.
 */
public final class Zone {

    private final GameMap map;
    private final int zoneId;
    private final int maxPlayers;
    private final ConcurrentMap<Integer, Player> players = new ConcurrentHashMap<>();
    private final Object joinLock = new Object();

    public Zone(GameMap map, int zoneId, int maxPlayers) {
        this.map = Objects.requireNonNull(map, "map must not be null");
        this.zoneId = zoneId;
        this.maxPlayers = Math.max(1, maxPlayers);
    }

    public GameMap map() {
        return map;
    }

    public int mapId() {
        return map.id();
    }

    public int zoneId() {
        return zoneId;
    }

    public int maxPlayers() {
        return maxPlayers;
    }

    public int playerCount() {
        return players.size();
    }

    public boolean isFull() {
        return players.size() >= maxPlayers;
    }

    public boolean tryEnter(Player player) {
        if (player == null) {
            return false;
        }
        synchronized (joinLock) {
            if (!players.containsKey(player.id()) && players.size() >= maxPlayers) {
                return false;
            }
            players.put(player.id(), player);
            player.setZone(this);
            return true;
        }
    }

    public boolean leave(Player player) {
        if (player == null) {
            return false;
        }
        boolean removed = players.remove(player.id(), player);
        if (removed && player.zone() == this) {
            player.setZone(null);
        }
        return removed;
    }

    public List<Player> playersSnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(players.values()));
    }

    public void broadcast(Supplier<Message> messageFactory, int excludePlayerId) {
        if (messageFactory == null) {
            return;
        }
        List<Player> snapshot = new ArrayList<>(players.values());
        for (int i = snapshot.size() - 1; i >= 0; i--) {
            Player target = snapshot.get(i);
            if (target == null || target.id() == excludePlayerId) {
                continue;
            }
            GameSession session = target.session();
            if (session != null && session.isConnected() && session.isKeySent()) {
                session.sendMessage(messageFactory.get());
            }
        }
    }
}
