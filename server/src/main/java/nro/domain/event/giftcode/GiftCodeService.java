package nro.domain.event.giftcode;



import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.ItemService;
import nro.domain.player.system.GiftCode;
import nro.domain.item.Item;
import java.util.ArrayList;
import java.util.Set;
import nro.domain.player.Player;
import nro.domain.world.npc.NpcService;
import nro.domain.shop.ItemShop;
import nro.domain.shop.Shop;

/**
 *
 * @author By Mr Blue
 * 
 */

public class GiftCodeService {

    private static GiftCodeService instance;

    public static GiftCodeService gI() {
        if (instance == null) {
            instance = new GiftCodeService();
        }
        return instance;
    }

    public void giftCode(Player player, String code) {
        if (player == null || player.inventory == null) {
            return;
        }
        GiftCode raw = GiftCodeManager.gI().findByCode(code);
        if (raw == null) {
            Service.gI().sendThongBao(player, "Code không chính xác!");
            return;
        }
        if (raw.timeCode()) {
            Service.gI().sendThongBao(player, "Code đã hết hạn");
            return;
        }
        GiftCode giftcode = GiftCodeManager.gI().checkUseGiftCode(player, code);
        if (giftcode == null) {
            return;
        }
        synchronized (player.inventory) {
            String textGift = applyGiftRewards(player, giftcode);
            Service.gI().sendMoney(player);
            InventoryService.gI().sendItemBags(player);
            NpcService.gI().createTutorial(player, 1139, textGift);
        }
    }

    /**
     * Cộng thưởng từ {@link GiftCode} vào {@code player.inventory} (gồm 6 loại tiền tệ âm {@code -1..-6}
     * và vật phẩm thật {@code >= 0}), trả về chuỗi mô tả hiển thị cho người chơi.
     */
    public String applyGiftRewards(Player player, GiftCode giftcode) {
        Set<Integer> keySet = giftcode.detail.keySet();
        StringBuilder textGift = new StringBuilder("|0|Bạn vừa nhận được:\b");
        for (Integer key : keySet) {
            int idItem = key;
            int quantity = giftcode.detail.get(key);

            switch (idItem) {
                case -1 -> {
                    player.inventory.addGoldClamped(quantity);
                    textGift.append("|2|").append(quantity).append(" vàng\b");
                }
                case -2 -> {
                    player.inventory.addGemClamped(quantity);
                    textGift.append("|3|").append(quantity).append(" ngọc xanh\b");
                }
                case -3 -> {
                    player.inventory.addRubyClamped(quantity);
                    textGift.append("|4|").append(quantity).append(" hồng ngọc\b");
                }
                case -4 -> {
                    player.inventory.addCapsuleBang(quantity);
                    textGift.append("|5|").append(quantity).append(" capsule bang\b");
                }
                case -5 -> {
                    player.inventory.addDiemNap(quantity);
                    textGift.append("|6|").append(quantity).append(" điểm nạp\b");
                }
                case -6 -> {
                    player.inventory.addDiemSanBoss(quantity);
                    textGift.append("|7|").append(quantity).append(" điểm săn Boss\b");
                }
                default -> {
                    Item itemGiftTemplate = ItemService.gI().createNewItem((short) idItem);
                    if (itemGiftTemplate != null) {
                        Item itemGift = new Item((short) idItem);

                        if (itemGift.template.type == 0 || itemGift.template.type == 1 || itemGift.template.type == 2 || itemGift.template.type == 3
                                || itemGift.template.type == 4 || itemGift.template.type == 5) {
                            if (itemGift.template.id == 457) {
                                itemGift.itemOptions.add(new Item.ItemOption(30, 0));
                            } else {
                                if (giftcode.option.get(key) != null) {
                                    itemGift.itemOptions = new ArrayList<>(giftcode.option.get(key));
                                }
                                itemGift.quantity = quantity;
                                InventoryService.gI().addItemBag(player, itemGift);
                            }
                        } else {
                            if (giftcode.option.get(key) != null) {
                                itemGift.itemOptions = new ArrayList<>(giftcode.option.get(key));
                            }
                            itemGift.quantity = quantity;
                            InventoryService.gI().addItemBag(player, itemGift);
                        }
                        textGift.append("|1|x").append(quantity).append(" ").append(itemGift.template.name).append("\b");
                    }
                }
            }
        }
        return textGift.toString();
    }

}
