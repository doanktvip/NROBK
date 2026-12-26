package nro.protocol;

import nro.data.DataRegistry;
import nro.data.DataSnapshot;
import nro.data.model.ItemOptionTemplate;
import nro.data.model.ItemTemplate;
import nro.network.GameSession;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Gửi gói `updateItem` (cmd = -28, sub = 8, type 0/1/2) khớp `Controller.cs::loadItemNew()`.
 */
public final class ItemDataPresenter {

    public static final byte VS_ITEM = 1;

    private static final Logger LOG = LoggerFactory.getLogger(ItemDataPresenter.class);
    private static final int BATCH_SPLIT_INDEX = 500;

    private final DataRegistry registry;

    public ItemDataPresenter(DataRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "DataRegistry must not be null");
    }

    public void sendUpdateItem(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        DataSnapshot snap = registry.snapshot();
        sendItemOptionTemplates(session, snap);
        sendItemTemplatesBatch(session, snap);
    }

    private void sendItemOptionTemplates(GameSession session, DataSnapshot snap) {
        List<ItemOptionTemplate> options = new ArrayList<>(snap.itemOptions().values());
        options.sort(Comparator.comparingInt(ItemOptionTemplate::id));

        Message msg = new Message(-28);
        try {
            msg.writer().writeByte(8);
            msg.writer().writeByte(VS_ITEM);
            msg.writer().writeByte(0); // type 0: ItemOptionTemplate
            msg.writer().writeByte(options.size());
            for (ItemOptionTemplate opt : options) {
                msg.writer().writeUTF(opt.name());
                msg.writer().writeByte(opt.type());
            }
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build ItemOptionTemplate packet for session={}", session.id(), e);
        }
    }

    private void sendItemTemplatesBatch(GameSession session, DataSnapshot snap) {
        List<ItemTemplate> items = new ArrayList<>(snap.items().values());
        items.sort(Comparator.comparingInt(ItemTemplate::id));

        int total = items.size();
        int firstEnd = Math.min(total, BATCH_SPLIT_INDEX);

        Message batch1 = new Message(-28);
        try {
            batch1.writer().writeByte(8);
            batch1.writer().writeByte(VS_ITEM);
            batch1.writer().writeByte(1); // type 1: 0 .. firstEnd
            batch1.writer().writeShort(firstEnd);
            for (int i = 0; i < firstEnd; i++) {
                writeItemTemplate(batch1, items.get(i));
            }
            session.sendMessage(batch1);
        } catch (IOException e) {
            batch1.close();
            LOG.warn("Failed to build ItemTemplate batch1 for session={}", session.id(), e);
        }

        Message batch2 = new Message(-28);
        try {
            batch2.writer().writeByte(8);
            batch2.writer().writeByte(VS_ITEM);
            batch2.writer().writeByte(2); // type 2: firstEnd .. total
            batch2.writer().writeShort(firstEnd);
            batch2.writer().writeShort(total);
            for (int i = firstEnd; i < total; i++) {
                writeItemTemplate(batch2, items.get(i));
            }
            session.sendMessage(batch2);
        } catch (IOException e) {
            batch2.close();
            LOG.warn("Failed to build ItemTemplate batch2 for session={}", session.id(), e);
        }
    }

    private static void writeItemTemplate(Message msg, ItemTemplate item) throws IOException {
        msg.writer().writeByte(item.type());
        msg.writer().writeByte(item.gender());
        msg.writer().writeUTF(item.name());
        msg.writer().writeUTF(item.description() != null ? item.description() : "");
        msg.writer().writeByte(item.level());
        msg.writer().writeInt(0); // strRequire
        msg.writer().writeShort(item.iconId());
        msg.writer().writeShort(item.part());
        msg.writer().writeBoolean(item.upToUp());
    }
}
