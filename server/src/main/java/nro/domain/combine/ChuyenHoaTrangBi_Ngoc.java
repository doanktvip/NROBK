package nro.domain.combine;

import nro.consts.ConstNpc;
import nro.consts.ConstOption;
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
public class ChuyenHoaTrangBi_Ngoc {

    private static final String RECIPE_CODE = "chuyen_hoa_trang_bi_ngoc";
    private static final long DEFAULT_GOLD_COST = 0L;
    private static final int DEFAULT_GEM_COST = 5_000;

    public static void chuyenHoaTrangBiNgoc(Player player) {
        if (player.combineNew.itemsCombine.size() != 2) {
            Service.gI().sendThongBaoOK(player, "Cần 1 trang bị có cấp từ [+4] và 1 trang bị không có cấp nhưng cao hơn 1 bậc");
            return;
        }

        Item trangBiGoc = player.combineNew.itemsCombine.get(0);
        Item trangBiCanChuyenHoa = player.combineNew.itemsCombine.get(1);
        long goldChuyenHoa = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, DEFAULT_GOLD_COST);
        int gemChuyenHoa = CombineRecipeResolver.gemCost(RECIPE_CODE, 1, DEFAULT_GEM_COST);

        int levelTrangBi = 0;
        int soLanRotCap = 0;

        for (ItemOption io : trangBiGoc.itemOptions) {
            if (io.optionTemplate != null && io.optionTemplate.id == ConstOption.UPGRADE_LEVEL) {
                levelTrangBi = io.param;
            }
        }

        if (!isTrangBiGoc(trangBiGoc)) {
            Service.gI().sendThongBaoOK(player, "Trang bị phải từ bậc lưỡng long, Jean hoặc Zelot trở lên");
            return;
        }

        if (levelTrangBi < 4) {
            Service.gI().sendThongBaoOK(player, "Trang bị gốc có cấp từ [+4]");
            return;
        }

        if (!isTrangBiChuyenHoa(trangBiCanChuyenHoa)) {
            Service.gI().sendThongBaoOK(player, "Trang bị cần chuyển hóa phải là Thần Xayda, Thần Trái Đất hoặc Thần Namek");
            return;
        }

        boolean daNangCapHoacPhaLe = trangBiCanChuyenHoa.itemOptions.stream()
                .anyMatch(io -> io.optionTemplate != null
                        && (io.optionTemplate.id == ConstOption.UPGRADE_LEVEL
                        || io.optionTemplate.id == ConstOption.CRYSTAL_STAR_MAX_SLOT
                        || io.optionTemplate.id == ConstOption.CRYSTAL_STAR_EQUIPPED
                        || io.optionTemplate.id == ConstOption.CRYSTAL_STAR_SEPARATOR));
        if (daNangCapHoacPhaLe) {
            Service.gI().sendThongBaoOK(player, "Trang bị cần chuyển hóa phải chưa nâng cấp và chưa pha lê hóa");
            return;
        }

        if (!isCheckTrungTypevsGender(trangBiGoc, trangBiCanChuyenHoa)) {
            Service.gI().sendThongBaoOK(player, "Trang bị gốc và Trang bị nhập thể phải cùng loại và hành tinh");
            return;
        }

        int chisogoc = trangBiCanChuyenHoa.itemOptions.get(0).param;
        chisogoc = (int) (chisogoc * Math.pow(1.1, levelTrangBi) * Math.pow(0.9, soLanRotCap));

        StringBuilder npcSay = new StringBuilder("|2|Hiện tại " + trangBiCanChuyenHoa.getName() + "\n");
        for (ItemOption io : trangBiCanChuyenHoa.itemOptions) {
            if (io.optionTemplate != null && io.optionTemplate.id != ConstOption.UPGRADE_LEVEL) {
                npcSay.append("|0|").append(io.getOptionString()).append("\n");
            }
        }

        npcSay.append("|2|Sau khi nâng cấp (+" + levelTrangBi + ")\n");
        for (ItemOption io : trangBiCanChuyenHoa.itemOptions) {
            if (io.optionTemplate == null) {
                continue;
            }
            if (isBaseStatOption(io.optionTemplate.id)) {
                npcSay.append("|1|").append(io.getOptionString(chisogoc)).append("\n");
            } else if (io.optionTemplate.id != ConstOption.UPGRADE_LEVEL) {
                npcSay.append("|1|").append(io.getOptionString()).append("\n");
            }
        }

        for (ItemOption io : trangBiGoc.itemOptions) {
            int id = io.optionTemplate.id;
            if (!isIgnoredOption(id) && !isBaseStatOption(id)) {
                npcSay.append(io.getOptionString()).append("\n");
            }
        }

        npcSay.append("Chuyển qua tất cả sao pha lê\n");
        if (gemChuyenHoa > 0) {
            npcSay.append("|2|Cần ").append(Util.numberToMoney(gemChuyenHoa)).append(" ngọc\n");
        }
        if (goldChuyenHoa > 0) {
            npcSay.append("|2|Cần ").append(Util.numberToMoney(goldChuyenHoa)).append(" vàng\n");
        }

        if (player.inventory.gem < gemChuyenHoa || player.inventory.gold < goldChuyenHoa) {
            if (player.inventory.gem < gemChuyenHoa) {
                npcSay.append("|7|Còn thiếu ").append(gemChuyenHoa - player.inventory.gem).append(" ngọc\n");
            }
            if (player.inventory.gold < goldChuyenHoa) {
                npcSay.append("|7|Còn thiếu ").append(Util.numberToMoney(goldChuyenHoa - player.inventory.gold)).append(" vàng\n");
            }
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay.toString(), "Đóng");
            return;
        }

        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE,
                npcSay.toString(), "Chuyển hóa", "Từ chối");
    }

    public static void thucHienChuyenHoa(Player player) {
        if (player.combineNew.itemsCombine.size() != 2) {
            return;
        }
        Item trangBiGoc = player.combineNew.itemsCombine.get(0);
        Item trangBiCanChuyenHoa = player.combineNew.itemsCombine.get(1);
        long goldChuyenHoa = CombineRecipeResolver.goldCost(RECIPE_CODE, 1, DEFAULT_GOLD_COST);
        int gemChuyenHoa = CombineRecipeResolver.gemCost(RECIPE_CODE, 1, DEFAULT_GEM_COST);
        if (player.inventory.gem < gemChuyenHoa) {
            Service.gI().sendThongBao(player, "Không đủ ngọc để thực hiện");
            return;
        }
        if (player.inventory.gold < goldChuyenHoa) {
            Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
            return;
        }

        int levelTrangBi = 0;
        int soLanRotCap = 0;

        for (ItemOption io : trangBiGoc.itemOptions) {
            if (io.optionTemplate != null && io.optionTemplate.id == ConstOption.UPGRADE_LEVEL) {
                levelTrangBi = io.param;
            }
        }

        int chisogoc = trangBiCanChuyenHoa.itemOptions.get(0).param;
        chisogoc = (int) (chisogoc * Math.pow(1.1, levelTrangBi) * Math.pow(0.9, soLanRotCap));
        Item newItem = ItemService.gI().createNewItem(trangBiCanChuyenHoa.template.id);
        for (ItemOption io : trangBiCanChuyenHoa.itemOptions) {
            int id = io.optionTemplate.id;
            if (!isIgnoredOption(id)) {
                int value = isBaseStatOption(id) ? chisogoc : io.param;
                newItem.itemOptions.add(new ItemOption(io.optionTemplate, value));
            }
        }

        for (ItemOption io : trangBiGoc.itemOptions) {
            int id = io.optionTemplate.id;
            if (!isIgnoredOption(id) && !isBaseStatOption(id)) {
                newItem.itemOptions.add(new ItemOption(io.optionTemplate, io.param));
            }
        }

        if (gemChuyenHoa > 0) {
            player.inventory.subGem(gemChuyenHoa);
        }
        if (goldChuyenHoa > 0) {
            player.inventory.gold -= goldChuyenHoa;
        }
        Service.gI().sendMoney(player);
        InventoryService.gI().addItemBag(player, newItem);
        InventoryService.gI().subQuantityItemsBag(player, trangBiGoc, 1);
        InventoryService.gI().subQuantityItemsBag(player, trangBiCanChuyenHoa, 1);
        InventoryService.gI().sendItemBags(player);
        CombineService.gI().reOpenItemCombine(player);
        CombineService.gI().sendEffectSuccessCombine(player);
    }

    private boolean shouldSkipOption(ItemOption io) {
        if (io == null || io.optionTemplate == null) {
            return true;
        }
        int id = io.optionTemplate.id;
        return ConstOption.isSetKichHoat(id) || isBaseStatOption(id);
    }

    private static boolean isCheckTrungTypevsGender(Item item, Item item2) {
        return item.template.type == item2.template.type && item.template.gender == item2.template.gender;
    }

    private static boolean isTrangBiGoc(Item item) {
        return isDoLuongLong(item) || isDoJean(item) || isDoZelot(item);
    }

    private static boolean isTrangBiChuyenHoa(Item item) {
        return isDoThanXD(item) || isDoThanTD(item) || isDoThanNM(item);
    }

    private static boolean isDoLuongLong(Item item) {
        return item != null && item.isNotNullItem()
                && (item.template.id == 241 || item.template.id == 253 || item.template.id == 265
                || item.template.id == 277 || item.template.id == 281);
    }

    private static boolean isDoJean(Item item) {
        return item != null && item.isNotNullItem()
                && (item.template.id == 237 || item.template.id == 249 || item.template.id == 261 || item.template.id == 273);
    }

    private static boolean isDoZelot(Item item) {
        return item != null && item.isNotNullItem()
                && (item.template.id == 233 || item.template.id == 245 || item.template.id == 257 || item.template.id == 269);
    }

    private static boolean isDoThanXD(Item item) {
        return item.template.id >= 555 && item.template.id <= 557;
    }

    private static boolean isDoThanTD(Item item) {
        return item.template.id >= 558 && item.template.id <= 560;
    }

    private static boolean isDoThanNM(Item item) {
        return item.template.id >= 561 && item.template.id <= 563;
    }

    private static boolean isBaseStatOption(int id) {
        return id == ConstOption.ATTACK_FLAT
                || id == ConstOption.HP_FLAT
                || id == ConstOption.KI_FLAT
                || id == ConstOption.HP_KI_FLAT
                || id == ConstOption.DEFENSE_FLAT
                || id == ConstOption.CRIT_RATE;
    }

    private static boolean isIgnoredOption(int id) {
        return ConstOption.isSetKichHoat(id)
                || id == ConstOption.UNIDENTIFIED
                || id == ConstOption.RESET_COUNT
                || ConstOption.isNoTrade(id)
                || ConstOption.isNoSellOrDrop(id);
    }
}
