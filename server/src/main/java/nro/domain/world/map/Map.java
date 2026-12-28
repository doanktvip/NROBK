package nro.domain.world.map;


import org.slf4j.LoggerFactory;
import nro.consts.ConstMap;
import nro.domain.player.system.Template;
import nro.domain.boss.Boss;
import nro.domain.boss.BossID;
import nro.domain.boss.manager.BossManager;
import nro.consts.ConstMob;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import nro.domain.dungeon.MajinBuuService;
import nro.domain.dungeon.BlackBallWar;
import nro.domain.dungeon.RedRibbonHQ;
import nro.domain.dungeon.RedRibbonHQService;
import nro.domain.world.mob.Mob;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcFactory;
import nro.domain.player.Player;
import nro.app.Manager;
import nro.domain.common.Service;
import nro.utils.Functions;
import nro.utils.Util;
import java.util.ArrayList;
import java.util.List;
import nro.domain.world.mob.bigboss.GaChinCua;
import nro.domain.world.mob.bigboss.GauTuongCuop;
import nro.domain.world.mob.bigboss.Hirudegarn;
import nro.domain.world.mob.bigboss.NguaChinLmao;
import nro.domain.world.mob.bigboss.Piano;
import nro.domain.world.mob.bigboss.RobotBaoVe;
import nro.domain.world.mob.bigboss.VoiChinNga;
import nro.domain.world.mob.bigboss.VuaBachTuoc;
import nro.domain.dungeon.BanDoKhoBau;
import nro.domain.dungeon.TreasureUnderSeaService;
import nro.domain.dungeon.BlackBallWarService;
import nro.domain.dungeon.SnakeWay;
import nro.domain.dungeon.SnakeWayService;
import nro.domain.dungeon.DestronGas;
import nro.domain.dungeon.DestronGasService;
import nro.domain.dungeon.MajinBuu14H;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import nro.domain.bot.BotAttackplayer;
import nro.domain.dungeon.MajinBuu14HService;
import nro.domain.dungeon.SuperDivineWaterService;
import nro.domain.world.mob.bigboss.MayDoSucManh;
import nro.utils.Logger;

public class Map implements Runnable {

    public static final byte T_EMPTY = 0;
    public static final byte T_TOP = 2;
    private static final int SIZE = 24;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    public final List<BotAttackplayer> bots = new ArrayList<>();
    public List<Player> players = new ArrayList<>();

    public int mapId;
    public String mapName;

    public byte planetId;
    public String planetName;

    public byte tileId;
    public byte bgId;
    public byte bgType;
    public byte type;
    public byte genderType = 3;
    public String eventCode;

    public int[][] tileMap;
    public int[] tileTop;
    public int mapWidth;
    public int mapHeight;

    public List<Zone> zones;
    public List<WayPoint> wayPoints;
    public List<Npc> npcs;

    public int tmw;
    public int tmh;
    public int pxh;
    public int pxw;
    public int[] types;
    public int[] maps;
    public int spawnX;
    public int spawnY;
    public int xDefault;
    public int yDefault;

    public Map(int mapId, String mapName, byte planetId,
            byte tileId, byte bgId, byte bgType, byte type, int[][] tileMap,
            int[] tileTop, int zones, int maxPlayer, List<WayPoint> wayPoints) {
        this.mapId = mapId;
        this.mapName = mapName;
        this.planetId = planetId;
        this.planetName = Service.gI().get_HanhTinh(planetId);
        this.tileId = tileId;
        this.bgId = bgId;
        this.bgType = bgType;
        this.type = type;
        this.tileMap = tileMap;
        this.tileTop = tileTop;
        this.zones = new ArrayList<>();
        this.wayPoints = wayPoints;
        this.npcs = new ArrayList<>();
        try {
            this.mapHeight = tileMap.length * SIZE;
            this.mapWidth = tileMap[0].length * SIZE;
        } catch (Exception ignored) {
        }
        this.readTileMap(mapId);
        this.initZone(zones, maxPlayer);
        this.initItem();
        this.initTrapMap();
        this.players = new ArrayList<>();
    }

    public List<Player> getPlayersInMap() {
        List<Player> playersInMap = new ArrayList<>();
        for (Zone zone : zones) {
            playersInMap.addAll(zone.getPlayers());
        }
        return playersInMap;
    }

    private void initZone(int nZone, int maxPlayer) {
        if (this.type == ConstMap.MAP_OFFLINE) {
            nZone = 1;
        } else if (ConstMap.isBlackBallWar(this.mapId)) {
            nZone = BlackBallWar.AVAILABLE;
        } else if (ConstMap.isMaBu12H(this.mapId)) {
            nZone = MajinBuuService.AVAILABLE;
        } else if (ConstMap.isMaBu14H(this.mapId)) {
            nZone = MajinBuu14H.AVAILABLE;
        } else if (ConstMap.isDoanhTrai(this.mapId)) {
            nZone = RedRibbonHQ.AVAILABLE;
        } else if (ConstMap.isBanDoKhoBau(this.mapId)) {
            nZone = BanDoKhoBau.AVAILABLE;
        } else if (ConstMap.isConDuongRanDoc(this.mapId)) {
            nZone = SnakeWay.AVAILABLE;
        } else if (ConstMap.isKhiGasHuyDiet(this.mapId)) {
            nZone = DestronGas.AVAILABLE;
        }

        for (int i = 0; i < nZone; i++) {
            Zone zone = new Zone(this, i, maxPlayer);
            this.zones.add(zone);
            if (ConstMap.isBlackBallWar(this.mapId)) {
                BlackBallWarService.gI().addMapBlackBallWar(i, zone);
            } else if (ConstMap.isDoanhTrai(this.mapId)) {
                RedRibbonHQService.gI().addMapDoanhTrai(i, zone);
            } else if (ConstMap.isBanDoKhoBau(this.mapId)) {
                TreasureUnderSeaService.gI().addMapBanDoKhoBau(i, zone);
            } else if (ConstMap.isConDuongRanDoc(this.mapId)) {
                SnakeWayService.gI().addMapConDuongRanDoc(i, zone);
            } else if (ConstMap.isKhiGasHuyDiet(this.mapId)) {
                DestronGasService.gI().addMapKhiGasHuyDiet(i, zone);
            } else if (ConstMap.isTayKarin(this.mapId)) {
                SuperDivineWaterService.gI().addZone(zone);
            } else if (ConstMap.isMaBu14H(this.mapId)) {
                MajinBuu14HService.gI().addMapMaBu2H(i, zone);
            }
        }
    }

    public void initNpc(byte[] npcId, short[] npcX, short[] npcY) {
        initNpc(npcId, npcX, npcY, null);
    }

    public void initNpc(byte[] npcId, short[] npcX, short[] npcY, String[] npcEventCode) {
        for (int i = 0; i < npcId.length; i++) {
            Npc npc = NpcFactory.createNPC(this.mapId, 1, npcX[i], npcY[i], npcId[i]);
            if (npc != null && npcEventCode != null && i < npcEventCode.length) {
                npc.eventCode = npcEventCode[i];
            }
            this.npcs.add(npc);
        }
    }

    public void addNpc(Npc npc) {
        this.npcs.add(npc);
    }

    public void run() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                for (Zone zone : this.zones) {
                    zone.update();
                }
            } catch (Exception e) {
                Logger.logException(Map.class, e, "Lỗi update map " + this.mapName);
            }
        }, 0, 5000, TimeUnit.MILLISECONDS);  // Cập nhật mỗi 1 giây
    }

    public void initMob(byte[] mobTemp, byte[] mobLevel, long[] mobHp, short[] mobX, short[] mobY) {
        initMob(mobTemp, mobLevel, mobHp, null, null, null, null, null, null, mobX, mobY);
    }

    public void initMob(
            byte[] mobTemp,
            byte[] mobLevel,
            long[] mobHp,
            long[] mobDame,
            int[] mobDef,
            int[] mobDodge,
            String[] mobDamageMode,
            double[] mobDamageCapValue,
            int[] mobRespawnMs,
            short[] mobX,
            short[] mobY) {
        for (int i = 0; i < mobTemp.length; i++) {
            int mobTempId = mobTemp[i];
            Template.MobTemplate temp = Manager.getMobTemplateByTemp(mobTempId);
            if (temp != null) {
                Mob mob = new Mob();
                mob.id = i;
                mob.tempId = mobTemp[i];
                mob.level = mobLevel[i];
                mob.point.setHpFull(mobHp[i]);
                if (mobDame != null && i < mobDame.length && mobDame[i] > 0) {
                    mob.point.dame = mobDame[i];
                }
                if (mobDef != null && i < mobDef.length && mobDef[i] > 0) {
                    mob.point.def = mobDef[i];
                }
                if (mobDodge != null && i < mobDodge.length && mobDodge[i] > 0) {
                    mob.point.dodge = Math.min(mobDodge[i], 80);
                }
                if (mobDamageMode != null && i < mobDamageMode.length && mobDamageMode[i] != null) {
                    mob.damageMode = mobDamageMode[i];
                }
                if (mobDamageCapValue != null && i < mobDamageCapValue.length && mobDamageCapValue[i] > 0) {
                    mob.damageCapValue = mobDamageCapValue[i];
                }
                if (mobRespawnMs != null && i < mobRespawnMs.length && mobRespawnMs[i] > 0) {
                    mob.respawnMs = mobRespawnMs[i];
                }
                mob.location.x = mobX[i];
                mob.location.y = mobY[i];
                mob.point.sethp(mob.point.getHpFull());
                mob.pDame = temp.percentDame;
                mob.pTiemNang = temp.percentTiemNang;
                mob.type = temp.type;
                mob.setTiemNang();
                for (Zone zone : this.zones) {
                    Mob mobZone;
                    switch (mob.tempId) {
                        case ConstMob.HIRUDEGARN ->
                            mobZone = new Hirudegarn(mob);
                        case ConstMob.VUA_BACH_TUOC ->
                            mobZone = new VuaBachTuoc(mob);
                        case ConstMob.ROBOT_BAO_VE ->
                            mobZone = new RobotBaoVe(mob);
                        case ConstMob.GAU_TUONG_CUOP ->
                            mobZone = new GauTuongCuop(mob);
                        case ConstMob.VOI_CHIN_NGA ->
                            mobZone = new VoiChinNga(mob);
                        case ConstMob.GA_CHIN_CUA ->
                            mobZone = new GaChinCua(mob);
                        case ConstMob.NGUA_CHIN_LMAO ->
                            mobZone = new NguaChinLmao(mob);
                        case ConstMob.PIANO ->
                            mobZone = new Piano(mob);
                        case ConstMob.MAY_DO_SUC_MANH ->
                            mobZone = new MayDoSucManh(mob);
                        default ->
                            mobZone = new Mob(mob);
                    }

                    mobZone.zone = zone;
                    zone.mobs.add(mobZone);
                }
            }
        }
    }

    public void initMob(List<Mob> mobs) {
        for (Zone zone : zones) {
            for (Mob m : mobs) {
                Mob mob = new Mob(m);
                mob.zone = zone;
                zone.mobs.add(mob);
            }
        }
    }

    private void initTrapMap() {
        for (Zone zone : zones) {
            TrapMap trap = null;
            switch (this.mapId) {
                case 135 -> {
                    trap = new TrapMap();
                    trap.x = 260;
                    trap.y = 960;
                    trap.w = 740;
                    trap.h = 72;
                    trap.effectId = 49; //xiên
                    zone.trapMaps.add(trap);
                }

            }
        }
    }

    private void initItem() {
        for (Zone zone : zones) {
            ItemMap itemMap = null;
            switch (this.mapId) {
                case 21 ->
                    itemMap = new ItemMap(zone, 74, 1, 633, 315, -1);
                case 22 ->
                    itemMap = new ItemMap(zone, 74, 1, 56, 315, -1);
                case 23 ->
                    itemMap = new ItemMap(zone, 74, 1, 633, 320, -1);
                case 42 ->
                    itemMap = new ItemMap(zone, 78, 1, 70, 288, -1);
                case 43 ->
                    itemMap = new ItemMap(zone, 78, 1, 70, 264, -1);
                case 44 ->
                    itemMap = new ItemMap(zone, 78, 1, 70, 288, -1);
                case 85 -> //1 sao đen
                    itemMap = new ItemMap(zone, 372, 1, 0, 0, -1);
                case 86 -> //2 sao đen
                    itemMap = new ItemMap(zone, 373, 1, 0, 0, -1);
                case 87 -> //3 sao đen
                    itemMap = new ItemMap(zone, 374, 1, 0, 0, -1);
                case 88 -> //4 sao đen
                    itemMap = new ItemMap(zone, 375, 1, 0, 0, -1);
                case 89 -> //5 sao đen
                    itemMap = new ItemMap(zone, 376, 1, 0, 0, -1);
                case 90 -> //6 sao đen
                    itemMap = new ItemMap(zone, 377, 1, 0, 0, -1);
                case 91 -> //7 sao đen
                    itemMap = new ItemMap(zone, 378, 1, 0, 0, -1);
            }
        }

    }

    public void initBoss() {
        for (Zone zone : zones) {
            short bossId = -1;
            switch (this.mapId) {
                case 111 ->
                    bossId = BossID.TAU_PAY_PAY_DONG_NAM_KARIN;
                case 114 ->
                    bossId = BossID.DRABURA;
                case 115 ->
                    bossId = BossID.BUI_BUI;
                case 117 ->
                    bossId = BossID.BUI_BUI_2;
                case 118 ->
                    bossId = BossID.YA_CON;
                case 119 ->
                    bossId = BossID.DRABURA_2;
                case 120 ->
                    bossId = BossID.MABU_12H;
                case 127 ->
                    bossId = BossID.MABU;
                case 128 ->
                    bossId = BossID.SUPERBU;
                case 131 ->
                    bossId = BossID.TAN_BINH_5;
                case 132 ->
                    bossId = BossID.CHIEN_BINH_5;
                case 133 ->
                    bossId = BossID.DOI_TRUONG_5;
            }
            if (bossId != -1) {
                Boss boss = BossManager.gI().createBoss(bossId);
                boss.zoneFinal = zone;
                boss.joinMapByZone(zone);
            }
        }
    }

    public short mapIdNextMabu(short mapId) {
        return switch (mapId) {
            case 114 ->
                115;
            case 115 ->
                117;
            case 117 ->
                118;
            case 118 ->
                119;
            case 119 ->
                120;
            default ->
                -1;
        };
    }

    public Npc getNpc(Player player, int tempId) {
        for (Npc npc : npcs) {
            if (npc.tempId == tempId && (MapService.gI().isMapBlackBallWar(mapId) || Util.getDistance(player, npc) <= 60)) {
                return npc;
            }
        }
        return null;
    }

    //--------------------------------------------------------------------------
    public int yPhysicInTop(int x, int y) {
        try {
            int rX = x / SIZE;
            int rY = 0;

            if (rX < 0 || rX >= tileMap[0].length) {
                return y;
            }

            int rYIndex = y / SIZE;

            if (rYIndex < 0 || rYIndex >= tileMap.length) {
                return y;
            }

            if (isTileTop(tileMap[rYIndex][rX])) {
                return y;
            }

            for (int i = rYIndex; i < tileMap.length; i++) {
                if (isTileTop(tileMap[i][rX])) {
                    rY = i * SIZE;
                    break;
                }
            }
            return rY;
        } catch (Exception e) {
            LoggerFactory.getLogger(Map.class).error("Unhandled exception", e);
            return y;
        }
    }

    public int LastY(int cx, int cy) {
        int num = 0;
        int ySd = 0;
        int xSd = cx;
        if (this.tileTypeAt(cx, cy, 2)) {
            return cy;
        }
        while (num < 30) {
            num++;
            ySd += 24;
            if (this.tileTypeAt(xSd, ySd, 2)) {
                if (ySd % 24 != 0) {
                    ySd -= ySd % 24;
                }
                break;
            }
        }
        return ySd;
    }

    public boolean tileTypeAt(int x, int y, int type) {
        try {
            return (types[y / 24 * tmw + x / 24] & type) == type;
        } catch (Exception e) {
            LoggerFactory.getLogger(Map.class).error("Unhandled exception", e);
            return false;
        }
    }

    public int[] moveXY(Player player) {
        int xsd = player.location.x / 24;
        int ysd = player.location.y / 24;
        int p = this.mapId == 103 ? 4 : 3;
        if (tileMap[ysd][xsd] != 0) {
            if (tileMap[ysd - p][xsd] != 0) {
                if (tileMap[LastY(player.location.x, player.location.y - p * 24) / 24][xsd] != 0) {
                    return new int[]{
                        player.xSend,
                        player.ySend
                    };
                } else {
                    return new int[]{
                        player.xSend,
                        LastY(player.location.x, 120)
                    };
                }
            }
            return new int[]{
                player.location.x,
                ysd
            };
        }
        if (LastY(player.location.x, player.location.y) >= pxh - 24) {
            return new int[]{
                player.xSend,
                player.ySend
            };
        }
        return new int[]{
            player.location.x,
            ysd
        };
    }

    private boolean isTileTop(int tileMap) {
        for (int i = 0; i < tileTop.length; i++) {
            if (tileTop[i] == tileMap) {
                return true;
            }
        }
        return false;
    }

    public final void readTileMap(int mapId) {
        try {
            try (DataInputStream dis = new DataInputStream(new FileInputStream("data/map/tile_map_data/" + mapId))) {
                dis.readByte();
                tmw = dis.readByte();
                tmh = dis.readByte();
                pxw = tmw * SIZE;
                pxh = tmh * SIZE;
                maps = new int[tmw * tmh];
                for (int j = 0; j < maps.length; j++) {
                    maps[j] = dis.readByte();
                }
                types = new int[maps.length];
            }
        } catch (IOException e) {
        }
    }

}
