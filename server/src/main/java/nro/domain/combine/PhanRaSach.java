package nro.domain.combine;

import nro.consts.ConstFont;
import nro.consts.ConstNpc;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.item.ItemService;
import nro.domain.common.Service;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 */

public class PhanRaSach {

    private static final String RECIPE_CODE = "phan_ra_sach";
    private static final long DEFAULT_GOLD_COST = 10_000_000L;
    private static final int ITEM_CUON_SACH_CU_ID = 1283;
    private static final int DEFAULT_RESULT_QTY = 5;

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() != 1) {
            Service.gI().sendDialogMessage(player, "Không tìm thấy vật phẩm");
            return;
        }
        Item sachTuyetKy = null;
        for (Item item : player.combineNew.itemsCombine) {
            if (item.isSachTuyetKy() || item.isSachTuyetKy2()) {
                sachTuyetKy = item;
            }
        }
        if (sachTuyetKy == null) {
            Service.gI().sendDialogMessage(player, "Không tìm thấy vật phẩm");
            return;
        }
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, DEFAULT_GOLD_COST);
        int resultQty = CombineRecipeResolver.resultQty(RECIPE_CODE, 1, ITEM_CUON_SACH_CU_ID, DEFAULT_RESULT_QTY);

        StringBuilder text = new StringBuilder();
        text.append(ConstFont.BOLD_BLUE).append("Phân rã sách\n");
        text.append(ConstFont.BOLD_BLUE).append("Nhận lại ").append(resultQty).append(" cuốn sách cũ\n");
        text.append(player.inventory.gold >= goldCost ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED)
                .append("Phí rã ").append(Util.numberToMoney(goldCost)).append(" vàng");
        if (player.inventory.gold < goldCost) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, text.toString(),
                    "Còn thiếu\n" + Util.numberToMoney(goldCost - player.inventory.gold) + " vàng");
            return;
        }
        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, text.toString(),
                "Đồng ý", "Từ chối");
    }

    public static void phanRaSach(Player player) {
        if (player.combineNew.itemsCombine.size() != 1) {
            return;
        }
        Item sachTuyetKy = null;
        for (Item item : player.combineNew.itemsCombine) {
            if (item.isSachTuyetKy() || item.isSachTuyetKy2()) {
                sachTuyetKy = item;
            }
        }
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, DEFAULT_GOLD_COST);
        int resultQty = CombineRecipeResolver.resultQty(RECIPE_CODE, 1, ITEM_CUON_SACH_CU_ID, DEFAULT_RESULT_QTY);
        if (sachTuyetKy == null || player.inventory.gold < goldCost) {
            return;
        }
        player.inventory.gold -= goldCost;
        InventoryService.gI().subQuantityItemsBag(player, sachTuyetKy, 1);
        Item cuonSachCu = ItemService.gI().createNewItem((short) ITEM_CUON_SACH_CU_ID, Math.max(1, resultQty));
        cuonSachCu.itemOptions.add(new Item.ItemOption(30, 0));
        InventoryService.gI().addItemBag(player, cuonSachCu);
        CombineService.gI().sendEffectSuccessCombine(player);
        Service.gI().sendMoney(player);
        InventoryService.gI().sendItemBags(player);
        CombineService.gI().reOpenItemCombine(player);
    }
}
