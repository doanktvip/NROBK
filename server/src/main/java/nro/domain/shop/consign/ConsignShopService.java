package nro.domain.shop.consign;


import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import nro.consts.ConstNpc;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.world.npc.NpcService;
import nro.network.Message;
import nro.domain.player.Player;
import nro.domain.item.InventoryService;
import nro.domain.item.ItemService;
import nro.domain.common.Service;

/**
 *
 * @author By Mr Blue
 * 
 */

public class ConsignShopService {

    private static ConsignShopService instance;

    public static ConsignShopService gI() {
        if (instance == null) {
            instance = new ConsignShopService();
        }
        return instance;
    }

    private List<ConsignItem> snapshotItems() {
        synchronized (ConsignShopManager.gI().consignLock) {
            return new ArrayList<>(ConsignShopManager.gI().listItem);
        }
    }

    private List<ConsignItem> getItemKyGui2(Player pl, byte tab, byte to, byte max) {
        List<ConsignItem> filtered = snapshotItems().stream()
                .filter(it -> it != null && it.tab == tab && !it.isBuy)
                .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
                .collect(Collectors.toList());

        List<ConsignItem> result = new ArrayList<>();
        for (int i = to; i <= max && i < filtered.size(); i++) {
            result.add(filtered.get(i));
        }
        return result;
    }

    private List<ConsignItem> getItemKyGui(Player pl, byte tab, byte... max) {
        List<ConsignItem> filtered = snapshotItems().stream()
                .filter(it -> it != null && it.tab == tab && !it.isBuy && it.player_sell != pl.id)
                .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
                .collect(Collectors.toList());

        List<ConsignItem> result = new ArrayList<>();

        if (max.length == 2) {
            int from = max[0], to = max[1];
            for (int i = from; i < to && i < filtered.size(); i++) {
                result.add(filtered.get(i));
            }
        } else if (max.length == 1) {
            int limit = max[0];
            for (int i = 0; i < limit && i < filtered.size(); i++) {
                result.add(filtered.get(i));
            }
        } else {
            return filtered;
        }

        return result;
    }

    private List<ConsignItem> getItemKyGui() {
        return snapshotItems().stream()
                .filter(it -> it != null && !it.isBuy)
                .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
                .collect(Collectors.toList());
    }

    private boolean isKyGui(Item item) {
        switch (item.template.type) {
            case 27:
                switch (item.template.id) {
                    case 921:
                    case 1155:
                    case 1156:
                    case 568:
                        return true;
                }
                return false;
            case 21:
            case 72:
                return true;
        }
        for (int i = 0; i < item.itemOptions.size(); i++) {
            if (item.itemOptions.get(i).optionTemplate.id == 86) {
                return true;
            }
        }
        return false;
    }

    private boolean SubThoiVang(Player pl, int quatity) {
        if (pl == null || pl.inventory == null || pl.inventory.itemsBag == null || quatity <= 0) {
            return false;
        }
        for (Item item : pl.inventory.itemsBag) {
            if (item != null && item.isNotNullItem() && item.template.id == 457 && item.quantity >= quatity) {
                InventoryService.gI().subQuantityItemsBag(pl, item, quatity);
                return true;
            }
        }
        return false;
    }

    public void buyItem(Player pl, int id) {
        if (pl == null || pl.inventory == null || pl.nPoint == null) {
            return;
        }
        if (pl.nPoint.power < 17000000000L) {
            Service.gI().sendThongBao(pl, "Yêu cầu sức mạnh lớn hơn 17 tỷ");
            openShopKyGui(pl);
            return;
        }
        boolean bought = false;
        String boughtItemName = null;
        synchronized (ConsignShopManager.gI().consignLock) {
            synchronized (pl.inventory) {
                ConsignItem it = getItemBuyLocked(id);
                if (it == null || it.isBuy) {
                    Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
                    return;
                }
                if (it.player_sell == pl.id) {
                    Service.gI().sendThongBao(pl, "Không thể mua vật phẩm bản thân đăng bán");
                    openShopKyGui(pl);
                    return;
                }
                if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                    Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                    return;
                }
                if (it.goldSell > 0) {
                    if (pl.inventory.gold < it.goldSell) {
                        Service.gI().sendThongBao(pl, "Bạn không đủ vàng để mua vật phẩm");
                        return;
                    }
                    pl.inventory.gold -= it.goldSell;
                } else if (it.gemSell > 0) {
                    if (pl.inventory.gem < it.gemSell) {
                        Service.gI().sendThongBao(pl, "Bạn không đủ Ngọc Xanh để mua vật phẩm này!");
                        return;
                    }
                    pl.inventory.gem -= it.gemSell;
                } else {
                    Service.gI().sendThongBao(pl, "Giá vật phẩm ký gửi không hợp lệ");
                    return;
                }

                it.isBuy = true;
                Item item = ItemService.gI().createNewItem(it.itemId);
                item.quantity = it.quantity;
                item.itemOptions.addAll(it.options);
                InventoryService.gI().addItemBag(pl, item);
                boughtItemName = item.template.name;
                ConsignShopManager.gI().save();
                bought = true;
            }
        }
        if (bought) {
            Service.gI().sendMoney(pl);
            InventoryService.gI().sendItemBags(pl);
            Service.gI().sendThongBao(pl, "Bạn đã nhận được " + boughtItemName);
            openShopKyGui(pl);
        }
    }

    private ConsignItem getItemBuyLocked(int id) {
        for (ConsignItem it : ConsignShopManager.gI().listItem) {
            if (it != null && it.id == id && !it.isBuy) {
                return it;
            }
        }
        return null;
    }

    private ConsignItem getItemBuyLocked(Player pl, int id) {
        for (ConsignItem it : ConsignShopManager.gI().listItem) {
            if (it != null && it.id == id && it.player_sell == pl.id) {
                return it;
            }
        }
        return null;
    }

    public ConsignItem getItemBuy(int id) {
        synchronized (ConsignShopManager.gI().consignLock) {
            return getItemBuyLocked(id);
        }
    }

    public ConsignItem getItemBuy(Player pl, int id) {
        synchronized (ConsignShopManager.gI().consignLock) {
            return getItemBuyLocked(pl, id);
        }
    }

    public void openShopKyGui(Player pl, byte index, int page) {
        if (page > getItemKyGui(pl, index).size()) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-100);
            msg.writer().writeByte(index);
            List<ConsignItem> items = getItemKyGui(pl, index);
            List<ConsignItem> itemsSend = getItemKyGui2(pl, index, (byte) (page * 20), (byte) (page * 20 + 20));
            byte tab = (byte) (items.size() / 20 > 0 ? (items.size() / 20) + 1 : 1);
            msg.writer().writeByte(tab); // max page
            msg.writer().writeByte(page);
            msg.writer().writeByte(itemsSend.size());
            for (int j = 0; j < itemsSend.size(); j++) {
                ConsignItem itk = itemsSend.get(j);
                Item it = ItemService.gI().createNewItem(itk.itemId);
                it.itemOptions.clear();
                if (itk.options.isEmpty()) {
                    it.itemOptions.add(new ItemOption(73, 0));
                } else {
                    it.itemOptions.addAll(itk.options);
                }
                msg.writer().writeShort(it.template.id);
                msg.writer().writeShort(itk.id);
                msg.writer().writeInt(itk.goldSell);
                msg.writer().writeInt(itk.gemSell);
                msg.writer().writeByte(0); // buy type
                if (pl.getSession().version >= 222) {
                    msg.writer().writeInt(itk.quantity);
                } else {
                    msg.writer().writeByte(itk.quantity);
                }
                msg.writer().writeByte(itk.player_sell == pl.id ? 1 : 0); // isMe
                msg.writer().writeByte(it.itemOptions.size());
                for (int a = 0; a < it.itemOptions.size(); a++) {
                    msg.writer().writeByte(it.itemOptions.get(a).optionTemplate.id);
                    msg.writer().writeInt(it.itemOptions.get(a).param);
                }
                msg.writer().writeByte(0);
            }
            pl.sendMessage(msg);
        } catch (IOException e) {
            LoggerFactory.getLogger(ConsignShopService.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    public void upItemToTop(Player pl, int id) {
        ConsignItem it = getItemBuy(id);
        if (it == null || it.isBuy) {
            Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
            return;
        }
        if (it.player_sell != pl.id) {
            Service.gI().sendThongBao(pl, "Vật phẩm không thuộc quyền sở hữu");
            openShopKyGui(pl);
            return;
        }
        pl.idMark.setIdItemUpTop(id);
        NpcService.gI().createMenuConMeo(pl, ConstNpc.UP_TOP_ITEM, -1, "Bạn có muốn đưa vật phẩm ['" + ItemService.gI().createNewItem(it.itemId).template.name + "'] của bản thân lên trang đầu?\nYêu cầu 5 Ngọc Xanh.", "Đồng ý", "Từ Chối");
    }

    public void StartupItemToTop(Player pl) {
        if (pl == null || pl.inventory == null) {
            return;
        }
        synchronized (ConsignShopManager.gI().consignLock) {
            synchronized (pl.inventory) {
                ConsignItem target = getItemBuyLocked(pl, pl.idMark.getIdItemUpTop());
                if (target == null || target.isBuy) {
                    Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
                    return;
                }
                if (!SubThoiVang(pl, 2)) {
                    Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 2 thỏi vàng đưa vật phẩm lên trang đầu");
                    return;
                }
                target.isUpTop = 1;
                ConsignShopManager.gI().listItem.sort(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed());
                ConsignShopManager.gI().save();
            }
        }
        InventoryService.gI().sendItemBags(pl);
        Service.gI().sendThongBao(pl, "Đưa vật phẩm lên trang đầu thành công");
        openShopKyGui(pl);
    }

    public void claimOrDel(Player pl, byte action, int id) {
        if (pl == null || pl.inventory == null) {
            return;
        }
        boolean success = false;
        String notifyMsg = null;
        synchronized (ConsignShopManager.gI().consignLock) {
            synchronized (pl.inventory) {
                ConsignItem it = getItemBuyLocked(pl, id);
                switch (action) {
                    case 1: // hủy vật phẩm
                        if (it == null || it.isBuy) {
                            Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
                            return;
                        }
                        if (it.player_sell != pl.id) {
                            Service.gI().sendThongBao(pl, "Vật phẩm không thuộc quyền sở hữu");
                            openShopKyGui(pl);
                            return;
                        }
                        if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                            Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                            return;
                        }
                        if (ConsignShopManager.gI().listItem.remove(it)) {
                            Item item = ItemService.gI().createNewItem(it.itemId);
                            item.quantity = it.quantity;
                            item.itemOptions.addAll(it.options);
                            InventoryService.gI().addItemBag(pl, item);
                            ConsignShopManager.gI().save();
                            success = true;
                            notifyMsg = "Hủy bán vật phẩm thành công";
                        }
                        break;
                    case 2: // nhận tiền
                        if (it == null || !it.isBuy) {
                            Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc chưa được bán");
                            return;
                        }
                        if (it.player_sell != pl.id) {
                            Service.gI().sendThongBao(pl, "Vật phẩm không thuộc quyền sở hữu");
                            openShopKyGui(pl);
                            return;
                        }
                        if (it.goldSell > 0 && InventoryService.gI().getCountEmptyBag(pl) < 1) {
                            Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                            return;
                        }
                        if (ConsignShopManager.gI().listItem.remove(it)) {
                            if (it.goldSell > 0) {
                                Item tvAdd = ItemService.gI().createNewItem((short) 457);
                                tvAdd.quantity = Math.max(1, it.goldSell - it.goldSell * 10 / 100);
                                InventoryService.gI().addItemBag(pl, tvAdd);
                            } else if (it.gemSell > 0) {
                                pl.inventory.gem += Math.max(1, it.gemSell - it.gemSell * 10 / 100);
                            }
                            ConsignShopManager.gI().save();
                            success = true;
                            notifyMsg = "Bạn đã bán vật phẩm thành công";
                        }
                        break;
                }
            }
        }
        if (success) {
            InventoryService.gI().sendItemBags(pl);
            Service.gI().sendMoney(pl);
            Service.gI().sendThongBao(pl, notifyMsg);
            openShopKyGui(pl);
        }
    }

    public List<ConsignItem> getItemCanKiGui(Player pl) {
        List<ConsignItem> its = new ArrayList<>();
        snapshotItems().stream().filter((it) -> (it != null && it.player_sell == pl.id)).forEachOrdered((it) -> {
            its.add(it);
        });
        pl.inventory.itemsBag.stream().filter((it) -> (itemCanConsign(it))).forEachOrdered((it) -> {
            its.add(new ConsignItem(InventoryService.gI().getIndexBag(pl, it), it.template.id, (int) pl.id, (byte) 4, -1, -1, it.quantity, (byte) -1, it.itemOptions, false));
        });
        return its;
    }

    public boolean itemCanConsign(Item it) {
        if (it != null && it.template != null) {
            if (it.itemOptions.stream().anyMatch(op -> op.optionTemplate.id == 86)
                    || it.itemOptions.stream().anyMatch(op -> op.optionTemplate.id == 87)
                    || it.template.type == 14
                    || it.template.type == 15
                    || it.template.type == 6
                    || it.template.id >= 14 && it.template.id <= 20) {
                return true;
            }
        }
        return false;
    }

    public int getMaxId() {
        synchronized (ConsignShopManager.gI().consignLock) {
            int max = 0;
            for (ConsignItem it : ConsignShopManager.gI().listItem) {
                if (it != null && it.id > max) {
                    max = it.id;
                }
            }
            return max;
        }
    }

    public byte getTabKiGui(Item it) {
        if (it.template.type >= 0 && it.template.type <= 2) {
            return 0;
        } else if ((it.template.type >= 3 && it.template.type <= 4)) {
            return 1;
        } else if (it.template.type == 29) {
            return 2;
        } else {
            return 3;
        }
    }

    public void KiGui(Player pl, int id, int money, byte moneyType, int quantity) {
        if (pl == null || pl.inventory == null || pl.inventory.itemsBag == null) {
            return;
        }
        try {
            boolean listed = false;
            synchronized (ConsignShopManager.gI().consignLock) {
                synchronized (pl.inventory) {
                    if (id < 0 || id >= pl.inventory.itemsBag.size()) {
                        openShopKyGui(pl);
                        return;
                    }
                    Item bagItem = pl.inventory.itemsBag.get(id);
                    if (bagItem == null || !bagItem.isNotNullItem()) {
                        openShopKyGui(pl);
                        return;
                    }
                    Item it = ItemService.gI().copyItem(bagItem);
                    for (Item.ItemOption opt : it.itemOptions) {
                        if (opt != null && opt.optionTemplate.id == 30) {
                            Service.gI().sendThongBao(pl, "Vật phẩm không thể kí gửi");
                            openShopKyGui(pl);
                            return;
                        }
                    }
                    if (money <= 0 || quantity <= 0 || quantity > bagItem.quantity) {
                        openShopKyGui(pl);
                        return;
                    }
                    if (quantity > 99) {
                        Service.gI().sendThongBao(pl, "Ký gửi tối đa x99");
                        openShopKyGui(pl);
                        return;
                    }
                    if (moneyType == 0 && money > 100_000) {
                        Service.gI().sendThongBao(pl, "không thể ký gửi quá 100000 thỏi vàng");
                        return;
                    }
                    if (moneyType == 1 && money > 1_000_000) {
                        Service.gI().sendThongBao(pl, "không thể ký gửi quá 1000000 ngọc");
                        return;
                    }
                    if (moneyType != 0 && moneyType != 1) {
                        Service.gI().sendThongBao(pl, "Có lỗi xảy ra");
                        openShopKyGui(pl);
                        return;
                    }
                    // Kiểm tra nếu chính vật phẩm ký gửi là Thỏi vàng (457) thì phải đủ cả phí đăng bán + số lượng ký gửi
                    if (bagItem.template.id == 457 && bagItem.quantity < quantity + 1) {
                        Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 1 thỏi vàng để làm phí đăng bán");
                        return;
                    }
                    if (!SubThoiVang(pl, 1)) {
                        Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 1 thỏi vàng để làm phí đăng bán");
                        return;
                    }
                    InventoryService.gI().subQuantityItemsBag(pl, bagItem, quantity);
                    int goldSell = (moneyType == 0) ? money : -1;
                    int gemSell = (moneyType == 1) ? money : -1;
                    ConsignShopManager.gI().listItem.add(new ConsignItem(
                            getMaxId() + 1, it.template.id, (int) pl.id, getTabKiGui(it),
                            goldSell, gemSell, quantity, (byte) 0, it.itemOptions, false));
                    ConsignShopManager.gI().save();
                    listed = true;
                }
            }
            if (listed) {
                InventoryService.gI().sendItemBags(pl);
                openShopKyGui(pl);
                Service.gI().sendMoney(pl);
                Service.gI().sendThongBao(pl, "Đăng bán thành công");
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(ConsignShopService.class).error("Unhandled exception", e);
        }
    }

    public void openShopKyGui(Player pl) {
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(2);
            msg.writer().writeByte(5);
            for (byte i = 0; i < 5; i++) {
                if (i == 4) {
                    msg.writer().writeUTF(ConsignShopManager.gI().tabName[i]);
                    msg.writer().writeByte(0);
                    msg.writer().writeByte(getItemCanKiGui(pl).size());
                    for (int j = 0; j < getItemCanKiGui(pl).size(); j++) {
                        ConsignItem itk = getItemCanKiGui(pl).get(j);
                        if (itk == null) {
                            continue;
                        }
                        Item it = ItemService.gI().createNewItem(itk.itemId);
                        it.itemOptions.clear();
                        if (itk.options.isEmpty()) {
                            it.itemOptions.add(new ItemOption(73, 0));
                        } else {
                            it.itemOptions.addAll(itk.options);
                        }
                        msg.writer().writeShort(it.template.id);
                        msg.writer().writeShort(itk.id);
                        msg.writer().writeInt(itk.goldSell);
                        msg.writer().writeInt(itk.gemSell);
                        if (getItemBuy(pl, itk.id) == null) {
                            msg.writer().writeByte(0); // buy type
                        } else if (itk.isBuy) {
                            msg.writer().writeByte(2);
                        } else {
                            msg.writer().writeByte(1);
                        }
                        msg.writer().writeInt(itk.quantity);
                        msg.writer().writeByte(1); // isMe
                        msg.writer().writeByte(it.itemOptions.size());
                        for (int a = 0; a < it.itemOptions.size(); a++) {
                            msg.writer().writeByte(it.itemOptions.get(a).optionTemplate.id);
                            msg.writer().writeInt(it.itemOptions.get(a).param);
                        }
                        msg.writer().writeByte(0);
                        msg.writer().writeByte(0);
                    }
                } else {
                    List<ConsignItem> items = getItemKyGui(pl, i);
                    List<ConsignItem> itemsSend = getItemKyGui2(pl, i, (byte) 0, (byte) 20);
                    msg.writer().writeUTF(ConsignShopManager.gI().tabName[i]);
                    byte tab = (byte) (items.size() / 20 > 0 ? (items.size() / 20) + 1 : 1);
                    msg.writer().writeByte(tab); // max page
                    msg.writer().writeByte(itemsSend.size());
                    for (int j = 0; j < itemsSend.size(); j++) {
                        ConsignItem itk = itemsSend.get(j);
                        Item it = ItemService.gI().createNewItem(itk.itemId);
                        it.itemOptions.clear();
                        if (itk.options.isEmpty()) {
                            it.itemOptions.add(new ItemOption(73, 0));
                        } else {
                            it.itemOptions.addAll(itk.options);
                        }
                        msg.writer().writeShort(it.template.id);
                        msg.writer().writeShort(itk.id);
                        msg.writer().writeInt(itk.goldSell);
                        msg.writer().writeInt(itk.gemSell);
                        msg.writer().writeByte(0); // buy type
                        msg.writer().writeInt(itk.quantity);
                        msg.writer().writeByte(itk.player_sell == pl.id ? 1 : 0); // isMe     
                        msg.writer().writeByte(it.itemOptions.size());
                        for (int a = 0; a < it.itemOptions.size(); a++) {
                            msg.writer().writeByte(it.itemOptions.get(a).optionTemplate.id);
                            msg.writer().writeInt(it.itemOptions.get(a).param);
                        }
                        msg.writer().writeByte(0);
                        msg.writer().writeByte(0);
                    }
                }
            }
            pl.sendMessage(msg);
        } catch (IOException e) {
            LoggerFactory.getLogger(ConsignShopService.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }
}
