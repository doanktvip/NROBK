package nro.domain.world.npc.scripts;

import nro.app.Manager;
import nro.db.repository.common.AccountRepository;
import nro.domain.common.Service;
import nro.domain.player.AccountFeatureService;
import nro.domain.player.Player;
import nro.domain.task.TaskService;
import nro.domain.trade.Input;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcMenu;
import nro.utils.Util;

/**
 * Lớp nền tập trung cho 3 NPC nhà khởi đầu ({@link OngGohan}, {@link OngMoori}, {@link OngParagus}).
 * Chỉ chịu trách nhiệm hiển thị {@link NpcMenu}; toàn bộ nghiệp vụ ủy quyền cho {@link AccountFeatureService}.
 */
public abstract class HomeElderNpc extends Npc {

    protected HomeElderNpc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    protected abstract String getMasterGreetingText();

    protected String getGreetingText(Player player) {
        if (TaskService.gI().hasReachedTaskCode(player, "MAIN_09_MASTER")) {
            return getMasterGreetingText();
        }
        return "Chào con, con cần ta giúp gì nào?";
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
            return;
        }
        boolean canActivateMember = AccountFeatureService.gI().isMembershipEnabled()
                && player.getSession() != null
                && !player.getSession().actived;
        NpcMenu.of(this, getGreetingText(player))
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
        int webHongNgoc = AccountFeatureService.gI().getWebHongNgoc(player);
        String text = "Tài khoản của con hiện có " + Util.formatNumber(webHongNgoc) + " hồng ngọc.\n"
                + (webHongNgoc > 0
                        ? "Con muốn rút như thế nào?"
                        : "Con chưa có hồng ngọc để rút.");
        NpcMenu.of(this, text)
                .addIf(webHongNgoc > 0, "Rút toàn bộ\n(" + Util.formatNumber(webHongNgoc) + ")",
                        p -> AccountFeatureService.gI().withdrawHongNgoc(p, webHongNgoc))
                .addIf(webHongNgoc > 0, "Nhập số lượng",
                        p -> Input.gI().createFormRutHongNgoc(p))
                .addClose("Từ chối")
                .send(player);
    }

    private void openActivateMemberMenu(Player player) {
        AccountRepository.AccountStatus status = AccountFeatureService.gI().getAccountStatus(player);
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
            boolean doneFreeTask = AccountFeatureService.hasCompletedFreeMembershipTask(player, freeTaskId);
            String taskName = AccountFeatureService.resolveTaskName(player, freeTaskId);
            sb.append("\n- Nhiệm vụ ").append(freeTaskId);
            if (taskName != null) {
                sb.append(" (").append(taskName).append(")");
            }
            sb.append(": ").append(doneFreeTask ? "Đã hoàn thành" : "Chưa hoàn thành");
        }
        NpcMenu.of(this, sb.toString())
                .addIf(cost > 0, "Mở có phí\n(" + Util.formatNumber(cost) + " VNĐ)",
                        p -> AccountFeatureService.gI().activatePaidMembership(p))
                .addIf(freeTaskId > 0, "Mở miễn phí\n(Xong NV " + freeTaskId + ")",
                        p -> AccountFeatureService.gI().activateFreeMembership(p))
                .addClose("Từ chối")
                .send(player);
    }
}
