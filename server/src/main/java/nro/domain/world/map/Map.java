package nro.domain.world.map;


import org.slf4j.LoggerFactory;
import nro.consts.ConstMap;
import nro.consts.MapType;
import nro.domain.player.system.Template;
import nro.domain.boss.Boss;
import nro.domain.boss.BossID;
import nro.domain.boss.manager.BossManager;
import nro.consts.ConstMob;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import nro.domain.world.mob.Mob;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcFactory;
import nro.domain.player.Player;
import nro.app.Manager;
import nro.domain.common.Service;
import nro.domain.item.ItemService;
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
import nro.domain.dungeon.BlackBallWarService;
import nro.domain.bot.BotAttackplayer;
import nro.domain.dungeon.MajinBuu14HService;
import nro.domain.dungeon.SuperDivineWaterService;
import nro.domain.world.mob.bigboss.MayDoSucManh;
import nro.utils.Logger;

public class Map {

    public static final byte T_EMPTY = 0;
    public static final byte T_TOP = 2;
    private static final int SIZE = 24;
    private static final int DEFAULT_MAX_CLAN_DYNAMIC_ZONES = 500;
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
    public final MapType mapType;
    public byte genderType = 3;
    public String eventCode;

    public int[][] tileMap;
    public int[] tileTop;
    public int mapWidth;
    public int mapHeight;

    public List<Zone> zones;
    private final ConcurrentHashMap<Long, Zone> dynamicZones = new ConcurrentHashMap<>();
    private final List<Mob> mobPrototypes = new ArrayList<>();
    private final int maxPlayerPerZone;
    private final int maxDynamicZones;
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
        this.mapType = MapType.fromCode(type);
        this.maxPlayerPerZone = Math.max(1, maxPlayer);
        if (this.mapType == MapType.CLAN) {
            this.maxDynamicZones = 0;
        } else {
            this.maxDynamicZones = zones > 0 ? zones : 50;
        }
        this.tileMap = tileMap;
        this.tileTop = tileTop;
        this.zones = new ArrayList<>();
        this.wayPoints = wayPoints;
        this.npcs = new ArrayList<>();
        try {
            if (tileMap != null && tileMap.length > 0 && tileMap[0] != null) {
                this.mapHeight = tileMap.length * SIZE;
                this.mapWidth = tileMap[0].length * SIZE;
            }
        } catch (Exception e) {
            Logger.logException(Map.class, e, "Error computing map dimensions for map " + mapId);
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
        for (Zone zone : dynamicZones.values()) {
            playersInMap.addAll(zone.getPlayers());
        }
        return playersInMap;
    }

    private void initZone(int nZone, int maxPlayer) {
        if (this.mapType.dynamicZone) {
            // Dynamic zone maps (CLAN, CLAN_DUNGEON, SOLO_DUNGEON) allocate zones on demand.
            return;
        }
        int zoneCount = this.mapType.singleSharedZone ? 1 : Math.max(1, nZone);
        for (int i = 0; i < zoneCount; i++) {
            Zone zone = new Zone(this, i, maxPlayer);
            this.zones.add(zone);
            if (ConstMap.isBlackBallWar(this.mapId)) {
                BlackBallWarService.gI().addMapBlackBallWar(i, zone);
            } else if (ConstMap.isTayKarin(this.mapId)) {
                SuperDivineWaterService.gI().addZone(zone);
            } else if (ConstMap.isMaBu14H(this.mapId)) {
                MajinBuu14HService.gI().addMapMaBu2H(i, zone);
            }
        }
    }

    /**
     * Atomically retrieves or creates a dynamic zone owned by {@code ownerKey}
     * (e.g. {@code clan.id} for CLAN / CLAN_DUNGEON, or {@code player.id} for SOLO_DUNGEON).
     * Always assigns {@code zoneId = 0} to prevent byte overflow on client packet -24.
     */
    public Zone getOrCreateDynamicZone(long ownerKey) {
        return dynamicZones.compute(ownerKey, (key, existing) -> {
            if (existing != null) {
                return existing;
            }
            if (maxDynamicZones > 0 && dynamicZones.size() >= maxDynamicZones) {
                return null;
            }
            Zone zone = new Zone(this, 0, this.maxPlayerPerZone);
            populateZone(zone);
            return zone;
        });
    }

    public Zone getDynamicZone(long ownerKey) {
        return dynamicZones.get(ownerKey);
    }

    public Zone releaseDynamicZone(long ownerKey) {
        Zone removed = dynamicZones.remove(ownerKey);
        if (removed != null) {
            removed.disposeDynamic();
        }
        return removed;
    }

    public Collection<Zone> getDynamicZones() {
        return dynamicZones.values();
    }

    public int getDynamicZoneCount() {
        return dynamicZones.size();
    }

    /**
     * Evicts idle {@link MapType#CLAN} zones that have been empty for at least {@code idleTimeoutMs}.
     */
    public int evictIdleClanZones(long nowMs, long idleTimeoutMs) {
        if (this.mapType != MapType.CLAN || dynamicZones.isEmpty()) {
            return 0;
        }
        int evicted = 0;
        for (Long key : dynamicZones.keySet()) {
            final boolean[] didEvict = {false};
            dynamicZones.computeIfPresent(key, (k, zone) -> {
                long emptySince = zone.getLastEmptyAtMs();
                if (zone.getPlayers().isEmpty() && emptySince > 0L && (nowMs - emptySince) >= idleTimeoutMs) {
                    zone.disposeDynamic();
                    didEvict[0] = true;
                    return null;
                }
                return zone;
            });
            if (didEvict[0]) {
                evicted++;
            }
        }
        return evicted;
    }

    /**
     * Safety-net eviction for {@link MapType#SOLO_DUNGEON} zones that remain without
     * any real player for at least {@code idleTimeoutMs} (e.g., abnormal disconnect).
     */
    public int evictIdleSoloZones(long nowMs, long idleTimeoutMs) {
        if (this.mapType != MapType.SOLO_DUNGEON || dynamicZones.isEmpty()) {
            return 0;
        }
        int evicted = 0;
        for (Long key : dynamicZones.keySet()) {
            final boolean[] didEvict = {false};
            dynamicZones.computeIfPresent(key, (k, zone) -> {
                long emptySince = zone.getLastEmptyAtMs();
                if (!zone.hasAnyRealPlayer() && emptySince > 0L && (nowMs - emptySince) >= idleTimeoutMs) {
                    zone.disposeDynamic();
                    didEvict[0] = true;
                    return null;
                }
                return zone;
            });
            if (didEvict[0]) {
                evicted++;
            }
        }
        return evicted;
    }

    private void populateZone(Zone zone) {
        for (Mob proto : this.mobPrototypes) {
            Mob mobZone = instantiateMobForZone(proto);
            mobZone.zone = zone;
            zone.mobs.add(mobZone);
        }
        initTrapMapForZone(zone);
        initItemForZone(zone);
    }

    private Mob instantiateMobForZone(Mob proto) {
        return switch (proto.tempId) {
            case ConstMob.HIRUDEGARN -> new Hirudegarn(proto);
            case ConstMob.VUA_BACH_TUOC -> new VuaBachTuoc(proto);
            case ConstMob.ROBOT_BAO_VE -> new RobotBaoVe(proto);
            case ConstMob.GAU_TUONG_CUOP -> new GauTuongCuop(proto);
            case ConstMob.VOI_CHIN_NGA -> new VoiChinNga(proto);
            case ConstMob.GA_CHIN_CUA -> new GaChinCua(proto);
            case ConstMob.NGUA_CHIN_LMAO -> new NguaChinLmao(proto);
            case ConstMob.PIANO -> new Piano(proto);
            case ConstMob.MAY_DO_SUC_MANH -> new MayDoSucManh(proto);
            default -> new Mob(proto);
        };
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
                this.mobPrototypes.add(mob);
                for (Zone zone : this.zones) {
                    Mob mobZone = instantiateMobForZone(mob);
                    mobZone.zone = zone;
                    zone.mobs.add(mobZone);
                }
            }
        }
    }

    public void initMob(List<Mob> mobs) {
        if (mobs == null) {
            return;
        }
        this.mobPrototypes.addAll(mobs);
        for (Zone zone : zones) {
            for (Mob m : mobs) {
                Mob mob = instantiateMobForZone(m);
                mob.zone = zone;
                zone.mobs.add(mob);
            }
        }
    }

    private void initTrapMap() {
        for (Zone zone : zones) {
            initTrapMapForZone(zone);
        }
    }

    private void initTrapMapForZone(Zone zone) {
        if (this.mapId == 135) {
            TrapMap trap = new TrapMap();
            trap.x = 260;
            trap.y = 960;
            trap.w = 740;
            trap.h = 72;
            trap.effectId = 49; //xiên
            zone.trapMaps.add(trap);
        }
    }

    private void initItem() {
        for (Zone zone : zones) {
            initItemForZone(zone);
        }
    }

    private void initItemForZone(Zone zone) {
        switch (this.mapId) {
            case 21 -> spawnStaticItem(zone, 74, 633, 315);
            case 22 -> spawnStaticItem(zone, 74, 56, 315);
            case 23 -> spawnStaticItem(zone, 74, 633, 320);
            case 42 -> spawnStaticItem(zone, 78, 70, 288);
            case 43 -> spawnStaticItem(zone, 78, 70, 264);
            case 44 -> spawnStaticItem(zone, 78, 70, 288);
            case 85 -> spawnStaticItem(zone, 372, 0, 0);
            case 86 -> spawnStaticItem(zone, 373, 0, 0);
            case 87 -> spawnStaticItem(zone, 374, 0, 0);
            case 88 -> spawnStaticItem(zone, 375, 0, 0);
            case 89 -> spawnStaticItem(zone, 376, 0, 0);
            case 90 -> spawnStaticItem(zone, 377, 0, 0);
            case 91 -> spawnStaticItem(zone, 378, 0, 0);
            default -> {
            }
        }
    }

    private void spawnStaticItem(Zone zone, int itemId, int x, int y) {
        if (ItemService.gI().getTemplate((short) itemId) != null) {
            new ItemMap(zone, itemId, 1, x, y, -1);
        }
    }

    public void initBoss() {
        for (Zone zone : zones) {
            int bossId = Integer.MIN_VALUE;
            switch (this.mapId) {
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
            if (bossId != Integer.MIN_VALUE) {
                Boss boss = BossManager.gI().createBoss(bossId);
                if (boss != null) {
                    boss.zoneFinal = zone;
                    boss.joinMapByZone(zone);
                }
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
