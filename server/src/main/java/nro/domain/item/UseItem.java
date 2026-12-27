package nro.domain.item;



import org.slf4j.LoggerFactory;
import nro.domain.item.use.BoxAndGiftUseHandler;
import nro.domain.item.use.BuffAndCharmUseHandler;
import nro.domain.item.use.EquipmentUseHandler;
import nro.domain.item.use.MiscItemUseHandler;
import nro.domain.item.use.SkillBookUseHandler;
import nro.domain.item.use.TeleportAndCapsuleUseHandler;
import nro.domain.trade.Input;
import nro.domain.trade.TransactionService;
import nro.domain.boss.Boss;
import nro.domain.boss.mini.SoiHecQuyn;
import nro.domain.event.shenron.SummonDragon;
import nro.domain.combine.CombineService;
import nro.domain.boss.BossID;
import nro.consts.ConstItem;
import nro.domain.player.radar.Card;
import nro.domain.player.RadarService;
import nro.domain.player.radar.RadarCard;
import nro.consts.ConstMap;
import nro.consts.ConstNpc;
import nro.consts.ConstPlayer;
import nro.domain.event.shenron.Shenron_Service;
import nro.domain.item.Item.ItemOption;
import static java.awt.SystemColor.text;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import nro.consts.ConstTaskBadges;
import nro.domain.world.map.ItemMap;
import nro.domain.world.map.Zone;
import nro.domain.player.Inventory;
import nro.domain.world.npc.NpcService;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.skill.Skill;
import nro.network.Message;
import nro.domain.world.map.ChangeMapService;
import nro.utils.SkillUtil;
import nro.app.Manager;
import nro.db.repository.common.ItemRepository;
import nro.domain.item.DropRateResolver;
import nro.domain.common.Service;
import nro.utils.Util;
import nro.network.MySession;
import nro.domain.world.npc.MabuEgg;
import nro.domain.player.PetService;
import nro.domain.player.PlayerService;
import nro.domain.task.TaskService;
import nro.domain.world.map.MapService;
import nro.domain.dungeon.NgocRongNamecService;
import nro.domain.world.map.ItemMapService;
import nro.domain.world.npc.DuaHauEgg;
import nro.app.Manager;
import static nro.app.Manager.isTopSukienChanged;
import nro.domain.event.ChatGlobalService;
import nro.domain.task.BadgesTaskService;
import nro.utils.Logger;

/**
 *
 * @author By Mr Blue
 *
 */
public class UseItem {

    public static final int ITEM_BOX_TO_BODY_OR_BAG = 0;
    public static final int ITEM_BAG_TO_BOX = 1;
    public static final int ITEM_BODY_TO_BOX = 3;
    public static final int ITEM_BAG_TO_BODY = 4;
    public static final int ITEM_BODY_TO_BAG = 5;
    public static final int ITEM_BAG_TO_PET_BODY = 6;
    public static final int ITEM_BODY_PET_TO_BAG = 7;
    public static final int ITEM_BAG_TO_RUONG = 8;

    private static final byte DO_USE_ITEM = 0;
    private static final byte DO_THROW_ITEM = 1;
    private static final byte ACCEPT_THROW_ITEM = 2;
    private static final byte ACCEPT_USE_ITEM = 3;

    private static UseItem instance;
    private static final Random rand = new Random();

    private UseItem() {

    }

    public static UseItem gI() {
        if (instance == null) {
            instance = new UseItem();
        }
        return instance;
    }



    public void doItem(Player player, Message _msg) {
        TransactionService.gI().cancelTrade(player);
        Message msg = null;
        byte type;
        try {
            type = _msg.reader().readByte();
            int where = _msg.reader().readByte();
            int index = _msg.reader().readByte();
            switch (type) {
                case DO_USE_ITEM -> {
                    if (player != null && player.inventory != null) {
                        if (index != -1) {
                            if (index < 0) {
                                return;
                            }
                            Item item = player.inventory.itemsBag.get(index);
                            if (item.isNotNullItem()) {
                                if (item.template.type == 7) {
                                    msg = new Message(-43);
                                    msg.writer().writeByte(type);
                                    msg.writer().writeByte(where);
                                    msg.writer().writeByte(index);
                                    msg.writer().writeUTF("Bạn chắc chắn học " + player.inventory.itemsBag.get(index).template.name + "?");
                                    player.sendMessage(msg);
                                } else if (item.template.id == 570) {
                                    if (!Util.isAfterMidnight(player.woodChest.lastTimeRewardWoodChest)) {
                                        Service.gI().sendThongBao(player, "Hãy chờ đến ngày mai");
                                        return;
                                    }
                                    msg = new Message(-43);
                                    msg.writer().writeByte(type);
                                    msg.writer().writeByte(where);
                                    msg.writer().writeByte(index);
                                    msg.writer().writeUTF("Bạn chắc muốn mở\n" + player.inventory.itemsBag.get(index).template.name + " ?");
                                    player.sendMessage(msg);
                                } else if (item.template.type == 22) {
                                    if (player.zone.items.stream().filter(it -> it != null && it.itemTemplate.type == 22).count() > 2) {
                                        Service.gI().sendThongBaoOK(player, "Mỗi map chỉ đặt được 3 Vệ Tinh");
                                        return;
                                    }
                                    msg = new Message(-43);
                                    msg.writer().writeByte(type);
                                    msg.writer().writeByte(where);
                                    msg.writer().writeByte(index);
                                    msg.writer().writeUTF("Bạn chắc muốn dùng\n" + player.inventory.itemsBag.get(index).template.name + " ?");
                                    player.sendMessage(msg);
                                } else {
                                    UseItem.gI().useItem(player, item, index);
                                }
                            }
                        } else {
                            int iditem = _msg.reader().readShort();
                            Item item = EquipmentUseHandler.gI().finditem(player, iditem);
                            UseItem.gI().useItem(player, item, index);
                        }
                    }
                }
                case DO_THROW_ITEM -> {
                    if (!(player.zone.map.mapId == 21 || player.zone.map.mapId == 22 || player.zone.map.mapId == 23)) {
                        Item item = null;
                        if (index < 0) {
                            return;
                        }
                        if (where == 0) {
                            item = player.inventory.itemsBody.get(index);
                        } else {
                            item = player.inventory.itemsBag.get(index);
                        }

                        if (item.isNotNullItem() && item.template.id == 570) {
                            Service.gI().sendThongBao(player, "Không thể bỏ vật phẩm này.");
                            return;
                        }
                        if (!item.isNotNullItem()) {
                            return;
                        }
                        msg = new Message(-43);
                        msg.writer().writeByte(type);
                        msg.writer().writeByte(where);
                        msg.writer().writeByte(index);
                        msg.writer().writeUTF("Bạn chắc chắn muốn vứt " + item.template.name + "?");
                        player.sendMessage(msg);
                    } else {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                    }
                }
                case ACCEPT_THROW_ITEM -> {
                    InventoryService.gI().throwItem(player, where, index);
                    Service.gI().point(player);
                    InventoryService.gI().sendItemBags(player);
                }
                case ACCEPT_USE_ITEM ->
                    UseItem.gI().useItem(player, player.inventory.itemsBag.get(index), index);
            }
        } catch (Exception e) {
            Logger.logException(UseItem.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }


    private void useItem(Player pl, Item item, int indexBag) {
        if (item != null && item.isNotNullItem()) {

            if (item.template.id == 570) {
                if (!Util.isAfterMidnight(pl.woodChest.lastTimeRewardWoodChest)) {
                    Service.gI().sendThongBao(pl, "Hãy chờ đến ngày mai");
                } else {
                    BoxAndGiftUseHandler.gI().openRuongGo(pl);
                }
                return;
            }
            if (item.template.strRequire <= pl.nPoint.power) {
                if (BoxAndGiftUseHandler.gI().tryOpenDbItemBox(pl, item)) {
                    return;
                }
                switch (item.template.type) {
                    case 33: //card
                        EquipmentUseHandler.gI().UseCard(pl, item);
                        break;
                    case 7: //sách học, nâng skill
                        SkillBookUseHandler.gI().learnSkill(pl, item);
                        break;
                    case 6: //đậu thần
                        BuffAndCharmUseHandler.gI().eatPea(pl);
                        break;
                    case 12: //ngọc rồng các loại
                        TeleportAndCapsuleUseHandler.gI().controllerCallRongThan(pl, item);
                        break;
                    case 23: //thú cưỡi mới
                    case 24: //thú cưỡi cũ
                        InventoryService.gI().itemBagToBody(pl, indexBag);
                        break;
                    case 11: //item bag
                        InventoryService.gI().itemBagToBody(pl, indexBag);
                        Service.gI().sendFlagBag(pl);
                        break;
                    case 25: {
                        InventoryService.gI().itemBagToBody(pl, indexBag);
                    }
                    default:
                        switch (item.template.id) {
                            case 992: // Nhan thoi khong
                                pl.type = 2;
                                pl.maxTime = 5;
                                Service.gI().Transport(pl);
                                break;
                            case 361:
                                pl.idGo = (short) Util.nextInt(0, 6);
                                NgocRongNamecService.gI().menuCheckTeleNamekBall(pl);
                                InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                                InventoryService.gI().sendItemBags(pl);
                                break;
                            case 892:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 882, 883, 884);
                                Service.gI().point(pl);
                                break;
                            case 893:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 885, 886, 887);
                                Service.gI().point(pl);
                                break;
                            case 908:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 891, 892, 893);
                                Service.gI().point(pl);
                                break;
                            case 909:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 894, 895, 896);
                                Service.gI().point(pl);
                                break;
                            case 910:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 897, 898, 899);
                                Service.gI().point(pl);
                                break;
                            case 916:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 925, 926, 927);
                                Service.gI().point(pl);
                                break;
                            case 917:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 928, 929, 930);
                                Service.gI().point(pl);
                                break;
                            case 918:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 931, 932, 933);
                                Service.gI().point(pl);
                                break;
                            case 919:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 934, 935, 936);
                                Service.gI().point(pl);
                                break;
                            case 936:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 718, 719, 720);
                                Service.gI().point(pl);
                                break;
                            case 942:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 966, 967, 968);
                                Service.gI().point(pl);
                                break;
                            case 943:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 969, 970, 971);
                                Service.gI().point(pl);
                                break;
                            case 944:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 972, 973, 974);
                                Service.gI().point(pl);
                                break;
                            case 967:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1050, 1051, 1052);
                                Service.gI().point(pl);
                                break;
                            case 1008:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1074, 1075, 1076);
                                Service.gI().point(pl);
                                break;
                            case 1039:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1089, 1090, 1091);
                                Service.gI().point(pl);
                                break;
                            case 1040:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1092, 1093, 1094);
                                Service.gI().point(pl);
                                break;
                            case 1046:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, -1, -1, -1);
                                Service.gI().point(pl);
                                break;
                            case 1107:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1155, 1156, 1157);
                                Service.gI().point(pl);
                                break;
                            case 1114:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1158, 1159, 1160);
                                Service.gI().point(pl);
                                break;
                            case 1188:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1183, 1184, 1185);
                                Service.gI().point(pl);
                                break;
                            case 1202:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1201, 1202, 1203);
                                Service.gI().point(pl);
                                break;
                            case 1203:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1201, 1202, 1203);
                                Service.gI().point(pl);
                                break;
                            case 1207:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1077, 1078, 1079);
                                Service.gI().point(pl);
                                break;
                            case 1224:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1227, 1228, 1229);
                                Service.gI().point(pl);
                                break;
                            case 1225:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1233, 1234, 1235);
                                Service.gI().point(pl);
                                break;
                            case 1226:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1230, 1231, 1232);
                                Service.gI().point(pl);
                                break;
                            case 1243:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1245, 1246, 1247);
                                Service.gI().point(pl);
                                break;
                            case 1244:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1248, 1249, 1250);
                                Service.gI().point(pl);
                                break;
                            case 1256:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1267, 1268, 1269);
                                Service.gI().point(pl);
                                break;
                            case 1318:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1299, 1300, 1301);
                                Service.gI().point(pl);
                                break;
                            case 1347:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1302, 1303, 1304);
                                Service.gI().point(pl);
                                break;
                            case 1414:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1341, 1342, 1343);
                                Service.gI().point(pl);
                                break;
                            case 1435:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1347, 1348, 1349);
                                Service.gI().point(pl);
                                break;
                            case 1452:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1365, 1366, 1367);
                                Service.gI().point(pl);
                                break;
                            case 1458:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1368, 1369, 1370);
                                Service.gI().point(pl);
                                break;
                            case 1482:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1398, 1399, 1400);
                                Service.gI().point(pl);
                                break;
                            case 1497:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1401, 1402, 1403);
                                Service.gI().point(pl);
                                break;
                            case 1550:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1428, 1429, 1430);
                                Service.gI().point(pl);
                                break;
                            case 1551:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1425, 1426, 1427);
                                Service.gI().point(pl);
                                break;
                            case 1564:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1437, 1438, 1439);
                                Service.gI().point(pl);
                                break;
                            case 1568:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1443, 1444, 1445);
                                Service.gI().point(pl);
                                break;
                            case 1573:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1446, 1447, 1448);
                                Service.gI().point(pl);
                                break;
                            case 1596:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1473, 1474, 1475);
                                Service.gI().point(pl);
                                break;
                            case 1597:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1473, 1474, 1475);
                                Service.gI().point(pl);
                                break;
                            case 1611:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1488, 1494, 1495);
                                Service.gI().point(pl);
                                break;
                            case 1620:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1496, 1497, 1498);
                                Service.gI().point(pl);
                                break;
                            case 1621:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1496, 1497, 1498);
                                Service.gI().point(pl);
                                break;
                            case 1622:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1488, 1489, 1490);
                                Service.gI().point(pl);
                                break;
                            case 1629:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1505, 1506, 1507);
                                Service.gI().point(pl);
                                break;
                            case 1630:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1508, 1509, 1510);
                                Service.gI().point(pl);
                                break;
                            case 1631:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1513, 1516, 1517);
                                Service.gI().point(pl);
                                break;
                            case 1633:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1523, 1524, 1525);
                                Service.gI().point(pl);
                                break;
                            case 1654:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1526, 1529, 1530);
                                Service.gI().point(pl);
                                break;
                            case 1668:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1550, 1551, 1552);
                                Service.gI().point(pl);
                                break;
                            case 1682:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1558, 1559, 1560);
                                Service.gI().point(pl);
                                break;
                            case 1683:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1561, 1562, 1563);
                                Service.gI().point(pl);
                                break;
                            case 1686:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1572, 1573, 1574);
                                Service.gI().point(pl);
                                break;
                            case 1750:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1464, 1465, 1466);
                                Service.gI().point(pl);
                                break;
                            case 1765:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1662, 1663, 1664);
                                Service.gI().point(pl);
                                break;
                            case 1789:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1724, 1725, 1726);
                                Service.gI().point(pl);
                                break;
                            case 1727:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1616, 1617, 1618);
                                Service.gI().point(pl);
                                break;
                            case 1729:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1621, 1622, 1623);
                                Service.gI().point(pl);
                                break;
                            case 1766:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1665, 1666, 1667);
                                Service.gI().point(pl);
                                break;
                            case 1767:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1668, 1669, 1670);
                                Service.gI().point(pl);
                                break;
                            case 1768:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1671, 1672, 1673);
                                Service.gI().point(pl);
                                break;
                            case 1769:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1674, 1675, 1676);
                                Service.gI().point(pl);
                                break;
                            case 1770:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1677, 1678, 1679);
                                Service.gI().point(pl);
                                break;
                            case 1771:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1680, 1681, 1682);
                                Service.gI().point(pl);
                                break;
                            case 1655: // capule kich hoat
                                TeleportAndCapsuleUseHandler.gI().CapsuleKichHoat(pl, item);
                                break;
                            case 1787: // capule kich hoat
                                TeleportAndCapsuleUseHandler.gI().MapRiengTu(pl, item);
                                break;
                            case 718: // vé tặng ngọc
                                MiscItemUseHandler.gI().VeTangNgoc(pl, item);
                                break;
                            case 1575: // pháo bômg
                                BoxAndGiftUseHandler.gI().PhaoBong(pl, item);
                                break;
                            case 1576: // pháo bômg
                                BoxAndGiftUseHandler.gI().PhaoBongVip(pl, item);
                                break;
                            case 1609: // kem trai cay
                                BoxAndGiftUseHandler.gI().KemTraiCay(pl, item);
                                break;
                            case 1608:
                                BoxAndGiftUseHandler.gI().QuaThieuNhi(pl, item);
                                break;
                            case 1822: // rada ngọc rồng
                                TeleportAndCapsuleUseHandler.gI().RadaNgocRong(pl, item.template.id);
                                break;
                            case 1823: // rada ngọc rồng vip
                                TeleportAndCapsuleUseHandler.gI().RadaNgocRongVip(pl, item.template.id);
                                break;
                            case 1569: // kho báu hải tặc
                                BoxAndGiftUseHandler.gI().KhoBauHaiTac(pl, item.template.id);
                                break;
                            case 1798:
                            case 1801:
                            case 1799:
                            case 1800:
                            case 1802:
                                BoxAndGiftUseHandler.gI().ThucAnChoThan(pl, item);
                                break;
                            case 1652: // Sử dụng item Loa Thế Giới
                               try {
                                MiscItemUseHandler.gI().LoaTheGioi(pl, item);
                            } catch (Exception e) {
                                LoggerFactory.getLogger(UseItem.class).error("Unhandled exception", e);
                            }
                            break;
                            case 1776:
                                BoxAndGiftUseHandler.gI().OpenHopQuaThuong(pl, item.template.id);
                                break;
                            case 1777:
                                BoxAndGiftUseHandler.gI().OpenHopQuaVip(pl, item.template.id);
                                break;
                            case 1592:
                                BoxAndGiftUseHandler.gI().OpenHopQuaGokuDay(pl, item.template.id);
                                break;
                            case 1594:
                            case 1591:
                                BoxAndGiftUseHandler.gI().OpenHopQuaGokuDayVangNgoc(pl, item.template.id);
                                break;
                            case 1840:
                                BoxAndGiftUseHandler.gI().OpenHopQuaGokuDayVip(pl, item.template.id);
                                break;
                            case 1757:
                                BoxAndGiftUseHandler.gI().OpenHopQuaCadic(pl, item.template.id);
                                break;
                            case 1821:
                                TeleportAndCapsuleUseHandler.gI().OpenTrungRongNhi(pl, item.template.id);
                                break;
                            case 1635: // co bon la
                                BuffAndCharmUseHandler.gI().useItemTime(pl, item);
                                break;
                            case 1505:
                                Item gm = null;
                                if (item.isNotNullItem()) {
                                    if (item.isGiayMau()) {
                                        gm = item;
                                    }
                                }
                                NpcService.gI().createMenuConMeo(pl, ConstNpc.event3, -1,
                                        "|1|Gói Hộp đựng quà\n"
                                        + "|2|Giấy màu " + gm.quantity + "/99\n"
                                        + "|2|Giá vàng 2.000.000",
                                        "Đồng ý", "Đóng");

                                break;
                            case 1506:
                            case 1507:
                            case 1508:
                            case 1509:
                                NpcService.gI().createMenuConMeo(pl, ConstNpc.event3_1, -1,
                                        "Bạn muốn gói loại nào",
                                        "Gói Hộp quà nhẹ nhàng", "Gói Hộp quà chỉnh chu", "Từ chối");
                                break;
                            case 211: //nho tím
                            case 212: //nho xanh
                                BuffAndCharmUseHandler.gI().eatGrapes(pl, item);
                                break;
                            case 460:
                                MiscItemUseHandler.gI().XuongCho(pl, item);
                                break;
                            case 962:
                                MiscItemUseHandler.gI().C5(pl, item);
                                break;
                            case 963:
                                MiscItemUseHandler.gI().C7(pl, item);
                                break;
                            case 342:
                            case 343:
                            case 344:
                            case 345:
                                if (pl.zone.items.stream().filter(it -> it != null && it.itemTemplate.type == 22).count() < 3) {
                                    Service.gI().dropSatellite(pl, item, pl.zone, pl.location.x, pl.location.y);
                                    InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                                } else {
                                    Service.gI().sendThongBaoOK(pl, "Mỗi map chỉ đặt được 3 Vệ Tinh");
                                }
                                break;
                            case 380: //cskb
                                BoxAndGiftUseHandler.gI().openCSKB(pl, item);
                                break;
                            case 1614:
                            case 1615:
                            case 1616:
                            case 381: //cuồng nộ
                            case 382: //bổ huyết
                            case 383: //bổ khí
                            case 384: //giáp xên
                            case 385: //ẩn danh
                            case 379: //máy dò capsule
                            case 638: //commeson                           
                            case 579:
                            case 1045: //đuôi khỉ
                            case 663: //bánh pudding
                            case 664: //xúc xíc
                            case 665: //kem dâu
                            case 666: //mì ly
                            case 667: //sushi
                            case 764: //Khau Trang
                            case 1150:
                            case 1151:
                            case 1152:
                            case 1153:
                            case 1154:
                            case 1233:
                            case 1532:
                            case 1628:

                                BuffAndCharmUseHandler.gI().useItemTime(pl, item);
                                break;
                            case 880:
                            case 881:
                            case 882:
                                if (pl.itemTime.isEatMeal2) {
                                    Service.gI().sendThongBao(pl, "Chỉ được sử dụng 1 cái");
                                    break;
                                }
                                BuffAndCharmUseHandler.gI().useItemTime(pl, item);
                                break;
                            case 521: //tdlt
                                BuffAndCharmUseHandler.gI().useTDLT(pl, item);
                                break;
                            case 454: //bông tai
                                BuffAndCharmUseHandler.gI().usePorata(pl);
                                break;
                            case 921: //bông tai
                                BuffAndCharmUseHandler.gI().usePorata2(pl);
                                break;
                                case 1819: //bông tai
                                BuffAndCharmUseHandler.gI().usePorata3(pl);
                                break;
                            case 193: //gói 10 viên capsule
                                TeleportAndCapsuleUseHandler.gI().openCapsuleUI(pl);
                                InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                            case 194: //capsule đặc biệt
                                TeleportAndCapsuleUseHandler.gI().openCapsuleUI(pl);
                                break;
                            case 401: //đổi đệ tử
                                BuffAndCharmUseHandler.gI().changePet(pl, item);
                                break;
                            case 402: //sách nâng chiêu 1 đệ tử
                            case 403: //sách nâng chiêu 2 đệ tử
                            case 404: //sách nâng chiêu 3 đệ tử
                            case 759: //sách nâng chiêu 4 đệ tử
                                SkillBookUseHandler.gI().upSkillPet(pl, item);
                                break;
                            case 726:
                                MiscItemUseHandler.gI().ItemManhGiay(pl, item);
                                break;
                            case 727:
                            case 728:
                                MiscItemUseHandler.gI().ItemSieuThanThuy(pl, item);
                                break;
                            case 1775:
                                BoxAndGiftUseHandler.gI().OpenHopThanlinh(pl, item.template.id);
                                break;
                            case 648:
                                BoxAndGiftUseHandler.gI().NoelItemBox(pl, item);
                                break;
                            case 1171:
                                BoxAndGiftUseHandler.gI().ChuLunBox(pl, item);
                                break;
                            case 1560:
                                if (InventoryService.gI().findItem(pl.inventory.itemsBag, 1561) != null) {
                                    TeleportAndCapsuleUseHandler.gI().RuongNgocRong(pl, item);
                                } else {
                                    Service.gI().sendThongBao(pl, "Bạn không có chía khoá vàng!");
                                }
                                break;

                            case 1170:
                                BoxAndGiftUseHandler.gI().BlackGokuItemBoxEventNoel(pl, item);
                                break;
                            case 736:
                                ItemService.gI().OpenItem736(pl, item);
                                break;
                            case 987:
                                Service.gI().sendThongBao(pl, "Bảo vệ trang bị không bị rớt cấp"); //đá bảo vệ
                                break;
                            case 568: //quả trứng
                                if (pl.mabuEgg == null) {
                                    MabuEgg.createMabuEgg(pl);
                                    InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                                    if (pl.zone.map.mapId == (21 + pl.gender)) {
                                        if (pl.mabuEgg != null) {
                                            pl.mabuEgg.sendMabuEgg();
                                        }
                                    }
                                } else {
                                    Service.gI().sendThongBao(pl, "Bạn đã có quả trứng nên không thể sử dụng");
                                }
                                break;
                            case 2006:
                                Input.gI().createFormChangeNameByItem(pl);
                                break;
                            case 1758: {
                                Player player = pl;
                                if (player.pet != null) {
                                    InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                                    if (player.pet.playerSkill.skills.get(1).skillId != -1) {
                                        player.pet.openSkill2();
                                    } else {
                                        Service.gI().sendThongBao(player, "Ít nhất đệ tử ngươi phải có chiêu 2 chứ!");
                                        return;
                                    }
                                } else {
                                    Service.gI().sendThongBao(player, "Ngươi làm gì có đệ tử?");
                                    return;
                                }
                            }
                            break;
                            case 1759: {
                                Player player = pl;
                                if (player.pet != null) {
                                    InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                                    if (player.pet.playerSkill.skills.get(2).skillId != -1) {
                                        player.pet.openSkill3();
                                    } else {
                                        Service.gI().sendThongBao(player, "Ít nhất đệ tử ngươi phải có chiêu 3 chứ!");
                                        return;
                                    }
                                } else {
                                    Service.gI().sendThongBao(player, "Ngươi làm gì có đệ tử?");
                                    return;
                                }
                            }
                            break;
                            case 1795: //đổi đệ tử
                                BuffAndCharmUseHandler.gI().changePetRamdom(pl, item);
                                break;
                            case 1760: {
                                Player player = pl;
                                if (player.pet != null) {
                                    InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                                    if (player.pet.playerSkill.skills.get(3).skillId != -1) {
                                        player.pet.openSkill4();
                                    } else {
                                        Service.gI().sendThongBao(player, "Ít nhất đệ tử ngươi phải có chiêu 4 chứ!");
                                        return;
                                    }
                                } else {
                                    Service.gI().sendThongBao(player, "Ngươi làm gì có đệ tử?");
                                    return;
                                }
                            }
                            break;
                        }
                        break;
                }
                TaskService.gI().checkDoneTaskUseItem(pl, item);
                InventoryService.gI().sendItemBags(pl);
            } else {
                Service.gI().sendThongBaoOK(pl, "Sức mạnh không đủ yêu cầu");
            }
        }
    }


    
    
    
















































    public void getItem(MySession session, Message msg) {
        EquipmentUseHandler.gI().getItem(session, msg);
    }

    public Item finditem(Player player, int iditem) {
        return EquipmentUseHandler.gI().finditem(player, iditem);
    }

    public void openRuongGo(Player player) {
        BoxAndGiftUseHandler.gI().openRuongGo(player);
    }

    public int calculateRequiredEmptySlots(int level) {
        return BoxAndGiftUseHandler.gI().calculateRequiredEmptySlots(level);
    }

    public void RadaNgocRong(Player player, int itemUseiD) {
        TeleportAndCapsuleUseHandler.gI().RadaNgocRong(player, itemUseiD);
    }

    public void RadaNgocRongVip(Player player, int itemUseiD) {
        TeleportAndCapsuleUseHandler.gI().RadaNgocRongVip(player, itemUseiD);
    }

    public void KhoBauHaiTac(Player player, int itemUseiD) {
        BoxAndGiftUseHandler.gI().KhoBauHaiTac(player, itemUseiD);
    }

    public void choseMapCapsule(Player pl, int index) {
        TeleportAndCapsuleUseHandler.gI().choseMapCapsule(pl, index);
    }

    public void eatPea(Player player) {
        BuffAndCharmUseHandler.gI().eatPea(player);
    }

    public void OpenHopThanlinh(Player player, int itemUseiD) {
        BoxAndGiftUseHandler.gI().OpenHopThanlinh(player, itemUseiD);
    }

    public void OpenHopQuaThuong(Player player, int itemUseiD) {
        BoxAndGiftUseHandler.gI().OpenHopQuaThuong(player, itemUseiD);
    }

    public void OpenTrungRongNhi(Player player, int itemUseiD) {
        TeleportAndCapsuleUseHandler.gI().OpenTrungRongNhi(player, itemUseiD);
    }

    public void OpenHopQuaVip(Player player, int itemUseiD) {
        BoxAndGiftUseHandler.gI().OpenHopQuaVip(player, itemUseiD);
    }

    public void OpenHopQuaGokuDay(Player player, int itemUseiD) {
        BoxAndGiftUseHandler.gI().OpenHopQuaGokuDay(player, itemUseiD);
    }

    public void OpenHopQuaGokuDayVangNgoc(Player player, int itemUseiD) {
        BoxAndGiftUseHandler.gI().OpenHopQuaGokuDayVangNgoc(player, itemUseiD);
    }

    public void OpenHopQuaGokuDayVip(Player player, int itemUseId) {
        BoxAndGiftUseHandler.gI().OpenHopQuaGokuDayVip(player, itemUseId);
    }

    public void OpenHopQuaCadic(Player player, int itemUseiD) {
        BoxAndGiftUseHandler.gI().OpenHopQuaCadic(player, itemUseiD);
    }

    public void NoelItemBox(Player pl, Item item) {
        BoxAndGiftUseHandler.gI().NoelItemBox(pl, item);
    }

    public void HopQuaChinhChu(Player pl, Item item) {
        BoxAndGiftUseHandler.gI().HopQuaChinhChu(pl, item);
    }

    public void HopQuaNheNhang(Player pl, Item item) {
        BoxAndGiftUseHandler.gI().HopQuaNheNhang(pl, item);
    }

    public void BlackGokuItemBoxEventNoel(Player pl, Item item) {
        BoxAndGiftUseHandler.gI().BlackGokuItemBoxEventNoel(pl, item);
    }

    public void C5(Player pl, Item item) {
        MiscItemUseHandler.gI().C5(pl, item);
    }

    public void C7(Player pl, Item item) {
        MiscItemUseHandler.gI().C7(pl, item);
    }

    public void ChuLunBox(Player pl, Item item) {
        BoxAndGiftUseHandler.gI().ChuLunBox(pl, item);
    }

    public void NonNoelDo(Player pl, Item item) {
        MiscItemUseHandler.gI().NonNoelDo(pl, item);
    }

    public void LoaTheGioi(Player pl, Item item) {
        MiscItemUseHandler.gI().LoaTheGioi(pl, item);
    }

    public void TuiVang(Player pl, Item item) {
        BoxAndGiftUseHandler.gI().TuiVang(pl, item);
    }

    public void UseCard(Player pl, Item item) {
        EquipmentUseHandler.gI().UseCard(pl, item);
    }

}
