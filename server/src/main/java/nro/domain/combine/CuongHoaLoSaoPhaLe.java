package nro.domain.combine;

import nro.consts.ConstNpc;
import nro.consts.ConstOption;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.common.Service;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 *
 */
public class CuongHoaLoSaoPhaLe {

    private static final String RECIPE_CODE = "cuong_hoa_lo_sao_pha_le";
    private static final int COST = 500_000_000;

    public static void showInfoCombine(Player player) {
        if (InventoryService.gI().getCountEmptyBag(player) > 0) {
            if (player.combineNew.itemsCombine.size() == 3) {
                Item item = null, Hematite = null, DuiDuc = null;

                for (Item i : player.combineNew.itemsCombine) {
                    if (CombineSystem.isTrangBiPhaLeHoa(i)) {
                        item = i;
                    } else if (i.template.id == 1423) { // Hematite
                        Hematite = i;
                    } else if (i.template.id == 1438) { // Dùi Đục
                        DuiDuc = i;
                    }
                }

                if (item != null && Hematite != null && DuiDuc != null && Hematite.quantity >= 1 && DuiDuc.quantity >= 1) {
                    int starMax = 0;
                    for (ItemOption io : item.itemOptions) {
                        if (io.optionTemplate != null && io.optionTemplate.id == ConstOption.CRYSTAL_STAR_MAX_SLOT) {
                            starMax = io.param;
                            break;
                        }
                    }

                    if (starMax < 7) {
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Trang bị phải có ít nhất 7 sao pha lê mới có thể cường hóa!", "Đóng");
                        return;
                    }

                    int tier = starMax >= 9 ? 2 : 1;
                    long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, tier, COST);
                    float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, tier, 50f);
                    String npcSay = item.template.name + "\n|2|";
                    for (ItemOption io : Hematite.itemOptions) {
                        npcSay += io.getOptionString() + "\n";
                    }
                    npcSay += "Cường hóa\n" + " Ô sao pha lê thứ 8 hoặc 9\n" + item.template.name
                            + "\nTỉ lệ thành công: " + (int) ratio + "%\n"
                            + "|7| Cần 1 " + Hematite.template.name
                            + "\n|7| Cần 1 " + DuiDuc.template.name
                            + "\nCần " + Util.numberToMoney(goldCost) + " vàng";

                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay, "Cường Hóa", "Từ chối");
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Bạn chưa bỏ đủ vật phẩm !!!", "Đóng");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Cần bỏ đủ vật phẩm yêu cầu", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Hành trang cần ít nhất 1 chỗ trống", "Đóng");
        }
    }

    public static void cuongHoaLoSaoPhaLe(Player player) {
        if (InventoryService.gI().getCountEmptyBag(player) == 0) {
            Service.gI().sendThongBao(player, "Cần ít nhất 1 ô trống trong hành trang.");
            return;
        }

        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, COST);
        if (player.inventory.gold < goldCost) {
            Service.gI().sendThongBao(player, "Con cần thêm vàng để cường hóa...");
            return;
        }

        if (player.combineNew.itemsCombine.isEmpty()) {
            Service.gI().sendThongBao(player, "Không có vật phẩm để cường hóa.");
            return;
        }

        Item item = null;
        Item hematite = null;
        Item duiDuc = null;

        for (Item i : player.combineNew.itemsCombine) {
            if (CombineSystem.isTrangBiPhaLeHoa(i)) {
                item = i;
            } else if (i.template.id == 1423) {
                hematite = i;
            } else if (i.template.id == 1438) {
                duiDuc = i;
            }
        }

        if (item == null || hematite == null || duiDuc == null || hematite.quantity < 1 || duiDuc.quantity < 1) {
            Service.gI().sendThongBao(player, "Thiếu vật phẩm hoặc số lượng không đủ.");
            return;
        }

        int star = 0;
        int starEquipped = 0;
        ItemOption optStar = null;
        boolean hasNoTrade = false;

        for (ItemOption io : item.itemOptions) {
            if (io.optionTemplate == null) {
                continue;
            }
            if (io.optionTemplate.id == ConstOption.CRYSTAL_STAR_MAX_SLOT) {
                star = io.param;
                optStar = io;
            } else if (ConstOption.isNoTrade(io.optionTemplate.id)) {
                hasNoTrade = true;
            } else if (io.optionTemplate.id == ConstOption.CRYSTAL_STAR_EQUIPPED) {
                starEquipped = io.param;
            }
        }

        boolean hasFilled7 = starEquipped >= 7;
        if (star < 7 && !hasFilled7) {
            Service.gI().sendThongBao(player, "Trang bị cần có đủ 7 lỗ để cường hóa.");
            return;
        }

        if (star < 8) {
            Service.gI().sendThongBao(player, "Vui lòng nâng cấp trang bị lên 8 hoặc 9 sao trước khi cường hóa.");
            return;
        }

        int tier = star >= 9 ? 2 : 1;
        long tierGoldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, tier, COST);
        if (player.inventory.gold < tierGoldCost) {
            Service.gI().sendThongBao(player, "Con cần thêm vàng để cường hóa...");
            return;
        }
        float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, tier, 25f);
        boolean success = Util.isTrue(ratio, 100);
        player.inventory.gold -= tierGoldCost;

        if (star == 8) {
            if (!hasNoTrade) {
                item.itemOptions.add(new ItemOption(ConstOption.NO_TRADE, 0));
            }
            if (optStar != null && optStar.param < 8) {
                optStar.param = 8;
            }
            CombineService.gI().sendEffectSuccessCombine(player);
            CombineService.gI().baHatMit.npcChat(player, "Chúc mừng con nhé");
        } else if (star == 9) {
            if (success) {
                if (!hasNoTrade) {
                    item.itemOptions.add(new ItemOption(ConstOption.NO_TRADE, 0));
                }
                if (optStar != null && optStar.param < 9) {
                    optStar.param = 9;
                }
                CombineService.gI().sendEffectSuccessCombine(player);
                CombineService.gI().baHatMit.npcChat(player, "Chúc mừng con nhé");
            } else {
                CombineService.gI().sendEffectFailCombine(player);
            }
        } else {
            Service.gI().sendThongBao(player, "Chỉ có thể cường hóa khi trang bị đạt 8 hoặc 9 sao.");
            return;
        }

        InventoryService.gI().subQuantityItemsBag(player, hematite, 1);
        InventoryService.gI().subQuantityItemsBag(player, duiDuc, 1);
        Service.gI().sendMoney(player);
        InventoryService.gI().sendItemBags(player);
        CombineService.gI().reOpenItemCombine(player);
        CombineService.gI().sendEffectCombineDB(player, item.template.iconID);
    }

}
