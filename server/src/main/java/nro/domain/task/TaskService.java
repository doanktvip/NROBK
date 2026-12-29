package nro.domain.task;

import nro.domain.boss.Boss;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.world.map.ItemMap;
import nro.domain.world.map.Zone;
import nro.domain.world.mob.Mob;
import nro.domain.world.npc.Npc;

/**
 * Thin Facade delegating Main Task, Side Task, and Clan Task operations to
 * {@link MainTaskService}, {@link MainTaskPresenter}, {@link SideTaskService}, and {@link ClanTaskService}.
 */
public class TaskService {

    private static TaskService i;

    public static TaskService gI() {
        if (i == null) {
            i = new TaskService();
        }
        return i;
    }

    //======================== MAIN TASK ========================
    public void loadTask() { MainTaskService.gI().loadTask(); }
    public TaskMain getTaskMainById(Player player, int id) { return MainTaskService.gI().getTaskMainById(player, id); }
    public SubTaskMain getCurrentSubTask(Player player) { return MainTaskService.gI().getCurrentSubTask(player); }
    public boolean isAtTask(Player player, String taskCode, int step) { return MainTaskService.gI().isAtTask(player, taskCode, step); }
    public boolean hasReachedTaskCode(Player player, String taskCode) { return MainTaskService.gI().hasReachedTaskCode(player, taskCode); }
    public boolean hasReachedTaskStep(Player player, String taskCode, int minStep) { return MainTaskService.gI().hasReachedTaskStep(player, taskCode, minStep); }
    public boolean hasCompletedTaskCode(Player player, String taskCode) { return MainTaskService.gI().hasCompletedTaskCode(player, taskCode); }

    public void sendCurrentSubTaskTutorial(Player player) { MainTaskPresenter.gI().sendCurrentSubTaskTutorial(player); }
    public void sendTaskMain(Player player) { MainTaskPresenter.gI().sendTaskMain(player); }
    public void sendNextTaskMain(Player player) { MainTaskPresenter.gI().sendNextTaskMain(player); }
    public void sendUpdateCountSubTask(Player player) { MainTaskPresenter.gI().sendUpdateCountSubTask(player); }
    public void sendNextSubTask(Player player) { MainTaskPresenter.gI().sendNextSubTask(player); }
    public void sendInfoCurrentTask(Player player) { MainTaskPresenter.gI().sendInfoCurrentTask(player); }

    public boolean checkDoneTaskTalkNpc(Player player, Npc npc) { return MainTaskService.gI().checkDoneTaskTalkNpc(player, npc); }
    public void checkDoneTaskJoinClan(Player player) { MainTaskService.gI().checkDoneTaskJoinClan(player); }
    public void checkDoneTaskGetItemBox(Player player) { MainTaskService.gI().checkDoneTaskGetItemBox(player); }
    public void checkDoneTaskHarvestBean(Player player) { MainTaskService.gI().checkDoneTaskHarvestBean(player); }
    public void checkDoneTaskMovePoint(Player player) { MainTaskService.gI().checkDoneTaskMovePoint(player); }
    public void checkDoneTaskPower(Player player, long power) { MainTaskService.gI().checkDoneTaskPower(player, power); }
    public void checkDoneTaskUseTiemNang(Player player) { MainTaskService.gI().checkDoneTaskUseTiemNang(player); }
    public void checkDoneTaskUseItem(Player player, Item item) { MainTaskService.gI().checkDoneTaskUseItem(player, item); }
    public void checkDoneTaskGoToMap(Player player, Zone zoneJoin) { MainTaskService.gI().checkDoneTaskGoToMap(player, zoneJoin); }
    public void checkDoneTaskPickItem(Player player, ItemMap item) { MainTaskService.gI().checkDoneTaskPickItem(player, item); }
    public void checkDoneTaskFind7Stars(Player player) { MainTaskService.gI().checkDoneTaskFind7Stars(player); }
    public void checkDoneTaskNangCS(Player player) { MainTaskService.gI().checkDoneTaskNangCS(player); }
    public void checkDoneTaskConfirmMenuNpc(Player player, Npc npc, byte select) { MainTaskService.gI().checkDoneTaskConfirmMenuNpc(player, npc, select); }
    public void checkDoneTaskAddFriend(Player player) { MainTaskService.gI().checkDoneTaskAddFriend(player); }
    public void checkDoneTaskKillPlayer(Player player) { MainTaskService.gI().checkDoneTaskKillPlayer(player); }
    public void checkDoneTaskClearDungeon(Player player, String dungeonCode) { MainTaskService.gI().checkDoneTaskClearDungeon(player, dungeonCode); }
    public void checkDoneTaskClearDungeon(Player player, String dungeonCode, int dungeonLevel) { MainTaskService.gI().checkDoneTaskClearDungeon(player, dungeonCode, dungeonLevel); }
    public void checkDoneTaskWinTournament(Player player) { MainTaskService.gI().checkDoneTaskWinTournament(player); }
    public void checkDoneTaskReachDamage(Player player, long damage) { MainTaskService.gI().checkDoneTaskReachDamage(player, damage); }
    public void checkDoneTaskKillBoss(Player player, Boss boss) { MainTaskService.gI().checkDoneTaskKillBoss(player, boss); }
    public void checkDoneTaskKillMob(Player player, Mob mob) { MainTaskService.gI().checkDoneTaskKillMob(player, mob); }

    //======================== SIDE TASK ========================
    public SideTaskTemplate getSideTaskTemplateById(int id) { return SideTaskService.gI().getSideTaskTemplateById(id); }
    public void changeSideTask(Player player, byte level) { SideTaskService.gI().changeSideTask(player, level); }
    public void removeSideTask(Player player) { SideTaskService.gI().removeSideTask(player); }
    public void paySideTask(Player player) { SideTaskService.gI().paySideTask(player); }
    public void checkDoneSideTaskKillMob(Player player, Mob mob) { SideTaskService.gI().checkDoneSideTaskKillMob(player, mob); }
    public void checkDoneSideTaskPickItem(Player player, ItemMap item) { SideTaskService.gI().checkDoneSideTaskPickItem(player, item); }
    public void checkDoneSideTaskKillBoss(Player player) { SideTaskService.gI().checkDoneSideTaskKillBoss(player); }
    public void checkDoneSideTaskKillPlayer(Player player) { SideTaskService.gI().checkDoneSideTaskKillPlayer(player); }

    //======================== CLAN TASK ========================
    public ClanTaskTemplate getClanTaskTemplateById(int id) { return ClanTaskService.gI().getClanTaskTemplateById(id); }
    public void changeClanTask(Npc npc, Player player, byte level) { ClanTaskService.gI().changeClanTask(npc, player, level); }
    public void removeClanTask(Player player) { ClanTaskService.gI().removeClanTask(player); }
    public void payClanTask(Player player) { ClanTaskService.gI().payClanTask(player); }
    public void checkDoneClanTaskKillMob(Player player, Mob mob) { ClanTaskService.gI().checkDoneClanTaskKillMob(player, mob); }
    public void checkDoneClanTaskPickItem(Player player, ItemMap item) { ClanTaskService.gI().checkDoneClanTaskPickItem(player, item); }
    public void checkDoneClanTaskKillBoss(Player player) { ClanTaskService.gI().checkDoneClanTaskKillBoss(player); }
    public void checkDoneClanTaskDonatePea(Player player) { ClanTaskService.gI().checkDoneClanTaskDonatePea(player); }
}
