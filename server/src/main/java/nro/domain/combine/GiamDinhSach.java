package nro.domain.combine;

import nro.consts.ConstFont;
import nro.consts.ConstNpc;
import nro.consts.ConstOption;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.common.Service;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 */

public class GiamDinhSach {

    private static final String RECIPE_CODE_C1 = "giam_dinh_sach_tuyet_ky_c1";
    private static final String RECIPE_CODE_C2 = "giam_dinh_sach_tuyet_ky_c2";

    private static String recipeCodeFor(Item sachTuyetKy) {
        return sachTuyetKy.isSachTuyetKy2() ? RECIPE_CODE_C2 : RECIPE_CODE_C1;
    }

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() != 2) {
            Service.gI().sendDialogMessage(player, "Cần Sách Tuyệt Kỹ và bùa giám định.");
            return;
        }

        Item sachTuyetKy = null;
        Item buaGiamDinh = null;

        for (Item item : player.combineNew.itemsCombine) {
            if (item.isSachTuyetKy() || item.isSachTuyetKy2()) {
                sachTuyetKy = item;
            } else if (item.template.id == 1284) {
                buaGiamDinh = item;
            }
        }

        if (sachTuyetKy == null || buaGiamDinh == null) {
            Service.gI().sendDialogMessage(player, "Cần Sách Tuyệt Kỹ và bùa giám định.");
            return;
        }

        String code = recipeCodeFor(sachTuyetKy);
        int reqBua = CombineRecipeResolver.materialQty(code, 1, 1284, 1);
        long goldCost = CombineRecipeResolver.goldCost(code, 1, 0L);

        StringBuilder text = new StringBuilder();
        text.append(ConstFont.BOLD_GREEN)
            .append("Giám định ")
            .append(sachTuyetKy.template.name)
            .append(" ?\n")
            .append(ConstFont.BOLD_BLUE)
            .append("Bùa giám định ")
            .append(buaGiamDinh.quantity)
            .append("/")
            .append(reqBua);
        if (goldCost > 0) {
            text.append("\nCần ").append(Util.numberToMoney(goldCost)).append(" vàng");
        }

        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, text.toString(), "Giám định", "Từ chối");
    }

    public static void giamDinhSach(Player player) {
        if (player.combineNew.itemsCombine.size() != 2) {
            return;
        }

        Item sachTuyetKy = null;
        Item buaGiamDinh = null;

        for (Item item : player.combineNew.itemsCombine) {
            if (item.isSachTuyetKy() || item.isSachTuyetKy2()) {
                sachTuyetKy = item;
            } else if (item.template.id == 1284) {
                buaGiamDinh = item;
            }
        }

        if (sachTuyetKy == null || buaGiamDinh == null || !sachTuyetKy.isHaveOption(ConstOption.UNIDENTIFIED)) {
            Service.gI().sendServerMessage(player, "Còn cái nịt mà giám");
            return;
        }

        String code = recipeCodeFor(sachTuyetKy);
        int reqBua = CombineRecipeResolver.materialQty(code, 1, 1284, 1);
        long goldCost = CombineRecipeResolver.goldCost(code, 1, 0L);
        if (buaGiamDinh.quantity < reqBua || player.inventory.gold < goldCost) {
            Service.gI().sendThongBao(player, "Không đủ nguyên liệu hoặc vàng để giám định.");
            return;
        }
        if (goldCost > 0) {
            player.inventory.gold -= goldCost;
        }

        int[] options = {
            ConstOption.HP_PERCENT,
            ConstOption.KI_PERCENT,
            ConstOption.ATTACK_PERCENT,
            ConstOption.DODGE_PERCENT,
            ConstOption.DEFENSE_PERCENT,
            ConstOption.CRIT_RATE,
            ConstOption.HP_REGEN_PERCENT_30S,
            ConstOption.KI_REGEN_PERCENT_30S,
            ConstOption.CRIT_DAMAGE_PERCENT,
            ConstOption.ARMOR_PENETRATION_PERCENT,
            ConstOption.REDUCE_DAMAGE_PERCENT,
            ConstOption.BOSS_DAMAGE_PERCENT
        };

        for (int i = 0; i < sachTuyetKy.itemOptions.size(); i++) {
            Item.ItemOption io = sachTuyetKy.itemOptions.get(i);
            if (io.optionTemplate != null && io.optionTemplate.id == ConstOption.UNIDENTIFIED) {
                int randomOption = options[Util.nextInt(options.length)];
                int randomValue = Util.nextInt(1, 10 / Util.nextInt(1, 3));
                sachTuyetKy.itemOptions.set(i, new Item.ItemOption(randomOption, randomValue));
            }
        }

        CombineService.gI().sendEffectSuccessCombine(player);
        InventoryService.gI().subQuantityItemsBag(player, buaGiamDinh, reqBua);
        if (goldCost > 0) {
            Service.gI().sendMoney(player);
        }
        InventoryService.gI().sendItemBags(player);
        CombineService.gI().reOpenItemCombine(player);
    }
}