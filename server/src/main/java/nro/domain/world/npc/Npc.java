package nro.domain.world.npc;

import nro.app.Manager;
import nro.consts.ConstNpc;
import nro.domain.common.Service;
import nro.domain.event.EventManager;
import nro.domain.player.Player;
import nro.domain.player.system.Template;
import nro.domain.world.map.Map;
import nro.domain.world.map.MapService;
import nro.domain.world.map.Zone;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.Util;
import org.slf4j.LoggerFactory;

public abstract class Npc implements IAtionNpc {

    public int mapId;
    public Map map;
    public int status;
    public int cx;
    public int cy;
    public int tempId;
    public int avartar;
    public String eventCode;
    public BaseMenu baseMenu;
    public int indexChat;
    public int timeChat;
    public long lastChatTime;

    public Npc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        this.map = MapService.gI().getMapById(mapId);
        this.mapId = mapId;
        this.status = status;
        this.cx = cx;
        this.cy = cy;
        this.tempId = tempId;
        this.avartar = avartar;
        Manager.NPCS.add(this);
    }

    public Template.NpcTemplate getTemplate() {
        for (int i = 0; i < Manager.NPC_TEMPLATES.size(); i++) {
            Template.NpcTemplate tpl = Manager.NPC_TEMPLATES.get(i);
            if (tpl != null && tpl.id == this.tempId) {
                return tpl;
            }
        }
        return null;
    }

    public boolean isActiveForEvent() {
        Template.NpcTemplate tpl = getTemplate();
        if (tpl != null && "unused".equalsIgnoreCase(tpl.spawnScope)) {
            return false;
        }
        String code = (this.eventCode != null && !this.eventCode.isBlank())
                ? this.eventCode
                : (tpl != null ? tpl.eventCode : null);
        if (code != null && !code.isBlank()) {
            return EventManager.isEventActive(code);
        }
        if (tpl != null && "event".equalsIgnoreCase(tpl.spawnScope)) {
            return false;
        }
        return true;
    }

    private void sendMenuMessage(Player player, String npcSay, String... menuSelect) {
        if (player == null || menuSelect == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(32);
            msg.writer().writeShort(tempId);
            msg.writer().writeUTF(npcSay != null ? npcSay : "");
            msg.writer().writeByte(menuSelect.length);
            for (String menu : menuSelect) {
                msg.writer().writeUTF(menu != null ? menu : "");
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(Npc.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void createOtherMenu(Player player, int indexMenu, String npcSay, String... menuSelect) {
        if (player == null) {
            return;
        }
        if (player.idMark != null) {
            player.idMark.clearActiveMenu();
            player.idMark.setIndexMenu(indexMenu);
        }
        sendMenuMessage(player, npcSay, menuSelect);
    }

    public void createOtherMenu(Player player, int indexMenu, String npcSay, String[] menuSelect, Object object) {
        if (player == null) {
            return;
        }
        if (object != null) {
            NpcFactory.PLAYERID_OBJECT.put(player.id, object);
        } else {
            NpcFactory.PLAYERID_OBJECT.remove(player.id);
        }
        createOtherMenu(player, indexMenu, npcSay, menuSelect);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            player.idMark.clearActiveMenu();
            player.idMark.setIndexMenu(ConstNpc.BASE_MENU);
            try {
                if (baseMenu != null) {
                    baseMenu.openMenu(player);
                } else {
                    sendMenuMessage(player, "Ta có thể giúp gì cho ngươi ?", "Từ chối");
                }
            } catch (Exception e) {
                Logger.logException(Npc.class, e);
            }
        }
    }

    public void npcChat(Player player, String text) {
        if (player == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(124);
            msg.writer().writeShort(tempId);
            msg.writer().writeUTF(text != null ? text : "");
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(Npc.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void npcChat(Zone zone, String text) {
        if (zone == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(124);
            msg.writer().writeShort(tempId);
            msg.writer().writeUTF(text != null ? text : "");
            Service.gI().sendMessAllPlayerInMap(zone, msg);
        } catch (Exception e) {
            Logger.logException(Npc.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void npcChat(String text) {
        if (map == null || map.zones == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(124);
            msg.writer().writeShort(tempId);
            msg.writer().writeUTF(text != null ? text : "");
            for (Zone zone : map.zones) {
                if (zone != null) {
                    Service.gI().sendMessAllPlayerInMap(zone, msg);
                }
            }
        } catch (Exception e) {
            Logger.logException(Npc.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public boolean canOpenNpc(Player player) {
        if (player == null || player.zone == null || player.zone.map == null || player.idMark == null) {
            return false;
        }
        if (!isActiveForEvent()) {
            if (player.getSession() != null) {
                Service.gI().hideWaitDialog(player);
                Service.gI().sendThongBao(player, "Không thể thực hiện");
            }
            return false;
        }
        if (this.tempId == ConstNpc.DAU_THAN) {
            if (player.zone.map.mapId == 21
                    || player.zone.map.mapId == 22
                    || player.zone.map.mapId == 23) {
                player.idMark.setNpcChose(this);
                return true;
            } else {
                if (player.getSession() != null) {
                    Service.gI().hideWaitDialog(player);
                    Service.gI().sendThongBao(player, "Không thể thực hiện");
                }
                return false;
            }
        }
        if (player.zone.map.mapId == this.mapId
                && (Util.getDistance(this.cx, this.cy, player.location.x, player.location.y) <= 60
                        || !MapService.gI().isMapBlackBallWar(mapId))) {
            player.idMark.setNpcChose(this);
            return true;
        } else if (this.tempId == ConstNpc.LY_TIEU_NUONG) {
            player.idMark.setNpcChose(this);
            return true;
        } else {
            if (player.getSession() != null) {
                Service.gI().hideWaitDialog(player);
                Service.gI().sendThongBao(player, "Không thể thực hiện khi đứng quá xa");
            }
            return false;
        }
    }
}
