package nro.domain.task;

import java.util.Map;
import nro.app.Client;
import nro.app.Manager;
import nro.consts.ConstNpc;
import nro.domain.clan.ClanMember;
import nro.domain.clan.ClanService;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.domain.world.map.ItemMap;
import nro.domain.world.mob.Mob;
import nro.domain.world.npc.Npc;
import nro.utils.Util;

/**
 * Daily Clan Task progression and rewards.
 */
public final class ClanTaskService {

    private static ClanTaskService instance;

    private ClanTaskService() {
    }

    public static ClanTaskService gI() {
        if (instance == null) {
            instance = new ClanTaskService();
        }
        return instance;
    }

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
            npc.createOtherMenu(player, ConstNpc.MENU_CLAN_TASK,
                    "Nhiệm vụ hiện tại: " + player.playerTask.clanTask.getName() + ". Đã hạ được " + player.playerTask.clanTask.count,
                    "OK", "Hủy bỏ\nNhiệm vụ\nnày");
        } else {
            npc.createOtherMenu(player, ConstNpc.MENU_CLAN_TASK,
                    "Đã hết nhiệm vụ cho hôm nay, hãy chờ đến ngày mai", "OK", "Từ chối");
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
                long dbCapsule = DailyTaskRewardService.gI().applyDailyTaskRewards(player, "CLAN", difficulty);
                if (dbCapsule > 0) {
                    capsuleClan = (int) Math.min(dbCapsule, Integer.MAX_VALUE);
                }
                player.playerTask.clanTask.leftTask--;
                if (player.kolTask != null) {
                    player.kolTask.onObjectiveProgress(
                            "COMPLETE_TASK",
                            Map.of("task_kind", "CLAN", "level", difficulty),
                            1
                    );
                }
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

    public void checkDoneClanTaskKillMob(Player player, Mob mob) {
        if (player.playerTask != null && player.playerTask.clanTask.template != null) {
            ClanTaskTemplate tpl = player.playerTask.clanTask.template;
            boolean matched = (tpl.objectiveType != null && !tpl.objectiveType.isBlank())
                    ? "KILL_MOB".equalsIgnoreCase(tpl.objectiveType)
                    : SideTaskService.matchesDailyKillMobTemplate(tpl.id, mob.tempId);
            if (matched) {
                player.playerTask.clanTask.count++;
                notifyProcessClanTask(player);
            }
        }
    }

    public void checkDoneClanTaskPickItem(Player player, ItemMap item) {
        if (player.playerTask != null && player.playerTask.clanTask != null
                && player.playerTask.clanTask.template != null && item != null && item.itemTemplate != null) {
            ClanTaskTemplate tpl = player.playerTask.clanTask.template;
            boolean matched = (tpl.objectiveType != null && !tpl.objectiveType.isBlank())
                    ? ("PICK_GOLD".equalsIgnoreCase(tpl.objectiveType) && item.itemTemplate.type == 9)
                    : (tpl.id == 58 && item.itemTemplate.type == 9);
            if (matched) {
                player.playerTask.clanTask.count += item.quantity;
                notifyProcessClanTask(player);
            }
        }
    }

    public void checkDoneClanTaskKillBoss(Player player) {
        if (player != null && player.playerTask != null && player.playerTask.clanTask != null
                && player.playerTask.clanTask.template != null) {
            ClanTaskTemplate tpl = player.playerTask.clanTask.template;
            if (tpl.objectiveType != null && "KILL_BOSS".equalsIgnoreCase(tpl.objectiveType)) {
                player.playerTask.clanTask.count++;
                notifyProcessClanTask(player);
            }
        }
    }

    public void checkDoneClanTaskDonatePea(Player player) {
        if (player != null && player.playerTask != null && player.playerTask.clanTask != null
                && player.playerTask.clanTask.template != null) {
            ClanTaskTemplate tpl = player.playerTask.clanTask.template;
            if (tpl.objectiveType != null && "DONATE_PEA".equalsIgnoreCase(tpl.objectiveType)) {
                player.playerTask.clanTask.count++;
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
