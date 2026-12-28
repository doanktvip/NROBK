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

public class TaoDaHematite {

    private static final String RECIPE_CODE = "tao_da_hematite";
    private static final String MATERIAL_GROUP = "sao_pha_le_c1";
    private static final int GOLD_TAO_DA = 50_000_000;
    private static final int RATIO_TAO_DA = 100;
    private static final int ITEM_HEMATITE_ID = 1423;
    private static final int DEFAULT_REQUIRED_SAO = 5;

    public static void showInfoCombine(Player player) {
        int requiredQty = CombineRecipeResolver.materialGroupQty(RECIPE_CODE, 1, MATERIAL_GROUP, DEFAULT_REQUIRED_SAO);
        int failQty = CombineRecipeResolver.materialGroupFailQty(RECIPE_CODE, 1, MATERIAL_GROUP, requiredQty);
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_TAO_DA);
        float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_TAO_DA);

        if (player.combineNew.itemsCombine.size() == 1) {
            Item saoPhaLe = player.combineNew.itemsCombine.get(0);
            if (saoPhaLe.template.id >= 441 && saoPhaLe.template.id <= 447 && saoPhaLe.quantity >= requiredQty) {
                player.combineNew.goldCombine = (int) Math.min(goldCost, Integer.MAX_VALUE);
                player.combineNew.ratioCombine = ratio;

                String npcSay = "|2|Tạo đá Hematite từ sao pha lê\n";
                npcSay += "|2|Cần " + requiredQty + " sao pha lê Cấp 2\n";
                npcSay += "|2|Tỉ lệ thành công: " + (int) ratio + "%\n";
                npcSay += "|2|Cần: " + Util.numberToMoney(goldCost) + " vàng\n";
                npcSay += "|7|Thất bại -" + failQty + " sao pha lê\n";

                if (player.inventory.gold < goldCost) {
                    npcSay += "|7|Còn thiếu " + Util.powerToString(goldCost - player.inventory.gold) + " vàng\n";
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                            "Tạo đá Hematite\n" + Util.numberToMoney(goldCost) + " vàng\n", "Từ chối");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Cần " + requiredQty + " sao pha lê Cấp 2", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Cần " + requiredQty + " sao pha lê Cấp 2", "Đóng");
        }
    }

    public static void taoDaHematite(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            long gold = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_TAO_DA);
            float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_TAO_DA);
            int requiredQty = CombineRecipeResolver.materialGroupQty(RECIPE_CODE, 1, MATERIAL_GROUP, DEFAULT_REQUIRED_SAO);
            int failQty = CombineRecipeResolver.materialGroupFailQty(RECIPE_CODE, 1, MATERIAL_GROUP, requiredQty);
            int resultQty = CombineRecipeResolver.resultQty(RECIPE_CODE, 1, ITEM_HEMATITE_ID, 1);

            if (player.inventory.gold < gold) {
                Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
                return;
            }

            Item saoPhaLe = player.combineNew.itemsCombine.get(0);

            if (saoPhaLe.template.id >= 441 && saoPhaLe.template.id <= 447 && saoPhaLe.quantity >= requiredQty) {
                player.inventory.gold -= gold;

                if (Util.isTrue(ratio, 100)) {
                    InventoryService.gI().subQuantityItemsBag(player, saoPhaLe, requiredQty);
                    Template.ItemTemplate hematiteTemplate = ItemService.gI().getTemplate(ITEM_HEMATITE_ID);
                    Item hematite = new Item();
                    hematite.template = hematiteTemplate;
                    hematite.quantity = Math.max(1, resultQty);
                    InventoryService.gI().addItemBag(player, hematite);
                    CombineService.gI().sendEffectSuccessCombine(player);
                } else {
                    if (failQty > 0) {
                        InventoryService.gI().subQuantityItemsBag(player, saoPhaLe, failQty);
                    }
                    CombineService.gI().sendEffectFailCombine(player);
                }

                InventoryService.gI().sendItemBags(player);
                Service.gI().sendMoney(player);
                CombineService.gI().reOpenItemCombine(player);
            } else {
                Service.gI().sendThongBao(player, "Không đủ sao pha lê để tạo đá Hematite");
            }
        }
    }
}
