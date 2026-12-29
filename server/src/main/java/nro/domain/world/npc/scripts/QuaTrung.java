package nro.domain.world.npc.scripts;

import nro.consts.ConstPlayer;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.domain.world.npc.MabuEgg;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcMenu;
import nro.utils.Util;

public class QuaTrung extends Npc {

    public static final int COST_AP_TRUNG_NHANH = MabuEgg.FAST_HATCH_FULL_RUBY_COST;

    public QuaTrung(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (this.mapId != (21 + player.gender) || player.mabuEgg == null) {
            Service.gI().sendThongBao(player, "Bạn chưa có trứng Ma Bư!");
            return;
        }
        player.mabuEgg.sendMabuEgg();
        if (!player.mabuEgg.isReadyToOpen()) {
            int fastCost = player.mabuEgg.getRemainingFastHatchRubyCost();
            NpcMenu.of(this, "Bư bư bư...")
                    .add("Hủy bỏ\ntrứng", this::openConfirmDestroyMenu)
                    .add("Ấp nhanh\n" + Util.numberToMoney(fastCost) + " hồng ngọc", this::fastHatchEgg)
                    .addClose("Đóng")
                    .send(player);
        } else {
            NpcMenu.of(this, "Bư bư bư...")
                    .add("Nở", this::openConfirmHatchMenu)
                    .add("Hủy bỏ\ntrứng", this::openConfirmDestroyMenu)
                    .addClose("Đóng")
                    .send(player);
        }
    }

    private void openConfirmDestroyMenu(Player player) {
        NpcMenu.of(this, "Bạn có chắc chắn muốn hủy bỏ trứng Mabư?")
                .add("Đồng ý", p -> {
                    if (p.mabuEgg != null) {
                        p.mabuEgg.destroyEgg();
                    }
                })
                .addClose("Từ chối")
                .send(player);
    }

    private void openConfirmHatchMenu(Player player) {
        NpcMenu.of(this, "Bạn có chắc chắn cho trứng nở?\nĐệ tử của bạn sẽ được thay thế bằng đệ Mabư")
                .add("Đệ mabư\nTrái Đất", p -> {
                    if (p.mabuEgg != null) {
                        p.mabuEgg.openEgg(ConstPlayer.TRAI_DAT);
                    }
                })
                .add("Đệ mabư\nNamếc", p -> {
                    if (p.mabuEgg != null) {
                        p.mabuEgg.openEgg(ConstPlayer.NAMEC);
                    }
                })
                .add("Đệ mabư\nXayda", p -> {
                    if (p.mabuEgg != null) {
                        p.mabuEgg.openEgg(ConstPlayer.XAYDA);
                    }
                })
                .addClose("Từ chối")
                .send(player);
    }

    private void fastHatchEgg(Player player) {
        if (player == null || player.mabuEgg == null) {
            return;
        }
        int cost = player.mabuEgg.getRemainingFastHatchRubyCost();
        if (cost <= 0 || player.mabuEgg.isReadyToOpen()) {
            player.mabuEgg.sendMabuEgg();
            Service.gI().sendThongBao(player, "Trứng đã sẵn sàng nở!");
            return;
        }
        if (player.inventory.ruby >= cost) {
            player.inventory.ruby -= cost;
            player.mabuEgg.finishNow();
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

    @Override
    public void confirmMenu(Player player, int select) {
        // Handled by NpcMenu / ActiveMenu
    }
}
