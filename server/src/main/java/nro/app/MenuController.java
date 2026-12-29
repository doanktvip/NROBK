package nro.app;

import java.io.IOException;
import java.util.Objects;
import java.util.function.Consumer;
import nro.consts.ConstNpc;
import nro.domain.world.npc.ActiveMenu;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcManager;
import nro.network.MySession;
import nro.domain.player.Player;
import nro.domain.common.Service;
import nro.domain.trade.TransactionService;

/**
 *
 * @author By Mr Blue
 * 
 */

public class MenuController {

    private static MenuController instance;

    public static MenuController gI() {
        if (instance == null) {
            instance = new MenuController();
        }
        return instance;
    }

    public void openMenuNPC(MySession session, int idnpc, Player player) {
        if (player == null) {
            return;
        }
        TransactionService.gI().cancelTrade(player);
        Npc npc = null;
        if (idnpc == ConstNpc.LY_TIEU_NUONG) {
            npc = NpcManager.getNpc(ConstNpc.LY_TIEU_NUONG);
        } else if (player.zone == null || player.zone.map == null) {
            if (player.getSession() != null) {
                Service.gI().hideWaitDialog(player);
            }
            return;
        } else if (idnpc == ConstNpc.CALICK && player.zone.map.mapId != 102) {
            npc = NpcManager.getNpc(ConstNpc.CALICK);
        } else {
            npc = player.zone.map.getNpc(player, idnpc);
        }
        if (npc != null) {
            npc.openBaseMenu(player);
        } else if (player.getSession() != null) {
            Service.gI().hideWaitDialog(player);
        }
    }

    public void doSelectMenu(Player player, int npcId, int select) throws IOException {
        if (player == null) {
            return;
        }
        TransactionService.gI().cancelTrade(player);
        ActiveMenu active = (player.idMark != null) ? player.idMark.getActiveMenu() : null;
        if (active != null) {
            player.idMark.clearActiveMenu();
            if (active.matchesNpc(npcId)) {
                if (active.getSourceNpc() != null && !active.getSourceNpc().canOpenNpc(player)) {
                    return;
                }
                Consumer<Player> action = active.getAction(select);
                if (action != null) {
                    action.accept(player);
                }
                return;
            }
        }
        switch (npcId) {
            case ConstNpc.RONG_THIENG, ConstNpc.CON_MEO -> {
                Npc specialNpc = NpcManager.getNpc((byte) npcId);
                if (specialNpc != null) {
                    specialNpc.confirmMenu(player, select);
                }
            }
            default -> {
                Npc npc = null;
                if (npcId == ConstNpc.LY_TIEU_NUONG) {
                    npc = NpcManager.getNpc(ConstNpc.LY_TIEU_NUONG);
                } else if (player.zone != null && player.zone.map != null) {
                    if (npcId == ConstNpc.CALICK && player.zone.map.mapId != 102) {
                        npc = NpcManager.getNpc(ConstNpc.CALICK);
                    } else {
                        npc = player.zone.map.getNpc(player, npcId);
                    }
                }
                if (npc != null) {
                    npc.confirmMenu(player, select);
                } else if (player.getSession() != null) {
                    Service.gI().hideWaitDialog(player);
                }
            }
        }

    }
}
