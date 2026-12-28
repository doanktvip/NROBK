package nro.domain.combine;

import nro.consts.ConstOption;

import nro.consts.ConstFont;
import nro.consts.ConstNpc;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.item.ItemService;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.utils.Util;

/**
 *
 * @author By Mr Blue
 */
public class DoiSachTuyetKy {

    private static final String RECIPE_CODE = "doi_sach_tuyet_ky_c1";
    private static final int REQUIRED_CUON_SACH_CU = 10;
    private static final int REQUIRED_KIM_BAM_GIAY = 1;
    private static final int REQUIRED_CON_DAU = 1;
    private static final int SUCCESS_RATE_PERCENT = 20;
    private static final int EXTRA_OPTION_CHANCE = 20;
    private static final short[] SACH_IDS = new short[]{1044, 1211, 1212};

    public static void showCombine(Player player) {
        Item cuonSachCu = InventoryService.gI().findItemBag(player, 1283);
        Item kimBamGiay = InventoryService.gI().findItemBag(player, 1285);
        Item conDau = InventoryService.gI().findItemBag(player, 1794);

        int quantityCuonSachCu = cuonSachCu != null ? cuonSachCu.quantity : 0;
        int quantityKimBamGiay = kimBamGiay != null ? kimBamGiay.quantity : 0;
        int quantityConDau = conDau != null ? conDau.quantity : 0;

        int reqCuon = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, 1283, REQUIRED_CUON_SACH_CU);
        int reqKim = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, 1285, REQUIRED_KIM_BAM_GIAY);
        int ratio = (int) CombineRecipeResolver.successRate(RECIPE_CODE, 1, SUCCESS_RATE_PERCENT);

        StringBuilder text = new StringBuilder();
        text.append(ConstFont.BOLD_GREEN).append("Đổi sách Tuyệt Kỹ 1\n")
                .append(formatRequirement("Cuốn sách cũ", quantityCuonSachCu, reqCuon))
                .append(formatRequirement("Kìm bấm giấy", quantityKimBamGiay, reqKim));

        boolean hasAllMaterials = quantityCuonSachCu >= reqCuon && quantityKimBamGiay >= reqKim;
        text.append(hasAllMaterials ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED)
                .append("Tỉ lệ thành công: ").append(ratio).append("%\n");
        text.append(formatNote("Nếu dùng con dấu tỷ lệ thành công là 100%\nvà X5 tỷ lệ ra thêm dòng cho sách"));

        if (!hasAllMaterials) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, text.toString(), "Từ chối");
        } else if (quantityConDau >= REQUIRED_CON_DAU) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.DOI_SACH_TUYET_KY, text.toString(), "Đồng ý", "Dùng con dấu", "Từ chối");
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.DOI_SACH_TUYET_KY, text.toString(), "Đồng ý", "Từ chối");
        }
    }

    private static String formatNote(String note) {
        return ConstFont.BOLD_RED + note + "\n";
    }

    private static String formatRequirement(String itemName, int current, int required) {
        return (current >= required ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED)
                + itemName + " " + current + "/" + required + "\n";
    }

    public static void doiSachTuyetKy(Player player, boolean useConDau) {
        if (InventoryService.gI().getCountEmptyBag(player) == 0) {
            Service.gI().sendThongBao(player, "Cần 1 ô trống trong hành trang.");
            return;
        }

        int reqCuon = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, 1283, REQUIRED_CUON_SACH_CU);
        int reqKim = CombineRecipeResolver.materialQty(RECIPE_CODE, 1, 1285, REQUIRED_KIM_BAM_GIAY);
        int failCuon = CombineRecipeResolver.materialFailQty(RECIPE_CODE, 1, 1283, reqCuon / 2);
        float ratio = CombineRecipeResolver.successRate(RECIPE_CODE, 1, SUCCESS_RATE_PERCENT);

        Item cuonSachCu = InventoryService.gI().findItemBag(player, 1283);
        Item kimBamGiay = InventoryService.gI().findItemBag(player, 1285);
        Item conDau = useConDau ? InventoryService.gI().findItemBag(player, 1794) : null;

        if (cuonSachCu == null || cuonSachCu.quantity < reqCuon
                || kimBamGiay == null || kimBamGiay.quantity < reqKim
                || (useConDau && (conDau == null || conDau.quantity < REQUIRED_CON_DAU))) {
            Service.gI().sendThongBao(player, "Bạn không đủ nguyên liệu để đổi sách.");
            return;
        }
        CombineService.gI().sendAddItemCombine(player, ConstNpc.BA_HAT_MIT, cuonSachCu, kimBamGiay, conDau);

        if (useConDau) {
            processSuccess(player, cuonSachCu, kimBamGiay, conDau, true, reqCuon, reqKim);
        } else {
            if (Util.isTrue(ratio, 100)) {
                processSuccess(player, cuonSachCu, kimBamGiay, null, false, reqCuon, reqKim);
            } else {
                processFailure(player, cuonSachCu, kimBamGiay, failCuon, reqKim);
            }
        }
    }

    private static void processSuccess(Player player, Item cuonSachCu, Item kimBamGiay, Item conDau, boolean useConDau, int reqCuon, int reqKim) {
        InventoryService.gI().subQuantityItemsBag(player, cuonSachCu, reqCuon);
        InventoryService.gI().subQuantityItemsBag(player, kimBamGiay, reqKim);
        if (useConDau && conDau != null) {
            InventoryService.gI().subQuantityItemsBag(player, conDau, REQUIRED_CON_DAU);
        }
        Item sachTuyetKy = createSach(player.gender, useConDau);
        InventoryService.gI().addItemBag(player, sachTuyetKy);

        CombineService.gI().sendEffSuccessVip(player, sachTuyetKy.template.iconID);

        Util.setTimeout(() -> {
            Service.gI().sendServerMessage(player, "Bạn nhận được " + sachTuyetKy.template.name);
            CombineService.gI().baHatMit.npcChat(player, "Chúc mừng con nhé");
        }, 2000);
    }

    private static void processFailure(Player player, Item cuonSachCu, Item kimBamGiay, int failCuon, int reqKim) {
        InventoryService.gI().subQuantityItemsBag(player, cuonSachCu, failCuon);
        InventoryService.gI().subQuantityItemsBag(player, kimBamGiay, reqKim);

        CombineService.gI().sendEffFailVip(player);

        String[] failMessages = {
            "Chúc con may mắn lần sau, đừng buồn con nhé.",
            "Xịt rồi! Lại tốn giấy, tiếc ghê!",
            "Con có chắc là đã cầu nguyện trước khi đập không?",
            "Hên xui mà, biết đâu lần sau ăn luôn!",
            "Không sao, nhân phẩm ngủ quên chút thôi.",
            "Bình tĩnh, rồi cũng lên!",
            "Lại xịt, hay là đi xin vía trước đã?",
            "Làm lại đi, ba tin con sẽ thành công!"
        };

        Util.setTimeout(() -> {
            CombineService.gI().baHatMit.npcChat(player, failMessages[Util.nextInt(failMessages.length)]);
        }, 2000);
    }

    private static Item createSach(byte gender, boolean useConDau) {
        short itemId = SACH_IDS[Util.nextInt(SACH_IDS.length)];

        Item sach = ItemService.gI().createNewItem(itemId);

        if (useConDau) {
            if (Util.isTrue(EXTRA_OPTION_CHANCE, 100)) {
                int optionCount = Util.nextInt(1, 3);
                for (int i = 0; i < optionCount; i++) {
                    sach.itemOptions.add(new Item.ItemOption(ConstOption.UNIDENTIFIED, 0));
                }
            } else {
                sach.itemOptions.add(new Item.ItemOption(ConstOption.UNIDENTIFIED, 0));
            }
        } else {
            sach.itemOptions.add(new Item.ItemOption(ConstOption.UNIDENTIFIED, 0));
        }

        sach.itemOptions.add(new Item.ItemOption(ConstOption.REQUIRE_POWER_BILLION, 40));
        sach.itemOptions.add(new Item.ItemOption(ConstOption.NO_TRADE, 0));
        sach.itemOptions.add(new Item.ItemOption(ConstOption.CONSIGN_GEM, 0));
        sach.itemOptions.add(new Item.ItemOption(ConstOption.RESET_COUNT, 5));
        sach.itemOptions.add(new Item.ItemOption(ConstOption.DURABILITY, 1000));

        return sach;
    }

}
