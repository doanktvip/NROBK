package nro.domain.task;

import nro.data.DataRegistry;
import nro.data.model.TaskMainTemplate;
import nro.data.model.TaskReward;
import nro.data.model.TaskSubTemplate;
import nro.domain.player.Player;
import nro.network.GameSession;
import nro.protocol.MapPresenter;
import nro.protocol.TaskTextFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Lõi xử lý nhiệm vụ chính 100% Data-Driven đọc từ `task_main_template`, `task_sub_template`, `task_reward`.
 */
public final class TaskEngine {

    private static final Logger LOG = LoggerFactory.getLogger(TaskEngine.class);

    private final DataRegistry registry;
    private final MapPresenter mapPresenter;
    private final Consumer<Player> saveHook;

    public TaskEngine(DataRegistry registry, MapPresenter mapPresenter, Consumer<Player> saveHook) {
        this.registry = Objects.requireNonNull(registry, "DataRegistry must not be null");
        this.mapPresenter = Objects.requireNonNull(mapPresenter, "MapPresenter must not be null");
        this.saveHook = saveHook;
    }

    public boolean onMove(GameSession session, Player player, int x, int y) {
        TaskContext ctx = currentContext(player);
        if (ctx == null || !"MOVE_POINT".equalsIgnoreCase(ctx.sub.objectiveType())) {
            return false;
        }
        int mapId = player.location().mapId();
        int requiredMap = ctx.sub.mapId(player.gender());
        boolean mapMatched = requiredMap >= 0
                ? mapId == requiredMap
                : (mapId == 39 || mapId == 40 || mapId == 41);
        if (!mapMatched || x < 300) {
            return false;
        }
        progressStep(session, player, ctx.main, ctx.sub, 1);
        return true;
    }

    public boolean onEnterMap(GameSession session, Player player, int mapId) {
        TaskContext ctx = currentContext(player);
        if (ctx == null || !"ENTER_MAP".equalsIgnoreCase(ctx.sub.objectiveType())) {
            return false;
        }
        int targetMap = ctx.sub.mapId(player.gender());
        if (targetMap < 0 || mapId != targetMap) {
            return false;
        }
        progressStep(session, player, ctx.main, ctx.sub, 1);
        return true;
    }

    public boolean onTalkNpc(GameSession session, Player player, int npcId) {
        TaskContext ctx = currentContext(player);
        if (ctx == null || !"TALK_NPC".equalsIgnoreCase(ctx.sub.objectiveType())) {
            return false;
        }
        int targetNpc = ctx.sub.npcId(player.gender());
        if (targetNpc < 0 || npcId != targetNpc) {
            return false;
        }
        int targetMap = ctx.sub.mapId(player.gender());
        if (targetMap >= 0 && player.location().mapId() != targetMap) {
            return false;
        }
        progressStep(session, player, ctx.main, ctx.sub, 1);
        return true;
    }

    public boolean onOpenBox(GameSession session, Player player) {
        TaskContext ctx = currentContext(player);
        if (ctx == null || !"OPEN_BOX".equalsIgnoreCase(ctx.sub.objectiveType())) {
            return false;
        }
        int targetMap = ctx.sub.mapId(player.gender());
        if (targetMap >= 0 && player.location().mapId() != targetMap) {
            return false;
        }
        progressStep(session, player, ctx.main, ctx.sub, 1);
        return true;
    }

    public boolean onHarvestBean(GameSession session, Player player) {
        TaskContext ctx = currentContext(player);
        if (ctx == null || !"HARVEST_BEAN".equalsIgnoreCase(ctx.sub.objectiveType())) {
            return false;
        }
        int targetMap = ctx.sub.mapId(player.gender());
        if (targetMap >= 0 && player.location().mapId() != targetMap) {
            return false;
        }
        progressStep(session, player, ctx.main, ctx.sub, 1);
        return true;
    }

    // ==================== Hooks dựng sẵn cho Stage 3–6 ====================

    public boolean onKillMob(GameSession session, Player player, int mobTemplateId) {
        TaskContext ctx = currentContext(player);
        if (ctx == null || !"KILL_MOB".equalsIgnoreCase(ctx.sub.objectiveType())) {
            return false;
        }
        int targetMob = ctx.sub.resolveTargetInt("mob_id", player.gender(), -1);
        if (targetMob >= 0 && mobTemplateId != targetMob) {
            return false;
        }
        progressStep(session, player, ctx.main, ctx.sub, 1);
        return true;
    }

    public boolean onReachPower(GameSession session, Player player) {
        TaskContext ctx = currentContext(player);
        if (ctx == null || !"REACH_POWER".equalsIgnoreCase(ctx.sub.objectiveType())) {
            return false;
        }
        if (player.stats().power() < ctx.sub.maxCount()) {
            return false;
        }
        progressStep(session, player, ctx.main, ctx.sub, (int) Math.min(ctx.sub.maxCount(), Integer.MAX_VALUE));
        return true;
    }

    public boolean onUsePotential(GameSession session, Player player) {
        TaskContext ctx = currentContext(player);
        if (ctx == null || !"USE_POTENTIAL".equalsIgnoreCase(ctx.sub.objectiveType())) {
            return false;
        }
        progressStep(session, player, ctx.main, ctx.sub, 1);
        return true;
    }

    public boolean onCollectItem(GameSession session, Player player, int itemId) {
        TaskContext ctx = currentContext(player);
        if (ctx == null || !"COLLECT_ITEM".equalsIgnoreCase(ctx.sub.objectiveType())) {
            return false;
        }
        int targetItem = ctx.sub.resolveTargetInt("item_id", player.gender(), -1);
        if (targetItem >= 0 && itemId != targetItem) {
            return false;
        }
        progressStep(session, player, ctx.main, ctx.sub, 1);
        return true;
    }

    private void progressStep(
            GameSession session,
            Player player,
            TaskMainTemplate task,
            TaskSubTemplate sub,
            int delta) {
        int newCount = player.incrementSubTaskCount(delta);
        if (newCount < sub.maxCount()) {
            mapPresenter.sendUpdateCountSubTask(session, newCount);
            return;
        }

        if (player.subTask() + 1 < task.subTasks().size()) {
            player.advanceSubTask();
            persistSafe(player);
            mapPresenter.sendNextSubTask(session);
            LOG.info("Task progress: player={} -> task={} sub={}", player.name(), player.taskId(), player.subTask());
            return;
        }

        // Hoàn thành bước cuối của task_main -> trao thưởng & sang task_id tiếp theo
        applyRewards(player, registry.taskRewards(task.id()));
        player.advanceTaskMain();
        persistSafe(player);

        mapPresenter.sendMyStats(session, player);
        mapPresenter.sendTaskMain(session, player);

        String nextTaskName = registry.findTaskMain(player.taskId())
                .map(t -> TaskTextFormatter.format(player.gender(), t.name()))
                .orElse("Nhiệm vụ #" + player.taskId());
        mapPresenter.sendSystemInfo(session, "Nhiệm vụ tiếp theo của bạn là " + nextTaskName);
        LOG.info("Task completed: player={} finished task={} -> next task={}",
                player.name(), task.id(), player.taskId());
    }

    private static void applyRewards(Player player, List<TaskReward> rewards) {
        for (TaskReward reward : rewards) {
            if (reward == null || reward.amount() <= 0 || reward.rewardType() == null) {
                continue;
            }
            switch (reward.rewardType().toUpperCase()) {
                case "POWER" -> player.stats().addPower(reward.amount());
                case "POTENTIAL" -> player.stats().addTiemNang(reward.amount());
                case "GOLD" -> player.currency().addGold(reward.amount());
                case "GEM" -> player.currency().addGem((int) Math.min(reward.amount(), Integer.MAX_VALUE));
                case "RUBY" -> player.currency().addRuby((int) Math.min(reward.amount(), Integer.MAX_VALUE));
                default -> LOG.debug("Ignoring unknown task_reward type={}", reward.rewardType());
            }
        }
    }

    private void persistSafe(Player player) {
        if (saveHook == null) {
            return;
        }
        try {
            saveHook.accept(player);
        } catch (RuntimeException e) {
            LOG.warn("Failed to persist task progress for player={}", player.id(), e);
        }
    }

    private TaskContext currentContext(Player player) {
        if (player == null) {
            return null;
        }
        TaskMainTemplate main = registry.findTaskMain(player.taskId()).orElse(null);
        if (main == null || main.subTasks().isEmpty()) {
            return null;
        }
        int idx = player.subTask();
        if (idx < 0 || idx >= main.subTasks().size()) {
            return null;
        }
        return new TaskContext(main, main.subTasks().get(idx));
    }

    private record TaskContext(TaskMainTemplate main, TaskSubTemplate sub) {
    }
}
