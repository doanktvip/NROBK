package nro.domain.task;

import java.io.IOException;
import java.util.Map;
import nro.app.Manager;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.domain.world.npc.NpcService;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.Util;

/**
 * Renders planet-aware text and sends binary packets for Main Task progression.
 */
public final class MainTaskPresenter {

    private static MainTaskPresenter instance;

    private MainTaskPresenter() {
    }

    public static MainTaskPresenter gI() {
        if (instance == null) {
            instance = new MainTaskPresenter();
        }
        return instance;
    }

    public String transformName(Player player, String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        Map<String, String> terms = Manager.PLANET_TERMS.get(player.gender);
        if (terms != null && !terms.isEmpty()) {
            for (Map.Entry<String, String> entry : terms.entrySet()) {
                String token = entry.getKey();
                String val = entry.getValue();
                if (token == null || token.isEmpty() || val == null) {
                    continue;
                }
                if (token.startsWith("{") || token.startsWith("%")) {
                    text = text.replace(token, val);
                } else {
                    text = text.replace("{" + token + "}", val);
                }
            }
        }
        return text;
    }

    public String transformSubTaskText(Player player, SubTaskMain stm, String text) {
        String resolved = transformName(player, text);
        if (stm == null || resolved.isEmpty()) {
            return resolved;
        }
        long displayMaxCount = stm.rawMaxCount > 0L ? stm.rawMaxCount : stm.maxCount;
        if (resolved.contains("{max_count}")) {
            resolved = resolved.replace("{max_count}", Util.formatNumber(displayMaxCount));
        }
        if (stm.requiredPower > 0L && resolved.contains("{power}")) {
            resolved = resolved.replace("{power}", Util.formatNumber(stm.requiredPower));
        }
        if (stm.requiredDamage > 0L && resolved.contains("{damage}")) {
            resolved = resolved.replace("{damage}", Util.formatNumber(stm.requiredDamage));
        }
        return resolved;
    }

    public void sendCurrentSubTaskTutorial(Player player) {
        SubTaskMain current = MainTaskService.gI().getCurrentSubTask(player);
        if (current == null || current.notify == null || current.notify.isBlank()) {
            return;
        }
        String text = current.notify.trim();
        if (!text.startsWith("#")) {
            return;
        }
        text = text.substring(1).trim();
        if (text.isEmpty()) {
            return;
        }
        NpcService.gI().createTutorial(player, -1, transformSubTaskText(player, current, text));
    }

    public String buildTaskDetailWithRewards(TaskMain taskMain) {
        String baseDetail = (taskMain != null && taskMain.detail != null) ? taskMain.detail.trim() : "";
        if (taskMain == null || taskMain.rewards == null || taskMain.rewards.isEmpty()) {
            return baseDetail;
        }
        StringBuilder rewardLines = new StringBuilder();
        for (TaskMain.TaskReward reward : taskMain.rewards) {
            if (reward == null || reward.rewardType == null || reward.amount <= 0) {
                continue;
            }
            String label = switch (reward.rewardType.toUpperCase()) {
                case "POWER" -> "sức mạnh";
                case "POTENTIAL" -> "tiềm năng";
                case "GOLD" -> "vàng";
                case "GEM" -> "ngọc xanh";
                case "RUBY" -> "hồng ngọc";
                default -> null;
            };
            if (label != null) {
                rewardLines.append("\n+").append(Util.formatNumber(reward.amount)).append(" ").append(label);
            }
        }
        if (rewardLines.isEmpty()) {
            return baseDetail;
        }
        if (baseDetail.isEmpty()) {
            return "Phần thưởng:" + rewardLines;
        }
        return baseDetail + "\n\nPhần thưởng:" + rewardLines;
    }

    public void sendTaskMain(Player player) {
        Message msg = null;
        try {
            msg = new Message(40);
            msg.writer().writeShort(player.playerTask.taskMain.id);
            msg.writer().writeByte(player.playerTask.taskMain.index);
            msg.writer().writeUTF(player.playerTask.taskMain.name);
            msg.writer().writeUTF(buildTaskDetailWithRewards(player.playerTask.taskMain));
            msg.writer().writeByte(player.playerTask.taskMain.subTasks.size());
            for (SubTaskMain stm : player.playerTask.taskMain.subTasks) {
                msg.writer().writeUTF(stm.name);
                msg.writer().writeByte(stm.npcId);
                msg.writer().writeShort(stm.mapId);
                if (stm.notify == null || stm.notify.isEmpty()) {
                    msg.writer().writeUTF("");
                } else {
                    msg.writer().writeUTF(stm.notify);
                }
            }
            SubTaskMain current = MainTaskService.gI().getCurrentSubTask(player);
            msg.writer().writeShort(current != null ? current.count : 0);
            for (SubTaskMain stm : player.playerTask.taskMain.subTasks) {
                msg.writer().writeShort(stm.maxCount);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(MainTaskPresenter.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendNextTaskMain(Player player) {
        MainTaskService.gI().rewardDoneTask(player);
        int nextId = player.playerTask.taskMain.id + 1;
        player.playerTask.taskMain = MainTaskService.gI().getTaskMainById(player, nextId);
        sendTaskMain(player);
        SubTaskMain current = MainTaskService.gI().getCurrentSubTask(player);
        if (current != null) {
            Service.gI().sendThongBao(player, "Nhiệm vụ tiếp theo của bạn là " + current.name);
        }
    }

    public void sendUpdateCountSubTask(Player player) {
        Message msg = null;
        try {
            SubTaskMain current = MainTaskService.gI().getCurrentSubTask(player);
            if (current == null) {
                return;
            }
            msg = new Message(43);
            msg.writer().writeShort(current.count);
            player.sendMessage(msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendNextSubTask(Player player) {
        Message msg = null;
        try {
            msg = new Message(41);
            player.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendInfoCurrentTask(Player player) {
        SubTaskMain current = MainTaskService.gI().getCurrentSubTask(player);
        if (current != null) {
            Service.gI().sendThongBao(player, "Nhiệm vụ hiện tại của bạn là " + current.name);
        }
    }
}
