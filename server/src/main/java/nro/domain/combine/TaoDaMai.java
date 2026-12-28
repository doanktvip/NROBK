package nro.domain.combine;

import nro.consts.ConstNpc;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.item.ItemService;
import nro.domain.common.Service;
import nro.domain.player.system.Template;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 */

public class TaoDaMai {

    private static final String RECIPE_CODE = "tao_da_mai";
    private static final int GOLD_TAO_DA = 50_000_000;
    private static final int RATIO_TAO_DA = 100;
    private static final int ITEM_DUI_DUC_ID = 1438;
    private static final int ITEM_DA_MAI_ID = 1439;
    private static final int DEFAULT_REQUIRED_DUI_DUC = 5;

    public static void showInfoCombine(Player player) {
        int requiredQty = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, ITEM_DUI_DUC_ID, DEFAULT_REQUIRED_DUI_DUC);
        int failQty = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, ITEM_DUI_DUC_ID, requiredQty);
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_TAO_DA);
        float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_TAO_DA);

        if (player.combineNew.itemsCombine.size() == 1) {
            Item DuiDuc = player.combineNew.itemsCombine.get(0);
            if (DuiDuc.template.id == ITEM_DUI_DUC_ID && DuiDuc.quantity >= requiredQty) {
                player.combineNew.goldCombine = (int) Math.min(goldCost, Integer.MAX_VALUE);
                player.combineNew.ratioCombine = ratio;

                String npcSay = "|2|Tạo Đá Mài từ Dùi Đục\n";
                npcSay += "|2|Cần " + requiredQty + " Dùi Đục\n";
                npcSay += "|2|Tỉ lệ thành công: " + (int) ratio + "%\n";
                npcSay += "|2|Cần: " + Util.numberToMoney(goldCost) + " vàng\n";
                npcSay += "|7|Thất bại -" + failQty + " Dùi Đục\n";
                if (player.inventory.gold < goldCost) {
                    npcSay += "|7|Còn thiếu " + Util.powerToString(goldCost - player.inventory.gold) + " vàng\n";
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                            "Tạo đá Mài\n" + Util.numberToMoney(goldCost) + " vàng\n", "Từ chối");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Cần " + requiredQty + " Dùi Đục", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Cần " + requiredQty + " Dùi Đục", "Đóng");
        }
    }

    public static void CheTaoDuiDuc(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            long gold = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_TAO_DA);
            float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_TAO_DA);
            int requiredQty = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, ITEM_DUI_DUC_ID, DEFAULT_REQUIRED_DUI_DUC);
            int failQty = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, ITEM_DUI_DUC_ID, requiredQty);
            int resultQty = CombineRecipeResolver.resultQty(RECIPE_CODE, 1, ITEM_DA_MAI_ID, 1);

            if (player.inventory.gold < gold) {
                Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
                return;
            }

            Item DuiDuc = player.combineNew.itemsCombine.get(0);
            if (DuiDuc.template.id == ITEM_DUI_DUC_ID && DuiDuc.quantity >= requiredQty) {
                player.inventory.gold -= gold;
                if (Util.isTrue(ratio, 100)) {
                    InventoryService.gI().subQuantityItemsBag(player, DuiDuc, requiredQty);
                    Template.ItemTemplate daMaiTemplate = ItemService.gI().getTemplate(ITEM_DA_MAI_ID);
                    Item DaMai = new Item();
                    DaMai.template = daMaiTemplate;
                    DaMai.quantity = Math.max(1, resultQty);
                    InventoryService.gI().addItemBag(player, DaMai);
                    CombineService.gI().sendEffectSuccessCombine(player);
                } else {
                    if (failQty > 0) {
                        InventoryService.gI().subQuantityItemsBag(player, DuiDuc, failQty);
                    }
                    CombineService.gI().sendEffectFailCombine(player);
                }

                InventoryService.gI().sendItemBags(player);
                Service.gI().sendMoney(player);
                CombineService.gI().reOpenItemCombine(player);
            } else {
                Service.gI().sendThongBao(player, "Không đủ Dùi Đục tạo đá Mài");
            }
        }
    }
}
