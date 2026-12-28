package nro.domain.trade;

import nro.db.repository.server.HistoryTransactionRepository;
import nro.domain.item.Item;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.network.Message;
import nro.domain.item.ItemService;
import nro.domain.player.PlayerService;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.utils.Logger;
import nro.utils.Util;
import java.util.ArrayList;
import java.util.List;
import nro.domain.bot.Bot;
import nro.app.ServerManager;

/**
 *
 * @author By Mr Blue
 * 
 */

public class Trade {

    public static final int TIME_TRADE = 180000;
    public static final int QUANLITY_MAX = 2_000_000_000;
    public static final int MAX_GOLD_TRADE_PER_TIME = 10_000_000;

    private final Object tradeLock = new Object();

    private Player player1;
    private Player player2;

    private long gold1Before;
    private long gold2Before;
    private List<Item> bag1Before;
    private List<Item> bag2Before;

    private List<Item> itemsBag1;
    private List<Item> itemsBag2;

    private List<Item> itemsTrade1;
    private List<Item> itemsTrade2;
    private int goldTrade1;
    private int goldTrade2;

    public byte accept;
    private boolean player1Accepted = false;
    private boolean player2Accepted = false;
    private boolean completed = false;

    private long lastTimeStart;
    private boolean start;

    public Trade(Player pl1, Player pl2) {
        this.player1 = pl1;
        this.player2 = pl2;
        this.gold1Before = pl1.inventory.gold;
        this.gold2Before = pl2.inventory.gold;
        this.bag1Before = InventoryService.gI().copyItemsBag(player1);
        this.bag2Before = InventoryService.gI().copyItemsBag(player2);
        this.itemsBag1 = InventoryService.gI().copyItemsBag(player1);
        this.itemsBag2 = InventoryService.gI().copyItemsBag(player2);
        this.itemsTrade1 = new ArrayList<>();
        this.itemsTrade2 = new ArrayList<>();
        TransactionService.PLAYER_TRADE.put(pl1, this);
        TransactionService.PLAYER_TRADE.put(pl2, this);
    }

    public void openTabTrade() {
        player1.idMark.setAcpTrade(true);
        player2.idMark.setAcpTrade(true);
        this.lastTimeStart = System.currentTimeMillis();
        this.start = true;
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(1);
            msg.writer().writeInt((int) player1.id);
            player2.sendMessage(msg);
            msg.cleanup();
            msg = new Message(-86);
            msg.writer().writeByte(1);
            msg.writer().writeInt((int) player2.id);
            player1.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(Trade.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void addItemTrade(Player pl, byte index, int quantity) {
        synchronized (tradeLock) {
            if (completed || pl == null || player1 == null || player2 == null) {
                return;
            }
            if (pl.getSession() != null && pl.getSession().actived) {
                if (index == -1) { // Giao dịch vàng
                    if (quantity > MAX_GOLD_TRADE_PER_TIME || quantity < 0) {
                        Service.gI().sendThongBao(pl, "Số vàng giao dịch không được vượt quá " + MAX_GOLD_TRADE_PER_TIME + " vàng.");
                        sendUpdateGoldTrade(pl);
                        return;
                    }
                    if (pl.equals(this.player1)) {
                        goldTrade1 = quantity;
                    } else if (pl.equals(this.player2)) {
                        goldTrade2 = quantity;
                    }
                } else { // Giao dịch vật phẩm
                    List<Item> bag = pl.equals(this.player1) ? itemsBag1 : itemsBag2;
                    if (bag == null || index < 0 || index >= bag.size()) {
                        return;
                    }
                    Item item = bag.get(index);
                    if (item == null || !item.isNotNullItem()) {
                        return;
                    }
                    if (item.template.id == 570) {
                        Service.gI().sendThongBao(pl, "Không thể giao dịch Rương Gỗ");
                        removeItemTrade(pl, index);
                        return;
                    }
                    if (quantity > item.quantity || quantity < 0) {
                        return;
                    }
                    if (isItemCannotTran(item)) {
                        removeItemTrade(pl, index);
                    } else {
                        if (quantity > 99) {
                            int n = quantity / 99;
                            int left = quantity % 99;
                            for (int i = 0; i < n; i++) {
                                Item itemTrade = ItemService.gI().copyItem(item);
                                itemTrade.quantity = 99;
                                itemTrade.quantityGD = itemTrade.quantity;
                                if (pl.equals(this.player1)) {
                                    InventoryService.gI().subQuantityItem(itemsBag1, item, itemTrade.quantity);
                                    itemsTrade1.add(itemTrade);
                                } else {
                                    InventoryService.gI().subQuantityItem(itemsBag2, item, itemTrade.quantity);
                                    itemsTrade2.add(itemTrade);
                                }
                            }
                            if (left > 0) {
                                Item itemTrade = ItemService.gI().copyItem(item);
                                itemTrade.quantity = left;
                                itemTrade.quantityGD = itemTrade.quantity;
                                if (pl.equals(this.player1)) {
                                    InventoryService.gI().subQuantityItem(itemsBag1, item, itemTrade.quantity);
                                    itemsTrade1.add(itemTrade);
                                } else {
                                    InventoryService.gI().subQuantityItem(itemsBag2, item, itemTrade.quantity);
                                    itemsTrade2.add(itemTrade);
                                }
                            }
                        } else {
                            Item itemTrade = ItemService.gI().copyItem(item);
                            itemTrade.quantity = quantity != 0 ? quantity : 1;
                            itemTrade.quantityGD = itemTrade.quantity;
                            if (pl.equals(this.player1)) {
                                InventoryService.gI().subQuantityItem(itemsBag1, item, itemTrade.quantity);
                                itemsTrade1.add(itemTrade);
                            } else {
                                InventoryService.gI().subQuantityItem(itemsBag2, item, itemTrade.quantity);
                                itemsTrade2.add(itemTrade);
                            }
                        }
                    }
                }
            } else {
                Service.gI().sendThongBaoFromAdmin(pl,
                        "|5|VUI LÒNG KÍCH HOẠT TÀI KHOẢN TẠI\n|7|Liên Hệ Admin\n|5 ĐỂ MỞ GIAO DỊCH");
                removeItemTrade(pl, index);
            }
        }
    }

    private void sendUpdateGoldTrade(Player pl) {
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(5); // Mã lệnh để cập nhật vàng giao dịch
            if (pl.equals(player1)) {
                msg.writer().writeInt(0); // Đặt vàng về 0
            } else {
                msg.writer().writeInt(0); // Đặt vàng về 0
            }
            pl.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(Trade.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
    
    private void removeItemTrade(Player pl, byte index) {
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(2);
            msg.writer().write(index);
            pl.sendMessage(msg);
            Service.gI().sendThongBao(pl, "Không thể giao dịch vật phẩm này");
        } catch (Exception e) {
            Logger.logException(Trade.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private void removeItemTrade2(Player pl, byte index) {
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(2);
            msg.writer().write(index);
            pl.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(Trade.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private boolean isItemCannotTran(Item item) {
        for (Item.ItemOption io : item.itemOptions) {
            if (io.optionTemplate.id == 30) {
                return true;
            }
        }
        switch (item.template.id) {
            case 454:
            case 921:
                return true;
        }
        switch (item.template.type) {
            case 27: //
                if (item.template.id == 590) {
                    return true;
                } else {
                    return false;
                }
            case 5: //cải trang
            case 6: //đậu thần
            case 7: //sách skill
            case 8: //vật phẩm nhiệm vụ
            case 11: //flag bag
            case 13: //bùa
            case 22: //vệ tinh
            case 23: //ván bay
            case 24: //ván bay vip
            case 28: //cờ
            case 31: //bánh trung thu, bánh tết
            case 32: //giáp tập luyện
                return true;
            default:
                return false;
        }
    }

    public void cancelTrade() {
        synchronized (tradeLock) {
            if (completed) {
                return;
            }
            completed = true;
            String notifiText = "Giao dịch bị hủy bỏ";
            if (player1 != null) {
                Service.gI().sendThongBao(player1, notifiText);
            }
            if (player2 != null) {
                Service.gI().sendThongBao(player2, notifiText);
            }
            closeTab();
            dispose();
        }
    }

    private void closeTab() {
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(7);
            if (player1 != null) {
                player1.sendMessage(msg);
            }
            if (player2 != null) {
                player2.sendMessage(msg);
            }
        } catch (Exception e) {
            Logger.logException(Trade.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void dispose() {
        synchronized (tradeLock) {
            if (player1 != null) {
                if (player1.idMark != null) {
                    player1.idMark.setPlayerTradeId(-1);
                }
                TransactionService.PLAYER_TRADE.remove(player1);
            }
            if (player2 != null) {
                if (player2.idMark != null) {
                    player2.idMark.setPlayerTradeId(-1);
                }
                TransactionService.PLAYER_TRADE.remove(player2);
            }
            this.player1 = null;
            this.player2 = null;
            this.itemsBag1 = null;
            this.itemsBag2 = null;
            this.itemsTrade1 = null;
            this.itemsTrade2 = null;
        }
    }

    public void lockTran(Player pl) {
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(6);
            if (pl.equals(player1)) {
                msg.writer().writeInt(goldTrade1);
                msg.writer().writeByte(itemsTrade1.size());
                for (Item item : itemsTrade1) {
                    msg.writer().writeShort(item.template.id);
                    if (player1.getSession().version < 222) {
                        msg.writer().writeByte(item.quantity > Byte.MAX_VALUE ? Byte.MAX_VALUE : item.quantity);
                    } else {
                        msg.writer().writeInt(item.quantity);
                    }
                    msg.writer().writeByte(item.itemOptions.size());
                    for (Item.ItemOption io : item.itemOptions) {
                        msg.writer().writeByte(io.optionTemplate.id);
                        msg.writer().writeInt(io.param);
                    }
                }
                player2.sendMessage(msg);
            } else {
                msg.writer().writeInt(goldTrade2);
                msg.writer().writeByte(itemsTrade2.size());
                for (Item item : itemsTrade2) {
                    msg.writer().writeShort(item.template.id);
                    if (player2.getSession().version < 222) {
                        msg.writer().writeByte(item.quantity > Byte.MAX_VALUE ? Byte.MAX_VALUE : item.quantity);
                    } else {
                        msg.writer().writeInt(item.quantity);
                    }
                    msg.writer().writeByte(item.itemOptions.size());
                    for (Item.ItemOption io : item.itemOptions) {
                        msg.writer().writeByte(io.optionTemplate.id);
                        msg.writer().writeInt(io.param);
                    }
                }
                player1.sendMessage(msg);
            }
        } catch (Exception e) {
            Logger.logException(Trade.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
            if (player2.isBot) {
                if (pl.equals(player1)) {
                    ((Bot) player2).shop.CheckTraDe(itemsTrade1);
                }
            }
        }
    }

    public boolean isCompleted() {
        synchronized (tradeLock) {
            return completed;
        }
    }

    public boolean hasPlayer1Accepted() {
        synchronized (tradeLock) {
            return player1Accepted;
        }
    }

    public boolean hasPlayer2Accepted() {
        synchronized (tradeLock) {
            return player2Accepted;
        }
    }

    public void setGoldTrade(Player pl, int amount) {
        synchronized (tradeLock) {
            if (completed || pl == null || amount < 0) {
                return;
            }
            if (pl.equals(this.player1)) {
                this.goldTrade1 = amount;
            } else if (pl.equals(this.player2)) {
                this.goldTrade2 = amount;
            }
        }
    }

    public void acceptTrade(Player pl) {
        synchronized (tradeLock) {
            if (completed || pl == null || player1 == null || player2 == null) {
                return;
            }
            if (pl.equals(player1)) {
                if (player1Accepted) {
                    return;
                }
                player1Accepted = true;
            } else if (pl.equals(player2)) {
                if (player2Accepted) {
                    return;
                }
                player2Accepted = true;
            } else {
                return;
            }
            this.accept = (byte) ((player1Accepted ? 1 : 0) + (player2Accepted ? 1 : 0));
            if (player1Accepted && player2Accepted) {
                this.startTrade();
            }
        }
    }

    private void withOrderedLocks(Player p1, Player p2, Runnable action) {
        Object lock1;
        Object lock2;
        if (p1.id < p2.id) {
            lock1 = p1.inventory;
            lock2 = p2.inventory;
        } else if (p2.id < p1.id) {
            lock1 = p2.inventory;
            lock2 = p1.inventory;
        } else {
            lock1 = System.identityHashCode(p1.inventory) <= System.identityHashCode(p2.inventory)
                    ? p1.inventory : p2.inventory;
            lock2 = (lock1 == p1.inventory) ? p2.inventory : p1.inventory;
        }
        synchronized (lock1) {
            if (lock1 == lock2) {
                action.run();
            } else {
                synchronized (lock2) {
                    action.run();
                }
            }
        }
    }

    private static boolean isPlayerTradeReady(Player p) {
        if (p == null || p.inventory == null || p.inventory.itemsBag == null) {
            return false;
        }
        if (!p.isBot && p.getSession() != null && !p.getSession().isConnected()) {
            return false;
        }
        return true;
    }

    private void startTrade() {
        if (completed) {
            return;
        }
        completed = true;
        final Player p1 = this.player1;
        final Player p2 = this.player2;
        if (!isPlayerTradeReady(p1) || !isPlayerTradeReady(p2)) {
            return;
        }
        withOrderedLocks(p1, p2, () -> {
            if (!isPlayerTradeReady(p1) || !isPlayerTradeReady(p2)) {
                return;
            }
            byte tradeStatus = SUCCESS;
            if (goldTrade1 < 0 || goldTrade2 < 0
                    || p1.inventory.gold < goldTrade1
                    || p2.inventory.gold < goldTrade2) {
                tradeStatus = FAIL_INVALID_GOLD;
            } else if (!p1.inventory.canAddGold(goldTrade2)) {
                tradeStatus = FAIL_MAX_GOLD_PLAYER1;
            } else if (!p2.inventory.canAddGold(goldTrade1)) {
                tradeStatus = FAIL_MAX_GOLD_PLAYER2;
            }
            if (tradeStatus != SUCCESS) {
                sendNotifyTrade(tradeStatus);
                return;
            }
            for (Item item : itemsTrade1) {
                if (!p2.isBot) {
                    if (!InventoryService.gI().addItemList(itemsBag2, item)) {
                        tradeStatus = FAIL_NOT_ENOUGH_BAG_P1;
                        break;
                    }
                }
            }
            if (tradeStatus != SUCCESS) {
                sendNotifyTrade(tradeStatus);
                return;
            }
            for (Item item : itemsTrade2) {
                if (!p2.isBot) {
                    if (!InventoryService.gI().addItemList(itemsBag1, item)) {
                        tradeStatus = FAIL_NOT_ENOUGH_BAG_P2;
                        break;
                    }
                }
            }
            if (tradeStatus == SUCCESS) {
                p1.inventory.gold = p1.inventory.gold - goldTrade1 + goldTrade2;
                p2.inventory.gold = p2.inventory.gold - goldTrade2 + goldTrade1;
                p1.inventory.itemsBag = itemsBag1;
                p2.inventory.itemsBag = itemsBag2;

                if (p1.getSession() != null) {
                    InventoryService.gI().sendItemBags(p1);
                    PlayerService.gI().sendInfoHpMpMoney(p1);
                }
                if (p2.getSession() != null) {
                    InventoryService.gI().sendItemBags(p2);
                    PlayerService.gI().sendInfoHpMpMoney(p2);
                }

                if (p1.getSession() != null || p2.getSession() != null) {
                    HistoryTransactionRepository.insert(p1, p2, goldTrade1, goldTrade2, itemsTrade1, itemsTrade2,
                            bag1Before, bag2Before, p1.inventory.itemsBag, p2.inventory.itemsBag,
                            gold1Before, gold2Before, p1.inventory.gold, p2.inventory.gold);
                }
            }
            sendNotifyTrade(tradeStatus);
        });
    }

    private static final byte SUCCESS = 0;
    private static final byte FAIL_MAX_GOLD_PLAYER1 = 1;
    private static final byte FAIL_MAX_GOLD_PLAYER2 = 2;
    private static final byte FAIL_NOT_ENOUGH_BAG_P1 = 3;
    private static final byte FAIL_NOT_ENOUGH_BAG_P2 = 4;
    private static final byte FAIL_ACTVIE = 5;
    private static final byte FAIL_INVALID_GOLD = 6;

    private void sendNotifyTrade(byte status) {
        if (player1 == null || player2 == null) {
            return;
        }
        if (player1.idMark != null) {
            player1.idMark.setLastTimeTrade(System.currentTimeMillis());
        }
        if (player2.idMark != null) {
            player2.idMark.setLastTimeTrade(System.currentTimeMillis());
        }
        switch (status) {
            case SUCCESS:
                Service.gI().sendThongBao(player1, "Giao dịch thành công");
                Service.gI().sendThongBao(player2, "Giao dịch thành công");
                break;
            case FAIL_MAX_GOLD_PLAYER1:
                Service.gI().sendThongBao(player1, "Giao dịch thất bại do số lượng vàng sau giao dịch vượt tối đa");
                Service.gI().sendThongBao(player2, "Giao dịch thất bại do số lượng vàng " + player1.name + " sau giao dịch vượt tối đa");
                break;
            case FAIL_MAX_GOLD_PLAYER2:
                Service.gI().sendThongBao(player2, "Giao dịch thất bại do số lượng vàng sau giao dịch vượt tối đa");
                Service.gI().sendThongBao(player1, "Giao dịch thất bại do số lượng vàng " + player2.name + " sau giao dịch vượt tối đa");
                break;
            case FAIL_NOT_ENOUGH_BAG_P1:
                Service.gI().sendThongBao(player1, "Giao dịch thất bại vì " + player1.name + " không đủ chỗ chứa");
                Service.gI().sendThongBao(player2, "Giao dịch thất bại vì " + player1.name + " không đủ chỗ chứa");
                break;
            case FAIL_NOT_ENOUGH_BAG_P2:
                Service.gI().sendThongBao(player1, "Giao dịch thất bại vì " + player2.name + " không đủ chỗ chứa");
                Service.gI().sendThongBao(player2, "Giao dịch thất bại vì " + player2.name + " không đủ chỗ chứa");
                break;
            case FAIL_ACTVIE:
                Service.gI().sendThongBao(player1,
                        "Truy Cập: " + ServerManager.DOMAIN + "\n Để Mở Thành Viên");
                Service.gI().sendThongBao(player2,
                        "Truy Cập: " + ServerManager.DOMAIN + "\n Để Mở Thành Viên");
                break;
            case FAIL_INVALID_GOLD:
                Service.gI().sendThongBao(player1, "Giao dịch thất bại do số vàng không hợp lệ");
                Service.gI().sendThongBao(player2, "Giao dịch thất bại do số vàng không hợp lệ");
                break;
        }
    }

    public void addItemBot(Item it) {
        itemsTrade2.add(it);
    }

    public void update() {
        if (this.start && Util.canDoWithTime(lastTimeStart, TIME_TRADE)) {
            this.cancelTrade();
        }
    }
}
