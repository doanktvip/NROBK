package nro.domain.world.npc.scripts;

import nro.consts.ConstItem;
import nro.domain.common.Service;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.player.Player;
import nro.domain.world.npc.LinhThuEgg;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcMenu;
import nro.utils.Util;

public class TrungLinhThu extends Npc {

    public TrungLinhThu(int mapId, int status, int cx, int cy, int tempId, int avatar) {
        super(mapId, status, cx, cy, tempId, avatar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (this.mapId != LinhThuEgg.MAP_ID || player.linhThuEgg == null) {
            Service.gI().sendThongBao(player, "Bạn chưa có Trứng Linh Thú!");
            return;
        }
        player.linhThuEgg.sendLinhThuEgg();
        if (!player.linhThuEgg.isReadyToOpen()) {
            int fastCost = player.linhThuEgg.getRemainingFastHatchRubyCost();
            NpcMenu.of(this, "Trứng Linh Thú đang được ấp...")
                    .add("Dùng Ngọc Hồn\n(-1 giờ)", this::useNgocHon)
                    .add("Ấp nhanh\n" + Util.numberToMoney(fastCost) + " hồng ngọc", this::fastHatchEgg)
                    .add("Hủy bỏ\ntrứng", this::openConfirmDestroyMenu)
                    .addClose("Đóng")
                    .send(player);
        } else {
            NpcMenu.of(this, "Trứng Linh Thú đã sẵn sàng nở!")
                    .add("Nở trứng", p -> {
                        if (p.linhThuEgg != null) {
                            p.linhThuEgg.openEgg();
                        }
                    })
                    .add("Hủy bỏ\ntrứng", this::openConfirmDestroyMenu)
                    .addClose("Đóng")
                    .send(player);
        }
    }

    private void useNgocHon(Player player) {
        if (player == null || player.linhThuEgg == null) {
            return;
        }
        if (player.linhThuEgg.isReadyToOpen()) {
            player.linhThuEgg.sendLinhThuEgg();
            Service.gI().sendThongBao(player, "Trứng Linh Thú đã sẵn sàng nở!");
            return;
        }
        Item ngocHon = InventoryService.gI().findItemBag(player, ConstItem.NGOC_HON_LINH_THU);
        if (ngocHon == null || ngocHon.quantity < 1) {
            Service.gI().sendThongBao(player, "Bạn không có Ngọc Hồn Linh Thú trong hành trang.");
            return;
        }
        InventoryService.gI().subQuantityItemsBag(player, ngocHon, 1);
        InventoryService.gI().sendItemBags(player);
        player.linhThuEgg.subTimeDone(LinhThuEgg.NGOC_HON_REDUCE_MS);
        Service.gI().sendThongBao(player, "Đã dùng 1 Ngọc Hồn Linh Thú, giảm 1 giờ ấp trứng!");
    }

    private void fastHatchEgg(Player player) {
        if (player == null || player.linhThuEgg == null) {
            return;
        }
        int cost = player.linhThuEgg.getRemainingFastHatchRubyCost();
        if (cost <= 0 || player.linhThuEgg.isReadyToOpen()) {
            player.linhThuEgg.sendLinhThuEgg();
            Service.gI().sendThongBao(player, "Trứng Linh Thú đã sẵn sàng nở!");
            return;
        }
        if (player.inventory.ruby >= cost) {
            player.inventory.ruby -= cost;
            player.linhThuEgg.finishNow();
            Service.gI().sendMoney(player);
            Service.gI().sendThongBao(player,
                    "Ấp nhanh thành công! Bạn đã mất " + Util.numberToMoney(cost) + " hồng ngọc.");
        } else {
            Service.gI().sendThongBao(player,
                    "Bạn không đủ hồng ngọc để thực hiện, còn thiếu "
                    + Util.numberToMoney(cost - player.inventory.ruby)
                    + " hồng ngọc");
        }
    }

    private void openConfirmDestroyMenu(Player player) {
        NpcMenu.of(this, "Bạn có chắc chắn muốn hủy bỏ Trứng Linh Thú?")
                .add("Đồng ý", p -> {
                    if (p.linhThuEgg != null) {
                        p.linhThuEgg.destroyEgg();
                    }
                })
                .addClose("Từ chối")
                .send(player);
    }

    @Override
    public void confirmMenu(Player player, int select) {
        // Handled by NpcMenu / ActiveMenu
    }
}
