package nro.domain.task;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import nro.app.Manager;
import nro.consts.ConstPlayer;
import nro.domain.boss.Boss;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.world.map.ItemMap;
import nro.domain.world.map.Zone;
import nro.domain.world.mob.Mob;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcService;
import nro.utils.Logger;

/**
 * 100% Data-Driven Main Task engine backed by {@code task_main_template},
 * {@code task_sub_template}, {@code task_reward}, and {@code planet_terms}.
 */
public final class MainTaskService {

    private static final byte NMEMBER_DO_TASK_TOGETHER = 2;

    private static MainTaskService instance;

    private MainTaskService() {
    }

    public static MainTaskService gI() {
        if (instance == null) {
            instance = new MainTaskService();
        }
        return instance;
    }

    public void loadTask() {
        try {
            InetAddress.getLocalHost();
        } catch (Exception e) {
            Logger.logException(MainTaskService.class, e);
        }
    }

    public TaskMain getTaskMainById(Player player, int id) {
        for (TaskMain tm : Manager.TASKS) {
            if (tm.id == id) {
                TaskMain newTaskMain = new TaskMain(tm);
                newTaskMain.name = MainTaskPresenter.gI().transformName(player, newTaskMain.name);
                newTaskMain.detail = MainTaskPresenter.gI().transformName(player, newTaskMain.detail);
                for (SubTaskMain stm : newTaskMain.subTasks) {
                    int planetMap = stm.getMapIdForPlanet(player.gender);
                    if (planetMap >= 0) {
                        stm.mapId = (short) planetMap;
                    }
                    int planetNpc = stm.getNpcIdForPlanet(player.gender);
                    if (planetNpc >= 0) {
                        stm.npcId = (byte) planetNpc;
                    }
                    stm.notify = MainTaskPresenter.gI().transformSubTaskText(player, stm, stm.notify);
                    stm.npcSay = stm.npcSay != null ? MainTaskPresenter.gI().transformSubTaskText(player, stm, stm.npcSay) : null;
                    stm.name = MainTaskPresenter.gI().transformSubTaskText(player, stm, stm.name);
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

    public boolean hasReachedTaskCode(Player player, String taskCode) {
        if (player == null || taskCode == null || player.playerTask == null || player.playerTask.taskMain == null) {
            return false;
        }
        for (TaskMain tm : Manager.TASKS) {
            if (tm.code != null && tm.code.equalsIgnoreCase(taskCode)) {
                return player.playerTask.taskMain.id >= tm.id;
            }
        }
        return false;
    }

    public boolean hasReachedTaskStep(Player player, String taskCode, int minStep) {
        if (player == null || taskCode == null || player.playerTask == null || player.playerTask.taskMain == null) {
            return false;
        }
        for (TaskMain tm : Manager.TASKS) {
            if (tm.code != null && tm.code.equalsIgnoreCase(taskCode)) {
                if (player.playerTask.taskMain.id > tm.id) {
                    return true;
                }
                return player.playerTask.taskMain.id == tm.id
                        && player.playerTask.taskMain.index >= minStep;
            }
        }
        return false;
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
        String npcSay = current.npcSay;
        if (completeCurrentSubTask(player, 1)) {
            if (npcSay != null && !npcSay.isBlank()) {
                NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, npcSay);
            } else {
                Service.gI().hideWaitDialog(player);
            }
            return true;
        }
        return false;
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
        checkDoneTaskClearDungeon(player, dungeonCode, 0);
    }

    public void checkDoneTaskClearDungeon(Player player, String dungeonCode, int dungeonLevel) {
        SubTaskMain current = getCurrentSubTask(player);
        if (current == null || !current.hasObjective("CLEAR_DUNGEON")) {
            return;
        }
        if (current.minLevel > 0 && dungeonLevel < current.minLevel) {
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
        } else {
            Service.gI().sendThongBao(player, current.name + " (" + current.count + "/" + current.maxCount + ")");
        }
        return true;
    }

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

    void rewardDoneTask(Player player) {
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
                    player.inventory.addGoldClamped(reward.amount);
                    moneyChanged = true;
                }
                case "GEM" -> {
                    player.inventory.addGemClamped((int) Math.min(reward.amount, Integer.MAX_VALUE));
                    moneyChanged = true;
                }
                case "RUBY" -> {
                    player.inventory.addRubyClamped((int) Math.min(reward.amount, Integer.MAX_VALUE));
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
                MainTaskPresenter.gI().sendNextTaskMain(player);
            } else {
                MainTaskPresenter.gI().sendNextSubTask(player);
            }
            return true;
        }
        MainTaskPresenter.gI().sendUpdateCountSubTask(player);
        return false;
    }
}
