package nro.domain.shop;

import java.util.List;
import nro.consts.ConstAchievement;
import nro.domain.common.Service;
import nro.domain.item.BuyBackService;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.player.AchievementService;
import nro.domain.player.Player;
import nro.domain.trade.Input;
import nro.domain.world.npc.MagicTree;
import nro.network.Message;
import nro.utils.Util;
import org.slf4j.LoggerFactory;

/**
 * Xử lý các luồng bán vật phẩm vào shop NPC, mua lại vật phẩm đã bán ({@code ITEMS_DABAN})
 * và rút/xóa vật phẩm trong rương Quay May Mắn ({@code ITEMS_LUCKY_ROUND}).
 */
final class ShopSellService {

    private ShopSellService() {
    }

    static void showConfirmSellItem(Player pl, int where, int index) {
        if (pl == null || pl.inventory == null) {
            return;
        }
        synchronized (pl.inventory) {
            Item item;
            if (where == 0) {
                if (index < 0 || index >= pl.inventory.itemsBody.size()) {
                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    return;
                }
                item = pl.inventory.itemsBody.get(index);
            } else {
                if (pl.getSession() != null && pl.getSession().version < 220) {
                    index -= (pl.inventory.itemsBody.size() - 7);
                }
                if (index < 0 || index >= pl.inventory.itemsBag.size()) {
                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    return;
                }
                item = pl.inventory.itemsBag.get(index);
            }
            if (item != null && item.isNotNullItem()) {
                if (item.template.id == 570) {
                    Service.gI().sendThongBao(pl, "Bạn không thể bán vật phẩm này");
                    return;
                }
                int quantity = item.quantity;
                if (quantity <= 0) {
                    return;
                }
                long unitCost = item.template.gold;
                if (item.template.id == 457) {
                    if (quantity >= 1) {
                        Input.gI().createFormBanSLL(pl);
                        return;
                    }
                    quantity = 1;
                } else {
                    unitCost /= 4;
                }
                if (unitCost <= 0) {
                    unitCost = 1;
                }
                long totalCost = unitCost * (long) quantity;

                String text = "Bạn có muốn bán\nx" + quantity
                        + " " + item.template.name + "\nvới giá là " + Util.numberToMoney(totalCost) + " vàng?";
                Message msg = null;
                try {
                    msg = new Message(7);
                    msg.writer().writeByte(where);
                    msg.writer().writeShort(index);
                    msg.writer().writeUTF(text);
                    pl.sendMessage(msg);
                } catch (Exception e) {
                    LoggerFactory.getLogger(ShopSellService.class).error("Unhandled exception", e);
                } finally {
                    if (msg != null) {
                        msg.cleanup();
                    }
                }
            }
        }
    }

    static void sellItem(Player pl, int where, int index) {
        if (pl == null || pl.inventory == null) {
            return;
        }
        synchronized (pl.inventory) {
            if (pl.idMark.getShopOpen() == null || pl.idMark.getTagNameShop() == null) {
                Service.gI().sendThongBao(pl, "Không thể thực hiện");
                return;
            }
            if (index < 0) {
                Service.gI().sendThongBao(pl, "Không thể thực hiện");
                return;
            }
            Item item;
            if (where == 0) {
                if (index >= pl.inventory.itemsBody.size()) {
                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    return;
                }
                item = pl.inventory.itemsBody.get(index);
            } else {
                if (index >= pl.inventory.itemsBag.size()) {
                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    return;
                }
                item = pl.inventory.itemsBag.get(index);
            }
            if (item != null && item.isNotNullItem()) {
                if (item.template.id == 570 || item.isNoSellOrDrop() || MagicTree.isPeaItem(item)) {
                    Service.gI().sendThongBao(pl, "Bạn không thể bán vật phẩm này");
                    return;
                }
                if (item.hasExpiry()) {
                    Service.gI().sendThongBao(pl, "Bạn không thể bán vật phẩm có hạn sử dụng");
                    return;
                }
                int quantity = item.quantity;
                if (quantity <= 0) {
                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    return;
                }
                long unitCost = item.template.gold;
                if (item.template.id == 457) {
                    quantity = 1;
                } else {
                    unitCost /= 4;
                }
                if (unitCost <= 0) {
                    unitCost = 1;
                }
                long totalCost = unitCost * (long) quantity;

                if (!pl.inventory.canAddGold(totalCost)) {
                    Service.gI().sendThongBao(pl, "Vàng sau khi bán vượt quá giới hạn");
                    return;
                }
                String soldName = item.template.name;
                boolean addToBuyBack = item.template.id != 457;
                if (addToBuyBack) {
                    BuyBackService.gI().addItem(pl, item);
                }
                if (where == 0) {
                    InventoryService.gI().subQuantityItemsBody(pl, item, quantity);
                    InventoryService.gI().sendItemBody(pl);
                    Service.gI().Send_Caitrang(pl);
                } else {
                    InventoryService.gI().subQuantityItemsBag(pl, item, quantity);
                    InventoryService.gI().sendItemBags(pl);
                }
                pl.inventory.addGoldClamped(totalCost);
                Service.gI().sendMoney(pl);
                Service.gI().sendThongBao(pl, "Đã bán " + soldName
                        + " thu được " + Util.numberToMoney(totalCost) + " vàng");
                if ("BUNMA".equals(pl.idMark.getTagNameShop())
                        || "DENDE".equals(pl.idMark.getTagNameShop())
                        || "APPULE".equals(pl.idMark.getTagNameShop())) {
                    AchievementService.gI().checkDoneTask(pl, ConstAchievement.TRUM_NHAT_VE_CHAI);
                }
            } else {
                Service.gI().sendThongBao(pl, "Không thể thực hiện");
            }
        }
    }

    static void getItemSideBoxLuckyRound(Player player, List<Item> items, byte type, int index) {
        if (items == null) {
            return;
        }
        if (index < 0 || index >= items.size()) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        Item item = items.get(index);
        switch (type) {
            case 0 -> { // nhận
                if (item.isNotNullItem()) {
                    if (InventoryService.gI().getCountEmptyBag(player) != 0) {
                        InventoryService.gI().addItemBag(player, item);
                        Service.gI().sendThongBao(player,
                                "Bạn nhận được " + (item.template.id == 189
                                        ? Util.numberToMoney(item.quantity) + " vàng" : item.template.name));
                        InventoryService.gI().sendItemBags(player);
                        items.remove(index);
                    } else {
                        Service.gI().sendThongBao(player, "Hành trang đã đầy");
                    }
                } else {
                    Service.gI().sendThongBao(player, "Không thể thực hiện");
                }
            }
            case 1 -> { // xóa
                items.remove(index);
                Service.gI().sendThongBao(player, "Xóa vật phẩm thành công");
            }
            case 2 -> { // nhận hết
                for (int i = items.size() - 1; i >= 0; i--) {
                    item = items.get(i);
                    if (InventoryService.gI().addItemBag(player, item)) {
                        Service.gI().sendThongBao(player,
                                "Bạn nhận được " + (item.template.id == 189
                                        ? Util.numberToMoney(item.quantity) + " vàng" : item.template.name));
                        items.remove(i);
                    }
                }
                InventoryService.gI().sendItemBags(player);
            }
        }
        ShopPacketWriter.openShopType4(player, player.idMark.getTagNameShop(), items);
    }

    static void buyItemDaBan(Player player, List<Item> items, byte type, int index) {
        if (items == null) {
            return;
        }
        if (index < 0 || index >= items.size()) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        Item item = items.get(index);
        if (item == null || !item.isNotNullItem()) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(player) == 0) {
            Service.gI().sendThongBao(player, "Hành trang đã đầy");
            return;
        }
        long giamualaingoc = item.template.gem / 2L;
        long giamualaivang = giamualaingoc == 0
                ? (item.template.gold / 2L > 0 ? item.template.gold / 2L : (long) Math.max(1, item.quantity) * 100L)
                : 0L;
        if (giamualaivang > 0 && player.inventory.gold < giamualaivang) {
            Service.gI().sendThongBao(player, "Bạn không có đủ vàng!");
            return;
        }
        if (giamualaingoc > 0 && player.inventory.gem < giamualaingoc) {
            Service.gI().sendThongBao(player, "Bạn không có đủ ngọc xanh!");
            return;
        }
        player.inventory.gem -= (int) giamualaingoc;
        player.inventory.gold -= giamualaivang;
        Service.gI().sendMoney(player);
        items.remove(index);
        InventoryService.gI().addItemBag(player, item);
        Service.gI().sendThongBao(player,
                "Bạn nhận được " + (item.template.id == 189
                        ? Util.numberToMoney(item.quantity) + " vàng" : item.template.name));
        InventoryService.gI().sendItemBags(player);
        ShopPacketWriter.openShopType8(player, player.idMark.getTagNameShop(), items);
    }
}
