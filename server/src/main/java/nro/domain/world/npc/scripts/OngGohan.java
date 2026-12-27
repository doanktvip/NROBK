package nro.domain.world.npc.scripts;

import nro.consts.ConstNpc;
import nro.db.repository.server.PlayerRepository;
import nro.domain.item.Item;
import nro.domain.world.npc.NpcService;
import nro.domain.world.npc.Npc;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.item.ItemService;
import nro.domain.player.PetService;
import nro.domain.common.Service;
import nro.domain.task.TaskService;
import nro.domain.trade.Input;
import nro.domain.shop.ShopService;
import nro.utils.Util;

public class OngGohan extends Npc {

    public OngGohan(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (!TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
                NpcService.gI().createTutorial(player, tempId, this.avartar,
                        "Con cố gắng theo Quy Lão Kame học thành tài, đừng lo lắng cho ta.");
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (player.idMark.isBaseMenu()) {
                switch (select) {
                    case 0 -> {

                    }
                }
            }
        }
    }
}
