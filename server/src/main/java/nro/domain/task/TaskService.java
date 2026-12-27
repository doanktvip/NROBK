package nro.domain.task;



import nro.domain.clan.ClanService;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.ItemService;
import nro.domain.player.AchievementService;
import java.util.Map;
import nro.db.repository.common.TaskRepository;
import nro.domain.world.npc.NpcService;

import nro.consts.ConstMob;
import nro.consts.ConstNpc;
import nro.consts.ConstPlayer;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.consts.ConstTask;
import nro.domain.boss.Boss;
import nro.domain.boss.BossID;
import nro.domain.clan.ClanMember;
import nro.consts.ConstAchievement;
import nro.consts.ConstTaskBadges;
import nro.domain.item.Item;
import java.io.IOException;
import java.net.InetAddress;
import nro.domain.world.map.ItemMap;
import nro.domain.world.map.Zone;
import nro.domain.world.mob.Mob;
import nro.domain.world.npc.Npc;
import nro.app.Manager;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.Util;
import java.util.ArrayList;
import java.util.List;
import nro.app.Client;

/**
 *
 * @author By Mr Blue
 *
 */
public class TaskService {

    /**
     * Làm cùng số người trong bang
     */
    private static final byte NMEMBER_DO_TASK_TOGETHER = 2;
    private boolean canNhanCayThong = true;

    private static nro.domain.task.TaskService i;

    public static nro.domain.task.TaskService gI() {
        if (i == null) {
            i = new nro.domain.task.TaskService();
        }
        return i;
    }

    public TaskMain getTaskMainById(Player player, int id) {
        for (TaskMain tm : Manager.TASKS) {
            if (tm.id == id) {
                TaskMain newTaskMain = new TaskMain(tm);
                newTaskMain.name = transformName(player, newTaskMain.name);
                newTaskMain.detail = transformName(player, newTaskMain.detail);
                for (SubTaskMain stm : newTaskMain.subTasks) {
                    int planetMap = stm.getMapIdForPlanet(player.gender);
                    stm.mapId = (short) (planetMap >= 0 ? planetMap : transformMapId(player, stm.mapId));
                    int planetNpc = stm.getNpcIdForPlanet(player.gender);
                    stm.npcId = (byte) (planetNpc >= 0 ? planetNpc : transformNpcId(player, stm.npcId));
                    stm.notify = transformName(player, stm.notify);
                    stm.name = transformName(player, stm.name);
                }
                return newTaskMain;
            }
        }
        return player.playerTask.taskMain;
    }

    public SubTaskMain getCurrentSubTask(Player player) {
        if (player == null || player.isBoss || (player.isPet && !player.isBot)
                || player.playerTask == null || player.playerTask.taskMain == null
                || player.playerTask.taskMain.subTasks == null) {
            return null;
        }
        int idx = player.playerTask.taskMain.index;
        if (idx < 0 || idx >= player.playerTask.taskMain.subTasks.size()) {
            return null;
        }
        return player.playerTask.taskMain.subTasks.get(idx);
    }

    public boolean isAtTask(Player player, String taskCode, int step) {
        if (player == null || taskCode == null || player.playerTask == null || player.playerTask.taskMain == null) {
            return false;
        }
        TaskMain tm = player.playerTask.taskMain;
        return tm.code != null && tm.code.equalsIgnoreCase(taskCode) && tm.index == step;
    }

    public boolean hasCompletedTaskCode(Player player, String taskCode) {
        if (player == null || taskCode == null || player.playerTask == null || player.playerTask.taskMain == null) {
            return false;
        }
        for (TaskMain tm : Manager.TASKS) {
            if (tm.code != null && tm.code.equalsIgnoreCase(taskCode)) {
                return player.playerTask.taskMain.id > tm.id;
            }
        }
        return false;
    }

    public void sendCurrentSubTaskTutorial(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null || current.notify == null || current.notify.isBlank()) {
            return;
        }
        String text = current.notify.trim();
        if (text.startsWith("#")) {
            text = text.substring(1).trim();
        }
        if (text.isEmpty()) {
            return;
        }
        NpcService.gI().createTutorial(player, -1, transformName(player, text));
    }

    public void sendTaskMain(Player player) {
        Message msg = null;
        try {
            msg = new Message(40);
            msg.writer().writeShort(player.playerTask.taskMain.id);
            msg.writer().writeByte(player.playerTask.taskMain.index);
            msg.writer().writeUTF(player.playerTask.taskMain.name);
            msg.writer().writeUTF(player.playerTask.taskMain.detail);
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
            SubTaskMain current = getCurrentSubTask(player);
            msg.writer().writeShort(current != null ? current.count : 0);
            for (SubTaskMain stm : player.playerTask.taskMain.subTasks) {
                msg.writer().writeShort(stm.maxCount);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(TaskService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendNextTaskMain(Player player) {
        rewardDoneTask(player);
        int nextId = player.playerTask.taskMain.id + 1;
        player.playerTask.taskMain = TaskService.gI().getTaskMainById(player, nextId);
        sendTaskMain(player);
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null) {
            Service.gI().sendThongBao(player, "Nhiệm vụ tiếp theo của bạn là " + current.name);
        }
    }

    public void sendUpdateCountSubTask(Player player) {
        Message msg = null;
        try {
            SubTaskMain current = getCurrentSubTask(player);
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
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null) {
            Service.gI().sendThongBao(player, "Nhiệm vụ hiện tại của bạn là " + current.name);
        }
    }

    public boolean checkDoneTaskTalkNpc(Player player, Npc npc) {
        if (npc == null) {
            return false;
        }
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null || !current.hasObjective("TALK_NPC")) {
            return false;
        }
        if (!current.matchesNpc(player.gender, npc.tempId)) {
            return false;
        }
        if (player.zone != null && !current.matchesMap(player.gender, player.zone.map.mapId)) {
            return false;
        }
        return completeCurrentSubTask(player, 1);
    }

    public void checkDoneTaskJoinClan(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("JOIN_CLAN")) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskGetItemBox(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("OPEN_BOX")) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskHarvestBean(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("HARVEST_BEAN")) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskMovePoint(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("MOVE_POINT")) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskPower(Player player, long power) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("REACH_POWER") && power >= current.getPowerThreshold()) {
            completeCurrentSubTask(player, current.maxCount);
        }
    }

    public void checkDoneTaskUseTiemNang(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("USE_POTENTIAL")) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskUseItem(Player player, Item item) {
        if (item == null || item.template == null) {
            return;
        }
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null || !current.hasObjective("USE_ITEM")) {
            return;
        }
        if (current.matchesItem(player.gender, item.template.id)) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskGoToMap(Player player, Zone zoneJoin) {
        if (zoneJoin == null || zoneJoin.map == null) {
            return;
        }
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null) {
            return;
        }
        int mapId = zoneJoin.map.mapId;
        if (current.hasObjective("ENTER_MAP") && current.matchesExplicitMap(player.gender, mapId)) {
            completeCurrentSubTask(player, 1);
        } else if (current.hasObjective("MOVE_POINT") && current.matchesExplicitMap(player.gender, mapId)) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskPickItem(Player player, ItemMap item) {
        if (item == null || item.itemTemplate == null) {
            return;
        }
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null || !current.hasObjective("COLLECT_ITEM")) {
            return;
        }
        if (!current.matchesItem(player.gender, item.itemTemplate.id)) {
            return;
        }
        if (item.zone != null && !current.matchesMap(player.gender, item.zone.map.mapId)) {
            return;
        }
        completeCurrentSubTask(player, Math.max(1, item.quantity));
    }

    public void checkDoneTaskFind7Stars(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("COLLECT_ITEM") && current.matchesItem(player.gender, 20)) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskNangCS(Player player) {
        checkDoneTaskUseTiemNang(player);
    }

    public void checkDoneTaskConfirmMenuNpc(Player player, Npc npc, byte select) {
        if (npc == null) {
            return;
        }
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("TALK_NPC") && current.matchesNpc(player.gender, npc.tempId)) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskAddFriend(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("ADD_FRIEND")) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskKillPlayer(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("KILL_PLAYER")) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskClearDungeon(Player player, String dungeonCode) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null || !current.hasObjective("CLEAR_DUNGEON")) {
            return;
        }
        if (current.dungeonCode == null || current.dungeonCode.isBlank()
                || (dungeonCode != null && current.dungeonCode.equalsIgnoreCase(dungeonCode))) {
            completeCurrentSubTaskWithClanShare(player, current, 1);
        }
    }

    public void checkDoneTaskWinTournament(Player player) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("WIN_TOURNAMENT")) {
            completeCurrentSubTask(player, 1);
        }
    }

    public void checkDoneTaskReachDamage(Player player, long damage) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current != null && current.hasObjective("REACH_DAMAGE") && damage >= current.getDamageThreshold()) {
            completeCurrentSubTask(player, current.maxCount);
        }
    }

    public void checkDoneTaskKillBoss(Player player, Boss boss) {
        if (player == null || boss == null) {
            return;
        }
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null || !current.hasObjective("KILL_BOSS")) {
            return;
        }
        if (!current.matchesBoss(player.gender, (int) boss.id)) {
            return;
        }
        if (boss.zone != null && !current.matchesMap(player.gender, boss.zone.map.mapId)) {
            return;
        }
        completeCurrentSubTaskWithClanShare(player, current, 1);
    }

    public void checkDoneTaskKillMob(Player player, Mob mob) {
        if (player == null || mob == null) {
            return;
        }
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null || !current.hasObjective("KILL_MOB")) {
            return;
        }
        if (!current.matchesTarget(player.gender, mob.tempId)) {
            return;
        }
        if (mob.zone != null && !current.matchesMap(player.gender, mob.zone.map.mapId)) {
            return;
        }
        completeCurrentSubTaskWithClanShare(player, current, 1);
    }

    private void completeCurrentSubTaskWithClanShare(Player player, SubTaskMain current, int numDone) {
        int taskIdBefore = player.playerTask.taskMain.id;
        int stepBefore = player.playerTask.taskMain.index;
        completeCurrentSubTask(player, numDone);

        if (!current.clanShare || player.clan == null || player.zone == null) {
            return;
        }
        List<Player> clanMates = new ArrayList<>();
        for (Player plMap : player.zone.getPlayers()) {
            if (plMap != null && !plMap.isBot && !plMap.isPet && !plMap.isBoss
                    && plMap.clan != null && plMap.clan.id == player.clan.id) {
                clanMates.add(plMap);
            }
        }
        int minRequired = Math.max(NMEMBER_DO_TASK_TOGETHER, current.minMembers);
        if (clanMates.size() < minRequired) {
            return;
        }
        for (Player mate : clanMates) {
            if (mate.id == player.id || mate.playerTask == null || mate.playerTask.taskMain == null) {
                continue;
            }
            if (mate.playerTask.taskMain.id == taskIdBefore && mate.playerTask.taskMain.index == stepBefore) {
                completeCurrentSubTask(mate, numDone);
            }
        }
    }

    private boolean completeCurrentSubTask(Player player, int numDone) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null) {
            return false;
        }
        TaskMain taskBefore = player.playerTask.taskMain;
        String taskCode = taskBefore.code;
        int finishedStep = taskBefore.index;

        boolean stepAdvanced = addDoneSubTask(player, numDone);
        if (stepAdvanced) {
            applySpecialStepHook(player, taskCode, finishedStep);
            sendCurrentSubTaskTutorial(player);
        } else {
            Service.gI().sendThongBao(player, current.name + " (" + current.count + "/" + current.maxCount + ")");
        }
        return true;
    }

    /**
     * Hook gameplay đặc thù không biểu diễn được thuần bằng task_reward (trừ vật phẩm nhiệm vụ,
     * drop item sự kiện, tặng vật phẩm/sách kỹ năng theo hành tinh). Dùng taskMain.code.
     */
    private void applySpecialStepHook(Player player, String taskCode, int finishedStep) {
        if (taskCode == null) {
            return;
        }
        switch (taskCode) {
            case "MAIN_02_FOOD" -> {
                if (finishedStep == 1) {
                    Item chicken = InventoryService.gI().findItemBag(player, 73);
                    if (chicken != null) {
                        InventoryService.gI().subQuantityItemsBag(player, chicken, Math.min(10, chicken.quantity));
                        InventoryService.gI().sendItemBags(player);
                    }
                    if (player.zone != null) {
                        ItemMap roasted = player.zone.getItemMapByTempId(74);
                        if (roasted != null) {
                            Service.gI().dropItemMapForMe(player, roasted);
                        }
                    }
                }
            }
            case "MAIN_03_METEOR" -> {
                if (finishedStep == 2) {
                    Item baby = InventoryService.gI().findItemBag(player, 78);
                    if (baby != null) {
                        InventoryService.gI().subQuantityItemsBag(player, baby, 1);
                        InventoryService.gI().sendItemBags(player);
                    }
                    Service.gI().sendFlagBag(player);
                }
            }
            case "MAIN_07_KARIN_TAUPAYPAY" -> {
                if (finishedStep == 2) {
                    Item capsule = ItemService.gI().createNewItem((short) 193, 75);
                    InventoryService.gI().addItemBag(player, capsule);
                    InventoryService.gI().sendItemBags(player);
                }
            }
            case "MAIN_09_MASTER" -> {
                if (finishedStep == 1) {
                    short skillBookId = (short) (player.gender == ConstPlayer.TRAI_DAT
                            ? 94 : (player.gender == ConstPlayer.NAMEC ? 101 : 108));
                    Item skill2 = ItemService.gI().createNewItem(skillBookId, 1);
                    InventoryService.gI().addItemBag(player, skill2);
                    InventoryService.gI().sendItemBags(player);
                }
            }
            default -> {
            }
        }
    }

    public void loadTask() {
        try {
            InetAddress.getLocalHost();
        } catch (Exception e) {
            Logger.logException(TaskService.class, e);
        }
    }

    private void rewardDoneTask(Player player) {
        if (player == null || player.playerTask == null || player.playerTask.taskMain == null
                || player.playerTask.taskMain.rewards == null || player.playerTask.taskMain.rewards.isEmpty()) {
            return;
        }
        boolean moneyChanged = false;
        for (TaskMain.TaskReward reward : player.playerTask.taskMain.rewards) {
            if (reward == null || reward.rewardType == null || reward.amount <= 0) {
                continue;
            }
            switch (reward.rewardType.toUpperCase()) {
                case "POWER" -> Service.gI().addSMTN(player, (byte) 0, reward.amount, false);
                case "POTENTIAL" -> Service.gI().addSMTN(player, (byte) 1, reward.amount, false);
                case "GOLD" -> {
                    player.inventory.gold = Math.min(Inventory.LIMIT_GOLD, player.inventory.gold + reward.amount);
                    moneyChanged = true;
                }
                case "GEM" -> {
                    player.inventory.gem += (int) Math.min(reward.amount, Integer.MAX_VALUE);
                    moneyChanged = true;
                }
                case "RUBY" -> {
                    player.inventory.ruby += (int) Math.min(reward.amount, Integer.MAX_VALUE);
                    moneyChanged = true;
                }
                default -> {
                }
            }
        }
        if (moneyChanged) {
            Service.gI().sendMoney(player);
        }
    }

    private boolean addDoneSubTask(Player player, int numDone) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null) {
            return false;
        }
        current.count = (short) Math.min(current.maxCount, current.count + numDone);
        if (current.count >= current.maxCount) {
            player.playerTask.taskMain.index++;
            if (player.playerTask.taskMain.index >= player.playerTask.taskMain.subTasks.size()) {
                this.sendNextTaskMain(player);
            } else {
                this.sendNextSubTask(player);
            }
            return true;
        }
        this.sendUpdateCountSubTask(player);
        return false;
    }

    private int transformMapId(Player player, int id) {
        if (id == ConstTask.MAP_NHA) {
            return (short) (player.gender + 21);
        } else if (id == ConstTask.MAP_200) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? 1 : (player.gender == ConstPlayer.NAMEC
                            ? 8 : 15);
        } else if (id == ConstTask.MAP_VACH_NUI) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? 39 : (player.gender == ConstPlayer.NAMEC
                            ? 40 : 41);
        } else if (id == ConstTask.MAP_TTVT) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? 24 : (player.gender == ConstPlayer.NAMEC
                            ? 25 : 26);
        } else if (id == ConstTask.MAP_QUAI_BAY_600) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? 3 : (player.gender == ConstPlayer.NAMEC
                            ? 11 : 17);
        } else if (id == ConstTask.MAP_LANG) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? 0 : (player.gender == ConstPlayer.NAMEC
                            ? 7 : 14);
        } else if (id == ConstTask.MAP_QUY_LAO) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? 5 : (player.gender == ConstPlayer.NAMEC
                            ? 13 : 20);
        }
        return id;
    }

    private int transformNpcId(Player player, int id) {
        if (id == ConstTask.NPC_NHA) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? ConstNpc.ONG_GOHAN : (player.gender == ConstPlayer.NAMEC
                            ? ConstNpc.ONG_MOORI : ConstNpc.ONG_PARAGUS);
        } else if (id == ConstTask.NPC_TTVT) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? ConstNpc.DR_DRIEF : (player.gender == ConstPlayer.NAMEC
                            ? ConstNpc.CARGO : ConstNpc.CUI);
        } else if (id == ConstTask.NPC_SHOP_LANG) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? ConstNpc.BUNMA : (player.gender == ConstPlayer.NAMEC
                            ? ConstNpc.DENDE : ConstNpc.APPULE);
        } else if (id == ConstTask.NPC_QUY_LAO) {
            return player.gender == ConstPlayer.TRAI_DAT
                    ? ConstNpc.QUY_LAO_KAME : (player.gender == ConstPlayer.NAMEC
                            ? ConstNpc.TRUONG_LAO_GURU : ConstNpc.VUA_VEGETA);
        }
        return id;
    }

    private String transformName(Player player, String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        byte gender = player.gender;
        Map<String, String> terms = Manager.PLANET_TERMS.get(gender);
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
        // Fallback tương thích ngược cho chuỗi cũ dùng %1..%14
        text = text.replaceAll(ConstTask.TEN_QUAI_1000, player.gender == ConstPlayer.XAYDA
                ? "thằn lằn mẹ" : (player.gender == ConstPlayer.TRAI_DAT
                        ? "phi long mẹ" : "quỷ bay mẹ"));
        text = text.replaceAll(ConstTask.TEN_MAP_600, player.gender == ConstPlayer.TRAI_DAT
                ? "Rừng nấm" : (player.gender == ConstPlayer.NAMEC
                        ? "Thung lũng Namếc" : "Rừng nguyên sinh"));
        text = text.replaceAll(ConstTask.TEN_NPC_QUY_LAO, player.gender == ConstPlayer.TRAI_DAT
                ? "Quy Lão Kame" : (player.gender == ConstPlayer.NAMEC
                        ? "Trưởng lão Guru" : "Vua Vegeta"));
        text = text.replaceAll(ConstTask.TEN_MAP_QUY_LAO, player.gender == ConstPlayer.TRAI_DAT
                ? "Đảo Kamê" : (player.gender == ConstPlayer.NAMEC
                        ? "Đảo Guru" : "Vách núi đen"));
        text = text.replaceAll(ConstTask.TEN_QUAI_3000, player.gender == ConstPlayer.TRAI_DAT
                ? "ốc mượn hồn" : (player.gender == ConstPlayer.NAMEC
                        ? "ốc sên" : "heo Xayda mẹ"));
        text = text.replaceAll(ConstTask.TEN_LANG, player.gender == ConstPlayer.TRAI_DAT
                ? "Làng Aru" : (player.gender == ConstPlayer.NAMEC
                        ? "Làng Mori" : "Làng Kakarot"));
        text = text.replaceAll(ConstTask.TEN_NPC_NHA, player.gender == ConstPlayer.TRAI_DAT
                ? "ông Gôhan" : (player.gender == ConstPlayer.NAMEC
                        ? "ông Moori" : "ông Paragus"));
        text = text.replaceAll(ConstTask.TEN_QUAI_200, player.gender == ConstPlayer.TRAI_DAT
                ? "khủng long" : (player.gender == ConstPlayer.NAMEC
                        ? "lợn lòi" : "quỷ đất"));
        text = text.replaceAll(ConstTask.TEN_MAP_200, player.gender == ConstPlayer.TRAI_DAT
                ? "Đồi hoa cúc" : (player.gender == ConstPlayer.NAMEC
                        ? "Đồi nấm tím" : "Đồi hoang"));
        text = text.replaceAll(ConstTask.TEN_VACH_NUI, player.gender == ConstPlayer.TRAI_DAT
                ? "Vách núi Aru" : (player.gender == ConstPlayer.NAMEC
                        ? "Vách núi Moori" : "Vách núi Kakarot"));
        text = text.replaceAll(ConstTask.TEN_MAP_500, player.gender == ConstPlayer.TRAI_DAT
                ? "Thung lũng tre" : (player.gender == ConstPlayer.NAMEC
                        ? "Thị trấn Moori" : "Làng Plant"));
        text = text.replaceAll(ConstTask.TEN_NPC_TTVT, player.gender == ConstPlayer.TRAI_DAT
                ? "Dr. Brief" : (player.gender == ConstPlayer.NAMEC
                        ? "Cargo" : "Cui"));
        text = text.replaceAll(ConstTask.TEN_QUAI_BAY_600, player.gender == ConstPlayer.TRAI_DAT
                ? "thằn lằn bay" : (player.gender == ConstPlayer.NAMEC
                        ? "phi long" : "quỷ bay"));
        text = text.replaceAll(ConstTask.TEN_NPC_SHOP_LANG, player.gender == ConstPlayer.TRAI_DAT
                ? "Bunma" : (player.gender == ConstPlayer.NAMEC
                        ? "Dende" : "Appule"));
        return text;
    }

    public int getIdTask(Player player) {
        if (player.isPet && !player.isBot || player.isBoss || player.playerTask == null || player.playerTask.taskMain == null) {
            return -1;
        }
        return (player.playerTask.taskMain.id << 10) + player.playerTask.taskMain.index << 1;
    }

    //========================SIDE TASK========================
    public SideTaskTemplate getSideTaskTemplateById(int id) {
        if (id != -1) {
            return Manager.SIDE_TASKS_TEMPLATE.get(id);
        }
        return null;
    }

    public void changeSideTask(Player player, byte level) {
        player.playerTask.sideTask.renew();
        if (player.playerTask.sideTask.leftTask > 0) {
            player.playerTask.sideTask.reset();
            SideTaskTemplate temp = Manager.SIDE_TASKS_TEMPLATE.get(Util.nextInt(0, Manager.SIDE_TASKS_TEMPLATE.size() - 1));
            player.playerTask.sideTask.template = temp;
            player.playerTask.sideTask.maxCount = Util.nextInt(temp.count[level][0], temp.count[level][1]);
            player.playerTask.sideTask.leftTask--;
            player.playerTask.sideTask.level = level;
            player.playerTask.sideTask.receivedTime = System.currentTimeMillis();
            Service.gI().sendThongBao(player, "Bạn nhận được nhiệm vụ: " + player.playerTask.sideTask.getName());
        } else {
            Service.gI().sendThongBao(player,
                    "Bạn đã nhận hết nhiệm vụ hôm nay. Hãy chờ tới ngày mai rồi nhận tiếp");
        }
    }

    public void removeSideTask(Player player) {
        Service.gI().sendThongBao(player, "Bạn vừa hủy bỏ nhiệm vụ " + player.playerTask.sideTask.getName());
        player.playerTask.sideTask.reset();
    }

    public void paySideTask(Player player) {
        if (player.playerTask.sideTask.template != null) {
            if (player.playerTask.sideTask.isDone()) {
                int goldReward = 0;
                int ngocBi = 708;
                int cayThong = -1;
                switch (player.playerTask.sideTask.level) {
                    case ConstTask.EASY:
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.NONG_DAN_CHAM_CHI, 1);
                        goldReward = ConstTask.GOLD_EASY;
                        ngocBi = 708;
                        break;
                    case ConstTask.NORMAL:
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.NONG_DAN_CHAM_CHI, 1);
                        goldReward = ConstTask.GOLD_NORMAL;
                        ngocBi = 707;
                        break;
                    case ConstTask.HARD:
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.NONG_DAN_CHAM_CHI, 1);
                        goldReward = ConstTask.GOLD_HARD;
                        ngocBi = 706;
                        break;
                    case ConstTask.VERY_HARD:
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.NONG_DAN_CHAM_CHI, 1);
                        goldReward = ConstTask.GOLD_VERY_HARD;
                        ngocBi = 705;
                        break;
                    case ConstTask.HELL:
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.NONG_DAN_CHAM_CHI, 1);
                        goldReward = ConstTask.GOLD_HELL;
                        ngocBi = 704;
                        if (player.playerTask.sideTask.leftTask < 15) {
                            cayThong = 822;
                        }
                        break;
                }
                long dbSideGold = applyDailyTaskRewards(player, "SIDE", player.playerTask.sideTask.level + 1);
                if (dbSideGold > 0) {
                    goldReward = (int) Math.min(dbSideGold, Integer.MAX_VALUE);
                }

                if (InventoryService.gI().getCountEmptyBag(player) > 1) {
                    if (cayThong != -1 && canNhanCayThong) {
                        canNhanCayThong = false;
                        Item cT = ItemService.gI().createNewItem((short) cayThong);
                        if (Util.isTrue(1, 2)) {
                            cT.itemOptions.add(new Item.ItemOption(Util.nextInt(11, 13), 100));
                        }
                        cT.itemOptions.add(new Item.ItemOption(24, 0));
                        cT.itemOptions.add(new Item.ItemOption(110, Util.nextInt(118, 126)));
                        cT.itemOptions.add(new Item.ItemOption(110, Util.nextInt(110, 113)));
                        cT.itemOptions.add(new Item.ItemOption(93, 30));
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.NONG_DAN_CHAM_CHI, 1);
                        InventoryService.gI().addItemBag(player, cT);
                        Service.gI().sendThongBao(player, "Bạn nhận được " + cT.template.name);
                    } else {
                        Item bi = ItemService.gI().createNewItem((short) ngocBi);
                        bi.itemOptions.add(new Item.ItemOption(93, 30));
                        InventoryService.gI().addItemBag(player, bi);
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.NONG_DAN_CHAM_CHI, 1);
                        Service.gI().sendThongBao(player, "Bạn nhận được " + bi.template.name);
                    }
                    InventoryService.gI().sendItemBags(player);
                    player.inventory.addGold(goldReward);
                    BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.NONG_DAN_CHAM_CHI, 1);
                    Service.gI().sendMoney(player);
                    Service.gI().sendThongBao(player, "Bạn nhận được "
                            + Util.numberToMoney(goldReward) + " vàng");
                    player.playerTask.sideTask.reset();
                } else {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống.");
                }
            } else {
                Service.gI().sendThongBao(player, "Bạn chưa hoàn thành nhiệm vụ");
            }
        }
    }


    public void checkDoneSideTaskKillMob(Player player, Mob mob) {
        if (player.playerTask != null && player.playerTask.sideTask.template != null) {
            if ((player.playerTask.sideTask.template.id == 0 && mob.tempId == ConstMob.KHUNG_LONG)
                    || (player.playerTask.sideTask.template.id == 1 && mob.tempId == ConstMob.LON_LOI)
                    || (player.playerTask.sideTask.template.id == 2 && mob.tempId == ConstMob.QUY_DAT)
                    || (player.playerTask.sideTask.template.id == 3 && mob.tempId == ConstMob.KHUNG_LONG_ME)
                    || (player.playerTask.sideTask.template.id == 4 && mob.tempId == ConstMob.LON_LOI_ME)
                    || (player.playerTask.sideTask.template.id == 5 && mob.tempId == ConstMob.QUY_DAT_ME)
                    || (player.playerTask.sideTask.template.id == 6 && mob.tempId == ConstMob.THAN_LAN_BAY)
                    || (player.playerTask.sideTask.template.id == 7 && mob.tempId == ConstMob.PHI_LONG)
                    || (player.playerTask.sideTask.template.id == 8 && mob.tempId == ConstMob.QUY_BAY)
                    || (player.playerTask.sideTask.template.id == 9 && mob.tempId == ConstMob.THAN_LAN_ME)
                    || (player.playerTask.sideTask.template.id == 10 && mob.tempId == ConstMob.PHI_LONG_ME)
                    || (player.playerTask.sideTask.template.id == 11 && mob.tempId == ConstMob.QUY_BAY_ME)
                    || (player.playerTask.sideTask.template.id == 12 && mob.tempId == ConstMob.HEO_RUNG)
                    || (player.playerTask.sideTask.template.id == 13 && mob.tempId == ConstMob.HEO_DA_XANH)
                    || (player.playerTask.sideTask.template.id == 14 && mob.tempId == ConstMob.HEO_XAYDA)
                    || (player.playerTask.sideTask.template.id == 15 && mob.tempId == ConstMob.OC_MUON_HON)
                    || (player.playerTask.sideTask.template.id == 16 && mob.tempId == ConstMob.OC_SEN)
                    || (player.playerTask.sideTask.template.id == 17 && mob.tempId == ConstMob.HEO_XAYDA_ME)
                    || (player.playerTask.sideTask.template.id == 18 && mob.tempId == ConstMob.KHONG_TAC)
                    || (player.playerTask.sideTask.template.id == 19 && mob.tempId == ConstMob.QUY_DAU_TO)
                    || (player.playerTask.sideTask.template.id == 20 && mob.tempId == ConstMob.QUY_DIA_NGUC)
                    || (player.playerTask.sideTask.template.id == 21 && mob.tempId == ConstMob.HEO_RUNG_ME)
                    || (player.playerTask.sideTask.template.id == 22 && mob.tempId == ConstMob.HEO_XANH_ME)
                    || (player.playerTask.sideTask.template.id == 23 && mob.tempId == ConstMob.ALIEN)
                    || (player.playerTask.sideTask.template.id == 24 && mob.tempId == ConstMob.TAMBOURINE)
                    || (player.playerTask.sideTask.template.id == 25 && mob.tempId == ConstMob.DRUM)
                    || (player.playerTask.sideTask.template.id == 26 && mob.tempId == ConstMob.AKKUMAN)
                    || (player.playerTask.sideTask.template.id == 27 && mob.tempId == ConstMob.NAPPA)
                    || (player.playerTask.sideTask.template.id == 28 && mob.tempId == ConstMob.SOLDIER)
                    || (player.playerTask.sideTask.template.id == 29 && mob.tempId == ConstMob.APPULE)
                    || (player.playerTask.sideTask.template.id == 30 && mob.tempId == ConstMob.RASPBERRY)
                    || (player.playerTask.sideTask.template.id == 31 && mob.tempId == ConstMob.THAN_LAN_XANH)
                    || (player.playerTask.sideTask.template.id == 32 && mob.tempId == ConstMob.QUY_DAU_NHON)
                    || (player.playerTask.sideTask.template.id == 33 && mob.tempId == ConstMob.QUY_DAU_VANG)
                    || (player.playerTask.sideTask.template.id == 34 && mob.tempId == ConstMob.QUY_DA_TIM)
                    || (player.playerTask.sideTask.template.id == 35 && mob.tempId == ConstMob.QUY_GIA)
                    || (player.playerTask.sideTask.template.id == 36 && mob.tempId == ConstMob.CA_SAU)
                    || (player.playerTask.sideTask.template.id == 37 && mob.tempId == ConstMob.DOI_DA_XANH)
                    || (player.playerTask.sideTask.template.id == 38 && mob.tempId == ConstMob.QUY_CHIM)
                    || (player.playerTask.sideTask.template.id == 39 && mob.tempId == ConstMob.LINH_DAU_TROC)
                    || (player.playerTask.sideTask.template.id == 40 && mob.tempId == ConstMob.LINH_TAI_DAI)
                    || (player.playerTask.sideTask.template.id == 41 && mob.tempId == ConstMob.LINH_VU_TRU)
                    || (player.playerTask.sideTask.template.id == 42 && mob.tempId == ConstMob.KHI_LONG_DEN)
                    || (player.playerTask.sideTask.template.id == 43 && mob.tempId == ConstMob.KHI_GIAP_SAT)
                    || (player.playerTask.sideTask.template.id == 44 && mob.tempId == ConstMob.KHI_LONG_DO)
                    || (player.playerTask.sideTask.template.id == 45 && mob.tempId == ConstMob.KHI_LONG_VANG)
                    || (player.playerTask.sideTask.template.id == 46 && mob.tempId == ConstMob.XEN_CON_CAP_1)
                    || (player.playerTask.sideTask.template.id == 47 && mob.tempId == ConstMob.XEN_CON_CAP_2)
                    || (player.playerTask.sideTask.template.id == 48 && mob.tempId == ConstMob.XEN_CON_CAP_3)
                    || (player.playerTask.sideTask.template.id == 49 && mob.tempId == ConstMob.XEN_CON_CAP_4)
                    || (player.playerTask.sideTask.template.id == 50 && mob.tempId == ConstMob.XEN_CON_CAP_5)
                    || (player.playerTask.sideTask.template.id == 51 && mob.tempId == ConstMob.XEN_CON_CAP_6)
                    || (player.playerTask.sideTask.template.id == 52 && mob.tempId == ConstMob.XEN_CON_CAP_7)
                    || (player.playerTask.sideTask.template.id == 53 && mob.tempId == ConstMob.XEN_CON_CAP_8)
                    || (player.playerTask.sideTask.template.id == 54 && mob.tempId == ConstMob.TAI_TIM)
                    || (player.playerTask.sideTask.template.id == 55 && mob.tempId == ConstMob.ABO)
                    || (player.playerTask.sideTask.template.id == 56 && mob.tempId == ConstMob.KADO)
                    || (player.playerTask.sideTask.template.id == 57 && mob.tempId == ConstMob.DA_XANH)) {
                player.playerTask.sideTask.count++;
                notifyProcessSideTask(player);
            }
        }
    }

    public void checkDoneSideTaskPickItem(Player player, ItemMap item) {
        if (player.playerTask != null && player.playerTask.sideTask != null && player.playerTask.sideTask.template != null) {
            if ((player.playerTask.sideTask.template.id == 58 && item.itemTemplate.type == 9)) {
                player.playerTask.sideTask.count += item.quantity;
                notifyProcessSideTask(player);
            }
        }
    }

    private void notifyProcessSideTask(Player player) {
        int percentDone = player.playerTask.sideTask.getPercentProcess();
        boolean notify = false;
        if (percentDone != 100) {
            if (!player.playerTask.sideTask.notify90 && percentDone >= 90) {
                player.playerTask.sideTask.notify90 = true;
                notify = true;
            } else if (!player.playerTask.sideTask.notify80 && percentDone >= 80) {
                player.playerTask.sideTask.notify80 = true;
                notify = true;
            } else if (!player.playerTask.sideTask.notify70 && percentDone >= 70) {
                player.playerTask.sideTask.notify70 = true;
                notify = true;
            } else if (!player.playerTask.sideTask.notify60 && percentDone >= 60) {
                player.playerTask.sideTask.notify60 = true;
                notify = true;
            } else if (!player.playerTask.sideTask.notify50 && percentDone >= 50) {
                player.playerTask.sideTask.notify50 = true;
                notify = true;
            } else if (!player.playerTask.sideTask.notify40 && percentDone >= 40) {
                player.playerTask.sideTask.notify40 = true;
                notify = true;
            } else if (!player.playerTask.sideTask.notify30 && percentDone >= 30) {
                player.playerTask.sideTask.notify30 = true;
                notify = true;
            } else if (!player.playerTask.sideTask.notify20 && percentDone >= 20) {
                player.playerTask.sideTask.notify20 = true;
                notify = true;
            } else if (!player.playerTask.sideTask.notify10 && percentDone >= 10) {
                player.playerTask.sideTask.notify10 = true;
                notify = true;
            } else if (!player.playerTask.sideTask.notify0 && percentDone >= 0) {
                player.playerTask.sideTask.notify0 = true;
                notify = true;
            }
            if (notify) {
                Service.gI().sendThongBao(player, "Nhiệm vụ: "
                        + player.playerTask.sideTask.getName() + " đã hoàn thành: "
                        + player.playerTask.sideTask.count + "/" + player.playerTask.sideTask.maxCount + " ("
                        + percentDone + "%)");
            }
        } else {
            Service.gI().sendThongBao(player, "Chúc mừng bạn đã hoàn thành nhiệm vụ, "
                    + "bây giờ hãy quay về Bò Mộng trả nhiệm vụ.");
        }
    }

    //========================CLAN TASK========================
    public ClanTaskTemplate getClanTaskTemplateById(int id) {
        if (id != -1) {
            return Manager.CLAN_TASKS_TEMPLATE.get(id);
        }
        return null;
    }

    public void changeClanTask(Npc npc, Player player, byte level) {
        player.playerTask.clanTask.renew();
        if (player.playerTask.clanTask.leftTask > 0) {
            player.playerTask.clanTask.reset();
            ClanTaskTemplate temp = Manager.CLAN_TASKS_TEMPLATE.get(Util.nextInt(0, Manager.CLAN_TASKS_TEMPLATE.size() - 1));
            player.playerTask.clanTask.template = temp;
            player.playerTask.clanTask.maxCount = Util.nextInt(temp.count[level][0], temp.count[level][1]);
            player.playerTask.clanTask.level = level;
            player.playerTask.clanTask.receivedTime = System.currentTimeMillis();
            npc.createOtherMenu(player, ConstNpc.MENU_CLAN_TASK, "Nhiệm vụ hiện tại: " + player.playerTask.clanTask.getName() + ". Đã hạ được " + player.playerTask.clanTask.count, "OK", "Hủy bỏ\nNhiệm vụ\nnày");
        } else {
            npc.createOtherMenu(player, ConstNpc.MENU_CLAN_TASK, "Đã hết nhiệm vụ cho hôm nay, hãy chờ đến ngày mai", "OK", "Từ chối");
        }
    }

    public void removeClanTask(Player player) {
        Service.gI().sendThongBao(player, "Đã hủy nhiệm vụ bang.");
        player.playerTask.clanTask.leftTask--;
        player.playerTask.clanTask.reset();
    }

    public void payClanTask(Player player) {
        if (player.playerTask.clanTask.template != null) {
            if (player.playerTask.clanTask.isDone()) {
                int difficulty = player.playerTask.clanTask.level + 1;
                int capsuleClan = difficulty * 10;
                long dbCapsule = applyDailyTaskRewards(player, "CLAN", difficulty);
                if (dbCapsule > 0) {
                    capsuleClan = (int) Math.min(dbCapsule, Integer.MAX_VALUE);
                }
                player.playerTask.clanTask.leftTask--;
                player.playerTask.clanTask.reset();
                Service.gI().sendThongBao(player, "Bạn vừa nhận được "
                        + Util.numberToMoney(capsuleClan) + " capsule bang.");
                if (player.clan != null) {
                    player.clan.capsuleClan += capsuleClan;
                    for (ClanMember cm : player.clan.getMembers()) {
                        if (cm.id == player.id) {
                            cm.memberPoint += capsuleClan;
                            cm.clanPoint += capsuleClan;
                            break;
                        }
                    }
                    for (ClanMember cm : player.clan.getMembers()) {
                        Player pl = Client.gI().getPlayer(cm.id);
                        if (pl != null) {
                            ClanService.gI().sendMyClan(player);
                        }
                    }
                }
            } else {
                Service.gI().sendThongBao(player, "Bạn chưa hoàn thành nhiệm vụ");
            }
        }
    }

    private long applyDailyTaskRewards(Player player, String taskKind, int difficultyLevel) {
        long primaryAmount = 0;
        for (TaskRepository.DailyTaskRewardTemplate reward : Manager.DAILY_TASK_REWARDS) {
            if (!taskKind.equalsIgnoreCase(reward.taskKind()) || reward.difficultyLevel() != difficultyLevel) {
                continue;
            }
            if (reward.rate() < 100.0 && (Math.random() * 100.0) > reward.rate()) {
                continue;
            }
            long min = Math.min(reward.minAmount(), reward.maxAmount());
            long max = Math.max(reward.minAmount(), reward.maxAmount());
            long amount = min == max ? min : (min + (long) (Math.random() * (max - min + 1)));
            switch (reward.rewardType().toUpperCase()) {
                case "GOLD" -> {
                    if ("SIDE".equalsIgnoreCase(taskKind)) {
                        primaryAmount += amount;
                    } else {
                        player.inventory.gold = Math.min(Inventory.LIMIT_GOLD, player.inventory.gold + amount);
                        Service.gI().sendMoney(player);
                    }
                }
                case "GEM" -> {
                    player.inventory.gem += (int) Math.min(amount, Integer.MAX_VALUE);
                    Service.gI().sendMoney(player);
                }
                case "RUBY" -> {
                    player.inventory.ruby += (int) Math.min(amount, Integer.MAX_VALUE);
                    Service.gI().sendMoney(player);
                }
                case "CAPSULE_BANG" -> primaryAmount += amount;
                case "CLAN_POINT" -> {
                    if (player.clan != null) {
                        player.clan.powerPoint += amount;
                    }
                }
                case "ITEM" -> {
                    if (reward.itemId() != null && InventoryService.gI().getCountEmptyBag(player) > 0) {
                        Item item = ItemService.gI().createNewItem(reward.itemId().shortValue(), (int) Math.min(amount, Integer.MAX_VALUE));
                        InventoryService.gI().addItemBag(player, item);
                        InventoryService.gI().sendItemBags(player);
                    }
                }
                default -> {
                }
            }
        }
        return primaryAmount;
    }

    public void checkDoneClanTaskKillMob(Player player, Mob mob) {
        if (player.playerTask != null && player.playerTask.clanTask.template != null) {
            if ((player.playerTask.clanTask.template.id == 0 && mob.tempId == ConstMob.KHUNG_LONG)
                    || (player.playerTask.clanTask.template.id == 1 && mob.tempId == ConstMob.LON_LOI)
                    || (player.playerTask.clanTask.template.id == 2 && mob.tempId == ConstMob.QUY_DAT)
                    || (player.playerTask.clanTask.template.id == 3 && mob.tempId == ConstMob.KHUNG_LONG_ME)
                    || (player.playerTask.clanTask.template.id == 4 && mob.tempId == ConstMob.LON_LOI_ME)
                    || (player.playerTask.clanTask.template.id == 5 && mob.tempId == ConstMob.QUY_DAT_ME)
                    || (player.playerTask.clanTask.template.id == 6 && mob.tempId == ConstMob.THAN_LAN_BAY)
                    || (player.playerTask.clanTask.template.id == 7 && mob.tempId == ConstMob.PHI_LONG)
                    || (player.playerTask.clanTask.template.id == 8 && mob.tempId == ConstMob.QUY_BAY)
                    || (player.playerTask.clanTask.template.id == 9 && mob.tempId == ConstMob.THAN_LAN_ME)
                    || (player.playerTask.clanTask.template.id == 10 && mob.tempId == ConstMob.PHI_LONG_ME)
                    || (player.playerTask.clanTask.template.id == 11 && mob.tempId == ConstMob.QUY_BAY_ME)
                    || (player.playerTask.clanTask.template.id == 12 && mob.tempId == ConstMob.HEO_RUNG)
                    || (player.playerTask.clanTask.template.id == 13 && mob.tempId == ConstMob.HEO_DA_XANH)
                    || (player.playerTask.clanTask.template.id == 14 && mob.tempId == ConstMob.HEO_XAYDA)
                    || (player.playerTask.clanTask.template.id == 15 && mob.tempId == ConstMob.OC_MUON_HON)
                    || (player.playerTask.clanTask.template.id == 16 && mob.tempId == ConstMob.OC_SEN)
                    || (player.playerTask.clanTask.template.id == 17 && mob.tempId == ConstMob.HEO_XAYDA_ME)
                    || (player.playerTask.clanTask.template.id == 18 && mob.tempId == ConstMob.KHONG_TAC)
                    || (player.playerTask.clanTask.template.id == 19 && mob.tempId == ConstMob.QUY_DAU_TO)
                    || (player.playerTask.clanTask.template.id == 20 && mob.tempId == ConstMob.QUY_DIA_NGUC)
                    || (player.playerTask.clanTask.template.id == 21 && mob.tempId == ConstMob.HEO_RUNG_ME)
                    || (player.playerTask.clanTask.template.id == 22 && mob.tempId == ConstMob.HEO_XANH_ME)
                    || (player.playerTask.clanTask.template.id == 23 && mob.tempId == ConstMob.ALIEN)
                    || (player.playerTask.clanTask.template.id == 24 && mob.tempId == ConstMob.TAMBOURINE)
                    || (player.playerTask.clanTask.template.id == 25 && mob.tempId == ConstMob.DRUM)
                    || (player.playerTask.clanTask.template.id == 26 && mob.tempId == ConstMob.AKKUMAN)
                    || (player.playerTask.clanTask.template.id == 27 && mob.tempId == ConstMob.NAPPA)
                    || (player.playerTask.clanTask.template.id == 28 && mob.tempId == ConstMob.SOLDIER)
                    || (player.playerTask.clanTask.template.id == 29 && mob.tempId == ConstMob.APPULE)
                    || (player.playerTask.clanTask.template.id == 30 && mob.tempId == ConstMob.RASPBERRY)
                    || (player.playerTask.clanTask.template.id == 31 && mob.tempId == ConstMob.THAN_LAN_XANH)
                    || (player.playerTask.clanTask.template.id == 32 && mob.tempId == ConstMob.QUY_DAU_NHON)
                    || (player.playerTask.clanTask.template.id == 33 && mob.tempId == ConstMob.QUY_DAU_VANG)
                    || (player.playerTask.clanTask.template.id == 34 && mob.tempId == ConstMob.QUY_DA_TIM)
                    || (player.playerTask.clanTask.template.id == 35 && mob.tempId == ConstMob.QUY_GIA)
                    || (player.playerTask.clanTask.template.id == 36 && mob.tempId == ConstMob.CA_SAU)
                    || (player.playerTask.clanTask.template.id == 37 && mob.tempId == ConstMob.DOI_DA_XANH)
                    || (player.playerTask.clanTask.template.id == 38 && mob.tempId == ConstMob.QUY_CHIM)
                    || (player.playerTask.clanTask.template.id == 39 && mob.tempId == ConstMob.LINH_DAU_TROC)
                    || (player.playerTask.clanTask.template.id == 40 && mob.tempId == ConstMob.LINH_TAI_DAI)
                    || (player.playerTask.clanTask.template.id == 41 && mob.tempId == ConstMob.LINH_VU_TRU)
                    || (player.playerTask.clanTask.template.id == 42 && mob.tempId == ConstMob.KHI_LONG_DEN)
                    || (player.playerTask.clanTask.template.id == 43 && mob.tempId == ConstMob.KHI_GIAP_SAT)
                    || (player.playerTask.clanTask.template.id == 44 && mob.tempId == ConstMob.KHI_LONG_DO)
                    || (player.playerTask.clanTask.template.id == 45 && mob.tempId == ConstMob.KHI_LONG_VANG)
                    || (player.playerTask.clanTask.template.id == 46 && mob.tempId == ConstMob.XEN_CON_CAP_1)
                    || (player.playerTask.clanTask.template.id == 47 && mob.tempId == ConstMob.XEN_CON_CAP_2)
                    || (player.playerTask.clanTask.template.id == 48 && mob.tempId == ConstMob.XEN_CON_CAP_3)
                    || (player.playerTask.clanTask.template.id == 49 && mob.tempId == ConstMob.XEN_CON_CAP_4)
                    || (player.playerTask.clanTask.template.id == 50 && mob.tempId == ConstMob.XEN_CON_CAP_5)
                    || (player.playerTask.clanTask.template.id == 51 && mob.tempId == ConstMob.XEN_CON_CAP_6)
                    || (player.playerTask.clanTask.template.id == 52 && mob.tempId == ConstMob.XEN_CON_CAP_7)
                    || (player.playerTask.clanTask.template.id == 53 && mob.tempId == ConstMob.XEN_CON_CAP_8)
                    || (player.playerTask.clanTask.template.id == 54 && mob.tempId == ConstMob.TAI_TIM)
                    || (player.playerTask.clanTask.template.id == 55 && mob.tempId == ConstMob.ABO)
                    || (player.playerTask.clanTask.template.id == 56 && mob.tempId == ConstMob.KADO)
                    || (player.playerTask.clanTask.template.id == 57 && mob.tempId == ConstMob.DA_XANH)) {
                player.playerTask.clanTask.count++;
                notifyProcessClanTask(player);
            }
        }
    }

    public void checkDoneClanTaskPickItem(Player player, ItemMap item) {
        if (player.playerTask != null && player.playerTask.clanTask != null && player.playerTask.clanTask.template != null && item != null && item.itemTemplate != null) {
            if ((player.playerTask.clanTask.template.id == 58 && item.itemTemplate.type == 9)) {
                player.playerTask.clanTask.count += item.quantity;
                notifyProcessClanTask(player);
            }
        }
    }

    private void notifyProcessClanTask(Player player) {
        int percentDone = player.playerTask.clanTask.getPercentProcess();
        boolean notify = false;
        if (percentDone != 100) {
            if (!player.playerTask.clanTask.notify90 && percentDone >= 90) {
                player.playerTask.clanTask.notify90 = true;
                notify = true;
            } else if (!player.playerTask.clanTask.notify80 && percentDone >= 80) {
                player.playerTask.clanTask.notify80 = true;
                notify = true;
            } else if (!player.playerTask.clanTask.notify70 && percentDone >= 70) {
                player.playerTask.clanTask.notify70 = true;
                notify = true;
            } else if (!player.playerTask.clanTask.notify60 && percentDone >= 60) {
                player.playerTask.clanTask.notify60 = true;
                notify = true;
            } else if (!player.playerTask.clanTask.notify50 && percentDone >= 50) {
                player.playerTask.clanTask.notify50 = true;
                notify = true;
            } else if (!player.playerTask.clanTask.notify40 && percentDone >= 40) {
                player.playerTask.clanTask.notify40 = true;
                notify = true;
            } else if (!player.playerTask.clanTask.notify30 && percentDone >= 30) {
                player.playerTask.clanTask.notify30 = true;
                notify = true;
            } else if (!player.playerTask.clanTask.notify20 && percentDone >= 20) {
                player.playerTask.clanTask.notify20 = true;
                notify = true;
            } else if (!player.playerTask.clanTask.notify10 && percentDone >= 10) {
                player.playerTask.clanTask.notify10 = true;
                notify = true;
            } else if (!player.playerTask.clanTask.notify0 && percentDone >= 0) {
                player.playerTask.clanTask.notify0 = true;
                notify = true;
            }
            if (notify) {
                Service.gI().sendThongBao(player, "Nhiệm vụ: "
                        + player.playerTask.clanTask.getName() + " đã hoàn thành: "
                        + player.playerTask.clanTask.count + "/" + player.playerTask.clanTask.maxCount + " ("
                        + percentDone + "%)");
            }
        } else {
            Service.gI().sendThongBao(player, "Tiếp theo hãy về Bang hội báo cáo.");
        }
    }
}
