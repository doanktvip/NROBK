package nro.domain.world.npc.scripts;

import nro.consts.ConstDailyGift;
import nro.consts.ConstNpc;
import nro.domain.charm.CharmService;
import nro.domain.combine.CheTaoCuonSachCu;
import nro.domain.combine.CombineService;
import nro.domain.combine.DoiSachTuyetKy;
import nro.domain.combine.NangCapVatPham;
import nro.domain.common.Service;
import nro.domain.event.giftcode.DailyGiftService;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Player;
import nro.domain.pvp.tournament.DeathOrAliveArena;
import nro.domain.pvp.tournament.DeathOrAliveArenaManager;
import nro.domain.pvp.tournament.DeathOrAliveArenaService;
import nro.domain.world.map.ChangeMapService;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcMenu;
import nro.utils.Util;

/**
 * NPC Bà Hạt Mít — refactored to fluent {@link NpcMenu}.
 */
public class BaHatMit extends Npc {

    public BaHatMit(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        switch (this.mapId) {
            case 5 -> openMap5Menu(player);
            case 112 -> openVoDaiSinhTuMenu(player);
            case 174, 181 -> openReturnMenu(player);
            default -> openDefaultMenu(player);
        }
    }

    private void openMap5Menu(Player player) {
        NpcMenu.of(this, "Ngươi tìm ta có việc gì?")
                .add("Chức năng\npha lê", this::openCrystalMenu)
                .add("Chuyển hóa\nTrang bị", this::openTransferEquipmentMenu)
                .add("Võ đài\nSinh tử", p -> ChangeMapService.gI()
                        .changeMapNonSpaceship(p, 112, 200 + Util.nextInt(-100, 100), 408))
                .add("Phân rã\nTrang bị\nKích hoạt", p -> CombineService.gI()
                        .openTabCombine(p, CombineService.PHAN_RA_TRANG_BI_KH))
                .add("Tái tạo\nCapsule\nKích hoạt", p -> CombineService.gI()
                        .openTabCombine(p, CombineService.TAI_TAO_CAPSULE_KH))
                .send(player);
    }

    private void openCrystalMenu(Player player) {
        NpcMenu.of(this, "Ta có thể giúp gì cho ngươi ?")
                .add("Ép sao\ntrang bị", p -> CombineService.gI().openTabCombine(p, CombineService.EP_SAO_TRANG_BI))
                .add("Pha lê\nhóa\ntrang bị", p -> CombineService.gI().openTabCombine(p, CombineService.PHA_LE_HOA_TRANG_BI))
                .add("Nâng cấp\nSao pha lê", p -> CombineService.gI().openTabCombine(p, CombineService.NANG_CAP_SAO_PHA_LE))
                .add("Đánh bóng\nSao pha lê", p -> CombineService.gI().openTabCombine(p, CombineService.DANH_BONG_SAO_PHA_LE))
                .add("Cường hóa\nlỗ sao\npha lê", p -> CombineService.gI().openTabCombine(p, CombineService.CUONG_HOA_LO_SAO_PHA_LE))
                .add("Tạo đá\nHematite", p -> CombineService.gI().openTabCombine(p, CombineService.TAO_DA_HEMATITE))
                .add("Tẩy sao\ntrang bị", p -> CombineService.gI().openTabCombine(p, CombineService.TAY_SAO_TRANG_BI))
                .send(player);
    }

    private void openTransferEquipmentMenu(Player player) {
        NpcMenu.of(this, "Ta có thể giúp gì cho ngươi ?")
                .add("Chuyển hóa\nVàng", p -> CombineService.gI().openTabCombine(p, CombineService.CHUYEN_HOA_TRANG_BI_VANG))
                .add("Chuyển hóa\nNgọc", p -> CombineService.gI().openTabCombine(p, CombineService.CHUYEN_HOA_TRANG_BI_NGOC))
                .send(player);
    }

    private void openVoDaiSinhTuMenu(Player player) {
        if (Util.isAfterMidnight(player.deathArena.lastTimePKVoDaiSinhTu)) {
            player.deathArena.haveRewardVDST = false;
            player.deathArena.thoiVangVoDaiSinhTu = 0;
        }
        if (player.deathArena.haveRewardVDST) {
            NpcMenu.of(this, "Đây là phần thưởng cho con.")
                    .add("1 vệ tinh\nngẫu nhiên", this::claimVoDaiReward)
                    .send(player);
            return;
        }

        DeathOrAliveArena vdst = DeathOrAliveArenaManager.gI().getVDST(player.zone);
        String feeLabel = "Đồng ý\n" + player.deathArena.thoiVangVoDaiSinhTu + " thỏi vàng";

        if (vdst != null) {
            if (vdst.getPlayer().equals(player)) {
                NpcMenu.of(this, "Ngươi muốn hủy đăng ký thi đấu võ đài?")
                        .addClose("Top 100")
                        .add(feeLabel, () -> this.npcChat("Không thể thực hiện"))
                        .addClose("Từ chối")
                        .add("Về\nđảo rùa", p -> ChangeMapService.gI().changeMapBySpaceShip(p, 5, -1, 1156))
                        .send(player);
                return;
            }
            NpcMenu.of(this, "Ngươi muốn đăng ký thi đấu võ đài?\nnhiều phần thưởng giá trị đang đợi ngươi đó")
                    .addClose("Top 100")
                    .add("Bình chọn", this::openVoteArenaMenu)
                    .add(feeLabel, p -> DeathOrAliveArenaService.gI().startChallenge(p))
                    .addClose("Từ chối")
                    .add("Về\nđảo rùa", p -> ChangeMapService.gI().changeMapBySpaceShip(p, 5, -1, 1156))
                    .send(player);
            return;
        }

        NpcMenu.of(this, "Ngươi muốn đăng ký thi đấu võ đài?\nnhiều phần thưởng giá trị đang đợi ngươi đó")
                .addClose("Top 100")
                .add(feeLabel, p -> DeathOrAliveArenaService.gI().startChallenge(p))
                .addClose("Từ chối")
                .add("Về\nđảo rùa", p -> ChangeMapService.gI().changeMapBySpaceShip(p, 5, -1, 1156))
                .send(player);
    }

    private void claimVoDaiReward(Player player) {
        if (!player.deathArena.haveRewardVDST) {
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(player) > 0) {
            Item item = ItemService.gI().createNewItem((short) (Util.nextInt(342, 345)));
            item.itemOptions.add(new Item.ItemOption(93, 30));
            InventoryService.gI().addItemBag(player, item);
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn nhận được " + item.template.name);
            player.deathArena.haveRewardVDST = false;
        } else {
            Service.gI().sendThongBao(player, "Hành trang không còn chỗ trống, không thể nhặt thêm");
        }
    }

    private void openVoteArenaMenu(Player player) {
        DeathOrAliveArena vdst = DeathOrAliveArenaManager.gI().getVDST(player.zone);
        if (vdst == null) {
            return;
        }
        NpcMenu.of(this, "Phí bình chọn là 1 triệu vàng\nkhi trận đấu kết thúc\n90% tổng tiền bình chọn sẽ chia đều cho phe bình chọn chính xác")
                .add("Bình chọn cho " + vdst.getPlayer().name + " (" + vdst.getCuocPlayer() + ")",
                        p -> voteArena(p, true))
                .add("Bình chọn cho hạt mít (" + vdst.getCuocBaHatMit() + ")",
                        p -> voteArena(p, false))
                .send(player);
    }

    private void voteArena(Player player, boolean forPlayer) {
        DeathOrAliveArena vdst = DeathOrAliveArenaManager.gI().getVDST(player.zone);
        if (vdst == null) {
            return;
        }
        if (player.inventory.gold < 1_000_000) {
            Service.gI().sendThongBao(player, "Bạn không đủ vàng, còn thiếu "
                    + Util.numberToMoney(1_000_000 - player.inventory.gold) + " vàng nữa");
            return;
        }
        if (forPlayer) {
            vdst.setCuocPlayer(vdst.getCuocPlayer() + 1);
            player.binhChonPlayer++;
        } else {
            vdst.setCuocBaHatMit(vdst.getCuocBaHatMit() + 1);
            player.binhChonHatMit++;
        }
        vdst.addBinhChon(player);
        player.zoneBinhChon = player.zone;
        player.inventory.gold -= 1_000_000;
        Service.gI().sendMoney(player);
    }

    private void openReturnMenu(Player player) {
        NpcMenu.of(this, "Ngươi tìm ta có việc gì?")
                .add("Quay về", p -> ChangeMapService.gI().changeMapBySpaceShip(p, 5, -1, 1156))
                .addClose("Từ chối")
                .send(player);
    }

    private void openDefaultMenu(Player player) {
        boolean canClaimDailyCharm = DailyGiftService.checkDailyGift(player, ConstDailyGift.NHAN_BUA_MIEN_PHI);
        boolean hasBt1or2 = InventoryService.gI().findItem(player, 454)
                || InventoryService.gI().findItem(player, 921);
        boolean hasBt2 = InventoryService.gI().findItemBongTaiCap2(player)
                || InventoryService.gI().findItem(player, 921);
        boolean hasBt3 = InventoryService.gI().findItem(player, 1819);

        NpcMenu.of(this, "Ngươi tìm ta có việc gì?")
                .addIf(canClaimDailyCharm, "Thưởng\nBùa 1h\nngẫu nhiên", this::giveDailyRandomCharm)
                .add("Sách\nTuyệt Kỹ", this::openSkillBookMenu)
                .add("Cửa hàng\nBùa", this::openCuaHangBuaMenu)
                .add("Nâng cấp\nVật phẩm", p -> CombineService.gI().openTabCombine(p, CombineService.NANG_CAP_VAT_PHAM))
                .addIf(hasBt1or2,
                        hasBt2 ? "Mở chỉ số\nBông tai\nPorata cấp\n2" : "Nâng cấp\nBông tai\nPorata",
                        p -> {
                            int combineType = InventoryService.gI().findItemBongTaiCap2(p)
                                    ? CombineService.NANG_CHI_SO_BONG_TAI
                                    : CombineService.NANG_CAP_BONG_TAI;
                            CombineService.gI().openTabCombine(p, combineType);
                        })
                .add("Làm phép\nNhập đá", p -> CombineService.gI().openTabCombine(p, CombineService.LAM_PHEP_NHAP_DA))
                .add("Nhập\nNgọc Rồng", p -> CombineService.gI().openTabCombine(p, CombineService.NHAP_NGOC_RONG))
                .addIf(hasBt2 || hasBt3,
                        hasBt3 ? "Mở chỉ số\nBông tai\nPorata cấp\n3" : "Nâng cấp\nBông tai\nPorata cấp\n3",
                        this::openPorata3Combine)
                .send(player);
    }

    private void giveDailyRandomCharm(Player player) {
        if (DailyGiftService.checkDailyGift(player, ConstDailyGift.NHAN_BUA_MIEN_PHI)) {
            int idItem = Util.nextInt(213, 219);
            CharmService.gI().activateCharm(player, idItem, 60);
            Item bua = ItemService.gI().createNewItem((short) idItem);
            Service.gI().sendThongBao(player, "Bạn vừa nhận thưởng " + bua.template.name);
            DailyGiftService.updateDailyGift(player, ConstDailyGift.NHAN_BUA_MIEN_PHI);
        } else {
            Service.gI().sendThongBao(player, "Hôm nay bạn đã nhận bùa miễn phí rồi!!!");
        }
    }

    private void openPorata3Combine(Player player) {
        boolean hasBt3 = InventoryService.gI().findItem(player, 1819);
        boolean hasBt2 = InventoryService.gI().findItemBongTaiCap2(player)
                || InventoryService.gI().findItem(player, 921);
        if (hasBt3) {
            CombineService.gI().openTabCombine(player, CombineService.NANG_CHI_SO_BONG_TAI3);
        } else if (hasBt2) {
            CombineService.gI().openTabCombine(player, CombineService.NANG_CAP_BONG_TAI3);
        } else {
            Service.gI().sendThongBao(player, "Cần có Bông tai Porata cấp 2 hoặc 3.");
        }
    }

    private void openSkillBookMenu(Player player) {
        NpcMenu.of(this, "Ta có thể giúp gì cho ngươi ?")
                .add("Đóng thành\nSách cũ", CheTaoCuonSachCu::showCombine)
                .add("Đổi Sách\nTuyệt kỹ", DoiSachTuyetKy::showCombine)
                .add("Giám định\nSách", p -> CombineService.gI().openTabCombine(p, CombineService.GIAM_DINH_SACH))
                .add("Tẩy\nSách", p -> CombineService.gI().openTabCombine(p, CombineService.TAY_SACH))
                .add("Nâng cấp\nSách\nTuyệt kỹ", p -> CombineService.gI().openTabCombine(p, CombineService.NANG_CAP_SACH_TUYET_KY))
                .add("Hồi phục\nSách", p -> CombineService.gI().openTabCombine(p, CombineService.HOI_PHUC_SACH))
                .add("Phân rã\nSách", p -> CombineService.gI().openTabCombine(p, CombineService.PHAN_RA_SACH))
                .send(player);
    }

    private void openCuaHangBuaMenu(Player player) {
        NpcMenu.of(this, "Bùa của ta rất lợi hại, nhìn ngươi yếu đuối thế này, chắc muốn mua bùa để mạnh mẽ à, mua không ta bán cho, xài rồi lại thích cho mà xem.")
                .addShop("Bùa\n1 giờ", "BUA_1H", true)
                .addShop("Bùa\n8 giờ", "BUA_8H", true)
                .addShop("Bùa\n1 tháng", "BUA_1M", true)
                .addClose("Đóng")
                .send(player);
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player)) {
            return;
        }
        // Chỉ giữ 3 callback legacy được mở từ bên ngoài bởi CombineService / CheTaoCuonSachCu / DoiSachTuyetKy
        int indexMenu = player.idMark.getIndexMenu();
        if (this.mapId == 5 && indexMenu == ConstNpc.MENU_START_COMBINE) {
            switch (player.combineNew.typeCombine) {
                case CombineService.EP_SAO_TRANG_BI, CombineService.PHA_LE_HOA_TRANG_BI,
                        CombineService.TAY_SAO_TRANG_BI, CombineService.CHUYEN_HOA_TRANG_BI_VANG,
                        CombineService.CHUYEN_HOA_TRANG_BI_NGOC, CombineService.PHAN_RA_TRANG_BI_KH,
                        CombineService.TAI_TAO_CAPSULE_KH, CombineService.NANG_CAP_SAO_PHA_LE,
                        CombineService.DANH_BONG_SAO_PHA_LE, CombineService.CUONG_HOA_LO_SAO_PHA_LE,
                        CombineService.TAO_DA_HEMATITE -> {
                    switch (select) {
                        case 0 -> CombineService.gI().startCombine(player);
                        case 1 -> CombineService.gI().startCombineVip(player, 10);
                        case 2 -> CombineService.gI().startCombineVip(player, 100);
                        default -> {
                        }
                    }
                }
                default -> {
                }
            }
            return;
        }

        if (indexMenu == ConstNpc.DONG_THANH_SACH_CU) {
            CheTaoCuonSachCu.cheTaoCuonSachCu(player);
        } else if (indexMenu == ConstNpc.DOI_SACH_TUYET_KY) {
            if (select == 0) {
                DoiSachTuyetKy.doiSachTuyetKy(player, false);
            } else if (select == 1 && InventoryService.gI().findItemBag(player, 1794) != null) {
                DoiSachTuyetKy.doiSachTuyetKy(player, true);
            }
        } else if (indexMenu == ConstNpc.MENU_START_COMBINE) {
            switch (player.combineNew.typeCombine) {
                case CombineService.NANG_CAP_BONG_TAI3, CombineService.NANG_CHI_SO_BONG_TAI3,
                        CombineService.NANG_CAP_BONG_TAI, CombineService.NANG_CHI_SO_BONG_TAI,
                        CombineService.LAM_PHEP_NHAP_DA, CombineService.NHAP_NGOC_RONG,
                        CombineService.GIAM_DINH_SACH, CombineService.TAY_SACH,
                        CombineService.NANG_CAP_SACH_TUYET_KY, CombineService.HOI_PHUC_SACH,
                        CombineService.PHAN_RA_SACH -> {
                    if (select == 0) {
                        CombineService.gI().startCombine(player);
                    }
                }
                case CombineService.NANG_CAP_VAT_PHAM -> {
                    if (select == 0) {
                        CombineService.gI().startCombine(player);
                    } else if (select == 1) {
                        NangCapVatPham.nangCapVatPham(player);
                    }
                }
                default -> {
                }
            }
        }
    }
}
