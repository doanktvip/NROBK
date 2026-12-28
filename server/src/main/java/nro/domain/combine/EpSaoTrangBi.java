package nro.domain.combine;

import nro.consts.ConstNpc;
import nro.consts.ConstOption;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.item.ItemService;
import nro.domain.player.Player;
import nro.domain.player.system.Template.ItemOptionTemplate;
import nro.utils.Util;

/**
 * Ép Sao Pha Lê vào lỗ trang bị theo quy ước tách vùng:
 * {@code [Option gốc] -> [45: # Sao Pha Lê] -> [113: Đã ép # Sao Pha Lê] -> [114: ----] -> [Chỉ số SPL] -> [Metadata cuối (nếu có)]}.
 */
public class EpSaoTrangBi {

    private static final String RECIPE_CODE = "ep_sao_trang_bi";

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {
            Item trangBi = null;
            Item daPhaLe = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (CombineSystem.isTrangBiPhaLeHoa(item)) {
                    trangBi = item;
                } else if (CombineSystem.isDaPhaLe(item)) {
                    daPhaLe = item;
                }
            }
            int starEquipped = 0;
            int starMax = 0;
            if (trangBi != null && daPhaLe != null) {
                for (ItemOption io : trangBi.itemOptions) {
                    if (io == null || io.optionTemplate == null) {
                        continue;
                    }
                    if (io.optionTemplate.id == ConstOption.CRYSTAL_STAR_EQUIPPED) {
                        starEquipped = io.param;
                    } else if (io.optionTemplate.id == ConstOption.CRYSTAL_STAR_MAX_SLOT) {
                        starMax = io.param;
                    }
                }

                if (starMax <= 0) {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Trang bị chưa được đục lỗ sao pha lê", "Đóng");
                    return;
                }

                if (starMax <= CombineService.MAX_STAR_ITEM) {
                    if (starEquipped >= starMax) {
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Trang bị đã ép đủ số sao pha lê", "Đóng");
                        return;
                    }
                    if (starEquipped >= 7 && starMax >= 8 && !CombineService.gI().CheckSlot(trangBi, starMax)) {
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Cần cường hóa lỗ sao pha lê này trước", "Đóng");
                        return;
                    }

                    player.combineNew.gemCombine = CombineRecipeResolver.gemCost(
                            RECIPE_CODE, starEquipped + 1, CombineSystem.getGemEpSao(starEquipped));
                    StringBuilder npcSay = new StringBuilder(trangBi.template.name).append("\n|2|");
                    for (ItemOption io : trangBi.itemOptions) {
                        if (io != null && io.optionTemplate != null && io.optionTemplate.id != ConstOption.EMPTY_OPTION) {
                            npcSay.append(io.getOptionString()).append("\n");
                        }
                    }

                    if (daPhaLe.template.type == 30) {
                        for (ItemOption io : daPhaLe.itemOptions) {
                            if (io != null && io.optionTemplate != null) {
                                npcSay.append("|7|").append(io.getOptionString()).append("\n");
                            }
                        }
                    } else {
                        int optionId = CombineSystem.getOptionDaPhaLe(daPhaLe);
                        int param = CombineSystem.getParamDaPhaLe(daPhaLe);
                        ItemOptionTemplate tpl = ItemService.gI().getItemOptionTemplate(optionId);
                        if (tpl != null) {
                            npcSay.append("|7|").append(tpl.name.replaceAll("#", String.valueOf(param))).append("\n");
                        }
                    }
                    npcSay.append("|1|Cần ").append(Util.numberToMoney(player.combineNew.gemCombine)).append(" ngọc");
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay.toString(),
                            "Nâng cấp\ncần " + player.combineNew.gemCombine + " ngọc");
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Cần 1 trang bị có lỗ sao pha lê và 1 loại đá pha lê để ép vào, và lỗ sao tối đa là 9", "Đóng");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Cần 1 trang bị có lỗ sao pha lê và 1 loại đá pha lê để ép vào", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Cần 1 trang bị có lỗ sao pha lê và 1 loại đá pha lê để ép vào", "Đóng");
        }
    }

    public static void epSaoTrangBi(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {
            int gem = player.combineNew.gemCombine;
            if (player.inventory.gem < gem) {
                Service.gI().sendThongBao(player, "Không đủ ngọc để thực hiện");
                return;
            }

            Item trangBi = null;
            Item daPhaLe = null;

            for (Item item : player.combineNew.itemsCombine) {
                if (CombineSystem.isTrangBiPhaLeHoa(item)) {
                    trangBi = item;
                } else if (CombineSystem.isDaPhaLe(item)) {
                    daPhaLe = item;
                }
            }

            if (trangBi == null || daPhaLe == null) {
                return;
            }

            int starEquipped = 0;
            int starMax = 0;
            for (ItemOption io : trangBi.itemOptions) {
                if (io == null || io.optionTemplate == null) {
                    continue;
                }
                if (io.optionTemplate.id == ConstOption.CRYSTAL_STAR_EQUIPPED) {
                    starEquipped = io.param;
                } else if (io.optionTemplate.id == ConstOption.CRYSTAL_STAR_MAX_SLOT) {
                    starMax = io.param;
                }
            }

            if (starMax <= 0 || starEquipped >= starMax) {
                Service.gI().sendThongBao(player, "Không thể ép sao cao hơn lỗ");
                return;
            }

            if (starEquipped >= 7 && starMax >= 8 && !CombineService.gI().CheckSlot(trangBi, starMax)) {
                Service.gI().sendThongBao(player, "Cần cường hóa lỗ sao pha lê này trước");
                return;
            }

            int optionId = CombineSystem.getOptionDaPhaLe(daPhaLe);
            int param = CombineSystem.getParamDaPhaLe(daPhaLe);
            if (optionId < 0) {
                Service.gI().sendThongBao(player, "Loại sao pha lê không hợp lệ");
                return;
            }

            int currentSlot = starEquipped + 1;
            boolean shouldSplitOption = currentSlot == 8 || currentSlot == 9;
            ItemOption gemOption = (daPhaLe.template.type == 30 && !daPhaLe.itemOptions.isEmpty()
                    && daPhaLe.itemOptions.get(0) != null && daPhaLe.itemOptions.get(0).optionTemplate != null)
                    ? daPhaLe.itemOptions.get(0)
                    : createItemOption(optionId, param);

            if (!applyCrystalStarOption(trangBi, gemOption, shouldSplitOption)) {
                Service.gI().sendThongBao(player, "Không thể ép sao pha lê vào trang bị này");
                return;
            }

            player.inventory.subGem(gem);
            InventoryService.gI().subQuantityItemsBag(player, daPhaLe, 1);
            CombineService.gI().sendEffectSuccessCombine(player);
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendMoney(player);
            CombineService.gI().reOpenItemCombine(player);
        }
    }

    /**
     * Áp chỉ số của 1 viên Sao Pha Lê lên trang bị theo đúng cấu trúc vùng {@code 45 -> 113 -> 114 -> [SPL]}:
     * <ul>
     *   <li>Tăng {@link ConstOption#CRYSTAL_STAR_EQUIPPED} (113) lên {@code +1} (chèn ngay sau {@code 45} nếu chưa có).</li>
     *   <li>Chèn đúng 1 dòng {@link ConstOption#CRYSTAL_STAR_SEPARATOR} (114) ngay sau {@code 113} nếu chưa có.</li>
     *   <li>Chỉ tìm &amp; cộng dồn chỉ số trong vùng <b>sau</b> {@code 114}; tuyệt đối không sửa option gốc nằm trước {@code 114}.</li>
     *   <li>Giữ nguyên các option metadata / khóa / hạn dùng ở cuối list phía sau vùng SPL.</li>
     * </ul>
     */
    public static boolean applyCrystalStarOption(Item trangBi, int optionId, int param, boolean splitOption) {
        if (optionId < 0) {
            return false;
        }
        return applyCrystalStarOption(trangBi, createItemOption(optionId, param), splitOption);
    }

    public static boolean applyCrystalStarOption(Item trangBi, ItemOption gemOption, boolean splitOption) {
        if (trangBi == null || trangBi.itemOptions == null
                || gemOption == null || gemOption.optionTemplate == null) {
            return false;
        }

        int idxMaxSlot = -1;
        int starMax = 0;
        int idxEquipped = -1;
        int starEquipped = 0;
        int idxSeparator = -1;

        for (int i = 0; i < trangBi.itemOptions.size(); i++) {
            ItemOption io = trangBi.itemOptions.get(i);
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            int id = io.optionTemplate.id;
            if (id == ConstOption.CRYSTAL_STAR_MAX_SLOT && idxMaxSlot < 0) {
                idxMaxSlot = i;
                starMax = io.param;
            } else if (id == ConstOption.CRYSTAL_STAR_EQUIPPED && idxEquipped < 0) {
                idxEquipped = i;
                starEquipped = io.param;
            } else if (id == ConstOption.CRYSTAL_STAR_SEPARATOR && idxSeparator < 0) {
                idxSeparator = i;
            }
        }

        if (idxMaxSlot < 0 || starMax <= 0 || starEquipped >= starMax) {
            return false;
        }

        // 1. Tăng hoặc chèn 113 (Đã ép # Sao Pha Lê) ngay sau 45
        if (idxEquipped >= 0) {
            trangBi.itemOptions.get(idxEquipped).param = starEquipped + 1;
        } else {
            int insertEquippedIdx = idxMaxSlot + 1;
            trangBi.itemOptions.add(insertEquippedIdx, createItemOption(ConstOption.CRYSTAL_STAR_EQUIPPED, 1));
            idxEquipped = insertEquippedIdx;
            if (idxSeparator >= insertEquippedIdx) {
                idxSeparator++;
            }
        }

        // 2. Chèn đúng 1 dòng phân cách 114 ngay sau 113 nếu chưa có
        if (idxSeparator < 0) {
            int insertSepIdx = idxEquipped + 1;
            trangBi.itemOptions.add(insertSepIdx, createItemOption(ConstOption.CRYSTAL_STAR_SEPARATOR, 0));
            idxSeparator = insertSepIdx;
        }

        // 3. Xác định điểm cuối vùng chỉ số SPL (đứng trước metadata/khóa ở cuối nếu có)
        int splEndIdx = trangBi.itemOptions.size();
        for (int i = idxSeparator + 1; i < trangBi.itemOptions.size(); i++) {
            ItemOption io = trangBi.itemOptions.get(i);
            if (io != null && io.optionTemplate != null
                    && ConstOption.isProtectedMetadataOption(io.optionTemplate.id)) {
                splEndIdx = i;
                break;
            }
        }

        // 4. Chỉ cộng dồn trong vùng sau 114; tuyệt đối không đụng option gốc trước 114
        int targetOptId = gemOption.optionTemplate.id;
        int addParam = gemOption.param;
        boolean merged = false;
        if (!splitOption) {
            for (int i = idxSeparator + 1; i < splEndIdx; i++) {
                ItemOption io = trangBi.itemOptions.get(i);
                if (io != null && io.optionTemplate != null && io.optionTemplate.id == targetOptId) {
                    io.param += addParam;
                    merged = true;
                    break;
                }
            }
        }

        if (!merged) {
            trangBi.itemOptions.add(splEndIdx, new ItemOption(gemOption.optionTemplate, addParam));
        }

        return true;
    }

    private static ItemOption createItemOption(int optionId, int param) {
        ItemOptionTemplate tpl = ItemService.gI().getItemOptionTemplate(optionId);
        if (tpl == null) {
            tpl = new ItemOptionTemplate();
            tpl.id = optionId;
            tpl.name = switch (optionId) {
                case ConstOption.CRYSTAL_STAR_EQUIPPED -> "Đã ép # Sao Pha Lê";
                case ConstOption.CRYSTAL_STAR_SEPARATOR -> "--------------------";
                default -> "Option " + optionId + " +#";
            };
        }
        return new ItemOption(tpl, param);
    }
}
