package nro.domain.world.npc.scripts;

import nro.domain.player.Player;
import nro.domain.task.TaskService;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcMenu;
import nro.domain.world.npc.NpcService;

/**
 * Lớp nền tập trung cho bộ 3 NPC shop hành tinh ({@link Bulma}, {@link Dende}, {@link Appule}),
 * áp dụng đồng nhất cho cả 3 làng khởi đầu và Siêu Thị (map 84).
 */
public abstract class PlanetShopNpc extends Npc {

    protected PlanetShopNpc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    protected abstract byte getAllowedGender();

    protected abstract String getShopTag();

    protected abstract String getGreetingText();

    protected abstract String getWrongGenderText();

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
            return;
        }
        if (player.gender != getAllowedGender()) {
            NpcService.gI().createTutorial(player, tempId, this.avartar, getWrongGenderText());
            return;
        }
        boolean hasSoldItems = player.inventory != null
                && player.inventory.itemsDaBan != null
                && !player.inventory.itemsDaBan.isEmpty();
        NpcMenu.of(this, getGreetingText())
                .addShop("Cửa\nhàng", getShopTag(), true)
                .addShopIf(hasSoldItems, "Mua lại vật phẩm đã bán", "ITEMS_DABAN", true)
                .send(player);
    }

    @Override
    public void confirmMenu(Player player, int select) {
        // Toàn bộ menu chạy qua NpcMenu / ActiveMenu
    }
}
