package nro.domain.shop;

import java.util.List;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.player.system.Template;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.SkillUtil;
import org.slf4j.LoggerFactory;

/**
 * Đóng gói và gửi các gói tin {@code Message(-44)} mở giao diện Shop cho Client Unity:
 * <ul>
 *     <li>{@code type = 1}: Shop học kỹ năng ({@code KINANG_SHOP})</li>
 *     <li>{@code type = 3}: Shop bán đồ đa tiền tệ ({@code SPEC_SHOP})</li>
 *     <li>{@code type = 4}: Rương đồ Quay May Mắn ({@code ITEMS_LUCKY_ROUND})</li>
 *     <li>{@code type = 8}: Shop Mua lại đồ đã bán ({@code ITEMS_DABAN})</li>
 * </ul>
 */
final class ShopPacketWriter {

    private ShopPacketWriter() {
    }

    static void openShopType1(Player player, Shop shop) {
        if (shop == null) {
            return;
        }
        player.idMark.setShopOpen(shop);
        player.idMark.setTagNameShop(shop.tagName);
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(ShopService.KINANG_SHOP);
            msg.writer().writeByte(shop.tabShops.size());
            for (TabShop tab : shop.tabShops) {
                msg.writer().writeUTF(tab.name);
                msg.writer().writeByte(tab.itemShops.size());
                for (ItemShop itemShop : tab.itemShops) {
                    msg.writer().writeShort(itemShop.temp.id);
                    String[] subName = itemShop.temp.name.split("");
                    byte level = Byte.parseByte(subName[subName.length - 1]);

                    var skillTemplateId = SkillUtil.getTempSkillSkillByItemID(itemShop.temp.id);
                    var costPotential = SkillUtil.findSkillTemplate(skillTemplateId).skillss.stream()
                            .filter(s -> s.point == level)
                            .findFirst()
                            .map(s -> (int) s.powRequire)
                            .orElse(0);
                    msg.writer().writeLong(costPotential);

                    msg.writer().writeByte(itemShop.options.size());
                    for (Item.ItemOption option : itemShop.options) {
                        msg.writer().writeByte(option.optionTemplate.id);
                        msg.writer().writeInt(option.param);
                    }
                    msg.writer().writeByte(itemShop.isNew ? 1 : 0);
                    msg.writer().writeByte(0);
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(ShopPacketWriter.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    static void openShopType3(Player player, Shop shop) {
        player.idMark.setShopOpen(shop);
        player.idMark.setTagNameShop(shop != null ? shop.tagName : null);
        if (shop == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(ShopService.SPEC_SHOP);
            msg.writer().writeByte(shop.tabShops.size());
            for (TabShop tab : shop.tabShops) {
                msg.writer().writeUTF(tab.name);
                msg.writer().writeByte(tab.itemShops.size());
                for (ItemShop itemShop : tab.itemShops) {
                    msg.writer().writeShort(itemShop.temp.id);
                    msg.writer().writeShort(itemShop.getCurrencyIconId());
                    msg.writer().writeInt((int) Math.min(itemShop.cost, Integer.MAX_VALUE));
                    msg.writer().writeByte(itemShop.options.size());
                    for (Item.ItemOption option : itemShop.options) {
                        msg.writer().writeByte(option.optionTemplate.id);
                        msg.writer().writeInt(option.param);
                    }
                    msg.writer().writeByte(itemShop.isNew ? 1 : 0);
                    writeAppearancePreview(msg, itemShop.temp);
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(ShopPacketWriter.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    static void openShopType4(Player player, String tagName, List<Item> items) {
        if (items == null) {
            return;
        }
        player.idMark.setTagNameShop(tagName);
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(4);
            msg.writer().writeByte(1);
            msg.writer().writeUTF("Phần\nthưởng");
            msg.writer().writeByte(items.size());
            for (Item item : items) {
                msg.writer().writeShort(item.template.id);
                msg.writer().writeUTF("|7| LUCKY REWARD");
                msg.writer().writeByte(item.itemOptions.size() + 1);
                for (Item.ItemOption io : item.itemOptions) {
                    msg.writer().writeByte(io.optionTemplate.id);
                    msg.writer().writeInt(io.param);
                }
                msg.writer().writeByte(31);
                msg.writer().writeInt(item.quantity);
                msg.writer().writeByte(1);
                writeAppearancePreview(msg, item.template);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(ShopPacketWriter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    static void openShopType8(Player player, String tagName, List<Item> items) {
        if (items == null) {
            return;
        }
        player.idMark.setTagNameShop(tagName);
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(8);
            msg.writer().writeByte(1);
            msg.writer().writeUTF("Mua lại");
            msg.writer().writeByte(items.size());
            for (Item item : items) {
                int giamualaingoc = item.template.gem / 2;
                int giamualaivang = giamualaingoc == 0
                        ? ((int) item.template.gold / 2 > 0 ? (int) item.template.gold / 2 : item.quantity * 100)
                        : 0;
                msg.writer().writeShort(item.template.id);
                msg.writer().writeInt(giamualaivang);
                msg.writer().writeInt(giamualaingoc);
                msg.writer().writeInt(item.quantity);
                msg.writer().writeByte(item.itemOptions.size());
                for (Item.ItemOption io : item.itemOptions) {
                    msg.writer().writeByte(io.optionTemplate.id);
                    msg.writer().writeInt(io.param);
                }
                msg.writer().writeByte(0);
                writeAppearancePreview(msg, item.template);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(ShopPacketWriter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private static void writeAppearancePreview(Message msg, Template.ItemTemplate temp)
            throws Exception {
        if (temp.type == 5) {
            msg.writer().writeByte(1);
            msg.writer().writeShort(temp.head);
            msg.writer().writeShort(temp.body);
            msg.writer().writeShort(temp.leg);
            msg.writer().writeShort(-1);
        } else {
            msg.writer().writeByte(0);
        }
    }
}
