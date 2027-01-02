package nro.domain.world.map;

import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Player;
import nro.domain.player.PlayerService;
import nro.domain.task.TaskService;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.Util;

public class ItemMapService {

    private static ItemMapService instance;

    public static ItemMapService gI() {
        if (instance == null) {
            instance = new ItemMapService();
        }
        return instance;
    }

    public void pickItem(Player player, int itemMapId, boolean isThuHut) {
        if (player != null && player.zone != null && player.idMark != null) {
            if (isThuHut || player.isBot || Util.canDoWithTime(player.idMark.getLastTimePickItem(), 1000)) {
                player.zone.pickItem(player, itemMapId);
                player.idMark.setLastTimePickItem(System.currentTimeMillis());
            }
        }
    }

    public void pickItem(Zone zone, Player player, int itemMapId) {
        if (zone == null || player == null) {
            return;
        }
        ItemMap itemMap = zone.getItemMapByItemMapId(itemMapId);
        if (itemMap != null && !itemMap.isPickedUp) {
            synchronized (itemMap) {
                if (!itemMap.isPickedUp) {
                    if (itemMap.itemTemplate != null) {
                        if (itemMap.itemTemplate.type == 22) {
                            return;
                        }
                        int playerId = Math.abs(itemMap.playerId > 100_000_000
                                ? 1_000_000_000 - (int) itemMap.playerId
                                : (int) itemMap.playerId);
                        if (playerId == player.id || itemMap.playerId == player.id || itemMap.playerId == -1) {
                            Item item = ItemService.gI().createItemFromItemMap(itemMap);
                            boolean picked = false;

                            if (item.template.id == 648) {
                                if (!InventoryService.gI().findItemTatVoGiangSinh(player)) {
                                    Service.gI().sendThongBao(player, "Cần thêm Tất,vớ giáng sinh");
                                    return;
                                }
                            }

                            if (InventoryService.gI().addItemBag(player, item)) {
                                int itemType = item.template.type;
                                Message msg;
                                try {
                                    msg = new Message(-20);
                                    msg.writer().writeShort(itemMapId);
                                    switch (itemType) {
                                        case 9, 10, 34 -> {
                                            msg.writer().writeUTF(item.quantity > Short.MAX_VALUE
                                                    ? "Bạn vừa nhận được " + Util.formatNumber(item.quantity) + " " + item.template.name
                                                    : "");
                                            PlayerService.gI().sendInfoHpMpMoney(player);
                                        }
                                        default -> {
                                            switch (item.template.id) {
                                                case 73 -> msg.writer().writeUTF("");
                                                case 74 -> msg.writer().writeUTF("Bạn mới vừa ăn " + item.template.name);
                                                case 78 -> msg.writer().writeUTF("Wow, một cậu bé dễ thương!");
                                                default -> {
                                                    if (item.template.type >= 0 && item.template.type < 5) {
                                                        msg.writer().writeUTF("Bạn nhận được " + item.template.name);
                                                    }
                                                    if (item.template.id == 648) {
                                                        InventoryService.gI().subQuantityItemsBag(
                                                                player,
                                                                InventoryService.gI().findItemBag(player, 649),
                                                                1
                                                        );
                                                    }
                                                    InventoryService.gI().sendItemBags(player);
                                                }
                                            }
                                        }
                                    }
                                    msg.writer().writeShort(item.quantity > Short.MAX_VALUE ? 9999 : item.quantity);
                                    player.sendMessage(msg);
                                    msg.cleanup();
                                    Service.gI().sendToAntherMePickItem(player, itemMapId);

                                    if (picked) {
                                        if (itemMap.itemTemplate.id != 74) {
                                            itemMap.isPickedUp = true;
                                        }
                                    }

                                    if (!(zone.map.mapId >= 21 && zone.map.mapId <= 23
                                            && itemMap.itemTemplate != null && itemMap.itemTemplate.id == 74
                                            || zone.map.mapId >= 42 && zone.map.mapId <= 44
                                            && itemMap.itemTemplate != null && itemMap.itemTemplate.id == 78)) {
                                        zone.removeItemMap(itemMap);
                                    }
                                } catch (Exception e) {
                                    Logger.logException(ItemMapService.class, e);
                                }
                            } else {
                                if (!isBlackBall(item.template.id)
                                        && !isNamecBall(item.template.id)
                                        && !isNamecBallStone(item.template.id)) {
                                    Service.gI().sendThongBao(player, "Hành trang không còn chỗ trống, không thể nhặt thêm");
                                    return;
                                }
                            }

                            picked = true;
                        } else {
                            Service.gI().sendThongBao(player, "Không thể nhặt vật phẩm của người khác");
                            return;
                        }
                        TaskService.gI().checkDoneTaskPickItem(player, itemMap);
                        TaskService.gI().checkDoneSideTaskPickItem(player, itemMap);
                        TaskService.gI().checkDoneClanTaskPickItem(player, itemMap);
                    } else {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                    }
                }
            }
        }
    }

    public void removeItemMapAndSendClient(ItemMap itemMap) {
        sendItemMapDisappear(itemMap);
        removeItemMap(itemMap);
    }

    public void sendItemMapDisappear(ItemMap itemMap) {
        Message msg;
        try {
            msg = new Message(-21);
            msg.writer().writeShort(itemMap.itemMapId);
            Service.gI().sendMessAllPlayerInMap(itemMap.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(ItemMapService.class, e);
        }
    }

    public void removeItemMap(ItemMap itemMap) {
        itemMap.zone.removeItemMap(itemMap);
        itemMap.dispose();
    }

    public boolean findItemMapByPlayer(Player player, int tempId) {
        for (ItemMap it : player.zone.items) {
            if (it.playerId == player.id && it.itemTemplate.id == tempId) {
                return true;
            }
        }
        return false;
    }

    public boolean isBlackBall(int tempId) {
        return tempId >= 372 && tempId <= 378;
    }

    public boolean isNamecBall(int tempId) {
        return tempId >= 353 && tempId <= 360;
    }

    public boolean isNamecBallStone(int tempId) {
        return tempId == 362;
    }
}
