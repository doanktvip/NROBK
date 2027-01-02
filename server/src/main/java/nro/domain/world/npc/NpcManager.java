package nro.domain.world.npc;

import java.util.ArrayList;
import java.util.List;
import nro.app.Manager;
import nro.consts.ConstNpc;
import nro.domain.player.Player;
import nro.domain.player.system.Template;
import nro.domain.task.TaskService;

public class NpcManager {

    public static Template.NpcTemplate getTemplateById(int tempId) {
        for (int i = 0; i < Manager.NPC_TEMPLATES.size(); i++) {
            Template.NpcTemplate tpl = Manager.NPC_TEMPLATES.get(i);
            if (tpl != null && tpl.id == tempId) {
                return tpl;
            }
        }
        return null;
    }

    public static Npc getByIdAndMap(int id, int mapId) {
        for (Npc npc : Manager.NPCS) {
            if (npc != null && npc.tempId == id && npc.mapId == mapId) {
                return npc;
            }
        }
        return null;
    }

    public static Npc getNpc(byte tempId) {
        for (Npc npc : Manager.NPCS) {
            if (npc != null && npc.tempId == tempId) {
                return npc;
            }
        }
        return null;
    }

    public static List<Npc> getNpcsByMapPlayer(Player player) {
        List<Npc> list = new ArrayList<>();
        if (player != null && player.zone != null && player.zone.map != null) {
            for (Npc npc : player.zone.map.npcs) {
                if (npc == null || !npc.isActiveForEvent()) {
                    continue;
                }
                // Điều kiện loại trừ NPC QUẢ TRỨNG
                if (npc.tempId == ConstNpc.QUA_TRUNG && player.mabuEgg == null && player.zone.map.mapId == (21 + player.gender)) {
                    continue;
                }
                // Điều kiện loại trừ NPC dưa hấu
                if (npc.tempId == ConstNpc.DUA_HAU && player.DuaHauEgg == null && player.zone.map.mapId == (21 + player.gender)) {
                    continue;
                }
                // Điều kiện loại trừ NPC Trứng Linh Thú (chỉ chủ trứng mới thấy ở Siêu Thị)
                if (npc.tempId == ConstNpc.TRUNG_LINH_THU && player.linhThuEgg == null && player.zone.map.mapId == LinhThuEgg.MAP_ID) {
                    continue;
                }
                // Điều kiện loại trừ NPC shop hành tinh (Bulma, Dende, Appule) cho đến NV #5 Bước 2 (Nói chuyện với {shop_npc})
                else if ((npc.tempId == ConstNpc.BUNMA || npc.tempId == ConstNpc.DENDE || npc.tempId == ConstNpc.APPULE)
                        && !TaskService.gI().hasReachedTaskStep(player, "MAIN_05_RESCUE", 2)) {
                    continue;
                }
                // Điều kiện loại trừ NPC CALICK dựa vào nhiệm vụ
                else if (npc.tempId == ConstNpc.CALICK && !TaskService.gI().hasReachedTaskCode(player, "MAIN_26_FUTURE_TRUNKS")) {
                    continue;
                }
                // Điều kiện loại trừ NPC QUOC_VUONG nếu sức mạnh của người chơi nhỏ hơn 17 tỷ
                else if (npc.tempId == ConstNpc.QUOC_VUONG && player.nPoint.power < 17000000000L) {
                    continue;
                }
                list.add(npc);
            }
        }
        return list;
    }
}
