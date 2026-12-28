package nro.domain.player;

import nro.consts.ConstOption;
import nro.domain.item.Item;

/**
 *
 * @author By Mr Blue
 * 
 */

public class SetClothes {

    private Player player;

    public SetClothes(Player player) {
        this.player = player;
    }

    public byte songoku;
    public byte thienXinHang;
    public byte kirin;
    public byte kaioken;
    public byte thanVuTruKaio;

    public byte ocTieu;
    public byte pikkoroDaimao;
    public byte picolo;
    public byte lienHoan;
    public byte nail;

    public byte kakarot;
    public byte cadic;
    public byte nappa;
    public byte gohan;
    public byte goten;
    public byte giamSatThuong;
    public byte cadicM;

    public byte tinhAn;
    public byte nguyetAn;
    public byte nhatAn;

    public int songokuBonus;
    public int kaiokenBonus;
    public int kirinBonus;
    public int picoloBonus;
    public int ocTieuBonus;
    public int pikkoroDaimaoBonus;
    public int kakarotBonus;
    public int cadicBonus;
    public int nappaBonus;
    public int gohanBonus;
    public int gotenBonus;

    public byte worldcup;
    public byte setDHD;

    public boolean godClothes;
    public int ctHaiTac = -1;

    public void setup() {
        setDefault();
        if (this.player == null || this.player.inventory == null || this.player.inventory.itemsBody == null) {
            return;
        }
        setupSKT();

        this.godClothes = true;
        int equipSlots = Math.min(5, this.player.inventory.itemsBody.size());
        if (equipSlots < 5) {
            this.godClothes = false;
        }
        for (int i = 0; i < equipSlots; i++) {
            Item item = this.player.inventory.itemsBody.get(i);
            if (item != null && item.isNotNullItem()) {
                if (item.template.id > 567 || item.template.id < 555) {
                    this.godClothes = false;
                    break;
                }
            } else {
                this.godClothes = false;
            }
        }
        if (this.player.inventory.itemsBody.size() > 5) {
            Item ct = this.player.inventory.itemsBody.get(5);
            if (ct != null && ct.isNotNullItem()) {
                switch (ct.template.id) {
                    case 618, 619, 620, 621, 622, 623, 624, 626, 627 ->
                        this.ctHaiTac = ct.template.id;
                }
            }
        }
    }

    private void setupSKT() {
        int equipSlots = Math.min(5, this.player.inventory.itemsBody.size());
        for (int i = 0; i < equipSlots; i++) {
            Item item = this.player.inventory.itemsBody.get(i);
            if (item == null || !item.isNotNullItem() || item.itemOptions == null) {
                continue;
            }

            boolean countedSet = false;
            boolean countedTinhAn = false;
            boolean countedNguyetAn = false;
            boolean countedNhatAn = false;

            for (Item.ItemOption io : item.itemOptions) {
                if (io == null || io.optionTemplate == null) {
                    continue;
                }
                int id = io.optionTemplate.id;
                switch (id) {
                    case ConstOption.SET_SONGOKU, ConstOption.SET_SONGOKU_BONUS -> {
                        if (!countedSet) {
                            songoku++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_SONGOKU_BONUS && io.param > songokuBonus) {
                            songokuBonus = io.param;
                        }
                    }
                    case ConstOption.SET_KAIOKEN, ConstOption.SET_KAIOKEN_BONUS -> {
                        if (!countedSet) {
                            kaioken++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_KAIOKEN_BONUS && io.param > kaiokenBonus) {
                            kaiokenBonus = io.param;
                        }
                    }
                    case ConstOption.SET_KIRIN, ConstOption.SET_KIRIN_BONUS -> {
                        if (!countedSet) {
                            kirin++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_KIRIN_BONUS && io.param > kirinBonus) {
                            kirinBonus = io.param;
                        }
                    }
                    case ConstOption.SET_PICOLO, ConstOption.SET_PICOLO_BONUS -> {
                        if (!countedSet) {
                            picolo++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_PICOLO_BONUS && io.param > picoloBonus) {
                            picoloBonus = io.param;
                        }
                    }
                    case ConstOption.SET_OC_TIEU, ConstOption.SET_OC_TIEU_BONUS -> {
                        if (!countedSet) {
                            ocTieu++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_OC_TIEU_BONUS && io.param > ocTieuBonus) {
                            ocTieuBonus = io.param;
                        }
                    }
                    case ConstOption.SET_PIKKORO_DAIMAO, ConstOption.SET_PIKKORO_DAIMAO_BONUS -> {
                        if (!countedSet) {
                            pikkoroDaimao++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_PIKKORO_DAIMAO_BONUS && io.param > pikkoroDaimaoBonus) {
                            pikkoroDaimaoBonus = io.param;
                        }
                    }
                    case ConstOption.SET_KAKAROT, ConstOption.SET_KAKAROT_BONUS -> {
                        if (!countedSet) {
                            kakarot++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_KAKAROT_BONUS && io.param > kakarotBonus) {
                            kakarotBonus = io.param;
                        }
                    }
                    case ConstOption.SET_CADIC, ConstOption.SET_CADIC_BONUS -> {
                        if (!countedSet) {
                            cadic++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_CADIC_BONUS && io.param > cadicBonus) {
                            cadicBonus = io.param;
                        }
                    }
                    case ConstOption.SET_NAPPA, ConstOption.SET_NAPPA_BONUS -> {
                        if (!countedSet) {
                            nappa++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_NAPPA_BONUS && io.param > nappaBonus) {
                            nappaBonus = io.param;
                        }
                    }
                    case ConstOption.SET_GOHAN, ConstOption.SET_GOHAN_BONUS -> {
                        if (!countedSet) {
                            gohan++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_GOHAN_BONUS && io.param > gohanBonus) {
                            gohanBonus = io.param;
                        }
                    }
                    case ConstOption.SET_GOTEN, ConstOption.SET_GOTEN_BONUS -> {
                        if (!countedSet) {
                            goten++;
                            countedSet = true;
                        }
                        if (id == ConstOption.SET_GOTEN_BONUS && io.param > gotenBonus) {
                            gotenBonus = io.param;
                        }
                    }
                    case ConstOption.SEAL_TINH_AN -> {
                        if (!countedTinhAn) {
                            tinhAn++;
                            countedTinhAn = true;
                        }
                    }
                    case ConstOption.SEAL_NGUYET_AN -> {
                        if (!countedNguyetAn) {
                            nguyetAn++;
                            countedNguyetAn = true;
                        }
                    }
                    case ConstOption.SEAL_NHAT_AN -> {
                        if (!countedNhatAn) {
                            nhatAn++;
                            countedNhatAn = true;
                        }
                    }
                    case ConstOption.REQUIRE_POWER_BILLION -> {
                        if (io.param == 80) {
                            setDHD++;
                        }
                    }
                    default -> {
                    }
                }
            }
        }
    }

    private void setDefault() {
        this.songoku = 0;
        this.thienXinHang = 0;
        this.kirin = 0;
        this.kaioken = 0;
        this.ocTieu = 0;
        this.pikkoroDaimao = 0;
        this.picolo = 0;
        this.lienHoan = 0;
        this.kakarot = 0;
        this.cadic = 0;
        this.nappa = 0;
        this.gohan = 0;
        this.goten = 0;
        this.giamSatThuong = 0;
        this.thanVuTruKaio = 0;
        this.nail = 0;
        this.cadicM = 0;
        this.tinhAn = 0;
        this.nguyetAn = 0;
        this.nhatAn = 0;
        this.songokuBonus = 0;
        this.kaiokenBonus = 0;
        this.kirinBonus = 0;
        this.picoloBonus = 0;
        this.ocTieuBonus = 0;
        this.pikkoroDaimaoBonus = 0;
        this.kakarotBonus = 0;
        this.cadicBonus = 0;
        this.nappaBonus = 0;
        this.gohanBonus = 0;
        this.gotenBonus = 0;
        this.setDHD = 0;
        this.worldcup = 0;
        this.godClothes = false;
        this.ctHaiTac = -1;
    }

    public boolean checkSetGod() {
        if (this.player == null || this.player.isBot || this.player.inventory == null || this.player.inventory.itemsBody == null
                || this.player.inventory.itemsBody.size() < 5) {
            return false;
        }
        for (int i = 0; i < 5; i++) {
            Item item = this.player.inventory.itemsBody.get(i);
            if (item != null && item.isNotNullItem()) {
                if (item.template.id < 555 || item.template.id > 567) {
                    return false;
                }
            } else {
                return false;
            }
        }
        return true;
    }

    public boolean checkSetDes() {
        if (this.player == null || this.player.inventory == null || this.player.inventory.itemsBody == null
                || this.player.inventory.itemsBody.size() < 5) {
            return false;
        }
        for (int i = 0; i < 5; i++) {
            Item item = this.player.inventory.itemsBody.get(i);
            if (item != null && item.isNotNullItem()) {
                if (item.template.id < 650 || item.template.id > 662) {
                    return false;
                }
            } else {
                return false;
            }
        }
        return true;
    }

    public void dispose() {
        this.player = null;
    }
}
