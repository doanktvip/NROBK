package nro.domain.combine;

import nro.consts.ConstNpc;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.item.ItemService;
import nro.domain.common.Service;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 */

public class PhanRaTrangBiKichHoat {

    public class PhanRaTrangBi {

        private static final String RECIPE_CODE = "phan_ra_trang_bi_kich_hoat";
        private static final long GOLD_PHAN_RA = 2_000_000_000L;  // Lượng vàng cần thiết
        private static final float RATIO_PHAN_RA = 100f;  // Tỉ lệ thành công
        private static final int ITEM_KHOANG_TAI_CHE_ID = 1656;
        private static final int[][] optionIds = {
            {128, 129, 127, 233, 245, 130, 131, 132, 233, 237, 133, 135, 134, 233, 241}};

        public static void showInfoCombine(Player player) {
            if (player.combineNew.itemsCombine.size() != 1) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cần đặt đúng vật phẩm!", "Đóng");
                return;
            }

            Item item1 = player.combineNew.itemsCombine.get(0);

            if (!isValidItem(item1)) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Vật phẩm không đủ điều kiện để phân rã!", "Đóng");
                return;
            }

            long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_PHAN_RA);
            float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_PHAN_RA);

            player.combineNew.goldCombine = (int) Math.min(goldCost, Integer.MAX_VALUE);
            player.combineNew.ratioCombine = ratio;

            String npcSay = "|2|Tỉ lệ thành công: " + (int) ratio + "%\n"
                    + "|2|Cần: " + Util.numberToMoney(goldCost) + " vàng\n";

            if (player.inventory.gold < goldCost) {
                npcSay += "|7|Còn thiếu " + Util.powerToString(goldCost - player.inventory.gold) + " vàng\n";
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                        "Phân rã\n" + Util.numberToMoney(goldCost) + " vàng", "Từ chối");
            }
        }

        public static void ThucHienPhanRa(Player player) {
            if (player.combineNew.itemsCombine.size() != 1) {
                Service.gI().sendThongBao(player, "Cần đặt đúng 1 vật phẩm!");
                return;
            }

            Item item1 = player.combineNew.itemsCombine.get(0);

            if (!isValidItem(item1)) {
                Service.gI().sendThongBao(player, "Vật phẩm không đủ điều kiện để phân rã!");
                return;
            }

            long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, GOLD_PHAN_RA);
            float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, RATIO_PHAN_RA);
            int resultQty = Math.max(1, CombineRecipeResolver.resultQty(RECIPE_CODE, 1, ITEM_KHOANG_TAI_CHE_ID, 1));

            if (player.inventory.gold < goldCost) {
                Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện!");
                return;
            }

            if (item1.quantity < 1) {
                Service.gI().sendThongBao(player, "Không đủ vật phẩm để thực hiện!");
                return;
            }
            player.inventory.gold -= goldCost;
            InventoryService.gI().subQuantityItemsBag(player, item1, 1);
            if (Util.isTrue(ratio, 100)) {
                Item existingItem = InventoryService.gI().findItemBag(player, ITEM_KHOANG_TAI_CHE_ID);
                if (existingItem != null) {
                    existingItem.quantity += resultQty;
                } else {
                    Item newItem = new Item();
                    newItem.template = ItemService.gI().getTemplate(ITEM_KHOANG_TAI_CHE_ID);
                    newItem.quantity = resultQty;
                    InventoryService.gI().addItemBag(player, newItem);
                }
                CombineService.gI().sendEffectSuccessCombine(player);
                Service.gI().sendThongBao(player, "Phân rã thành công!");
            } else {
                CombineService.gI().sendEffectFailCombine(player);
                Service.gI().sendThongBao(player, "Phân rã thất bại!");
            }

            InventoryService.gI().sendItemBags(player);
            Service.gI().sendMoney(player);
            CombineService.gI().reOpenItemCombine(player);
        }

        private static boolean isValidItem(Item item) {
            if (item == null || item.itemOptions == null) {
                return false;
            }
            for (ItemOption option : item.itemOptions) {
                for (int[] optionsForRace : optionIds) {
                    for (int validOptionId : optionsForRace) {
                        if (option.optionTemplate.id == validOptionId) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }

    }
}
