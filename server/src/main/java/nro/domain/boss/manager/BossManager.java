package nro.domain.boss.manager;

import nro.domain.boss.world.Android13;
import nro.domain.boss.world.Android14;
import nro.domain.boss.world.Android15;
import nro.domain.boss.world.Android19;
import nro.domain.boss.world.DrKore;
import nro.domain.boss.world.KingKong;
import nro.domain.boss.world.Pic;
import nro.domain.boss.world.Poc;
import nro.domain.boss.world.BlackGoku;
import nro.domain.boss.Boss;
import nro.domain.boss.BossID;
import nro.domain.boss.mini.AnTrom;
import nro.domain.boss.mini.Odo;
import nro.domain.boss.mini.RongNhi;
import nro.domain.boss.mini.SoiHecQuyn;
import nro.domain.boss.mini.Virut;
import nro.domain.boss.world.Broly;
import nro.domain.boss.world.SieuBoHung;
import nro.domain.boss.world.XENCON1;
import nro.domain.boss.world.XENCON2;
import nro.domain.boss.world.XENCON3;
import nro.domain.boss.world.XENCON4;
import nro.domain.boss.world.XENCON5;
import nro.domain.boss.world.XENCON6;
import nro.domain.boss.world.XENCON7;
import nro.domain.boss.world.XenBoHung;
import nro.domain.boss.world.Cooler;
import nro.domain.boss.world.BIDO;
import nro.domain.boss.world.BOJACK;
import nro.domain.boss.world.BUJIN;
import nro.domain.boss.world.KOGU;
import nro.domain.boss.world.SUPER_BOJACK;
import nro.domain.boss.world.ZANGYA;
import nro.domain.boss.world.Fide;
import nro.domain.boss.world.GoldenFrieza;
import nro.domain.boss.dungeon.BuiBui;
import nro.domain.boss.dungeon.BuiBui2;
import nro.domain.boss.dungeon.Cadic;
import nro.domain.boss.dungeon.Drabura;
import nro.domain.boss.dungeon.Drabura2;
import nro.domain.boss.dungeon.Drabura3;
import nro.domain.boss.dungeon.Goku;
import nro.domain.boss.dungeon.Mabu;
import nro.domain.boss.dungeon.Yacon;
import nro.domain.boss.dungeon.Mabu2H;
import nro.domain.boss.dungeon.SuperBu;
import nro.domain.boss.world.SO1_NM;
import nro.domain.boss.world.SO2_NM;
import nro.domain.boss.world.SO3_NM;
import nro.domain.boss.world.SO4_NM;
import nro.domain.boss.world.TDT_NM;
import nro.domain.boss.world.Kuku;
import nro.domain.boss.world.MapDauDinh;
import nro.domain.boss.world.Rambo;
import nro.domain.boss.world.SO1;
import nro.domain.boss.world.SO2;
import nro.domain.boss.world.SO3;
import nro.domain.boss.world.SO4;
import nro.domain.boss.world.TDT;
import nro.domain.boss.mini.TaoPaiPai;
import nro.domain.boss.world.CHIENBINH0;
import nro.domain.boss.world.CHIENBINH1;
import nro.domain.boss.world.CHIENBINH2;
import nro.domain.boss.world.CHIENBINH3;
import nro.domain.boss.world.CHIENBINH4;
import nro.domain.boss.world.CHIENBINH5;
import nro.domain.boss.world.DOITRUONG5;
import nro.domain.boss.world.TANBINH0;
import nro.domain.boss.world.TANBINH1;
import nro.domain.boss.world.TANBINH2;
import nro.domain.boss.world.TANBINH3;
import nro.domain.boss.world.TANBINH4;
import nro.domain.boss.world.TANBINH5;
import nro.domain.boss.world.TAPSU0;
import nro.domain.boss.world.TAPSU1;
import nro.domain.boss.world.TAPSU2;
import nro.domain.boss.world.TAPSU3;
import nro.domain.boss.world.TAPSU4;
import nro.domain.boss.event.BiMa;
import nro.domain.boss.event.Doi;
import nro.domain.boss.event.MaTroi;
import nro.domain.boss.event.SonTinh;
import nro.domain.boss.event.ThuyTinh;
import nro.domain.boss.event.KhiDot;
import nro.domain.boss.event.NguyetThan;
import nro.domain.boss.event.NhatThan;
import nro.domain.boss.event.LanCon;
import nro.domain.boss.event.OngGiaNoel;
import nro.domain.player.Player;
import nro.network.Message;
import nro.domain.world.map.MapService;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import nro.domain.boss.AppearType;
import nro.domain.boss.BossStatus;
import nro.consts.MapType;
import nro.db.repository.common.BossRepository;
import nro.domain.world.map.Map;
import nro.domain.world.map.MapService;
import nro.domain.boss.BossData;
import nro.domain.boss.GenericDbBoss;
import nro.domain.boss.world.Baby;
import nro.domain.boss.mini.MatTroi;
import nro.domain.boss.world.Cumber;
import nro.domain.world.map.Zone;
import nro.domain.world.mob.bigboss.GauTuongCuop;
import nro.app.Maintenance;
import nro.app.ServerManager;
import nro.utils.Functions;
import nro.utils.Logger;

public class BossManager implements Runnable {

    private static BossManager instance;
    public static byte ratioReward = 10;

    public static BossManager gI() {
        if (instance == null) {
            instance = new BossManager();
        }
        return instance;
    }

    public static final Set<String> AUTO_SPAWN_GROUPS = Set.of("WORLD", "MAIN_TASK", "MINI", "BROLY");

    public BossManager() {
        this.bosses = new CopyOnWriteArrayList<>();
    }

    protected final List<Boss> bosses;

    public List<Boss> getBosses() {
        return this.bosses;
    }

    public void addBoss(Boss boss) {
        if (boss != null && !this.bosses.contains(boss)) {
            this.bosses.add(boss);
        }
    }

    public void removeBoss(Boss boss) {
        if (boss != null) {
            this.bosses.remove(boss);
        }
    }

    public void loadBoss() {
        int spawnedCount = 0;
        for (BossRepository.BossTemplateMeta meta : BossRepository.getAllBossMeta()) {
            if (!isAutoSpawnEligible(meta)) {
                continue;
            }
            int targetCount = Math.max(1, meta.maxAlive());
            for (int i = 0; i < targetCount; i++) {
                if (this.createBoss(meta.id()) != null) {
                    spawnedCount++;
                }
            }
        }
        Logger.success("Loaded " + spawnedCount + " world/task/mini/broly bosses from boss_template.\n");
    }

    /**
     * Reconciles active world bosses with {@link BossRepository} after a hot-reload from WebBaKhi:
     * removes resting bosses that were disabled ({@code is_active = 0}) and spawns missing instances
     * for newly enabled bosses or increased {@code max_alive}.
     */
    public synchronized void syncWorldBossesWithDb() {
        for (BossRepository.BossTemplateMeta meta : BossRepository.getAllBossMeta()) {
            if (!meta.active()) {
                removeRestingBossesById(meta.id());
                continue;
            }
            if (!isAutoSpawnEligible(meta)) {
                continue;
            }
            int desired = Math.max(1, meta.maxAlive());
            int current = countActiveInstances(meta.id());
            for (int i = current; i < desired; i++) {
                this.createBoss(meta.id());
            }
        }
    }

    public static boolean isAutoSpawnEligible(BossRepository.BossTemplateMeta meta) {
        if (meta == null
                || !meta.active()
                || meta.typeAppear() != AppearType.DEFAULT_APPEAR
                || meta.bossGroup() == null
                || !AUTO_SPAWN_GROUPS.contains(meta.bossGroup())) {
            return false;
        }
        return !pointsOnlyToNonWorldMaps(meta.id());
    }

    private static boolean pointsOnlyToNonWorldMaps(int bossId) {
        List<BossData> phases = BossRepository.getBossData(bossId);
        if (phases.isEmpty()) {
            return false;
        }
        int[] mapJoin = phases.get(0).getMapJoin();
        if (mapJoin == null || mapJoin.length == 0) {
            return false;
        }
        boolean foundAnyMap = false;
        for (int mapId : mapJoin) {
            Map map = MapService.gI().getMapById(mapId);
            if (map == null) {
                return false;
            }
            foundAnyMap = true;
            if (map.mapType != MapType.SOLO_DUNGEON && map.mapType != MapType.OFFLINE) {
                return false;
            }
        }
        return foundAnyMap;
    }

    private int countActiveInstances(int bossId) {
        int count = 0;
        for (Boss b : this.bosses) {
            if (b != null && (int) b.id == bossId) {
                count++;
            }
        }
        for (Boss b : BrolyManager.gI().getBosses()) {
            if (b != null && (int) b.id == bossId) {
                count++;
            }
        }
        return count;
    }

    private void removeRestingBossesById(int bossId) {
        for (Boss b : this.bosses) {
            if (b != null && (int) b.id == bossId && b.bossStatus == BossStatus.REST) {
                this.bosses.remove(b);
            }
        }
        for (Boss b : BrolyManager.gI().getBosses()) {
            if (b != null && (int) b.id == bossId && b.bossStatus == BossStatus.REST) {
                BrolyManager.gI().removeBoss(b);
            }
        }
    }

    public void createBoss(int bossID, int total) {
        for (int i = 0; i < total; i++) {
            createBoss(bossID);
        }
    }

    public Boss createBoss(int bossID) {
        try {
            return switch (bossID) {               
                case BossID.BROLY ->
                    new Broly();
                case BossID.TAP_SU_0 ->
                    new TAPSU0();
                case BossID.TAP_SU_1 ->
                    new TAPSU1();
                case BossID.TAP_SU_2 ->
                    new TAPSU2();
                case BossID.TAP_SU_3 ->
                    new TAPSU3();
                case BossID.TAP_SU_4 ->
                    new TAPSU4();
                case BossID.TAN_BINH_5 ->
                    new TANBINH5();
                case BossID.TAN_BINH_0 ->
                    new TANBINH0();
                case BossID.TAN_BINH_1 ->
                    new TANBINH1();
                case BossID.TAN_BINH_2 ->
                    new TANBINH2();
                case BossID.TAN_BINH_3 ->
                    new TANBINH3();
                case BossID.TAN_BINH_4 ->
                    new TANBINH4();
                case BossID.CHIEN_BINH_5 ->
                    new CHIENBINH5();
                case BossID.CHIEN_BINH_0 ->
                    new CHIENBINH0();
                case BossID.CHIEN_BINH_1 ->
                    new CHIENBINH1();
                case BossID.CHIEN_BINH_2 ->
                    new CHIENBINH2();
                case BossID.CHIEN_BINH_3 ->
                    new CHIENBINH3();
                case BossID.CHIEN_BINH_4 ->
                    new CHIENBINH4();
                case BossID.DOI_TRUONG_5 ->
                    new DOITRUONG5();
                case BossID.SO_4 ->
                    new SO4();
                case BossID.SO_3 ->
                    new SO3();
                case BossID.SO_2 ->
                    new SO2();
                case BossID.SO_1 ->
                    new SO1();
                case BossID.TIEU_DOI_TRUONG ->
                    new TDT();
                case BossID.SO_4_NM ->
                    new SO4_NM();
                case BossID.SO_3_NM ->
                    new SO3_NM();
                case BossID.SO_2_NM ->
                    new SO2_NM();
                case BossID.SO_1_NM ->
                    new SO1_NM();
                case BossID.TIEU_DOI_TRUONG_NM ->
                    new TDT_NM();
                case BossID.BUJIN ->
                    new BUJIN();
                case BossID.KOGU ->
                    new KOGU();
                case BossID.ZANGYA ->
                    new ZANGYA();
                case BossID.BIDO ->
                    new BIDO();
                case BossID.BOJACK ->
                    new BOJACK();
                case BossID.SUPER_BOJACK ->
                    new SUPER_BOJACK();
                case BossID.KUKU ->
                    new Kuku();
                case BossID.MAP_DAU_DINH ->
                    new MapDauDinh();
                case BossID.RAMBO ->
                    new Rambo();
                case BossID.TAU_PAY_PAY_DONG_NAM_KARIN ->
                    new TaoPaiPai();
                case BossID.DRABURA ->
                    new Drabura();
                case BossID.BUI_BUI ->
                    new BuiBui();
                case BossID.BUI_BUI_2 ->
                    new BuiBui2();
                case BossID.YA_CON ->
                    new Yacon();
                case BossID.DRABURA_2 ->
                    new Drabura2();
                case BossID.GOKU ->
                    new Goku();
                case BossID.CADIC ->
                    new Cadic();
                case BossID.MABU_12H ->
                    new Mabu();
                case BossID.DRABURA_3 ->
                    new Drabura3();
                case BossID.MABU ->
                    new Mabu2H();
                case BossID.SUPERBU ->
                    new SuperBu();
                case BossID.FIDE ->
                    new Fide();
                case BossID.DR_KORE ->
                    new DrKore();
                case BossID.ANDROID_19 ->
                    new Android19();
                case BossID.ANDROID_13 ->
                    new Android13();
                case BossID.ANDROID_14 ->
                    new Android14();
                case BossID.ANDROID_15 ->
                    new Android15();
                case BossID.PIC ->
                    new Pic();
                case BossID.POC ->
                    new Poc();
                case BossID.KING_KONG ->
                    new KingKong();
                case BossID.XEN_BO_HUNG ->
                    new XenBoHung();
                case BossID.SIEU_BO_HUNG ->
                    new SieuBoHung();
                case BossID.XEN_CON_1 ->
                    new XENCON1();
                case BossID.XEN_CON_2 ->
                    new XENCON2();
                case BossID.XEN_CON_3 ->
                    new XENCON3();
                case BossID.XEN_CON_4 ->
                    new XENCON4();
                case BossID.XEN_CON_5 ->
                    new XENCON5();
                case BossID.XEN_CON_6 ->
                    new XENCON6();
                case BossID.XEN_CON_7 ->
                    new XENCON7();
                case BossID.COOLER ->
                    new Cooler();
                case BossID.KHIDOT ->
                    new KhiDot();
                case BossID.NGUYETTHAN ->
                    new NguyetThan();
                case BossID.NHATTHAN ->
                    new NhatThan();
                case BossID.GOLDEN_FRIEZA ->
                    new GoldenFrieza();
                case BossID.BIMA ->
                    new BiMa();
                case BossID.MATROI ->
                    new MaTroi();
                case BossID.DOI ->
                    new Doi();
                case BossID.ONG_GIA_NOEL ->
                    new OngGiaNoel();
                case BossID.SON_TINH ->
                    new SonTinh();
                case BossID.THUY_TINH ->
                    new ThuyTinh();
                case BossID.LAN_CON ->
                    new LanCon();
                case BossID.SOI_HEC_QUYN1 ->
                    new SoiHecQuyn();
                case BossID.O_DO1 ->
                    new Odo();
                case BossID.Virut ->
                    new Virut();
                case BossID.MAT_TROI ->
                    new MatTroi();
                case BossID.BLACK_GOKU ->
                    new BlackGoku();
                case BossID.CUMBER ->
                    new Cumber();
                case BossID.AN_TROM ->
                    new AnTrom();
                case BossID.RONG_NHI ->
                    new RongNhi();
                case BossID.BABY ->
                    new Baby();
                default -> {
                    List<BossData> dbData = BossRepository.getBossData(bossID);
                    yield !dbData.isEmpty() ? new GenericDbBoss(bossID, dbData.toArray(BossData[]::new)) : null;
                }
            };
        } catch (Exception e) {
            Logger.logException(BossManager.class, e, "Error creating boss " + bossID);
            return null;
        }
    }

    public Boss getBoss(int id) {
        try {
            Boss boss = this.bosses.get(id);
            if (boss != null) {
                return boss;
            }
        } catch (Exception e) {
        }
        return null;
    }

    public void showListBoss(Player player) {
        if (!player.isAdmin()) {
            return;
        }
        player.idMark.setMenuType(3);
        Message msg;
        try {
            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Boss");
            msg.writer().writeByte((int) bosses.stream().filter(boss -> !MapService.gI().isMapBossFinal(boss.data[0].getMapJoin()[0]) && !MapService.gI().isMapHuyDiet(boss.data[0].getMapJoin()[0]) && !MapService.gI().isMapCadic(boss.data[0].getMapJoin()[0]) && !MapService.gI().isMapYardart(boss.data[0].getMapJoin()[0]) && !MapService.gI().isMapMaBu(boss.data[0].getMapJoin()[0]) && !MapService.gI().isMapBlackBallWar(boss.data[0].getMapJoin()[0])).count());
            for (int i = 0; i < bosses.size(); i++) {
                Boss boss = this.bosses.get(i);
                if (MapService.gI().isMapBossFinal(boss.data[0].getMapJoin()[0]) || MapService.gI().isMapCadic(boss.data[0].getMapJoin()[0]) || MapService.gI().isMapYardart(boss.data[0].getMapJoin()[0]) || MapService.gI().isMapHuyDiet(boss.data[0].getMapJoin()[0]) || MapService.gI().isMapMaBu(boss.data[0].getMapJoin()[0]) || MapService.gI().isMapBlackBallWar(boss.data[0].getMapJoin()[0])) {
                    continue;
                }
                msg.writer().writeInt(i);
                msg.writer().writeInt(i);
                msg.writer().writeShort(boss.data[0].getOutfit()[0]);
                if (player.getSession().version >= 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(boss.data[0].getOutfit()[1]);
                msg.writer().writeShort(boss.data[0].getOutfit()[2]);
                msg.writer().writeUTF(boss.data[0].getName());
                if (boss.zone != null) {
                    msg.writer().writeUTF(boss.bossStatus.toString());
                    msg.writer().writeUTF(boss.zone.map.mapName + "(" + boss.zone.map.mapId + ") khu " + boss.zone.zoneId + "");
                } else {
                    msg.writer().writeUTF(boss.bossStatus.toString());
                    msg.writer().writeUTF("=))");
                }
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public Boss getBossById(int bossId) {
        return this.bosses.stream().filter(boss -> boss.id == bossId && !boss.isDie()).findFirst().orElse(null);
    }

    public boolean checkBosses(Zone zone, int BossID) {
        return this.bosses.stream().filter(boss -> boss.id == BossID && boss.zone != null && boss.zone.equals(zone) && !boss.isDie()).findFirst().orElse(null) != null;
    }

    public Player findBossClone(Player player) {
        return player.zone.getBosses().stream().filter(boss -> boss.id < -100_000_000 && !boss.isDie()).findFirst().orElse(null);
    }

    public Boss getBossById(int bossId, int mapId, int zoneId) {
        return this.bosses.stream().filter(boss -> boss.id == bossId && boss.zone != null && boss.zone.map.mapId == mapId && boss.zone.zoneId == zoneId && !boss.isDie()).findFirst().orElse(null);
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            try {
                long st = System.currentTimeMillis();
                for (Boss boss : this.bosses) {
                    boss.update();
                }
                Functions.sleep(Math.max(50, 1500 - (System.currentTimeMillis() - st)));
            } catch (Exception e) {
                Logger.logException(BossManager.class, e, "Error in BossManager update loop");
            }
        }
    }
}
