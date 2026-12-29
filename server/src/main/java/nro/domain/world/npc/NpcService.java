package nro.domain.world.npc;

import nro.app.Manager;
import nro.consts.ConstNpc;
import nro.domain.player.IDMark;
import nro.domain.player.Player;
import nro.domain.player.system.Template;
import nro.network.Message;
import nro.utils.Logger;

public class NpcService {

    private static NpcService i;

    public static NpcService gI() {
        if (i == null) {
            i = new NpcService();
        }
        return i;
    }

    public void createMenuRongThieng(Player player, int indexMenu, String npcSay, String... menuSelect) {
        createMenu(player, indexMenu, ConstNpc.RONG_THIENG, 0, npcSay, menuSelect);
    }

    public void createMenuConMeo(Player player, int indexMenu, int avatar, String npcSay, String... menuSelect) {
        createMenu(player, indexMenu, ConstNpc.CON_MEO, avatar, npcSay, menuSelect);
    }

    public void createMenuConMeo(Player player, int indexMenu, int avatar, String npcSay, String[] menuSelect, Object object) {
        if (player == null) {
            return;
        }
        if (object != null) {
            NpcFactory.PLAYERID_OBJECT.put(player.id, object);
        } else {
            NpcFactory.PLAYERID_OBJECT.remove(player.id);
        }
        createMenuConMeo(player, indexMenu, avatar, npcSay, menuSelect);
    }

    private void createMenu(Player player, int indexMenu, byte npcTempId, int avatar, String npcSay, String... menuSelect) {
        if (player == null || !player.isPl()) {
            return;
        }
        Message msg = null;
        try {
            if (player.idMark == null) {
                player.idMark = new IDMark();
            }
            player.idMark.clearActiveMenu();
            player.idMark.setIndexMenu(indexMenu);

            msg = new Message(32);
            msg.writer().writeShort(npcTempId);
            msg.writer().writeUTF(npcSay);
            msg.writer().writeByte(menuSelect.length);
            for (String menu : menuSelect) {
                msg.writer().writeUTF(menu);
            }
            if (avatar != -1) {
                msg.writer().writeShort(avatar);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(NpcService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void createTutorial(Player player, int avatar, String npcSay) {
        if (player == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(38);
            msg.writer().writeShort(ConstNpc.CON_MEO);
            msg.writer().writeUTF(npcSay);
            if (avatar != -1) {
                msg.writer().writeShort(avatar);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(NpcService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void createTutorial(Player player, int tempId, int avatar, String npcSay) {
        if (player == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(38);
            msg.writer().writeShort(tempId);
            msg.writer().writeUTF(npcSay);
            if (avatar != -1) {
                msg.writer().writeShort(avatar);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(NpcService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public int getAvatar(int npcId) {
        Template.NpcTemplate tpl = NpcManager.getTemplateById(npcId);
        if (tpl != null) {
            return tpl.avatar;
        }
        for (Npc npc : Manager.NPCS) {
            if (npc != null && npc.tempId == npcId) {
                return npc.avartar;
            }
        }
        return 1139;
    }

    public void createBigMessage(Player player, int avatar, String npcSay, byte type, String select, String confirm) {
        if (player == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-70);
            msg.writer().writeShort(avatar);
            msg.writer().writeUTF(npcSay);
            msg.writer().writeByte(type);
            if (type == 1) {
                msg.writer().writeUTF(confirm);
                msg.writer().writeUTF(select);
            }
            player.sendMessage(msg);
        } catch (Exception ex) {
            Logger.logException(NpcService.class, ex);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
}
