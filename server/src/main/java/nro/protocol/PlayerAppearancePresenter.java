package nro.protocol;

import nro.data.model.FlagBag;
import nro.network.GameSession;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Khung Presenter Ngoại hình (Đeo lưng -64/-63, Pet theo sau/Linh thú 31, Danh hiệu 24/2)
 * đối chiếu từng byte với `Controller.cs` & `Controller2.cs`.
 */
public final class PlayerAppearancePresenter {

    private static final Logger LOG = LoggerFactory.getLogger(PlayerAppearancePresenter.class);

    public void sendFlagBag(GameSession session, int playerId, int flagBagId) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = new Message(-64);
        try {
            msg.writer().writeInt(playerId);
            msg.writer().writeByte(flagBagId);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send flagBag for player={}", playerId, e);
        }
    }

    public void sendFlagBagImage(GameSession session, FlagBag flagBag) {
        if (session == null || !session.isConnected() || flagBag == null) {
            return;
        }
        int[] icons = parseIconIds(flagBag.iconData());
        Message msg = new Message(-63);
        try {
            msg.writer().writeByte(flagBag.id());
            msg.writer().writeByte(icons.length);
            for (int id : icons) {
                msg.writer().writeShort(id);
            }
            msg.writer().writeShort(flagBag.id());
            for (int id : icons) {
                msg.writer().writeInt(id);
            }
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send flagBagImage id={}", flagBag.id(), e);
        }
    }

    /**
     * Gửi Pet theo sau / Linh thú (cmd = 31), khớp `Controller2.cs` dòng 570-628.
     */
    public void sendPetFollow(
            GameSession session,
            int playerId,
            boolean active,
            int smallId,
            int frameCount,
            int[] frameSequence,
            int width,
            int height) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = new Message(31);
        try {
            msg.writer().writeInt(playerId);
            msg.writer().writeByte(active ? 1 : 0);
            if (active) {
                msg.writer().writeShort(smallId);
                msg.writer().writeByte(frameCount);
                if (frameCount > 0 && frameSequence != null) {
                    msg.writer().writeByte(frameSequence.length);
                    for (int frame : frameSequence) {
                        msg.writer().writeByte(frame);
                    }
                    msg.writer().writeShort(width);
                    msg.writer().writeShort(height);
                }
            }
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send petFollow for player={}", playerId, e);
        }
    }

    /**
     * Gửi Danh hiệu (`cmd = 24`, sub = `2`), khớp `Controller.cs::read_opt()` dòng 3110 & 6329-6337.
     */
    public void sendTitle(GameSession session, int playerId, int titleType, int bannerId) {
        if (session == null || !session.isConnected()) {
            return;
        }
        Message msg = new Message(24);
        try {
            msg.writer().writeByte(2);
            msg.writer().writeInt(playerId);
            msg.writer().writeByte(titleType);
            msg.writer().writeShort(bannerId);
            session.sendMessage(msg);
        } catch (IOException e) {
            msg.close();
            LOG.debug("Failed to send title for player={}", playerId, e);
        }
    }

    private static int[] parseIconIds(String raw) {
        if (raw == null || raw.isBlank()) {
            return new int[0];
        }
        String cleaned = raw.replace("[", "").replace("]", "").trim();
        if (cleaned.isEmpty()) {
            return new int[0];
        }
        String[] parts = cleaned.split(",");
        List<Integer> ids = new ArrayList<>(parts.length);
        for (String p : parts) {
            try {
                ids.add(Integer.parseInt(p.trim()));
            } catch (NumberFormatException ignored) {
                // bỏ qua token không phải số
            }
        }
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }
}
