package nro.domain.combine;

import nro.consts.ConstFont;
import nro.consts.ConstNpc;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.item.ItemService;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.utils.Util;
/**
 *
 * @author By Mr Blue
 */

public class CheTaoCuonSachCu {

    private static final String RECIPE_CODE = "che_tao_cuon_sach_cu";
    private static final int TRANG_SACH_CU_ID = 1281;
    private static final int BIA_SACH_ID = 1282;
    private static final int CUON_SACH_CU_ID = 1283;
    private static final int REQUIRED_TRANG_SACH_CU = 9999;
    private static final int REQUIRED_BIA_SACH = 1;
    private static final int SUCCESS_RATE_PERCENT = 20;
    private static final int TRANG_SACH_CU_LOSS_ON_FAIL = 99;

    public static void showCombine(Player player) {
        int reqTrang = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, TRANG_SACH_CU_ID, REQUIRED_TRANG_SACH_CU);
        int reqBia = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, BIA_SACH_ID, REQUIRED_BIA_SACH);
        int failTrang = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, TRANG_SACH_CU_ID, TRANG_SACH_CU_LOSS_ON_FAIL);
        int ratio = (int) CombineRecipeResolver.successRate(RECIPE_CODE, 1, SUCCESS_RATE_PERCENT);

        int quantityTrangSachCu = getItemQuantity(player, TRANG_SACH_CU_ID);
        int quantityBiaSach = getItemQuantity(player, BIA_SACH_ID);

        StringBuilder text = new StringBuilder()
            .append(ConstFont.BOLD_GREEN).append("Chế tạo Cuốn sách cũ\n")
            .append(formatRequirement("Trang sách cũ", quantityTrangSachCu, reqTrang))
            .append(formatRequirement("Bìa sách", quantityBiaSach, reqBia))
            .append(formatSuccessRate(quantityTrangSachCu >= reqTrang && quantityBiaSach >= reqBia, ratio))
            .append(ConstFont.BOLD_RED).append("Thất bại mất ").append(failTrang).append(" trang sách và ").append(reqBia).append(" bìa sách");

        int menuType = (quantityTrangSachCu >= reqTrang && quantityBiaSach >= reqBia)
            ? ConstNpc.DONG_THANH_SACH_CU
            : ConstNpc.IGNORE_MENU;

        CombineService.gI().baHatMit.createOtherMenu(player, menuType, text.toString(), "Đồng ý", "Từ chối");
    }

    public static void cheTaoCuonSachCu(Player player) {
        if (!hasSufficientSpace(player)) {
            Service.gI().sendThongBao(player, "Cần 1 ô trống trong hành trang.");
            return;
        }

        int reqTrang = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, TRANG_SACH_CU_ID, REQUIRED_TRANG_SACH_CU);
        int reqBia = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, BIA_SACH_ID, REQUIRED_BIA_SACH);
        int failTrang = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, TRANG_SACH_CU_ID, TRANG_SACH_CU_LOSS_ON_FAIL);
        float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, SUCCESS_RATE_PERCENT);

        Item trangSachCu = InventoryService.gI().findItemBag(player, TRANG_SACH_CU_ID);
        Item biaSach = InventoryService.gI().findItemBag(player, BIA_SACH_ID);

        if (trangSachCu == null || biaSach == null || trangSachCu.quantity < reqTrang || biaSach.quantity < reqBia) {
            return;
        }

        CombineService.gI().sendAddItemCombine(player, ConstNpc.BA_HAT_MIT, trangSachCu, biaSach);

        if (Util.isTrue(ratio, 100)) {
            processSuccess(player, trangSachCu, biaSach, reqTrang, reqBia);
        } else {
            processFailure(player, trangSachCu, biaSach, failTrang, reqBia);
        }
    }

    private static int getItemQuantity(Player player, int itemId) {
        Item item = InventoryService.gI().findItemBag(player, itemId);
        return item != null ? item.quantity : 0;
    }

    private static String formatRequirement(String itemName, int currentQuantity, int requiredQuantity) {
        String color = currentQuantity >= requiredQuantity ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED;
        return String.format("%s%s %d/%d\n", color, itemName, currentQuantity, requiredQuantity);
    }

    private static String formatSuccessRate(boolean canCombine, int ratio) {
        String color = canCombine ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED;
        return String.format("%sTỉ lệ thành công: %d%%\n", color, ratio);
    }

    private static boolean hasSufficientSpace(Player player) {
        return InventoryService.gI().getCountEmptyBag(player) > 0 || InventoryService.gI().findItemBag(player, CUON_SACH_CU_ID) != null;
    }

    private static void processSuccess(Player player, Item trangSachCu, Item biaSach, int reqTrang, int reqBia) {
        InventoryService.gI().subQuantityItemsBag(player, trangSachCu, reqTrang);
        InventoryService.gI().subQuantityItemsBag(player, biaSach, reqBia);

        Item cuonSachCu = ItemService.gI().createNewItem((short) CUON_SACH_CU_ID);
        cuonSachCu.itemOptions.add(new Item.ItemOption(30, 0));
        InventoryService.gI().addItemBag(player, cuonSachCu);

        CombineService.gI().sendEffSuccessVip(player, cuonSachCu.template.iconID);
        Util.setTimeout(() -> {
            Service.gI().sendServerMessage(player, "Bạn nhận được " + cuonSachCu.template.name);
            CombineService.gI().baHatMit.npcChat(player, "Chúc mừng con nhé");
        }, 2000);
    }

    private static void processFailure(Player player, Item trangSachCu, Item biaSach, int failTrang, int reqBia) {
        InventoryService.gI().subQuantityItemsBag(player, trangSachCu, failTrang);
        InventoryService.gI().subQuantityItemsBag(player, biaSach, reqBia);

        CombineService.gI().sendEffFailVip(player);
        Util.setTimeout(() -> {
            CombineService.gI().baHatMit.npcChat(player, "Chúc con may mắn lần sau, đừng buồn con nhé");
        }, 2000);
    }
}