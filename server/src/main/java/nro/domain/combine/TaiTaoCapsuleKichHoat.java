package nro.domain.combine;

import nro.consts.ConstNpc;
import nro.domain.item.Item;
import java.util.ArrayList;
import java.util.List;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.item.ItemService;
import nro.domain.common.Service;
import nro.utils.Util;

/**
 *
 * @author MrBlue
 */
public class TaiTaoCapsuleKichHoat {

    private static final String RECIPE_CODE = "tai_tao_capsule_kich_hoat";
    private static final long GOLD_TAI_TAO = 2_000_000_000L;
    private static final float RATIO_TAI_TAO = 100f;

    private static final int KHOANG_TAI_CHE_ID = 1656;
    private static final int CAPSULE_ID = 1634;
    private static final int CAPSULE_KICH_HOAT_ID = 1655;

    private static final int REQUIRED_KHOANG = 3;
    private static final int REQUIRED_CAPSULE = 1;

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.isEmpty()) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cần đặt đủ vật phẩm!", "Đóng");
            return;
        }

        int reqKhoang = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, KHOANG_TAI_CHE_ID, REQUIRED_KHOANG);
        int reqCapsule = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, CAPSULE_ID, REQUIRED_CAPSULE);
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_TAI_TAO);
        float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_TAI_TAO);

        int countKhoang = 0;
        int countVatLieu2 = 0;

        for (Item item : player.combineNew.itemsCombine) {
            if (item.template.id == KHOANG_TAI_CHE_ID) {
                countKhoang += item.quantity;
            } else if (item.template.id == CAPSULE_ID) {
                countVatLieu2 += item.quantity;
            }
        }

        if (countKhoang < reqKhoang || countVatLieu2 < reqCapsule) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Thiếu vật phẩm cần thiết!\n"
                    + "- Cần: " + reqKhoang + " Khoáng tái chế\n"
                    + "- Cần: " + reqCapsule + " Capsule Vỡ", "Đóng");
            return;
        }

        player.combineNew.goldCombine = (int) Math.min(goldCost, Integer.MAX_VALUE);
        player.combineNew.ratioCombine = ratio;

        String npcSay = "|2|Tỉ lệ thành công: " + (int) ratio + "%\n"
                + "|2|Cần: " + reqKhoang + " Khoáng tái chế\n"
                + "|2|Cần: " + reqCapsule + " Capsule Vỡ\n"
                + "|2|Cần: " + Util.numberToMoney(goldCost) + " vàng\n";

        if (player.inventory.gold < goldCost) {
            npcSay += "|7|Còn thiếu " + Util.powerToString(goldCost - player.inventory.gold) + " vàng\n";
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                    "Tái tạo\n" + Util.numberToMoney(goldCost) + " vàng", "Từ chối");
        }
    }

    public static void thucHienTaiTao(Player player) {
        if (player.combineNew.itemsCombine.isEmpty()) {
            Service.gI().sendThongBao(player, "Cần đặt đủ vật phẩm!");
            return;
        }

        int reqKhoang = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, KHOANG_TAI_CHE_ID, REQUIRED_KHOANG);
        int reqCapsule = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, CAPSULE_ID, REQUIRED_CAPSULE);
        int failKhoang = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, KHOANG_TAI_CHE_ID, reqKhoang);
        int failCapsule = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, CAPSULE_ID, reqCapsule);
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_TAI_TAO);
        float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_TAI_TAO);
        int resultQty = Math.max(1, CombineRecipeResolver.resultQty(RECIPE_CODE, 1, CAPSULE_KICH_HOAT_ID, 1));

        int countKhoang = 0;
        int countCapsule = 0;

        for (Item item : player.combineNew.itemsCombine) {
            if (item.template.id == KHOANG_TAI_CHE_ID) {
                countKhoang += item.quantity;
            } else if (item.template.id == CAPSULE_ID) {
                countCapsule += item.quantity;
            }
        }

        if (countKhoang < reqKhoang || countCapsule < reqCapsule) {
            Service.gI().sendThongBao(player, "Không đủ vật phẩm cần thiết để tái tạo!");
            return;
        }

        if (player.inventory.gold < goldCost) {
            Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện!");
            return;
        }

        player.inventory.gold -= goldCost;

        if (Util.isTrue(ratio, 100)) {
            removeItem(player, KHOANG_TAI_CHE_ID, reqKhoang);
            removeItem(player, CAPSULE_ID, reqCapsule);
            Item newItem = new Item();
            newItem.template = ItemService.gI().getTemplate(CAPSULE_KICH_HOAT_ID);
            newItem.quantity = resultQty;
            InventoryService.gI().addItemBag(player, newItem);

            CombineService.gI().sendEffectSuccessCombine(player);
            Service.gI().sendThongBao(player, "Tái tạo thành công!");
        } else {
            if (failKhoang > 0) {
                removeItem(player, KHOANG_TAI_CHE_ID, failKhoang);
            }
            if (failCapsule > 0) {
                removeItem(player, CAPSULE_ID, failCapsule);
            }
            CombineService.gI().sendEffectFailCombine(player);
            Service.gI().sendThongBao(player, "Tái tạo thất bại!");
        }

        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        CombineService.gI().reOpenItemCombine(player);
    }

    private static void removeItem(Player player, int itemId, int quantityToRemove) {
        List<Item> items = new ArrayList<>(player.combineNew.itemsCombine);
        for (Item item : items) {
            if (item != null && item.template != null && quantityToRemove > 0) {
                if (item.template.id == itemId) {
                    int remove = Math.min(item.quantity, quantityToRemove);
                    InventoryService.gI().subQuantityItemsBag(player, item, remove);
                    quantityToRemove -= remove;
                }
            }
        }
    }

}
