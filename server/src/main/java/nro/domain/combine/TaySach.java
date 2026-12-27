package nro.domain.combine;

import nro.consts.ConstFont;
import nro.consts.ConstNpc;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 */
public class TaySach {

    private static final String RECIPE_CODE_C1 = "tay_sach_tuyet_ky_c1";
    private static final String RECIPE_CODE_C2 = "tay_sach_tuyet_ky_c2";

    private static String recipeCodeFor(Item sachTuyetKy) {
        return sachTuyetKy.isSachTuyetKy2() ? RECIPE_CODE_C2 : RECIPE_CODE_C1;
    }

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() != 1) {
            Service.gI().sendDialogMessage(player, "Cần Sách Tuyệt Kỹ để tẩy.");
            return;
        }
        Item sachTuyetKy = player.combineNew.itemsCombine.get(0);
        if (sachTuyetKy == null || (!sachTuyetKy.isSachTuyetKy() && !sachTuyetKy.isSachTuyetKy2())) {
            Service.gI().sendDialogMessage(player, "Cần Sách Tuyệt Kỹ để tẩy.");
            return;
        }
        String code = recipeCodeFor(sachTuyetKy);
        long goldCost = CombineRecipeResolver.goldCost(code, 1, 0L);
        String msg = ConstFont.BOLD_BLUE + "Tẩy Sách Tuyệt Kỹ ?";
        if (goldCost > 0) {
            msg += "\nCần " + Util.numberToMoney(goldCost) + " vàng";
        }
        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, msg, "Đồng ý", "Từ chối");
    }

    public static void taySach(Player player) {
        if (player.combineNew.itemsCombine.size() != 1) {
            return;
        }
        Item sachTuyetKy = player.combineNew.itemsCombine.get(0);
        if (sachTuyetKy == null || (!sachTuyetKy.isSachTuyetKy() && !sachTuyetKy.isSachTuyetKy2())) {
            return;
        }
        if (sachTuyetKy.getOptionParam(219) <= 0 || sachTuyetKy.isHaveOption(217)) {
            Service.gI().sendServerMessage(player, "Không thể thực hiện");
            return;
        }
        String code = recipeCodeFor(sachTuyetKy);
        long goldCost = CombineRecipeResolver.goldCost(code, 1, 0L);
        if (player.inventory.gold < goldCost) {
            Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
            return;
        }
        if (goldCost > 0) {
            player.inventory.gold -= goldCost;
        }
        for (int i = 0; i < sachTuyetKy.itemOptions.size(); i++) {
            Item.ItemOption io = sachTuyetKy.itemOptions.get(i);
            if (io.optionTemplate.id == 21) {
                break;
            }
            sachTuyetKy.itemOptions.set(i, new Item.ItemOption(217, 0));
        }
        sachTuyetKy.subOptionParam(219, 1);
        CombineService.gI().sendEffectSuccessCombine(player);
        if (goldCost > 0) {
            Service.gI().sendMoney(player);
        }
        InventoryService.gI().sendItemBags(player);
        CombineService.gI().reOpenItemCombine(player);
    }

}
