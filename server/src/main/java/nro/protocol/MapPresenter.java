package nro.protocol;

import nro.data.DataRegistry;
import nro.data.model.HeadAvatar;
import nro.data.model.MapMobSpawn;
import nro.data.model.MapNpcSpawn;
import nro.data.model.MapTemplate;
import nro.data.model.MapWaypoint;
import nro.data.model.NpcTemplate;
import nro.data.model.TaskMainTemplate;
import nro.data.model.TaskSubTemplate;
import nro.domain.player.BodyEquipment;
import nro.domain.player.EquippedItem;
import nro.domain.player.ItemOption;
import nro.domain.player.Player;
import nro.domain.player.PlayerStats;
import nro.domain.world.Zone;
import nro.network.GameSession;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Collection;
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

    /**
     * Gửi thông báo góc trên (`cmd = -25`: `GameScr.info1.addInfo(text, 0)` khớp `Controller.cs:2642`).
     */
    public void sendSystemInfo(GameSession session, String text) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = new Message(-25);
        try {
            msg.writer().writeUTF(text != null ? text : "");
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send system info (-25) to session={}", session.id(), e);
        }
    }

    public void sendOpenCreateChar(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        session.sendMessage(new Message(2));
    }

    /**
     * Gửi gói `meLoadAll` (`cmd = -30, sub = 0`) khớp 100% thứ tự byte với `Controller.cs::messageSubCommand()` `case 0:`.
     */
    public void sendMeLoadAll(GameSession session, Player player) {
        if (session == null || !session.isConnected() || player == null) {
            return;
        }
        Message msg = new Message(-30);
        try {
            msg.writer().writeByte(0); // subcommand 0: meLoadAll
            msg.writer().writeInt(player.id());
            msg.writer().writeByte(player.taskId());
            msg.writer().writeByte(player.gender());
            msg.writer().writeShort(player.head());
            msg.writer().writeUTF(player.name());
            msg.writer().writeByte(0); // cPk
            msg.writer().writeByte(0); // cTypePk
            msg.writer().writeLong(player.stats().power());
            msg.writer().writeShort(0); // eff5BuffHp
            msg.writer().writeShort(0); // eff5BuffMp
            msg.writer().writeByte(player.gender()); // nClass
            msg.writer().writeByte(0); // vSkill count

            msg.writer().writeLong(player.currency().gold()); // xu
            msg.writer().writeInt(player.currency().ruby());  // luongKhoa
            msg.writer().writeInt(player.currency().gem());   // luong

            // arrItemBody (17 slots)
            List<EquippedItem> bodySlots = player.body().snapshot();
            msg.writer().writeByte(BodyEquipment.MAX_SLOTS);
            for (int i = 0; i < BodyEquipment.MAX_SLOTS; i++) {
                EquippedItem item = i < bodySlots.size() ? bodySlots.get(i) : EquippedItem.empty();
                if (!item.isPresent()) {
                    msg.writer().writeShort(-1);
                    continue;
                }
                msg.writer().writeShort(item.templateId());
                msg.writer().writeInt(item.quantity());
                msg.writer().writeUTF(""); // info
                msg.writer().writeUTF(""); // content
                List<ItemOption> opts = item.options();
                msg.writer().writeByte(opts.size());
                for (ItemOption opt : opts) {
                    msg.writer().writeByte(opt.optionId());
                    msg.writer().writeShort(opt.param());
                }
            }

            msg.writer().writeByte(0); // arrItemBag
            msg.writer().writeByte(0); // arrItemBox

            // head_avatar table (Char.idHead / Char.idAvatar)
            Collection<HeadAvatar> headAvatars = registry.snapshot().headAvatars().values();
            msg.writer().writeShort(headAvatars.size());
            for (HeadAvatar ha : headAvatars) {
                msg.writer().writeShort(ha.headId());
                msg.writer().writeShort(ha.avatarId());
            }

            // GameScr.info1.charId[gender][0..2] (avatar NPC trợ lý: 514, 515, 537 khớp Teamobi2026 & Char.cs)
            msg.writer().writeShort(514);
            msg.writer().writeShort(515);
            msg.writer().writeShort(537);

            msg.writer().writeByte(0); // isNhapThe
            msg.writer().writeInt((int) (System.currentTimeMillis() / 1000L)); // deltaTime
            msg.writer().writeByte(0); // isNewMember / isTichXanh
            msg.writer().writeShort(-1); // idAuraEff
            msg.writer().writeByte(-1);  // idEff_Set_Item
            msg.writer().writeShort(-1); // idHat

            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to send meLoadAll (-30 sub 0) for player={}", player.id(), e);
        }
    }

    private static int defaultBodyForGender(int gender) {
        return gender == 1 ? 59 : 57;
    }

    private static int defaultLegForGender(int gender) {
        return gender == 1 ? 60 : 58;
    }

    public void sendMyStats(GameSession session, Player player) {
        if (session == null || !session.isConnected() || player == null) {
            return;
        }
        session.sendMessage(buildMyStatsMessage(player));
    }

    Message buildMyStatsMessage(Player player) {
        PlayerStats st = player.stats();
        Message msg = new Message(-42);
        try {
            msg.writer().writeInt(clampInt(st.hpg()));
            msg.writer().writeInt(clampInt(st.mpg()));
            msg.writer().writeInt(clampInt(st.dameg()));
            msg.writer().writeInt(clampInt(st.hpg()));
            msg.writer().writeInt(clampInt(st.mpg()));
            msg.writer().writeInt(clampInt(st.hp()));
            msg.writer().writeInt(clampInt(st.mp()));
            msg.writer().writeByte(st.speed());
            msg.writer().writeByte(20); // hpFrom1000TiemNang
            msg.writer().writeByte(20); // mpFrom1000TiemNang
            msg.writer().writeByte(1);  // damFrom1000TiemNang
            msg.writer().writeInt(clampInt(st.dameg()));
            msg.writer().writeInt(clampInt(st.defg()));
            msg.writer().writeByte(st.critg());
            msg.writer().writeLong(st.tiemNang());
            msg.writer().writeShort(1000); // expForOneAdd
            msg.writer().writeInt(clampInt(st.defg()));
            msg.writer().writeByte(st.critg());
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build myStats (-42) for player={}", player.id(), e);
        }
        return msg;
    }

    /**
     * Gửi nhiệm vụ chính (`cmd = 40`) từ `task_main_template` + `task_sub_template` trong `DataRegistry`.
     */
    public void sendTaskMain(GameSession session, Player player) {
        if (session == null || !session.isConnected() || player == null) {
            return;
        }
        session.sendMessage(buildTaskMainMessage(player));
    }

    Message buildTaskMainMessage(Player player) {
        Message msg = new Message(40);
        int gender = player.gender();
        try {
            TaskMainTemplate task = registry.findTaskMain(player.taskId()).orElse(null);
            if (task != null && !task.subTasks().isEmpty()) {
                List<TaskSubTemplate> subs = task.subTasks();
                int safeSubIdx = Math.max(0, Math.min(player.subTask(), subs.size() - 1));
                msg.writer().writeShort(task.id());
                msg.writer().writeByte(safeSubIdx);
                msg.writer().writeUTF(TaskTextFormatter.format(gender, task.name()));
                msg.writer().writeUTF(TaskTextFormatter.format(gender, task.detail()));
                msg.writer().writeByte(subs.size());
                for (TaskSubTemplate sub : subs) {
                    msg.writer().writeUTF(TaskTextFormatter.format(gender, sub.name()));
                    msg.writer().writeByte(sub.npcId(gender));
                    msg.writer().writeShort(sub.mapId(gender));
                    msg.writer().writeUTF(TaskTextFormatter.format(gender, sub.notifyText()));
                }
                msg.writer().writeShort(player.subTaskCount());
                for (TaskSubTemplate sub : subs) {
                    msg.writer().writeShort((int) Math.min(sub.maxCount(), Short.MAX_VALUE));
                }
            } else {
                msg.writer().writeShort(player.taskId());
                msg.writer().writeByte(0); // subIndex
                msg.writer().writeUTF("Nhiệm vụ tân thủ");
                msg.writer().writeUTF("Khám phá thế giới Ngọc Rồng");
                msg.writer().writeByte(1); // số sub-task
                msg.writer().writeUTF("Di chuyển và làm quen bản đồ");
                msg.writer().writeByte(-1); // npcId
                msg.writer().writeShort(player.location().mapId());
                msg.writer().writeUTF(""); // subDetail
                msg.writer().writeShort(0); // count
                msg.writer().writeShort(1); // maxCount cho sub-task 0
            }
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build taskMain (40) for player={}", player.id(), e);
        }
        return msg;
    }

    /**
     * Báo Client chuyển sang bước nhiệm vụ tiếp theo (`cmd = 41`), client tự `index++` và bật `notify`.
     */
    public void sendNextSubTask(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        session.sendMessage(buildNextSubTaskMessage());
    }

    Message buildNextSubTaskMessage() {
        return new Message(41);
    }

    /**
     * Cập nhật tiến độ đếm của bước nhiệm vụ hiện tại (`cmd = 43`).
     */
    public void sendUpdateCountSubTask(GameSession session, int count) {
        if (session == null || !session.isConnected()) {
            return;
        }
        session.sendMessage(buildUpdateCountSubTaskMessage(count));
    }

    Message buildUpdateCountSubTaskMessage(int count) {
        Message msg = new Message(43);
        try {
            msg.writer().writeShort(count);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build updateCountSubTask (43) count={}", count, e);
        }
        return msg;
    }

    public boolean currentSubTaskHasPopupNotify(Player player) {
        if (player == null) {
            return false;
        }
        TaskMainTemplate task = registry.findTaskMain(player.taskId()).orElse(null);
        if (task == null || task.subTasks().isEmpty()) {
            return false;
        }
        int idx = player.subTask();
        if (idx < 0 || idx >= task.subTasks().size()) {
            return false;
        }
        String notify = task.subTasks().get(idx).notifyText();
        return notify != null && notify.startsWith("#");
    }

    public void sendClearMap(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        session.sendMessage(new Message(-22));
    }

    /**
     * Gửi `resetPoint` (`cmd = 46`) để Client gỡ bảng "Xin chờ" và mở khóa di chuyển khi đổi map thất bại.
     */
    public void sendResetPoint(GameSession session, int x, int y) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = new Message(46);
        try {
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send resetPoint (46) to session={}", session.id(), e);
        }
    }

    public void sendMapInfo(GameSession session, Player player, Zone zone) {
        if (session == null || !session.isConnected() || player == null || zone == null) {
            return;
        }
        Message msg = buildMapInfoMessage(player, zone);
        if (msg == null) {
            return;
        }
        session.sendMessage(msg);

        // Đồng bộ danh sách người chơi hiện có trong khu cho player vừa vào và thông báo ngược lại
        for (Player other : zone.playersSnapshot()) {
            if (other != null && other.id() != player.id()) {
                session.sendMessage(buildPlayerAddMessage(other));
            }
        }
        zone.broadcast(() -> buildPlayerAddMessage(player), player.id());
    }

    Message buildMapInfoMessage(Player player, Zone zone) {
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

            // Mobs (hp/maxHp sử dụng writeInt khớp msg.readLong() khi ModFunc.isReadInt = true)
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
                msg.writer().writeInt(clampInt(mob.hp()));
                msg.writer().writeByte(mob.level());
                msg.writer().writeInt(clampInt(mob.hp()));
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
            return msg;
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build mapInfo (-24) map={} for player={}", map.id(), player.id(), e);
            return null;
        }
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
            msg.writer().writeInt(clampInt(p.stats().hp()));
            msg.writer().writeInt(clampInt(p.stats().hpg()));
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

    private static int clampInt(long v) {
        if (v > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        if (v < Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        return (int) v;
    }
}
