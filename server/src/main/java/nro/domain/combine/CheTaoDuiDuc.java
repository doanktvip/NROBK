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

public class CheTaoDuiDuc {

    private static final String RECIPE_CODE = "che_tao_dui_duc";
    private static final int GOLD_TAO_DA = 50_000_000;
    private static final int RATIO_TAO_DA = 100;
    private static final int ITEM_HEMATITE_ID = 1423;
    private static final int ITEM_DUI_DUC_ID = 1438;
    private static final int DEFAULT_REQUIRED_HEMATITE = 5;

    public static void showInfoCombine(Player player) {
        int requiredQty = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, ITEM_HEMATITE_ID, DEFAULT_REQUIRED_HEMATITE);
        int failQty = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, ITEM_HEMATITE_ID, requiredQty);
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_TAO_DA);
        float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_TAO_DA);

        if (player.combineNew.itemsCombine.size() == 1) {
            Item Hematite = player.combineNew.itemsCombine.get(0);
            if (Hematite.template.id == ITEM_HEMATITE_ID && Hematite.quantity >= requiredQty) {
                player.combineNew.goldCombine = (int) Math.min(goldCost, Integer.MAX_VALUE);
                player.combineNew.ratioCombine = ratio;

                String npcSay = "|2|Tạo Dùi Đục từ Đá Hematite\n";
                npcSay += "|2|Cần " + requiredQty + " viên Hematite\n";
                npcSay += "|2|Tỉ lệ thành công: " + (int) ratio + "%\n";
                npcSay += "|2|Cần: " + Util.numberToMoney(goldCost) + " vàng\n";
                npcSay += "|7|Thất bại -" + failQty + " đá Hematite\n";

                if (player.inventory.gold < goldCost) {
                    npcSay += "|7|Còn thiếu " + Util.powerToString(goldCost - player.inventory.gold) + " vàng\n";
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                            "Tạo đá Dùi Đục\n" + Util.numberToMoney(goldCost) + " vàng\n", "Từ chối");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Cần " + requiredQty + " Viên Đá Hematite", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Cần " + requiredQty + " Viên Đá Hematite", "Đóng");
        }
    }

    public static void CheTaoDuiDuc(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            long gold = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_TAO_DA);
            float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_TAO_DA);
            int requiredQty = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, ITEM_HEMATITE_ID, DEFAULT_REQUIRED_HEMATITE);
            int failQty = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, ITEM_HEMATITE_ID, requiredQty);
            int resultQty = CombineRecipeResolver.resultQty(RECIPE_CODE, 1, ITEM_DUI_DUC_ID, 1);

            if (player.inventory.gold < gold) {
                Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
                return;
            }

            Item Hematite = player.combineNew.itemsCombine.get(0);
            if (Hematite.template.id == ITEM_HEMATITE_ID && Hematite.quantity >= requiredQty) {
                player.inventory.gold -= gold;
                if (Util.isTrue(ratio, 100)) {
                    InventoryService.gI().subQuantityItemsBag(player, Hematite, requiredQty);
                    Template.ItemTemplate duiDucTemplate = ItemService.gI().getTemplate(ITEM_DUI_DUC_ID);
                    Item DuiDuc = new Item();
                    DuiDuc.template = duiDucTemplate;
                    DuiDuc.quantity = Math.max(1, resultQty);
                    InventoryService.gI().addItemBag(player, DuiDuc);
                    CombineService.gI().sendEffectSuccessCombine(player);
                } else {
                    if (failQty > 0) {
                        InventoryService.gI().subQuantityItemsBag(player, Hematite, failQty);
                    }
                    CombineService.gI().sendEffectFailCombine(player);
                }

                InventoryService.gI().sendItemBags(player);
                Service.gI().sendMoney(player);
                CombineService.gI().reOpenItemCombine(player);
            } else {
                Service.gI().sendThongBao(player, "Không đủ đá Hematite để tạo Dùi Đục");
            }
        }
    }
}
