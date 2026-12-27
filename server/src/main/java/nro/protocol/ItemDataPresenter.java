package nro.protocol;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import nro.data.DataRegistry;
import nro.data.DataSnapshot;
import nro.data.model.Head2Frames;
import nro.data.model.ItemOptionTemplate;
import nro.data.model.ItemTemplate;
import nro.network.GameSession;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Gửi gói `updateItem` (cmd = -28, sub = 8, type 0/100/1/2) khớp `Controller.cs::loadItemNew()`.
 */
public final class ItemDataPresenter {

    public static final byte VS_ITEM = 1;

    private static final Logger LOG = LoggerFactory.getLogger(ItemDataPresenter.class);

    private final DataRegistry registry;

    public ItemDataPresenter(DataRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "DataRegistry must not be null");
    }

    public void sendUpdateItem(GameSession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        DataSnapshot snap = registry.snapshot();
        List<ItemTemplate> items = new ArrayList<>(snap.items().values());
        items.sort(Comparator.comparingInt(ItemTemplate::id));
        int splitIndex = computeBalancedSplitIndex(items);

        sendItemOptionTemplates(session, snap);
        sendHead2Frames(session, snap);
        int batch1Bytes = sendItemTemplatesBatch1(session, items, splitIndex);
        int batch2Bytes = sendItemTemplatesBatch2(session, items, splitIndex);
        LOG.info("Sent updateItem to session={}: total={}, splitIndex={}, NRitem1={} bytes, NRitem2={} bytes",
                session.id(), items.size(), splitIndex, batch1Bytes, batch2Bytes);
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

    private int sendItemTemplatesBatch1(GameSession session, List<ItemTemplate> items, int splitIndex) {
        Message batch1 = new Message(-28);
        try {
            batch1.writer().writeByte(8);
            batch1.writer().writeByte(VS_ITEM);
            batch1.writer().writeByte(1); // type 1: 0 .. splitIndex
            batch1.writer().writeShort(splitIndex);
            for (int i = 0; i < splitIndex; i++) {
                writeItemTemplate(batch1, items.get(i));
            }
            int size = batch1.getData().length;
            session.sendMessage(batch1);
            return size;
        } catch (IOException e) {
            batch1.close();
            LOG.warn("Failed to build ItemTemplate batch1 for session={}", session.id(), e);
            return 0;
        }
    }

    /**
     * Gửi gói `type = 100` (`NRitem100` — `array_head_2_frames`) khớp `Controller.cs::loadItemNew()` & `readArrHead()`.
     * Gửi trước `type = 2` để Client lưu đủ RMS `NRitem100` trước khi `type = 2` kích hoạt `clientOk()`.
     */
    private void sendHead2Frames(GameSession session, DataSnapshot snap) {
        List<Head2Frames> rows = new ArrayList<>(snap.head2Frames().values());
        rows.sort(Comparator.comparingInt(Head2Frames::id));

        List<int[]> parsedRows = new ArrayList<>(rows.size());
        for (Head2Frames row : rows) {
            int[] frames = parseIntArray(row.data());
            if (frames.length > 0) {
                parsedRows.add(frames);
            }
        }

        Message msg = new Message(-28);
        try {
            msg.writer().writeByte(8);
            msg.writer().writeByte(VS_ITEM);
            msg.writer().writeByte(100); // type 100: NRitem100
            msg.writer().writeShort(parsedRows.size());
            for (int[] frames : parsedRows) {
                msg.writer().writeByte(frames.length);
                for (int headId : frames) {
                    msg.writer().writeShort(headId);
                }
            }
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build NRitem100 (type=100) for session={}", session.id(), e);
        }
    }

    private int sendItemTemplatesBatch2(GameSession session, List<ItemTemplate> items, int splitIndex) {
        int total = items.size();
        Message batch2 = new Message(-28);
        try {
            batch2.writer().writeByte(8);
            batch2.writer().writeByte(VS_ITEM);
            batch2.writer().writeByte(2); // type 2: splitIndex .. total (sets isUpdateItem=false & triggers clientOk)
            batch2.writer().writeShort(splitIndex);
            batch2.writer().writeShort(total);
            for (int i = splitIndex; i < total; i++) {
                writeItemTemplate(batch2, items.get(i));
            }
            int size = batch2.getData().length;
            session.sendMessage(batch2);
            return size;
        } catch (IOException e) {
            batch2.close();
            LOG.warn("Failed to build ItemTemplate batch2 for session={}", session.id(), e);
            return 0;
        }
    }

    static int computeBalancedSplitIndex(List<ItemTemplate> items) {
        int total = items.size();
        if (total <= 1) {
            return total;
        }
        int totalBytes = 0;
        int[] sizes = new int[total];
        for (int i = 0; i < total; i++) {
            int sz = estimateItemBytes(items.get(i));
            sizes[i] = sz;
            totalBytes += sz;
        }
        int halfTarget = totalBytes / 2;
        int acc = 0;
        for (int i = 0; i < total; i++) {
            acc += sizes[i];
            if (acc >= halfTarget) {
                return Math.max(1, Math.min(i + 1, total - 1));
            }
        }
        return total / 2;
    }

    private static int estimateItemBytes(ItemTemplate item) {
        String name = item.name() != null ? item.name() : "";
        String desc = item.description() != null ? item.description() : "";
        return 16
                + name.getBytes(StandardCharsets.UTF_8).length
                + desc.getBytes(StandardCharsets.UTF_8).length;
    }

    private static int[] parseIntArray(String json) {
        if (json == null || json.isBlank()) {
            return new int[0];
        }
        try {
            JsonElement el = JsonParser.parseString(json);
            if (!el.isJsonArray()) {
                return new int[0];
            }
            JsonArray arr = el.getAsJsonArray();
            int[] result = new int[arr.size()];
            for (int i = 0; i < arr.size(); i++) {
                result[i] = arr.get(i).getAsInt();
            }
            return result;
        } catch (RuntimeException e) {
            return new int[0];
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
