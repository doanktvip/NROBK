package nro.domain.task;

import java.util.Map;
import nro.app.Manager;
import nro.consts.ConstMob;
import nro.consts.ConstTask;
import nro.consts.ConstTaskBadges;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Player;
import nro.domain.world.map.ItemMap;
import nro.domain.world.mob.Mob;
import nro.utils.Util;

/**
 * Daily Side Task (Bò Mộng) progression and rewards.
 */
public final class SideTaskService {

    private static SideTaskService instance;
    private boolean canNhanCayThong = true;

    private SideTaskService() {
    }

    public static SideTaskService gI() {
        if (instance == null) {
            instance = new SideTaskService();
        }
        return instance;
    }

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
                long dbSideGold = DailyTaskRewardService.gI()
                        .applyDailyTaskRewards(player, "SIDE", player.playerTask.sideTask.level + 1);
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
                    if (player.kolTask != null) {
                        player.kolTask.onObjectiveProgress(
                                "COMPLETE_TASK",
                                Map.of("task_kind", "SIDE", "level", player.playerTask.sideTask.level + 1),
                                1
                        );
                    }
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
            SideTaskTemplate tpl = player.playerTask.sideTask.template;
            boolean matched = (tpl.objectiveType != null && !tpl.objectiveType.isBlank())
                    ? "KILL_MOB".equalsIgnoreCase(tpl.objectiveType)
                    : matchesDailyKillMobTemplate(tpl.id, mob.tempId);
            if (matched) {
                player.playerTask.sideTask.count++;
                notifyProcessSideTask(player);
            }
        }
    }

    public void checkDoneSideTaskPickItem(Player player, ItemMap item) {
        if (player.playerTask != null && player.playerTask.sideTask != null
                && player.playerTask.sideTask.template != null && item != null && item.itemTemplate != null) {
            SideTaskTemplate tpl = player.playerTask.sideTask.template;
            boolean matched = (tpl.objectiveType != null && !tpl.objectiveType.isBlank())
                    ? ("PICK_GOLD".equalsIgnoreCase(tpl.objectiveType) && item.itemTemplate.type == 9)
                    : (tpl.id == 58 && item.itemTemplate.type == 9);
            if (matched) {
                player.playerTask.sideTask.count += item.quantity;
                notifyProcessSideTask(player);
            }
        }
    }

    public void checkDoneSideTaskKillBoss(Player player) {
        if (player != null && player.playerTask != null && player.playerTask.sideTask != null
                && player.playerTask.sideTask.template != null) {
            SideTaskTemplate tpl = player.playerTask.sideTask.template;
            if (tpl.objectiveType != null && "KILL_BOSS".equalsIgnoreCase(tpl.objectiveType)) {
                player.playerTask.sideTask.count++;
                notifyProcessSideTask(player);
            }
        }
    }

    public void checkDoneSideTaskKillPlayer(Player player) {
        if (player != null && player.playerTask != null && player.playerTask.sideTask != null
                && player.playerTask.sideTask.template != null) {
            SideTaskTemplate tpl = player.playerTask.sideTask.template;
            if (tpl.objectiveType != null && "KILL_PLAYER".equalsIgnoreCase(tpl.objectiveType)) {
                player.playerTask.sideTask.count++;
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

    static boolean matchesDailyKillMobTemplate(int templateId, int mobTempId) {
        return switch (templateId) {
            case 0 -> mobTempId == ConstMob.KHUNG_LONG;
            case 1 -> mobTempId == ConstMob.LON_LOI;
            case 2 -> mobTempId == ConstMob.QUY_DAT;
            case 3 -> mobTempId == ConstMob.KHUNG_LONG_ME;
            case 4 -> mobTempId == ConstMob.LON_LOI_ME;
            case 5 -> mobTempId == ConstMob.QUY_DAT_ME;
            case 6 -> mobTempId == ConstMob.THAN_LAN_BAY;
            case 7 -> mobTempId == ConstMob.PHI_LONG;
            case 8 -> mobTempId == ConstMob.QUY_BAY;
            case 9 -> mobTempId == ConstMob.THAN_LAN_ME;
            case 10 -> mobTempId == ConstMob.PHI_LONG_ME;
            case 11 -> mobTempId == ConstMob.QUY_BAY_ME;
            case 12 -> mobTempId == ConstMob.HEO_RUNG;
            case 13 -> mobTempId == ConstMob.HEO_DA_XANH;
            case 14 -> mobTempId == ConstMob.HEO_XAYDA;
            case 15 -> mobTempId == ConstMob.OC_MUON_HON;
            case 16 -> mobTempId == ConstMob.OC_SEN;
            case 17 -> mobTempId == ConstMob.HEO_XAYDA_ME;
            case 18 -> mobTempId == ConstMob.KHONG_TAC;
            case 19 -> mobTempId == ConstMob.QUY_DAU_TO;
            case 20 -> mobTempId == ConstMob.QUY_DIA_NGUC;
            case 21 -> mobTempId == ConstMob.HEO_RUNG_ME;
            case 22 -> mobTempId == ConstMob.HEO_XANH_ME;
            case 23 -> mobTempId == ConstMob.ALIEN;
            case 24 -> mobTempId == ConstMob.TAMBOURINE;
            case 25 -> mobTempId == ConstMob.DRUM;
            case 26 -> mobTempId == ConstMob.AKKUMAN;
            case 27 -> mobTempId == ConstMob.NAPPA;
            case 28 -> mobTempId == ConstMob.SOLDIER;
            case 29 -> mobTempId == ConstMob.APPULE;
            case 30 -> mobTempId == ConstMob.RASPBERRY;
            case 31 -> mobTempId == ConstMob.THAN_LAN_XANH;
            case 32 -> mobTempId == ConstMob.QUY_DAU_NHON;
            case 33 -> mobTempId == ConstMob.QUY_DAU_VANG;
            case 34 -> mobTempId == ConstMob.QUY_DA_TIM;
            case 35 -> mobTempId == ConstMob.QUY_GIA;
            case 36 -> mobTempId == ConstMob.CA_SAU;
            case 37 -> mobTempId == ConstMob.DOI_DA_XANH;
            case 38 -> mobTempId == ConstMob.QUY_CHIM;
            case 39 -> mobTempId == ConstMob.LINH_DAU_TROC;
            case 40 -> mobTempId == ConstMob.LINH_TAI_DAI;
            case 41 -> mobTempId == ConstMob.LINH_VU_TRU;
            case 42 -> mobTempId == ConstMob.KHI_LONG_DEN;
            case 43 -> mobTempId == ConstMob.KHI_GIAP_SAT;
            case 44 -> mobTempId == ConstMob.KHI_LONG_DO;
            case 45 -> mobTempId == ConstMob.KHI_LONG_VANG;
            case 46 -> mobTempId == ConstMob.XEN_CON_CAP_1;
            case 47 -> mobTempId == ConstMob.XEN_CON_CAP_2;
            case 48 -> mobTempId == ConstMob.XEN_CON_CAP_3;
            case 49 -> mobTempId == ConstMob.XEN_CON_CAP_4;
            case 50 -> mobTempId == ConstMob.XEN_CON_CAP_5;
            case 51 -> mobTempId == ConstMob.XEN_CON_CAP_6;
            case 52 -> mobTempId == ConstMob.XEN_CON_CAP_7;
            case 53 -> mobTempId == ConstMob.XEN_CON_CAP_8;
            case 54 -> mobTempId == ConstMob.TAI_TIM;
            case 55 -> mobTempId == ConstMob.ABO;
            case 56 -> mobTempId == ConstMob.KADO;
            case 57 -> mobTempId == ConstMob.DA_XANH;
            default -> false;
        };
    }
}
