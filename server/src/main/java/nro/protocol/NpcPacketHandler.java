package nro.protocol;

import nro.data.DataRegistry;
import nro.data.model.NpcTemplate;
import nro.domain.player.Player;
import nro.domain.task.TaskEngine;
import nro.network.GameSession;
import nro.network.Message;
import nro.network.PacketDispatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Objects;

/**
 * Xử lý tương tác NPC (`cmd = 33` openMenu, `cmd = 32` confirmMenu, `cmd = -34` magicTree).
 */
public final class NpcPacketHandler {

    private static final Logger LOG = LoggerFactory.getLogger(NpcPacketHandler.class);
    private static final int NPC_BOX = 3;
    private static final int NPC_MAGIC_TREE = 4;

    private final DataRegistry registry;
    private final TaskEngine taskEngine;
    private final NpcPresenter npcPresenter;

    public NpcPacketHandler(DataRegistry registry, TaskEngine taskEngine, NpcPresenter npcPresenter) {
        this.registry = Objects.requireNonNull(registry, "DataRegistry must not be null");
        this.taskEngine = Objects.requireNonNull(taskEngine, "TaskEngine must not be null");
        this.npcPresenter = Objects.requireNonNull(npcPresenter, "NpcPresenter must not be null");
    }

    public void registerAll(PacketDispatcher dispatcher) {
        dispatcher.register(33, this::handleOpenMenu);
        dispatcher.register(32, this::handleConfirmMenu);
        dispatcher.register(-34, this::handleMagicTree);
    }

    private void handleOpenMenu(GameSession session, Message msg) throws IOException {
        Player player = session.player();
        if (player == null) {
            return;
        }
        short npcId = msg.reader().readShort();

        if (npcId == NPC_BOX) {
            boolean advanced = taskEngine.onOpenBox(session, player);
            String text = advanced
                    ? "Bạn đã kiểm tra rương đồ và hoàn thành bước nhiệm vụ!"
                    : "Rương đồ của bạn hiện đang trống.";
            npcPresenter.sendNpcChat(session, npcId, text);
            return;
        }

        if (npcId == NPC_MAGIC_TREE) {
            boolean advanced = taskEngine.onHarvestBean(session, player);
            npcPresenter.sendMagicTreeHarvest(session, 0, 60);
            String text = advanced
                    ? "Bạn đã thu hoạch đậu thần thành công!"
                    : "Cây đậu thần đang kết hạt, hãy quay lại sau nhé.";
            npcPresenter.sendNpcChat(session, npcId, text);
            return;
        }

        boolean taskAdvanced = taskEngine.onTalkNpc(session, player, npcId);
        String npcName = registry.findNpc(npcId).map(NpcTemplate::name).filter(n -> !n.isBlank()).orElse("NPC");
        String reply = taskAdvanced
                ? "Tốt lắm " + player.name() + "! Hãy tiếp tục theo hướng dẫn nhiệm vụ nhé."
                : "Chào " + player.name() + ", ta là " + npcName + ". Chúc con lên đường bình an!";
        npcPresenter.sendNpcChat(session, npcId, reply);
    }

    private void handleConfirmMenu(GameSession session, Message msg) throws IOException {
        short npcId = msg.reader().readShort();
        byte select = msg.reader().readByte();
        LOG.debug("confirmMenu (32) session={} npcId={} select={}", session.id(), npcId, select);
    }

    private void handleMagicTree(GameSession session, Message msg) throws IOException {
        Player player = session.player();
        if (player == null) {
            return;
        }
        byte type = msg.reader().readByte();
        if (type == 2) {
            // Client tự gửi magicTree(2) khi loadInfoMap gặp NPC id=4 (cây đậu thần)
            int treeX = player.gender() == 1 ? 156 : 348;
            int treeY = 336;
            npcPresenter.sendMagicTreeLoad(session, treeX, treeY, 1, 5, 5);
            return;
        }
        taskEngine.onHarvestBean(session, player);
        npcPresenter.sendMagicTreeHarvest(session, 0, 60);
        npcPresenter.sendNpcChat(session, NPC_MAGIC_TREE, "Bạn đã thu hoạch đậu thần thành công!");
    }
}
