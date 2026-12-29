package nro.domain.player;

import nro.app.Manager;
import nro.db.repository.common.AccountRepository;
import nro.domain.common.Service;
import nro.domain.task.MainTaskPresenter;
import nro.domain.task.TaskMain;
import nro.utils.Util;

/**
 * Service tập trung cho các tính năng liên kết tài khoản Web (rút Hồng Ngọc, mở Thành viên có phí / miễn phí).
 */
public final class AccountFeatureService {

    private static final AccountFeatureService INSTANCE = new AccountFeatureService();

    private AccountFeatureService() {
    }

    public static AccountFeatureService gI() {
        return INSTANCE;
    }

    public boolean isMembershipEnabled() {
        return Manager.MEMBERSHIP_ACTIVATION_COST > 0 || Manager.MEMBERSHIP_FREE_TASK_ID > 0;
    }

    public int getWebHongNgoc(Player player) {
        if (player == null || player.getSession() == null || player.getSession().userId <= 0) {
            return 0;
        }
        return AccountRepository.getHongNgocById(player.getSession().userId);
    }

    public AccountRepository.AccountStatus getAccountStatus(Player player) {
        if (player == null || player.getSession() == null || player.getSession().userId <= 0) {
            return null;
        }
        return AccountRepository.findAccountStatusById(player.getSession().userId);
    }

    /**
     * Điều kiện mở thành viên miễn phí: đã hoàn thành xong nhiệm vụ cấu hình trong {@code settings.membership_free_task_id}
     * (bao gồm cả trường hợp đó là nhiệm vụ cuối cùng trong tuyến chính).
     */
    public static boolean hasCompletedFreeMembershipTask(Player player, int requiredTaskId) {
        if (requiredTaskId <= 0 || player == null || player.playerTask == null || player.playerTask.taskMain == null) {
            return false;
        }
        TaskMain taskMain = player.playerTask.taskMain;
        if (taskMain.id > requiredTaskId) {
            return true;
        }
        return taskMain.id == requiredTaskId
                && taskMain.subTasks != null
                && !taskMain.subTasks.isEmpty()
                && taskMain.index >= taskMain.subTasks.size();
    }

    public static String resolveTaskName(Player player, int taskId) {
        if (taskId <= 0) {
            return null;
        }
        for (TaskMain task : Manager.TASKS) {
            if (task != null && task.id == taskId && task.name != null && !task.name.isBlank()) {
                return player != null ? MainTaskPresenter.gI().transformName(player, task.name) : task.name;
            }
        }
        return null;
    }

    public void withdrawHongNgoc(Player player, int amount) {
        if (player == null || player.getSession() == null || player.getSession().userId <= 0 || player.inventory == null) {
            return;
        }
        if (amount <= 0) {
            Service.gI().sendThongBao(player, "Vui lòng nhập số hồng ngọc lớn hơn 0.");
            return;
        }
        synchronized (player.inventory) {
            if (!player.inventory.canAddRuby(amount)) {
                Service.gI().sendThongBao(player, "Số hồng ngọc trong hành trang sẽ vượt quá giới hạn ("
                        + Util.formatNumber(Inventory.LIMIT_GEM_RUBY) + ").");
                return;
            }
            int accountId = player.getSession().userId;
            if (!AccountRepository.withdrawHongNgocAtomic(accountId, amount)) {
                Service.gI().sendThongBao(player, "Số dư hồng ngọc không đủ hoặc đã thay đổi, vui lòng thử lại.");
                return;
            }
            player.inventory.addRubyClamped(amount);
            Service.gI().sendMoney(player);
            int remaining = AccountRepository.getHongNgocById(accountId);
            Service.gI().sendThongBao(player, "Rút thành công " + Util.formatNumber(amount)
                    + " hồng ngọc. Số dư còn lại: " + Util.formatNumber(remaining) + " hồng ngọc.");
        }
    }

    public void activatePaidMembership(Player player) {
        if (player == null || player.getSession() == null || player.getSession().userId <= 0) {
            return;
        }
        int cost = Manager.MEMBERSHIP_ACTIVATION_COST;
        if (cost <= 0) {
            Service.gI().sendThongBao(player, "Chức năng mở thành viên có phí hiện đang tạm đóng.");
            return;
        }
        int accountId = player.getSession().userId;
        AccountRepository.AccountStatus status = AccountRepository.findAccountStatusById(accountId);
        if (status == null) {
            Service.gI().sendThongBao(player, "Không thể kiểm tra tài khoản lúc này, vui lòng thử lại.");
            return;
        }
        if (status.active()) {
            player.getSession().actived = true;
            Service.gI().sendThongBao(player, "Tài khoản của con đã mở thành viên rồi.");
            return;
        }
        if (status.vnd() < cost) {
            Service.gI().sendThongBao(player, "Số dư không đủ " + Util.formatNumber(cost) + " VNĐ.");
            return;
        }
        if (!AccountRepository.activatePaidMembershipAtomic(accountId, cost)) {
            Service.gI().sendThongBao(player, "Số dư không đủ " + Util.formatNumber(cost) + " VNĐ.");
            return;
        }
        player.getSession().actived = true;
        player.getSession().vnd = Math.max(0, status.vnd() - cost);
        Service.gI().sendThongBao(player, "Chúc mừng con đã mở thành viên thành công!");
    }

    public void activateFreeMembership(Player player) {
        if (player == null || player.getSession() == null || player.getSession().userId <= 0) {
            return;
        }
        int freeTaskId = Manager.MEMBERSHIP_FREE_TASK_ID;
        if (freeTaskId <= 0) {
            Service.gI().sendThongBao(player, "Chức năng mở thành viên miễn phí hiện đang tạm đóng.");
            return;
        }
        int accountId = player.getSession().userId;
        AccountRepository.AccountStatus status = AccountRepository.findAccountStatusById(accountId);
        if (status == null) {
            Service.gI().sendThongBao(player, "Không thể kiểm tra tài khoản lúc này, vui lòng thử lại.");
            return;
        }
        if (status.active()) {
            player.getSession().actived = true;
            Service.gI().sendThongBao(player, "Tài khoản của con đã mở thành viên rồi.");
            return;
        }
        if (!hasCompletedFreeMembershipTask(player, freeTaskId)) {
            String taskName = resolveTaskName(player, freeTaskId);
            String taskLabel = taskName != null ? freeTaskId + " (" + taskName + ")" : String.valueOf(freeTaskId);
            Service.gI().sendThongBao(player,
                    "Con cần hoàn thành nhiệm vụ " + taskLabel + " để mở thành viên miễn phí.");
            return;
        }
        if (!AccountRepository.activateFreeMembershipAtomic(accountId)) {
            AccountRepository.AccountStatus latest = AccountRepository.findAccountStatusById(accountId);
            if (latest != null && latest.active()) {
                player.getSession().actived = true;
                Service.gI().sendThongBao(player, "Tài khoản của con đã mở thành viên rồi.");
            } else {
                Service.gI().sendThongBao(player, "Không thể mở thành viên lúc này, vui lòng thử lại.");
            }
            return;
        }
        player.getSession().actived = true;
        Service.gI().sendThongBao(player, "Chúc mừng con đã mở thành viên miễn phí thành công!");
    }
}
