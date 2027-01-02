package nro.domain.world.map;


import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import nro.consts.ConstMob;
import nro.consts.MapType;
import nro.domain.boss.Boss;
import nro.domain.boss.training.TrainingBoss;
import nro.domain.bot.BotAttackplayer;
import nro.domain.common.Service;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.task.TaskService;
import nro.domain.world.mob.Mob;
import nro.domain.world.mob.bigboss.GauTuongCuop;
import nro.domain.world.npc.NonInteractiveNPC;
import nro.utils.Logger;
import nro.utils.Util;
import org.slf4j.LoggerFactory;

public class Zone {

    public static final byte PLAYERS_TIEU_CHUAN_TRONG_MAP = 7;
    public final List<BotAttackplayer> bots = new ArrayList<>();

    public int countItemAppeaerd = 0;

    public Map map;
    public int zoneId;
    public int maxPlayer;
    public int shenronType = -1;

    @Getter
    private final List<Player> nonInteractiveNPCs; //npc
    @Getter
    private final List<Player> humanoids; //player, boss, pet
    @Getter
    private final List<Player> notBosses; //player, pet
    @Getter
    public final List<Player> players; //player
    @Getter
    private final List<Player> bosses; //boss
    private final List<Player> pets; //pet

    public final List<Mob> mobs;
    public final List<ItemMap> items;

    public long lastTimeDropBlackBall;
    public boolean finishBlackBallWar;
    public boolean finishMapMaBu;

    public boolean isbulon1Alive = true;
    public boolean isbulon2Alive = true;
    public boolean isTUTAlive = true;
    public boolean isGoldenFriezaAlive;

    public boolean isCompeting;
    public String rankName1;
    public String rankName2;
    public int rank1;
    public int rank2;

    public List<TrapMap> trapMaps;
    public List<MaBuHold> maBuHolds;

    @Setter
    @Getter
    public Player Npc;
    public int mapId;
    private int nextMobId = 1000;
    private volatile long lastEmptyAtMs = System.currentTimeMillis();

    public long getLastEmptyAtMs() {
        return this.lastEmptyAtMs;
    }

    public void setLastEmptyAtMs(long timestampMs) {
        this.lastEmptyAtMs = timestampMs;
    }

    private volatile boolean disposed;

    public boolean isDisposed() {
        return this.disposed;
    }

    public boolean hasAnyRealPlayer() {
        for (int i = this.players.size() - 1; i >= 0; i--) {
            Player pl = this.players.get(i);
            if (pl != null && pl.isPl()) {
                return true;
            }
        }
        return false;
    }

    public void disposeDynamic() {
        this.disposed = true;
        for (int i = this.bosses.size() - 1; i >= 0; i--) {
            Player b = this.bosses.get(i);
            if (b instanceof Boss boss) {
                try {
                    boss.leaveMap();
                    boss.detachFromBucket();
                } catch (Exception e) {
                    Logger.logException(Zone.class, e, "Error leaving boss during dynamic zone dispose");
                }
            }
        }
        this.bosses.clear();
        this.mobs.clear();
        this.items.clear();
        this.trapMaps.clear();
        this.maBuHolds.clear();
        this.players.clear();
        this.humanoids.clear();
        this.notBosses.clear();
        this.pets.clear();
        this.nonInteractiveNPCs.clear();
        synchronized (this.bots) {
            this.bots.clear();
        }
    }

    public boolean isFullPlayer() {
        return this.players.size() >= this.maxPlayer;
    }

    public void addBot(BotAttackplayer bot) {
        if (bot == null) {
            return;
        }

        synchronized (bots) {
            if (!bots.contains(bot)) {
                bots.add(bot);
                bot.zone = this;
            }
        }

        for (Player player : players) {
            if (player != null && !player.isDie() && player.session != null) {
                Service.gI().sendAppear(bot, player);
            }
        }
    }

    public List<BotAttackplayer> getBots() {
        synchronized (bots) {
            return new ArrayList<>(bots);
        }
    }

    public void removeBot(BotAttackplayer bot) {
        if (bot == null) {
            return;
        }

        synchronized (bots) {
            bots.remove(bot);
        }

        for (Player player : players) {
            if (player != null) {
                Service.gI().sendDisappear(bot, player);
            }
        }
    }

    private void udMob() {
        for (int i = this.mobs.size() - 1; i >= 0; i--) {
            try {
                mobs.get(i).update();
            } catch (Exception e) {
                Logger.logException(Zone.class, e, "Lỗi update mobs");
            }
        }
    }

    private void udNonInteractiveNPC() {
        if (nonInteractiveNPCs.isEmpty()) {
            return;
        }
        try {
            List<Player> npcList = new ArrayList<>(nonInteractiveNPCs);
            for (int i = npcList.size() - 1; i >= 0; i--) {
                Player pl = npcList.get(i);
                if (pl != null && pl.zone != null) {
                    pl.update();
                }
            }
        } catch (Exception e) {
            Logger.logException(Zone.class, e, "Lỗi update non-interactive NPCs");
        }
    }

    private void udItem() {
        if (this.items.isEmpty()) {
            return;
        }
        try {
            for (int i = this.items.size() - 1; i >= 0; i--) {
                try {
                    if (i < this.items.size()) {
                        ItemMap item = this.items.get(i);
                        if (item != null && item.itemTemplate != null) {
                            item.update();
                        } else {
                            items.remove(i);
                            LoggerFactory.getLogger(Zone.class).error("{}", (Object) ("Remove item " + i));
                        }
                    }
                } catch (Exception e) {
                    Logger.logException(Zone.class, e, "Lỗi item");
                }
            }
        } catch (Exception e) {
            Logger.logException(Zone.class, e, "Lỗi update items");
        }

    }

    public void update() {
        udMob();
        udItem();
        udPlayer();
        udNonInteractiveNPC();
    }

    public Zone(Map map, int zoneId, int maxPlayer) {
        this.map = map;
        this.zoneId = zoneId;
        this.maxPlayer = maxPlayer;
        this.nonInteractiveNPCs = new ArrayList<>();
        this.humanoids = new ArrayList<>();
        this.notBosses = new ArrayList<>();
        this.players = new ArrayList<>();
        this.bosses = new ArrayList<>();
        this.pets = new ArrayList<>();
        this.mobs = new ArrayList<>();
        this.items = new ArrayList<>();
        this.trapMaps = new ArrayList<>();
        this.maBuHolds = new ArrayList<>();
    }

    public int getNumOfPlayers() {
        return this.players.size();
    }

    public int getNumOfBosses() {
        return this.bosses.size();
    }

    public boolean isBossCanJoin(Boss boss) {
        for (Player b : this.bosses) {
            if (b.id == boss.id) {
                return false;
            }
        }
        return true;
    }

    public void addPlayer(Player player) {
        if (player != null) {
            if (!this.humanoids.contains(player)) {
                this.humanoids.add(player);
            }

            if (player instanceof NonInteractiveNPC) {
                this.nonInteractiveNPCs.add(player);
            }

            if (!player.isBoss && !this.notBosses.contains(player) && !player.isNewPet && !(player instanceof NonInteractiveNPC)) {
                this.notBosses.add(player);
            }

            if (!player.isBoss && !player.isNewPet && !player.isPet && !this.players.contains(player) && !(player instanceof NonInteractiveNPC)) {
                this.players.add(player);
                this.lastEmptyAtMs = 0L;
            }

            if (player.isBoss) {
                this.bosses.add(player);
            }
            if (player.isPet || player.isNewPet) {
                this.pets.add(player);
            }

        }
    }

    private void udPlayer() {
        for (int i = this.notBosses.size() - 1; i >= 0; i--) {
            Player pl = this.notBosses.get(i);
            if (!pl.isPet && !pl.isBot && !pl.isNewPet) {
                this.notBosses.get(i).update();
            }
        }
    }

    public void removePlayer(Player player) {
        this.nonInteractiveNPCs.remove(player);
        this.humanoids.remove(player);
        this.notBosses.remove(player);
        this.players.remove(player);
        this.bosses.remove(player);
        this.pets.remove(player);
        if (this.players.isEmpty()) {
            this.lastEmptyAtMs = System.currentTimeMillis();
        }
        if (player != null && player.isPl() && this.map != null
                && this.map.mapType == MapType.SOLO_DUNGEON && !this.disposed && !hasAnyRealPlayer()) {
            this.map.releaseDynamicZone(player.id);
        }
    }

    public ItemMap getItemMapByItemMapId(int itemId) {
        for (ItemMap item : this.items) {
            if (item != null && item.itemMapId == itemId) {
                return item;
            }
        }
        return null;
    }

    public ItemMap getItemMapByTempId(int tempId) {
        for (ItemMap item : this.items) {
            if (item.itemTemplate.id == tempId) {
                return item;
            }
        }
        return null;
    }

    public List<ItemMap> getItemMapsForPlayer(Player player) {
        List<ItemMap> list = new ArrayList<>();
        for (ItemMap item : items) {
            if (item.itemTemplate.id == 78) {
                if (!TaskService.gI().isAtTask(player, "MAIN_03_METEOR", 1)) {
                    continue;
                }
            }
            if (item.itemTemplate.id == 74) {
                if (!TaskService.gI().hasReachedTaskCode(player, "MAIN_03_METEOR")) {
                    continue;
                }
            }
            if (item.itemTemplate.id == 726 && item.playerId != player.id) {
                continue;
            }
            list.add(item);
        }
        return list;
    }

    public Player getPlayerInMap(long idPlayer) {
        for (Player pl : humanoids) {
            if (pl != null && pl.id == idPlayer) {
                return pl;
            }
        }
        return null;
    }

    public Player getPlayerInMapOffline(Player player, long idPlayer) {
        for (Player pl : bosses) {
            if (pl.id == idPlayer && pl instanceof TrainingBoss && ((TrainingBoss) pl).playerAtt.equals(player)) {
                return pl;
            }
        }
        return null;
    }

    public void pickItem(Player player, int itemMapId) {
        ItemMapService.gI().pickItem(this, player, itemMapId);
    }

    public synchronized void addItem(ItemMap itemMap) {
        if (itemMap != null && !items.contains(itemMap)) {
            items.add(0, itemMap);
        }
    }

    public synchronized void removeItemMap(ItemMap itemMap) {
        this.items.remove(itemMap);
    }

    public Player getRandomPlayerInMap() {
        List<Player> plNotVoHinh = new ArrayList();

        //Lỗi
        for (Player pl : this.notBosses) {
            if (pl != null && (pl.effectSkin == null || !pl.effectSkin.isVoHinh) && pl.maBuHold == null && !pl.isMabuHold) {
                plNotVoHinh.add(pl);
            }
        }

        if (!plNotVoHinh.isEmpty()) {
            return plNotVoHinh.get(Util.nextInt(0, plNotVoHinh.size() - 1));
        }

        return null;
    }

    public void load_Me_To_Another(Player player) {
        ZonePacketWriter.loadMeToAnother(this, player);
    }

    public void load_Another_To_Me(Player player) {
        ZonePacketWriter.loadAnotherToMe(this, player);
    }

    public void loadBoss(Boss boss) {
        ZonePacketWriter.loadBoss(this, boss);
    }

    public void mapInfo(Player pl) {
        ZonePacketWriter.mapInfo(this, pl);
    }

    public TrapMap isInTrap(Player player) {
        for (TrapMap trap : this.trapMaps) {
            if (player.location.x >= trap.x && player.location.x <= trap.x + trap.w
                    && player.location.y >= trap.y && player.location.y <= trap.y + trap.h) {
                return trap;
            }
        }
        return null;
    }

    public void sendBigBoss(Player player) {
        ZonePacketWriter.sendBigBoss(this, player);
    }

    public MaBuHold getMaBuHold() {
        for (MaBuHold hold : MapService.gI().getMapById(128).zones.get(this.zoneId).maBuHolds) {
            if (hold.player == null) {
                return hold;
            }
        }
        return null;
    }

    public void setMaBuHold(int slot, int zoneId, Player player) {
        MapService.gI().getMapById(128).zones.get(zoneId).maBuHolds.set(slot, new MaBuHold(slot, player));
    }

    public boolean isKhongCoTrongTaiTrongKhu() {
        boolean kovao = true;
        for (Player pl : players) {
            if (!pl.isPl()) {
                kovao = false;
                break;
            }
            if ((pl.zone.map.mapId >= 21
                    && pl.zone.map.mapId <= 23)
                    || pl.zone.map.mapId == 170
                    || pl.zone.map.mapId == 153
                    || pl.zone.map.mapId == 52
                    || pl.zone.map.mapId == 113
                    || pl.zone.map.mapId == 129
                    || MapService.gI().isMapDoanhTrai(pl.zone.map.mapId)
                    || MapService.gI().isMapBlackBallWar(pl.zone.map.mapId)
                    || MapService.gI().isMapBanDoKhoBau(pl.zone.map.mapId)
                    || MapService.gI().isMapPhoBan(pl.zone.map.mapId)
                    || MapService.gI().isMapMaBu(pl.zone.map.mapId)
                    || MapService.gI().isMapKhiGasHuyDiet(pl.zone.map.mapId)
                    || MapService.gI().isMapConDuongRanDoc(pl.zone.map.mapId)
                    || MapService.gI().isMapOffline(pl.zone.map.mapId)) {
                kovao = false;
            }
        }
        return kovao;
    }

    public Player findNearestPlayer(Pet pet) {
        Player closest = null;
        int minDistance = Integer.MAX_VALUE;

        for (Player p : this.players) {
            if (p != null && !p.isDie() && !p.equals(pet.master)) {
                int distance = Math.abs(p.location.x - pet.location.x);
                if (distance < minDistance) {
                    minDistance = distance;
                    closest = p;
                }
            }
        }

        return closest;
    }

    public Mob findNearestMob(Pet pet) {
        Mob closest = null;
        int minDistance = Integer.MAX_VALUE;

        for (Mob m : this.mobs) {
            if (m != null && !m.isDie()) {
                int distance = Math.abs(m.location.x - pet.location.x);
                if (distance < minDistance) {
                    minDistance = distance;
                    closest = m;
                }
            }
        }

        return closest;
    }

}
