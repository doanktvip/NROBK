package nro.domain.task;

import nro.app.Manager;
import nro.db.repository.common.TaskRepository;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Inventory;
import nro.domain.player.Player;

/**
 * Shared reward applier for {@code daily_task_reward} used by both {@link SideTaskService}
 * and {@link ClanTaskService}.
 */
public final class DailyTaskRewardService {

    private static DailyTaskRewardService instance;

    private DailyTaskRewardService() {
    }

    public static DailyTaskRewardService gI() {
        if (instance == null) {
            instance = new DailyTaskRewardService();
        }
        return instance;
    }

    public long applyDailyTaskRewards(Player player, String taskKind, int difficultyLevel) {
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
                        player.inventory.addGoldClamped(amount);
                        Service.gI().sendMoney(player);
                    }
                }
                case "GEM" -> {
                    player.inventory.addGemClamped((int) Math.min(amount, Integer.MAX_VALUE));
                    Service.gI().sendMoney(player);
                }
                case "RUBY" -> {
                    player.inventory.addRubyClamped((int) Math.min(amount, Integer.MAX_VALUE));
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
                        Item item = ItemService.gI().createNewItem(
                                reward.itemId().shortValue(),
                                (int) Math.min(amount, Integer.MAX_VALUE));
                        InventoryService.gI().addItemBag(player, item);
                        InventoryService.gI().sendItemBags(player);
                    }
                }
                case "MABU_EGG_TIME" -> {
                    if (player.mabuEgg != null && !player.mabuEgg.isReadyToOpen() && amount > 0) {
                        int minutes = (int) Math.min(amount, Integer.MAX_VALUE);
                        player.mabuEgg.subTimeDone(0, 0, minutes, 0);
                        if (player.getSession() != null) {
                            Service.gI().sendThongBao(player,
                                    "Trứng Ma Bư giảm thời gian nở đi " + minutes + " phút");
                        }
                    }
                }
                default -> {
                }
            }
        }
        return primaryAmount;
    }
}
