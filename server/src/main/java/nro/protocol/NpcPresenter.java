package nro.protocol;

import nro.data.DataRegistry;
import nro.data.model.NpcTemplate;
import nro.network.GameSession;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Objects;

/**
 * Presenter tương tác NPC (`cmd = 38` thoại NPC, `cmd = 32` menu NPC, `cmd = -34` cây đậu thần)
 * khớp từng byte với `Controller.cs`.
 */
public final class NpcPresenter {

    private static final Logger LOG = LoggerFactory.getLogger(NpcPresenter.class);

    private static final int[][] DEFAULT_PEA_POSITIONS = {
            {32, 86}, {5, 77}, {20, 66}, {22, 43}, {44, 53}
    };

    private final DataRegistry registry;

    public NpcPresenter(DataRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "DataRegistry must not be null");
    }

    public void sendNpcChat(GameSession session, int npcId, String text) {
        if (session == null || !session.isConnected()) {
            return;
        }
        int avatar = registry.findNpc(npcId).map(NpcTemplate::avatar).orElse(514);
        session.sendMessage(buildNpcChatMessage(npcId, text, avatar));
    }

    /**
     * Khớp `Controller.cs` `case 38:` (`InfoDlg.hide()` + `ChatPopup.addChatPopupMultiLine`).
     */
    Message buildNpcChatMessage(int npcId, String text, int avatar) {
        Message msg = new Message(38);
        try {
            msg.writer().writeShort(npcId);
            msg.writer().writeUTF(text != null ? text : "");
            msg.writer().writeShort(avatar);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build npcChat (38) npcId={}", npcId, e);
        }
        return msg;
    }

    public void sendNpcMenu(GameSession session, int npcId, String text, String... buttons) {
        if (session == null || !session.isConnected()) {
            return;
        }
        session.sendMessage(buildNpcMenuMessage(npcId, text, buttons));
    }

    /**
     * Khớp `Controller.cs` `case 32:` (`GameScr.gI().createMenu` + `ChatPopup`).
     */
    Message buildNpcMenuMessage(int npcId, String text, String... buttons) {
        String[] safeButtons = (buttons != null && buttons.length > 0) ? buttons : new String[]{"Đóng"};
        Message msg = new Message(32);
        try {
            msg.writer().writeShort(npcId);
            msg.writer().writeUTF(text != null ? text : "");
            msg.writer().writeByte(safeButtons.length);
            for (String btn : safeButtons) {
                msg.writer().writeUTF(btn != null ? btn : "Đóng");
            }
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build npcMenu (32) npcId={}", npcId, e);
        }
        return msg;
    }

    public void sendMagicTreeLoad(GameSession session, int x, int y, int level, int currPeas, int maxPeas) {
        if (session == null || !session.isConnected()) {
            return;
        }
        session.sendMessage(buildMagicTreeLoadMessage(84, "Đậu thần cấp " + level, x, y, level, currPeas, maxPeas, "Đang kết hạt", 60, false));
    }

    /**
     * Khớp `Controller.cs` `case -34:` `b3 == 0` (hiển thị cây đậu thần trên map nhà).
     */
    Message buildMagicTreeLoadMessage(
            int iconId,
            String name,
            int x,
            int y,
            int level,
            int currPeas,
            int maxPeas,
            String info,
            int seconds,
            boolean isUpdate) {
        Message msg = new Message(-34);
        try {
            msg.writer().writeByte(0);
            msg.writer().writeShort(iconId);
            msg.writer().writeUTF(name);
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
            msg.writer().writeByte(level);
            msg.writer().writeShort(currPeas);
            msg.writer().writeShort(maxPeas);
            msg.writer().writeUTF(info);
            msg.writer().writeInt(seconds);
            msg.writer().writeByte(DEFAULT_PEA_POSITIONS.length);
            for (int[] pos : DEFAULT_PEA_POSITIONS) {
                msg.writer().writeByte(pos[0]);
                msg.writer().writeByte(pos[1]);
            }
            msg.writer().writeBoolean(isUpdate);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build magicTreeLoad (-34/0)", e);
        }
        return msg;
    }

    public void sendMagicTreeHarvest(GameSession session, int remainPeas, int seconds) {
        if (session == null || !session.isConnected()) {
            return;
        }
        session.sendMessage(buildMagicTreeHarvestMessage(remainPeas, seconds));
    }

    /**
     * Khớp `Controller.cs` `case -34:` `b3 == 2` (hiệu ứng thu hoạch đậu thần).
     */
    Message buildMagicTreeHarvestMessage(int remainPeas, int seconds) {
        Message msg = new Message(-34);
        try {
            msg.writer().writeByte(2);
            msg.writer().writeShort(remainPeas);
            msg.writer().writeInt(seconds);
        } catch (IOException e) {
            msg.close();
            LOG.warn("Failed to build magicTreeHarvest (-34/2)", e);
        }
        return msg;
    }
}
