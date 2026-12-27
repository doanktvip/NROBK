package nro.domain.combine;

import nro.consts.ConstNpc;
import nro.domain.common.Service;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.item.ItemService;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 */

public class NhapNgocRong {

    private static final String RECIPE_CODE = "nhap_ngoc_rong";
    private static final String RECIPE_CODE_BLACK = "nhap_ngoc_rong_den";

    private static boolean isNormalDragonBall(int id) {
        return id > 14 && id <= 20;
    }

    private static boolean isBlackDragonBall(int id) {
        return id > 372 && id <= 378 && CombineRecipeResolver.findByCode(RECIPE_CODE_BLACK) != null;
    }

    private static String recipeCodeFor(int itemId) {
        return isBlackDragonBall(itemId) ? RECIPE_CODE_BLACK : RECIPE_CODE;
    }

    private static int tierFor(int itemId) {
        if (isNormalDragonBall(itemId)) {
            return 21 - itemId;
        }
        if (isBlackDragonBall(itemId)) {
            return 379 - itemId;
        }
        return 1;
    }

    public static void showInfoCombine(Player player) {
        if (InventoryService.gI().getCountEmptyBag(player) > 0) {
            if (player.combineNew.itemsCombine.size() == 1) {
                Item item = player.combineNew.itemsCombine.get(0);
                if (item != null && item.isNotNullItem()
                        && (isNormalDragonBall(item.template.id) || isBlackDragonBall(item.template.id))) {
                    String code = recipeCodeFor(item.template.id);
                    int tier = tierFor(item.template.id);
                    int reqQty = CombineRecipeResolver.materialQty(code, tier, item.template.id, 7);
                    long goldCost = CombineRecipeResolver.goldCost(code, tier, 0L);
                    float ratio = CombineRecipeResolver.successRate(code, tier, 100f);
                    if (item.quantity >= reqQty) {
                        player.combineNew.goldCombine = (int) goldCost;
                        player.combineNew.ratioCombine = ratio;
                        String npcSay = "|2|Con có muốn biến " + reqQty + " " + item.template.name + " thành\n"
                                + "1 viên " + ItemService.gI().getTemplate((short) (item.template.id - 1)).name + "\n"
                                + "|7|Cần " + reqQty + " " + item.template.name;
                        if (goldCost > 0) {
                            npcSay += "\n|2|Cần " + Util.numberToMoney(goldCost) + " vàng";
                        }
                        if (ratio < 100f) {
                            npcSay += "\n|2|Tỉ lệ thành công: " + (int) ratio + "%";
                        }
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay, "Làm phép", "Từ chối");
                        return;
                    }
                }
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cần 7 viên ngọc rồng 2 sao trở lên", "Đóng");
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cần 7 viên ngọc rồng 2 sao trở lên", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Hành trang cần ít nhất 1 chỗ trống", "Đóng");
        }
    }

    public static void nhapNgocRong(Player player) {
        if (InventoryService.gI().getCountEmptyBag(player) > 0) {
            if (!player.combineNew.itemsCombine.isEmpty()) {
                Item item = player.combineNew.itemsCombine.get(0);
                if (item != null && item.isNotNullItem()
                        && (isNormalDragonBall(item.template.id) || isBlackDragonBall(item.template.id))) {
                    String code = recipeCodeFor(item.template.id);
                    int tier = tierFor(item.template.id);
                    int reqQty = CombineRecipeResolver.materialQty(code, tier, item.template.id, 7);
                    long goldCost = CombineRecipeResolver.goldCost(code, tier, 0L);
                    float ratio = CombineRecipeResolver.successRate(code, tier, 100f);
                    if (item.quantity < reqQty) {
                        return;
                    }
                    if (player.inventory.gold < goldCost) {
                        Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
                        return;
                    }
                    if (goldCost > 0) {
                        player.inventory.gold -= goldCost;
                    }
                    if (ratio >= 100f || Util.isTrue(ratio, 100)) {
                        CombineService.gI().sendEffectCombineDB(player, item.template.iconID);
                        Item nr = ItemService.gI().createNewItem((short) (item.template.id - 1));
                        InventoryService.gI().addItemBag(player, nr);
                        InventoryService.gI().subQuantityItemsBag(player, item, reqQty);
                    } else {
                        int failQty = CombineRecipeResolver.materialFailQty(code, tier, item.template.id, 1);
                        InventoryService.gI().subQuantityItemsBag(player, item, failQty);
                        CombineService.gI().sendEffectFailCombine(player);
                    }
                    InventoryService.gI().sendItemBags(player);
                    if (goldCost > 0) {
                        Service.gI().sendMoney(player);
                    }
                    CombineService.gI().reOpenItemCombine(player);
                }
            }
        }
    }

}
