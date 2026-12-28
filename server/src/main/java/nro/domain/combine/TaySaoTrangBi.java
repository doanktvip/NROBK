package nro.domain.combine;

import java.util.ArrayList;
import java.util.List;
import nro.consts.ConstNpc;
import nro.consts.ConstOption;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.player.Player;
import nro.utils.Util;

/**
 * Tẩy Sao Pha Lê trang bị ({@code tay_sao_trang_bi}):
 * Xóa toàn bộ sao pha lê đã ép ({@code 113}, {@code 114} và các chỉ số SPL phía sau {@code 114}),
 * giữ nguyên 100% option gốc phía trên, số lỗ đã đục ({@code 45}) và các option metadata/khóa/hạn dùng.
 */
public class TaySaoTrangBi {

    private static final String RECIPE_CODE = "tay_sao_trang_bi";
    private static final long DEFAULT_GOLD_PER_STAR = 100_000_000L;
    private static final int DEFAULT_GEM_PER_STAR = 1_000;
    private static final int DEFAULT_RUBY_PER_STAR = 100;

    public static int getStarEquipped(Item item) {
        if (item == null || item.itemOptions == null) {
            return 0;
        }
        for (ItemOption io : item.itemOptions) {
            if (io != null && io.optionTemplate != null
                    && io.optionTemplate.id == ConstOption.CRYSTAL_STAR_EQUIPPED) {
                return io.param;
            }
        }
        return 0;
    }

    public static boolean hasCrystalStarSeparator(Item item) {
        if (item == null || item.itemOptions == null) {
            return false;
        }
        for (ItemOption io : item.itemOptions) {
            if (io != null && io.optionTemplate != null
                    && io.optionTemplate.id == ConstOption.CRYSTAL_STAR_SEPARATOR) {
                return true;
            }
        }
        return false;
    }

    public static boolean canCleanCrystalStars(Item item) {
        return item != null && item.itemOptions != null
                && (getStarEquipped(item) > 0 || hasCrystalStarSeparator(item));
    }

    /**
     * Tẩy sạch toàn bộ Sao Pha Lê đã ép trên trang bị:
     * <ul>
     *   <li>Xóa dòng {@link ConstOption#CRYSTAL_STAR_EQUIPPED} (113) và {@link ConstOption#CRYSTAL_STAR_SEPARATOR} (114).</li>
     *   <li>Xóa toàn bộ chỉ số Sao Pha Lê nằm sau {@code 114}, nhưng giữ an toàn các option metadata / khóa / hạn dùng
     *       ({@link ConstOption#isProtectedMetadataOption(int)}) nếu chúng nằm ở cuối danh sách.</li>
     *   <li>Giữ nguyên 100% option gốc trước {@code 114} và tổng số lỗ đục {@link ConstOption#CRYSTAL_STAR_MAX_SLOT} (45).</li>
     * </ul>
     */
    public static boolean cleanCrystalStarOptions(Item item) {
        if (!canCleanCrystalStars(item)) {
            return false;
        }

        int sepIdx = -1;
        for (int i = 0; i < item.itemOptions.size(); i++) {
            ItemOption io = item.itemOptions.get(i);
            if (io != null && io.optionTemplate != null
                    && io.optionTemplate.id == ConstOption.CRYSTAL_STAR_SEPARATOR) {
                sepIdx = i;
                break;
            }
        }

        List<ItemOption> kept = new ArrayList<>(item.itemOptions.size());
        for (int i = 0; i < item.itemOptions.size(); i++) {
            ItemOption io = item.itemOptions.get(i);
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            int id = io.optionTemplate.id;
            if (id == ConstOption.CRYSTAL_STAR_EQUIPPED || id == ConstOption.CRYSTAL_STAR_SEPARATOR) {
                continue;
            }
            if (sepIdx < 0 || i < sepIdx) {
                kept.add(io);
            } else if (ConstOption.isProtectedMetadataOption(id)) {
                kept.add(io);
            }
        }

        item.itemOptions.clear();
        item.itemOptions.addAll(kept);
        return true;
    }

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() != 1) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Hãy chọn 1 trang bị đã ép sao pha lê để tẩy sao", "Đóng");
            return;
        }

        Item item = player.combineNew.itemsCombine.get(0);
        if (item == null || !item.isNotNullItem() || !canCleanCrystalStars(item)) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Trang bị này chưa ép sao pha lê nào", "Đóng");
            return;
        }

        int starEquipped = getStarEquipped(item);
        int tier = Math.max(1, starEquipped);
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, tier, tier * DEFAULT_GOLD_PER_STAR);
        int gemCost = CombineRecipeResolver.gemCost(RECIPE_CODE, tier, tier * DEFAULT_GEM_PER_STAR);
        int rubyCost = CombineRecipeResolver.rubyCost(RECIPE_CODE, tier, tier * DEFAULT_RUBY_PER_STAR);

        StringBuilder npcSay = new StringBuilder(item.template.name).append("\n|2|");
        for (ItemOption io : item.itemOptions) {
            if (io != null && io.optionTemplate != null && io.optionTemplate.id != ConstOption.EMPTY_OPTION) {
                npcSay.append(io.getOptionString()).append("\n");
            }
        }
        npcSay.append("|7|Xóa toàn bộ sao pha lê đã ép về 0, giữ nguyên số lỗ đã đục, không hoàn lại sao cũ\n");

        if (goldCost > 0) {
            npcSay.append("|1|Cần ").append(Util.numberToMoney(goldCost)).append(" vàng\n");
        }
        if (gemCost > 0) {
            npcSay.append("|1|Cần ").append(Util.numberToMoney(gemCost)).append(" ngọc xanh\n");
        }
        if (rubyCost > 0) {
            npcSay.append("|1|Cần ").append(Util.numberToMoney(rubyCost)).append(" hồng ngọc\n");
        }

        boolean enoughGold = player.inventory.gold >= goldCost;
        boolean enoughGem = player.inventory.gem >= gemCost;
        boolean enoughRuby = player.inventory.ruby >= rubyCost;

        if (!enoughGold || !enoughGem || !enoughRuby) {
            if (!enoughGold) {
                npcSay.append("|7|Còn thiếu ").append(Util.numberToMoney(goldCost - player.inventory.gold)).append(" vàng\n");
            }
            if (!enoughGem) {
                npcSay.append("|7|Còn thiếu ").append(Util.numberToMoney(gemCost - player.inventory.gem)).append(" ngọc xanh\n");
            }
            if (!enoughRuby) {
                npcSay.append("|7|Còn thiếu ").append(Util.numberToMoney(rubyCost - player.inventory.ruby)).append(" hồng ngọc\n");
            }
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay.toString(), "Đóng");
            return;
        }

        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE,
                npcSay.toString(), "Tẩy sao", "Từ chối");
    }

    public static void taySaoTrangBi(Player player) {
        if (player.combineNew.itemsCombine.size() != 1) {
            return;
        }
        Item item = player.combineNew.itemsCombine.get(0);
        if (item == null || !item.isNotNullItem() || !canCleanCrystalStars(item)) {
            Service.gI().sendThongBao(player, "Trang bị này chưa ép sao pha lê nào");
            return;
        }

        int starEquipped = getStarEquipped(item);
        int tier = Math.max(1, starEquipped);
        long goldCost = CombineRecipeResolver.goldCost(RECIPE_CODE, tier, tier * DEFAULT_GOLD_PER_STAR);
        int gemCost = CombineRecipeResolver.gemCost(RECIPE_CODE, tier, tier * DEFAULT_GEM_PER_STAR);
        int rubyCost = CombineRecipeResolver.rubyCost(RECIPE_CODE, tier, tier * DEFAULT_RUBY_PER_STAR);

        if (player.inventory.gold < goldCost) {
            Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
            return;
        }
        if (player.inventory.gem < gemCost) {
            Service.gI().sendThongBao(player, "Không đủ ngọc xanh để thực hiện");
            return;
        }
        if (player.inventory.ruby < rubyCost) {
            Service.gI().sendThongBao(player, "Không đủ hồng ngọc để thực hiện");
            return;
        }

        if (!cleanCrystalStarOptions(item)) {
            Service.gI().sendThongBao(player, "Không thể tẩy sao trang bị này");
            return;
        }

        if (goldCost > 0) {
            player.inventory.gold -= goldCost;
        }
        if (gemCost > 0) {
            player.inventory.subGem(gemCost);
        }
        if (rubyCost > 0) {
            player.inventory.ruby -= rubyCost;
        }

        CombineService.gI().sendEffectSuccessCombine(player);
        CombineService.gI().baHatMit.npcChat(player, "Đã tẩy sạch sao pha lê trên trang bị rồi nhé");
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        CombineService.gI().reOpenItemCombine(player);
    }
}
