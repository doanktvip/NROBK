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

public class NangCapSachTuyetKy {

    private static final String RECIPE_CODE = "nang_cap_sach_tuyet_ky_c2";
    private static final int KIM_BAM_GIAY_ID = 1285;
    private static final int REQUIRED_KIM_BAM_GIAY_QUANTITY = 10;
    private static final int SUCCESS_RATE_PERCENT = 10;

    public static void showInfoCombine(Player player) {
        if (!hasRequiredItems(player)) {
            Service.gI().sendDialogMessage(player, "Cần Sách Tuyệt Kỹ 1 và 10 Kìm bấm giấy.");
            return;
        }

        Item sachTuyetKy = null;
        Item kimBamGiay = null;

        for (Item item : player.combineNew.itemsCombine) {
            if (item.isSachTuyetKy()) {
                sachTuyetKy = item;
            } else if (item.template.id == KIM_BAM_GIAY_ID) {
                kimBamGiay = item;
            }
        }

        if (sachTuyetKy == null || kimBamGiay == null) {
            Service.gI().sendDialogMessage(player, "Cần Sách Tuyệt Kỹ 1 và 10 Kìm bấm giấy.");
            return;
        }

        int reqKim = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, KIM_BAM_GIAY_ID, REQUIRED_KIM_BAM_GIAY_QUANTITY);
        int failKim = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, KIM_BAM_GIAY_ID, reqKim);
        int ratio = (int) CombineRecipeResolver.successRate(RECIPE_CODE, 1, SUCCESS_RATE_PERCENT);

        String statusColor = kimBamGiay.quantity >= reqKim ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED;
        String message = String.format(
            "%sNâng cấp sách tuyệt kỹ\n%sCần %d Kìm bấm giấy\n%sTỉ lệ thành công: %d%%\n%sNâng cấp thất bại sẽ mất %d Kìm bấm giấy",
            ConstFont.BOLD_BLUE, statusColor, reqKim, ConstFont.BOLD_BLUE, ratio, ConstFont.BOLD_BLUE, failKim
        );

        if (kimBamGiay.quantity < reqKim) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, message,
                    String.format("Còn thiếu\n%d Kìm bấm giấy", reqKim - kimBamGiay.quantity));
            return;
        }

        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, message,
                "Nâng cấp", "Từ chối");
    }

    public static void nangCapSachTuyetKy(Player player) {
        if (!hasRequiredItems(player)) {
            return;
        }

        Item sachTuyetKy = null;
        Item kimBamGiay = null;

        for (Item item : player.combineNew.itemsCombine) {
            if (item.isSachTuyetKy()) {
                sachTuyetKy = item;
            } else if (item.template.id == KIM_BAM_GIAY_ID) {
                kimBamGiay = item;
            }
        }

        if (sachTuyetKy == null || kimBamGiay == null) {
            return;
        }

        int reqKim = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, KIM_BAM_GIAY_ID, REQUIRED_KIM_BAM_GIAY_QUANTITY);
        int failKim = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, KIM_BAM_GIAY_ID, reqKim);
        float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, SUCCESS_RATE_PERCENT);
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, 0L);
        if (kimBamGiay.quantity < reqKim || player.inventory.gold < goldCost) {
            return;
        }
        if (goldCost > 0) {
            player.inventory.gold -= goldCost;
        }

        if (Util.isTrue(ratio, 100)) {
            switch (sachTuyetKy.template.id) {
                case 1044 -> sachTuyetKy.template = ItemService.gI().getTemplate(1278);
                case 1211 -> sachTuyetKy.template = ItemService.gI().getTemplate(1279);
                case 1212 -> sachTuyetKy.template = ItemService.gI().getTemplate(1280);
            }
            InventoryService.gI().subQuantityItemsBag(player, kimBamGiay, reqKim);
            CombineService.gI().sendEffectSuccessCombine(player);
        } else {
            InventoryService.gI().subQuantityItemsBag(player, kimBamGiay, failKim);
            CombineService.gI().sendEffectFailCombine(player);
        }

        if (goldCost > 0) {
            Service.gI().sendMoney(player);
        }
        InventoryService.gI().sendItemBags(player);
        CombineService.gI().reOpenItemCombine(player);
    }

    private static boolean hasRequiredItems(Player player) {
        if (player.combineNew.itemsCombine.size() != 2) {
            return false;
        }

        boolean hasSachTuyetKy = false;
        boolean hasKimBamGiay = false;

        for (Item item : player.combineNew.itemsCombine) {
            if (item.isSachTuyetKy()) {
                hasSachTuyetKy = true;
            } else if (item.template.id == KIM_BAM_GIAY_ID && item.quantity >= REQUIRED_KIM_BAM_GIAY_QUANTITY) {
                hasKimBamGiay = true;
            }
        }

        return hasSachTuyetKy && hasKimBamGiay;
    }
}