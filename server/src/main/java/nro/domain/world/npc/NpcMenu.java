package nro.domain.world.npc;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import nro.consts.ConstNpc;
import nro.domain.player.IDMark;
import nro.domain.player.Player;
import nro.domain.shop.ShopService;
import nro.network.Message;
import nro.utils.Logger;

/**
 * Fluent builder for dynamic NPC menus backed by per-player {@link ActiveMenu}.
 * Preserves the exact {@code Message(32)} binary protocol with Unity Client while eliminating
 * hardcoded {@code indexMenu} / {@code select} offset bugs and {@code PLAYERID_OBJECT} casts.
 */
public final class NpcMenu {

    private static final Consumer<Player> NO_OP = p -> {
    };

    private final int npcTempId;
    private final int avatar;
    private final Npc sourceNpc;
    private final String npcSay;
    private final List<String> labels = new ArrayList<>();
    private final List<Consumer<Player>> actions = new ArrayList<>();

    private NpcMenu(int npcTempId, int avatar, Npc sourceNpc, String npcSay) {
        this.npcTempId = npcTempId;
        this.avatar = avatar;
        this.sourceNpc = sourceNpc;
        this.npcSay = (npcSay != null) ? npcSay : "";
    }

    public static NpcMenu of(Npc npc, String npcSay) {
        return new NpcMenu(npc.tempId, -1, npc, npcSay);
    }

    public static NpcMenu conMeo(int avatar, String npcSay) {
        return new NpcMenu(ConstNpc.CON_MEO, avatar, null, npcSay);
    }

    public static NpcMenu rongThieng(String npcSay) {
        return new NpcMenu(ConstNpc.RONG_THIENG, 0, null, npcSay);
    }

    public NpcMenu add(String label, Consumer<Player> action) {
        labels.add(label != null ? label : "");
        actions.add(action != null ? action : NO_OP);
        return this;
    }

    public NpcMenu add(String label, Runnable action) {
        if (action == null) {
            return add(label, NO_OP);
        }
        return add(label, p -> action.run());
    }

    public NpcMenu addClose(String label) {
        return add(label, NO_OP);
    }

    public NpcMenu addIf(boolean condition, String label, Consumer<Player> action) {
        if (condition) {
            add(label, action);
        }
        return this;
    }

    public NpcMenu addIf(boolean condition, String label, Runnable action) {
        if (condition) {
            add(label, action);
        }
        return this;
    }

    public NpcMenu addCloseIf(boolean condition, String label) {
        if (condition) {
            addClose(label);
        }
        return this;
    }

    public NpcMenu addShop(String label, String tagName, boolean allGender) {
        return add(label, p -> ShopService.gI().opendShop(p, tagName, allGender));
    }

    public NpcMenu addShopIf(boolean condition, String label, String tagName, boolean allGender) {
        return addIf(condition, label, p -> ShopService.gI().opendShop(p, tagName, allGender));
    }

    public void send(Player player) {
        if (player == null || !player.isPl()) {
            return;
        }
        if (sourceNpc != null && !sourceNpc.canOpenNpc(player)) {
            return;
        }
        if (player.idMark == null) {
            player.idMark = new IDMark();
        }
        if (labels.isEmpty()) {
            addClose("Đóng");
        }

        ActiveMenu activeMenu = new ActiveMenu(npcTempId, sourceNpc, actions);
        player.idMark.setActiveMenu(activeMenu);
        player.idMark.setIndexMenu(ConstNpc.IGNORE_MENU);

        Message msg = null;
        try {
            msg = new Message(32);
            msg.writer().writeShort(npcTempId);
            msg.writer().writeUTF(npcSay);
            msg.writer().writeByte(labels.size());
            for (String label : labels) {
                msg.writer().writeUTF(label);
            }
            if (avatar != -1) {
                msg.writer().writeShort(avatar);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(NpcMenu.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
}
