package nro.domain.boss.manager;

import java.util.List;
import nro.db.repository.common.BossRepository;
import nro.domain.boss.Boss;
import nro.domain.boss.BossData;
import nro.domain.boss.BossID;
import nro.domain.boss.GenericDbBoss;
import nro.domain.boss.dungeon.mabu.BuiBui;
import nro.domain.boss.dungeon.mabu.BuiBui2;
import nro.domain.boss.dungeon.mabu.Cadic;
import nro.domain.boss.dungeon.mabu.Drabura;
import nro.domain.boss.dungeon.mabu.Drabura2;
import nro.domain.boss.dungeon.mabu.Drabura3;
import nro.domain.boss.dungeon.mabu.Goku;
import nro.domain.boss.dungeon.mabu.Mabu;
import nro.domain.boss.dungeon.mabu.Mabu2H;
import nro.domain.boss.dungeon.mabu.SuperBu;
import nro.domain.boss.dungeon.mabu.Yacon;
import nro.domain.boss.event.halloween.BiMa;
import nro.domain.boss.event.halloween.Doi;
import nro.domain.boss.event.trungthu.KhiDot;
import nro.domain.boss.event.lunarnewyear.LanCon;
import nro.domain.boss.event.halloween.MaTroi;
import nro.domain.boss.event.trungthu.NguyetThan;
import nro.domain.boss.event.trungthu.NhatThan;
import nro.domain.boss.event.christmas.OngGiaNoel;
import nro.domain.boss.event.hungvuong.SonTinh;
import nro.domain.boss.event.hungvuong.ThuyTinh;
import nro.domain.boss.mini.AnTrom;
import nro.domain.boss.mini.MatTroi;
import nro.domain.boss.mini.Odo;
import nro.domain.boss.mini.RongNhi;
import nro.domain.boss.mini.SoiHecQuyn;
import nro.domain.boss.mini.TaoPaiPai;
import nro.domain.boss.mini.Virut;
import nro.domain.boss.world.android.Android13;
import nro.domain.boss.world.android.Android14;
import nro.domain.boss.world.android.Android15;
import nro.domain.boss.world.android.Android19;
import nro.domain.boss.world.bojack.BIDO;
import nro.domain.boss.world.bojack.BOJACK;
import nro.domain.boss.world.bojack.BUJIN;
import nro.domain.boss.world.others.Baby;
import nro.domain.boss.world.others.BlackGoku;
import nro.domain.boss.world.broly.Broly;
import nro.domain.boss.world.yardart.CHIENBINH0;
import nro.domain.boss.world.yardart.CHIENBINH1;
import nro.domain.boss.world.yardart.CHIENBINH2;
import nro.domain.boss.world.yardart.CHIENBINH3;
import nro.domain.boss.world.yardart.CHIENBINH4;
import nro.domain.boss.world.yardart.CHIENBINH5;
import nro.domain.boss.world.frieza.Cooler;
import nro.domain.boss.world.others.Cumber;
import nro.domain.boss.world.yardart.DOITRUONG5;
import nro.domain.boss.world.android.DrKore;
import nro.domain.boss.world.frieza.Fide;
import nro.domain.boss.world.frieza.GoldenFrieza;
import nro.domain.boss.world.bojack.KOGU;
import nro.domain.boss.world.android.KingKong;
import nro.domain.boss.world.frieza.Kuku;
import nro.domain.boss.world.frieza.MapDauDinh;
import nro.domain.boss.world.android.Pic;
import nro.domain.boss.world.android.Poc;
import nro.domain.boss.world.frieza.Rambo;
import nro.domain.boss.world.tdst.SO1;
import nro.domain.boss.world.tdst_namek.SO1_NM;
import nro.domain.boss.world.tdst.SO2;
import nro.domain.boss.world.tdst_namek.SO2_NM;
import nro.domain.boss.world.tdst.SO3;
import nro.domain.boss.world.tdst_namek.SO3_NM;
import nro.domain.boss.world.tdst.SO4;
import nro.domain.boss.world.tdst_namek.SO4_NM;
import nro.domain.boss.world.bojack.SUPER_BOJACK;
import nro.domain.boss.world.cell.SieuBoHung;
import nro.domain.boss.world.yardart.TANBINH0;
import nro.domain.boss.world.yardart.TANBINH1;
import nro.domain.boss.world.yardart.TANBINH2;
import nro.domain.boss.world.yardart.TANBINH3;
import nro.domain.boss.world.yardart.TANBINH4;
import nro.domain.boss.world.yardart.TANBINH5;
import nro.domain.boss.world.yardart.TAPSU0;
import nro.domain.boss.world.yardart.TAPSU1;
import nro.domain.boss.world.yardart.TAPSU2;
import nro.domain.boss.world.yardart.TAPSU3;
import nro.domain.boss.world.yardart.TAPSU4;
import nro.domain.boss.world.tdst.TDT;
import nro.domain.boss.world.tdst_namek.TDT_NM;
import nro.domain.boss.world.cell.XENCON1;
import nro.domain.boss.world.cell.XENCON2;
import nro.domain.boss.world.cell.XENCON3;
import nro.domain.boss.world.cell.XENCON4;
import nro.domain.boss.world.cell.XENCON5;
import nro.domain.boss.world.cell.XENCON6;
import nro.domain.boss.world.cell.XENCON7;
import nro.domain.boss.world.cell.XenBoHung;
import nro.domain.boss.world.bojack.ZANGYA;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BossFactory {

    private static final Logger LOG = LoggerFactory.getLogger(BossFactory.class);
    private static volatile BossFactory instance;

    private BossFactory() {
    }

    public static BossFactory gI() {
        BossFactory current = instance;
        if (current == null) {
            synchronized (BossFactory.class) {
                current = instance;
                if (current == null) {
                    current = new BossFactory();
                    instance = current;
                }
            }
        }
        return current;
    }

    public void createBoss(int bossID, int total) {
        for (int i = 0; i < total; i++) {
            createBoss(bossID);
        }
    }

    public Boss createBoss(int bossID) {
        try {
            return switch (bossID) {
                case BossID.BROLY -> new Broly();
                case BossID.TAP_SU_0 -> new TAPSU0();
                case BossID.TAP_SU_1 -> new TAPSU1();
                case BossID.TAP_SU_2 -> new TAPSU2();
                case BossID.TAP_SU_3 -> new TAPSU3();
                case BossID.TAP_SU_4 -> new TAPSU4();
                case BossID.TAN_BINH_5 -> new TANBINH5();
                case BossID.TAN_BINH_0 -> new TANBINH0();
                case BossID.TAN_BINH_1 -> new TANBINH1();
                case BossID.TAN_BINH_2 -> new TANBINH2();
                case BossID.TAN_BINH_3 -> new TANBINH3();
                case BossID.TAN_BINH_4 -> new TANBINH4();
                case BossID.CHIEN_BINH_5 -> new CHIENBINH5();
                case BossID.CHIEN_BINH_0 -> new CHIENBINH0();
                case BossID.CHIEN_BINH_1 -> new CHIENBINH1();
                case BossID.CHIEN_BINH_2 -> new CHIENBINH2();
                case BossID.CHIEN_BINH_3 -> new CHIENBINH3();
                case BossID.CHIEN_BINH_4 -> new CHIENBINH4();
                case BossID.DOI_TRUONG_5 -> new DOITRUONG5();
                case BossID.SO_4 -> new SO4();
                case BossID.SO_3 -> new SO3();
                case BossID.SO_2 -> new SO2();
                case BossID.SO_1 -> new SO1();
                case BossID.TIEU_DOI_TRUONG -> new TDT();
                case BossID.SO_4_NM -> new SO4_NM();
                case BossID.SO_3_NM -> new SO3_NM();
                case BossID.SO_2_NM -> new SO2_NM();
                case BossID.SO_1_NM -> new SO1_NM();
                case BossID.TIEU_DOI_TRUONG_NM -> new TDT_NM();
                case BossID.BUJIN -> new BUJIN();
                case BossID.KOGU -> new KOGU();
                case BossID.ZANGYA -> new ZANGYA();
                case BossID.BIDO -> new BIDO();
                case BossID.BOJACK -> new BOJACK();
                case BossID.SUPER_BOJACK -> new SUPER_BOJACK();
                case BossID.KUKU -> new Kuku();
                case BossID.MAP_DAU_DINH -> new MapDauDinh();
                case BossID.RAMBO -> new Rambo();
                case BossID.TAU_PAY_PAY_DONG_NAM_KARIN -> new TaoPaiPai();
                case BossID.DRABURA -> new Drabura();
                case BossID.BUI_BUI -> new BuiBui();
                case BossID.BUI_BUI_2 -> new BuiBui2();
                case BossID.YA_CON -> new Yacon();
                case BossID.DRABURA_2 -> new Drabura2();
                case BossID.GOKU -> new Goku();
                case BossID.CADIC -> new Cadic();
                case BossID.MABU_12H -> new Mabu();
                case BossID.DRABURA_3 -> new Drabura3();
                case BossID.MABU -> new Mabu2H();
                case BossID.SUPERBU -> new SuperBu();
                case BossID.FIDE -> new Fide();
                case BossID.DR_KORE -> new DrKore();
                case BossID.ANDROID_19 -> new Android19();
                case BossID.ANDROID_13 -> new Android13();
                case BossID.ANDROID_14 -> new Android14();
                case BossID.ANDROID_15 -> new Android15();
                case BossID.PIC -> new Pic();
                case BossID.POC -> new Poc();
                case BossID.KING_KONG -> new KingKong();
                case BossID.XEN_BO_HUNG -> new XenBoHung();
                case BossID.SIEU_BO_HUNG -> new SieuBoHung();
                case BossID.XEN_CON_1 -> new XENCON1();
                case BossID.XEN_CON_2 -> new XENCON2();
                case BossID.XEN_CON_3 -> new XENCON3();
                case BossID.XEN_CON_4 -> new XENCON4();
                case BossID.XEN_CON_5 -> new XENCON5();
                case BossID.XEN_CON_6 -> new XENCON6();
                case BossID.XEN_CON_7 -> new XENCON7();
                case BossID.COOLER -> new Cooler();
                case BossID.KHIDOT -> new KhiDot();
                case BossID.NGUYETTHAN -> new NguyetThan();
                case BossID.NHATTHAN -> new NhatThan();
                case BossID.GOLDEN_FRIEZA -> new GoldenFrieza();
                case BossID.BIMA -> new BiMa();
                case BossID.MATROI -> new MaTroi();
                case BossID.DOI -> new Doi();
                case BossID.ONG_GIA_NOEL -> new OngGiaNoel();
                case BossID.SON_TINH -> new SonTinh();
                case BossID.THUY_TINH -> new ThuyTinh();
                case BossID.LAN_CON -> new LanCon();
                case BossID.SOI_HEC_QUYN1 -> new SoiHecQuyn();
                case BossID.O_DO1 -> new Odo();
                case BossID.Virut -> new Virut();
                case BossID.MAT_TROI -> new MatTroi();
                case BossID.BLACK_GOKU -> new BlackGoku();
                case BossID.CUMBER -> new Cumber();
                case BossID.AN_TROM -> new AnTrom();
                case BossID.RONG_NHI -> new RongNhi();
                case BossID.BABY -> new Baby();
                default -> {
                    List<BossData> dbData = BossRepository.getBossData(bossID);
                    yield !dbData.isEmpty() ? new GenericDbBoss(bossID, dbData.toArray(BossData[]::new)) : null;
                }
            };
        } catch (Exception e) {
            LOG.error("Error creating boss id={}", bossID, e);
            return null;
        }
    }
}
