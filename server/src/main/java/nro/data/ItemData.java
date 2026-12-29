package nro.data;

import java.nio.charset.StandardCharsets;
import nro.domain.world.npc.MagicTreeConfig;
import nro.network.Message;
import nro.network.MySession;
import nro.domain.player.system.Template;
import nro.domain.player.system.Template.ArrHead2Frames;
import nro.domain.player.system.Template.ItemOptionTemplate;
import nro.app.Manager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ItemData {

    private static final Logger LOG = LoggerFactory.getLogger(ItemData.class);
    private static final int ITEM_FIXED_BYTES = 16; // type(1) + gender(1) + nameLen(2) + descLen(2) + level(1) + strRequire(4) + iconID(2) + part(2) + isUpToUp(1)

    public static void updateItem(MySession session) {
        updateItemOptionItemplate(session);
        updateItemArrHead2FTemplate(session);
        int total = Manager.ITEM_TEMPLATES.size();
        int splitIndex = computeBalancedSplitIndex();
        int bytesPart1 = updateItemTemplate(session, splitIndex);
        int bytesPart2 = updateItemTemplate(session, splitIndex, total);
        if (bytesPart1 > 65000 || bytesPart2 > 65000) {
            LOG.warn("updateItem packet approaching 65535-byte limit: total={}, splitIndex={}, NRitem1={} bytes, NRitem2={} bytes",
                    total, splitIndex, bytesPart1, bytesPart2);
        } else {
            LOG.debug("Sent updateItem: total={}, splitIndex={}, NRitem1={} bytes, NRitem2={} bytes",
                    total, splitIndex, bytesPart1, bytesPart2);
        }
    }

    private static int computeBalancedSplitIndex() {
        int total = Manager.ITEM_TEMPLATES.size();
        if (total <= 1) {
            return total;
        }
        int[] itemSizes = new int[total];
        long totalBytes = 0;
        for (int i = 0; i < total; i++) {
            Template.ItemTemplate item = Manager.ITEM_TEMPLATES.get(i);
            int size = ITEM_FIXED_BYTES + utfByteLength(item.name) + utfByteLength(item.description);
            itemSizes[i] = size;
            totalBytes += size;
        }
        long halfTarget = (totalBytes + 5L + 7L) / 2L;
        long prefixBytes = 5L; // NRitem1 header: cmd(8), vsItem, sub(1), count(short)
        int splitIndex = 1;
        for (int i = 0; i < total - 1; i++) {
            long nextPrefix = prefixBytes + itemSizes[i];
            if (Math.abs(nextPrefix - halfTarget) <= Math.abs(prefixBytes - halfTarget)) {
                prefixBytes = nextPrefix;
                splitIndex = i + 1;
            } else {
                break;
            }
        }
        return Math.max(1, Math.min(splitIndex, total - 1));
    }

    private static int utfByteLength(String s) {
        return s == null ? 0 : s.getBytes(StandardCharsets.UTF_8).length;
    }

    private static void updateItemOptionItemplate(MySession session) {
        Message msg;
        try {
            msg = new Message(-28);
            msg.writer().writeByte(8);
            msg.writer().writeByte(DataGame.vsItem); //vcitem
            msg.writer().writeByte(0); //update option
            msg.writer().writeByte(Manager.ITEM_OPTION_TEMPLATES.size());
            for (ItemOptionTemplate io : Manager.ITEM_OPTION_TEMPLATES) {
                msg.writer().writeUTF(io.name);
                msg.writer().writeByte(io.type);
            }
            session.doSendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LOG.error("Error sending updateItemOptionItemplate", e);
        }
    }

    private static int updateItemTemplate(MySession session, int count) {
        Message msg;
        try {
            msg = new Message(-28);
            msg.writer().writeByte(8);

            msg.writer().writeByte(DataGame.vsItem); //vcitem
            msg.writer().writeByte(1); //reload itemtemplate
            msg.writer().writeShort(count);
            for (int i = 0; i < count; i++) {
                Template.ItemTemplate itemTemplate = Manager.ITEM_TEMPLATES.get(i);
                msg.writer().writeByte(resolveClientItemType(itemTemplate));
                msg.writer().writeByte(itemTemplate.gender);
                msg.writer().writeUTF(itemTemplate.name);
                msg.writer().writeUTF(itemTemplate.description);
                msg.writer().writeByte(itemTemplate.level);
                msg.writer().writeInt(itemTemplate.strRequire);
                msg.writer().writeShort(itemTemplate.iconID);
                msg.writer().writeShort(itemTemplate.part);
                msg.writer().writeBoolean(itemTemplate.isUpToUp);
            }
            int size = msg.writer().size();
            session.doSendMessage(msg);
            msg.cleanup();
            return size;
        } catch (Exception e) {
            LOG.error("Error sending updateItemTemplate", e);
            return -1;
        }
    }

    private static int updateItemTemplate(MySession session, int start, int end) {
        Message msg;
        try {
            msg = new Message(-28);
            msg.writer().writeByte(8);

            msg.writer().writeByte(DataGame.vsItem); //vcitem
            msg.writer().writeByte(2); //add itemtemplate
            msg.writer().writeShort(start);
            msg.writer().writeShort(end);
            for (int i = start; i < end; i++) {
                Template.ItemTemplate itemTemplate = Manager.ITEM_TEMPLATES.get(i);
                msg.writer().writeByte(resolveClientItemType(itemTemplate));
                msg.writer().writeByte(itemTemplate.gender);
                msg.writer().writeUTF(itemTemplate.name);
                msg.writer().writeUTF(itemTemplate.description);
                msg.writer().writeByte(itemTemplate.level);
                msg.writer().writeInt(itemTemplate.strRequire);
                msg.writer().writeShort(itemTemplate.iconID);
                msg.writer().writeShort(itemTemplate.part);
                msg.writer().writeBoolean(itemTemplate.isUpToUp);
            }
            int size = msg.writer().size();
            session.doSendMessage(msg);
            msg.cleanup();
            return size;
        } catch (Exception e) {
            LOG.error("Error sending updateItemTemplate", e);
            return -1;
        }
    }

    private static byte resolveClientItemType(Template.ItemTemplate itemTemplate) {
        if (itemTemplate == null) {
            return 0;
        }
        return MagicTreeConfig.getPeaLevel(itemTemplate.id) > 0 ? (byte) 6 : itemTemplate.type;
    }

    private static void updateItemArrHead2FTemplate(MySession session) {
        Message msg;
        try {
            msg = new Message(-28);
            msg.writer().writeByte(8);
            msg.writer().writeByte(DataGame.vsItem); //vcitem
            msg.writer().writeByte(100);
            msg.writer().writeShort(Manager.ARR_HEAD_2_FRAMES.size());
            for (ArrHead2Frames io : Manager.ARR_HEAD_2_FRAMES) {
                msg.writer().writeByte(io.frames.size());
                for (int i : io.frames) {
                    msg.writer().writeShort(i);
                }
            }
            session.doSendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LOG.error("Error sending updateItemOptionItemplate", e);
        }
    }
}
