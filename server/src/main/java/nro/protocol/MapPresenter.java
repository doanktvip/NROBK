package nro.protocol;

import nro.data.DataRegistry;
import nro.data.model.MapMobSpawn;
import nro.data.model.MapNpcSpawn;
import nro.data.model.MapTemplate;
import nro.data.model.MapWaypoint;
import nro.data.model.NpcTemplate;
import nro.domain.player.Player;
import nro.domain.player.PlayerStats;
import nro.domain.world.Zone;
import nro.network.GameSession;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * Presenter đồng bộ bản đồ, chỉ số bản thân, di chuyển (-7), thêm/xóa nhân vật (-5/-6) và chat khu (44)
 * đối chiếu 100% với `Controller.cs`.
 */
public final class MapPresenter {

    private static final Logger LOG = LoggerFactory.getLogger(MapPresenter.class);

    private final DataRegistry registry;

    public MapPresenter(DataRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "DataRegistry must not be null");
    }

    public void sendServerDialog(GameSession session, String text) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = new Message(-26);
        try {
            msg.writer().writeUTF(text != null ? text : "");
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send server dialog to session={}", session.id(), e);
        }
    }

    public void sendOpenCreateChar(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        session.sendMessage(new Message(2));
    }

    public void sendMyStats(GameSession session, Player player) {
        if (session == null || !session.isConnected() || player == null) {
            return;
        }
        PlayerStats st = player.stats();
        Message msg = new Message(-42);
        try {
            msg.writer().writeLong(st.hpg());
            msg.writer().writeLong(st.mpg());
            msg.writer().writeLong(st.dameg());
            msg.writer().writeLong(st.hpg());
            msg.writer().writeLong(st.mpg());
            msg.writer().writeLong(st.hp());
            msg.writer().writeLong(st.mp());
            msg.writer().writeByte(st.speed());
            msg.writer().writeByte(20); // hpFrom1000TiemNang
            msg.writer().writeByte(20); // mpFrom1000TiemNang
            msg.writer().writeByte(1);  // damFrom1000TiemNang
            msg.writer().writeLong(st.dameg());
            msg.writer().writeInt((int) st.defg());
            msg.writer().writeByte(st.critg());
            msg.writer().writeLong(st.tiemNang());
            msg.writer().writeShort(1000); // expForOneAdd
            msg.writer().writeInt((int) st.defg());
            msg.writer().writeByte(st.critg());
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send myStats (-42) for player={}", player.id(), e);
        }
    }

    public void sendClearMap(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        session.sendMessage(new Message(-22));
    }

    public void sendMapInfo(GameSession session, Player player, Zone zone) {
        if (session == null || !session.isConnected() || player == null || zone == null) {
            return;
        }
        MapTemplate map = zone.map().template();
        Message msg = new Message(-24);
        try {
            msg.writer().writeByte(map.id());
            msg.writer().writeByte(map.planetId());
            msg.writer().writeByte(map.tileId());
            msg.writer().writeByte(map.bgId());
            msg.writer().writeByte(map.type());
            msg.writer().writeUTF(map.name());
            msg.writer().writeByte(zone.zoneId());

            msg.writer().writeShort(player.location().x());
            msg.writer().writeShort(player.location().y());

            // Waypoints
            List<MapWaypoint> activeWaypoints = map.waypoints().stream().filter(MapWaypoint::active).toList();
            msg.writer().writeByte(activeWaypoints.size());
            for (MapWaypoint wp : activeWaypoints) {
                msg.writer().writeShort(wp.minX());
                msg.writer().writeShort(wp.minY());
                msg.writer().writeShort(wp.maxX());
                msg.writer().writeShort(wp.maxY());
                msg.writer().writeBoolean(wp.enter());
                msg.writer().writeBoolean(wp.offline());
                msg.writer().writeUTF(wp.name());
            }

            // Mobs (hp/maxHp sử dụng writeLong khớp msg.readLong() trong Controller.cs::loadInfoMap)
            List<MapMobSpawn> activeMobs = map.mobs().stream().filter(MapMobSpawn::active).toList();
            msg.writer().writeByte(activeMobs.size());
            for (MapMobSpawn mob : activeMobs) {
                msg.writer().writeBoolean(false); // isDisable
                msg.writer().writeBoolean(false); // isDontMove
                msg.writer().writeBoolean(false); // isFire
                msg.writer().writeBoolean(false); // isIce
                msg.writer().writeBoolean(false); // isWind
                msg.writer().writeByte(mob.mobId());
                msg.writer().writeByte(0); // sys
                msg.writer().writeLong(mob.hp());
                msg.writer().writeByte(mob.level());
                msg.writer().writeLong(mob.hp());
                msg.writer().writeShort(mob.x());
                msg.writer().writeShort(mob.y());
                msg.writer().writeByte(5); // status alive
                msg.writer().writeByte(0); // lvMob
                msg.writer().writeBoolean(false); // isBoss
            }

            msg.writer().writeByte(0); // reserved empty list

            // NPCs
            List<MapNpcSpawn> activeNpcs = map.npcs().stream().filter(MapNpcSpawn::active).toList();
            msg.writer().writeByte(activeNpcs.size());
            for (MapNpcSpawn npc : activeNpcs) {
                int avatar = registry.findNpc(npc.npcId()).map(NpcTemplate::avatar).orElse(0);
                msg.writer().writeByte(1); // status visible
                msg.writer().writeShort(npc.x());
                msg.writer().writeShort(npc.y());
                msg.writer().writeByte(npc.npcId());
                msg.writer().writeShort(avatar);
            }

            msg.writer().writeByte(0);  // itemMaps
            msg.writer().writeShort(0); // bgItems
            msg.writer().writeShort(0); // effItems
            msg.writer().writeByte(map.bgType());
            msg.writer().writeByte(0);  // teleport type
            msg.writer().writeByte(0);  // isMapDouble

            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send mapInfo (-24) map={} for player={}", map.id(), player.id(), e);
            return;
        }

        // Đồng bộ danh sách người chơi hiện có trong khu cho player vừa vào và thông báo ngược lại
        for (Player other : zone.playersSnapshot()) {
            if (other != null && other.id() != player.id()) {
                session.sendMessage(buildPlayerAddMessage(other));
            }
        }
        zone.broadcast(() -> buildPlayerAddMessage(player), player.id());
    }

    public Message buildPlayerAddMessage(Player p) {
        Message msg = new Message(-5);
        try {
            msg.writer().writeInt(p.id());
            msg.writer().writeInt(p.clanId());
            msg.writer().writeByte(0); // level
            msg.writer().writeBoolean(false); // invisible
            msg.writer().writeByte(0); // typePk
            msg.writer().writeByte(p.gender()); // nClass
            msg.writer().writeByte(p.gender());
            msg.writer().writeShort(p.head());
            msg.writer().writeUTF(p.name());
            msg.writer().writeLong(p.stats().hp());
            msg.writer().writeLong(p.stats().hpg());
            msg.writer().writeShort(p.bodyPart());
            msg.writer().writeShort(p.legPart());
            msg.writer().writeByte(p.flagBagId());
            msg.writer().writeByte(-1);
            msg.writer().writeShort(p.location().x());
            msg.writer().writeShort(p.location().y());
            msg.writer().writeShort(0); // eff5BuffHp
            msg.writer().writeShort(0); // eff5BuffMp
            msg.writer().writeByte(0);  // vEff count
            msg.writer().writeByte(0);  // isMonkey
            msg.writer().writeShort(-1); // mountId
            msg.writer().writeByte(0);  // cFlag
            msg.writer().writeByte(0);  // aura
            msg.writer().writeByte(0);  // setEff
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build playerAdd (-5) for player={}", p.id(), e);
        }
        return msg;
    }

    public Message buildPlayerRemoveMessage(int playerId) {
        Message msg = new Message(-6);
        try {
            msg.writer().writeInt(playerId);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to build playerRemove (-6) for player={}", playerId, e);
        }
        return msg;
    }

    public Message buildPlayerMoveMessage(int playerId, int x, int y) {
        Message msg = new Message(-7);
        try {
            msg.writer().writeInt(playerId);
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to build playerMove (-7) for player={}", playerId, e);
        }
        return msg;
    }

    public Message buildZoneChatMessage(int playerId, String text) {
        Message msg = new Message(44);
        try {
            msg.writer().writeInt(playerId);
            msg.writer().writeUTF(text);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to build zoneChat (44) for player={}", playerId, e);
        }
        return msg;
    }
}
