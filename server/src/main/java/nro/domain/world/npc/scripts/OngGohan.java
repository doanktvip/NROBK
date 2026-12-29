package nro.domain.world.npc.scripts;

import nro.app.Manager;
import nro.db.repository.common.AccountRepository;
import nro.domain.common.Service;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.task.MainTaskPresenter;
import nro.domain.task.TaskMain;
import nro.domain.task.TaskService;
import nro.domain.trade.Input;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcMenu;
import nro.utils.Util;

/**
 * NPC nhà khởi đầu (Ông Gôhan — Trái Đất); {@link OngMoori} và {@link OngParagus} kế thừa trực tiếp.
 */
public class OngGohan extends Npc {

    public OngGohan(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    protected String getGreetingText() {
        return "Con cố gắng theo Quy Lão Kame học thành tài, đừng lo lắng cho ta.";
    }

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

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
            return;
        }
        boolean membershipEnabled = Manager.MEMBERSHIP_ACTIVATION_COST > 0 || Manager.MEMBERSHIP_FREE_TASK_ID > 0;
        boolean canActivateMember = membershipEnabled && player.getSession() != null && !player.getSession().actived;
        NpcMenu.of(this, getGreetingText())
                .add("Nhập\nGiftcode", p -> Input.gI().createFormGiftCode(p))
                .add("Rút\nHồng ngọc", this::openWithdrawRubyMenu)
                .addIf(canActivateMember, "Mở\nThành viên", this::openActivateMemberMenu)
                .addClose("Đóng")
                .send(player);
    }

    @Override
    public void confirmMenu(Player player, int select) {
        // Toàn bộ menu của 3 NPC nhà khởi đầu chạy qua ActiveMenu (NpcMenu)
    }

    private void openWithdrawRubyMenu(Player player) {
        if (player.getSession() == null || player.getSession().userId <= 0) {
            return;
        }
        int webHongNgoc = AccountRepository.getHongNgocById(player.getSession().userId);
        String text = "Tài khoản của con hiện có " + Util.formatNumber(webHongNgoc) + " hồng ngọc.\n"
                + (webHongNgoc > 0
                        ? "Con muốn rút như thế nào?"
                        : "Con chưa có hồng ngọc để rút.");
        NpcMenu.of(this, text)
                .addIf(webHongNgoc > 0, "Rút toàn bộ\n(" + Util.formatNumber(webHongNgoc) + ")",
                        p -> executeWithdrawRuby(p, webHongNgoc))
                .addIf(webHongNgoc > 0, "Nhập số lượng",
                        p -> Input.gI().createFormRutHongNgoc(p))
                .addClose("Từ chối")
                .send(player);
    }

    public static void executeWithdrawRuby(Player player, int amount) {
        if (player == null || player.getSession() == null || player.inventory == null) {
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

    private void openActivateMemberMenu(Player player) {
        if (player.getSession() == null || player.getSession().userId <= 0) {
            return;
        }
        AccountRepository.AccountStatus status = AccountRepository.findAccountStatusById(player.getSession().userId);
        if (status == null) {
            Service.gI().sendThongBao(player, "Không thể kiểm tra tài khoản lúc này, vui lòng thử lại.");
            return;
        }
        if (status.active()) {
            player.getSession().actived = true;
            Service.gI().sendThongBao(player, "Tài khoản của con đã mở thành viên rồi.");
            return;
        }
        int cost = Manager.MEMBERSHIP_ACTIVATION_COST;
        int freeTaskId = Manager.MEMBERSHIP_FREE_TASK_ID;
        if (cost <= 0 && freeTaskId <= 0) {
            Service.gI().sendThongBao(player, "Chức năng mở thành viên hiện đang tạm đóng.");
            return;
        }
        StringBuilder sb = new StringBuilder("Mở thành viên để mở khóa giao dịch và nhiều đặc quyền:");
        if (cost > 0) {
            sb.append("\n- Số dư hiện tại: ").append(Util.formatNumber(status.vnd())).append(" VNĐ");
        }
        if (freeTaskId > 0) {
            boolean doneFreeTask = hasCompletedFreeMembershipTask(player, freeTaskId);
            String taskName = resolveTaskName(player, freeTaskId);
            sb.append("\n- Nhiệm vụ ").append(freeTaskId);
            if (taskName != null) {
                sb.append(" (").append(taskName).append(")");
            }
            sb.append(": ").append(doneFreeTask ? "Đã hoàn thành" : "Chưa hoàn thành");
        }
        NpcMenu.of(this, sb.toString())
                .addIf(cost > 0, "Mở có phí\n(" + Util.formatNumber(cost) + " VNĐ)", this::activatePaidMembership)
                .addIf(freeTaskId > 0, "Mở miễn phí\n(Xong NV " + freeTaskId + ")", this::activateFreeMembership)
                .addClose("Từ chối")
                .send(player);
    }

    private void activatePaidMembership(Player player) {
        if (player.getSession() == null || player.getSession().userId <= 0) {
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

    private void activateFreeMembership(Player player) {
        if (player.getSession() == null || player.getSession().userId <= 0) {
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
