package nro.protocol;

import nro.domain.player.Player;
import nro.domain.world.WorldManager;
import nro.domain.world.Zone;
import nro.network.GameSession;
import nro.network.Message;
import nro.network.PacketDispatcher;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

/**
 * Xử lý di chuyển (`-7`), chuyển map qua `map_waypoints` (`-23`) và chat khu (`44`).
 */
public final class MovementPacketHandler {

    private static final int MAX_CHAT_LENGTH = 150;

    private final WorldManager worldManager;
    private final MapPresenter mapPresenter;

    public MovementPacketHandler(WorldManager worldManager, MapPresenter mapPresenter) {
        this.worldManager = Objects.requireNonNull(worldManager, "WorldManager must not be null");
        this.mapPresenter = Objects.requireNonNull(mapPresenter, "MapPresenter must not be null");
    }

    public void registerAll(PacketDispatcher dispatcher) {
        dispatcher.register(-7, this::handleMove);
        dispatcher.register(-23, this::handleChangeMap);
        dispatcher.register(-33, this::handleChangeMap);
        dispatcher.register(44, this::handleZoneChat);
    }

    private void handleMove(GameSession session, Message msg) throws IOException {
        Player player = session.player();
        if (player == null || player.zone() == null) {
            return;
        }
        msg.reader().readByte(); // fly/ground flag
        int x = msg.reader().readShort();
        int y = msg.reader().available() >= 2 ? msg.reader().readShort() : player.location().y();

        if (x < 0 || y < 0) {
            return;
        }
        player.location().updatePosition(x, y);
        player.zone().broadcast(() -> mapPresenter.buildPlayerMoveMessage(player.id(), x, y), player.id());

        // Task #0 Sub 0 (MOVE_POINT tại map 39/40/41): di chuyển qua x >= 300 -> tự chuyển sang Sub 1
        int mapId = player.location().mapId();
        if (player.taskId() == 0 && player.subTask() == 0
                && (mapId == 39 || mapId == 40 || mapId == 41)
                && x >= 300) {
            player.advanceSubTask();
            mapPresenter.sendNextSubTask(session);
        }
    }

    private void handleChangeMap(GameSession session, Message msg) {
        Player player = session.player();
        if (player == null || player.zone() == null) {
            return;
        }
        Zone oldZone = player.zone();
        Optional<Zone> nextZone = worldManager.changeMapByWaypoint(player);
        if (nextZone.isEmpty()) {
            mapPresenter.sendResetPoint(session, player.location().x(), player.location().y());
            return;
        }
        oldZone.broadcast(() -> mapPresenter.buildPlayerRemoveMessage(player.id()), player.id());
        mapPresenter.sendClearMap(session);
        mapPresenter.sendMapInfo(session, player, nextZone.get());

        // Task #0 Sub 1 (ENTER_MAP): vào nhà (21/22/23 theo hành tinh) -> tự chuyển sang Sub 2
        int homeMapId = 21 + player.gender();
        if (player.taskId() == 0 && player.subTask() == 1 && nextZone.get().mapId() == homeMapId) {
            player.advanceSubTask();
            mapPresenter.sendNextSubTask(session);
        }
    }

    private void handleZoneChat(GameSession session, Message msg) throws IOException {
        Player player = session.player();
        if (player == null || player.zone() == null) {
            return;
        }
        String raw = msg.reader().readUTF();
        if (raw == null) {
            return;
        }
        String text = raw.trim();
        if (text.isEmpty()) {
            return;
        }
        if (text.length() > MAX_CHAT_LENGTH) {
            text = text.substring(0, MAX_CHAT_LENGTH);
        }
        final String chatText = text;
        player.zone().broadcast(() -> mapPresenter.buildZoneChatMessage(player.id(), chatText), -1);
    }
}
