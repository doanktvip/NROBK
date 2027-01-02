package nro.domain.world.map;

import java.util.ArrayList;
import java.util.List;
import nro.consts.ConstItem;
import nro.consts.ConstMob;
import nro.consts.MapType;
import nro.domain.boss.Boss;
import nro.domain.boss.BossID;
import nro.domain.boss.training.TrainingBoss;
import nro.domain.common.Service;
import nro.domain.player.Player;
import nro.domain.world.mob.Mob;
import nro.domain.world.npc.NonInteractiveNPC;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcManager;
import nro.network.Message;
import nro.utils.FileIO;
import nro.utils.Logger;
import org.slf4j.LoggerFactory;

/**
 * Binary packet serializers for {@link Zone} map entry, player visibility sync, and big-boss state.
 */
public final class ZonePacketWriter {

    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger(ZonePacketWriter.class);

    private ZonePacketWriter() {
    }

    public static void loadMeToAnother(Zone zone, Player player) {
        try {
            if (player.zone != null) {
                if (zone.map.mapId == 164) {
                    return;
                }

                if (zone.map.mapType == MapType.OFFLINE) {
                    if (player instanceof TrainingBoss || player instanceof NonInteractiveNPC) {
                        for (int i = zone.players.size() - 1; i >= 0; i--) {
                            Player pl = zone.players.get(i);
                            if (!player.equals(pl)
                                    && (player instanceof NonInteractiveNPC
                                    || ((TrainingBoss) player).playerAtt.equals(pl))) {
                                infoPlayer(zone, pl, player);
                            }
                        }
                    }
                } else {
                    for (int i = zone.players.size() - 1; i >= 0; i--) {
                        Player pl = zone.players.get(i);
                        if (!player.equals(pl)) {
                            infoPlayer(zone, pl, player);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(ZonePacketWriter.class, e, "loadMeToAnother error");
        }
    }

    public static void loadAnotherToMe(Zone zone, Player player) {
        try {
            if (zone.map.mapId == 164) {
                return;
            }

            List<Player> humanoids = zone.getHumanoids();
            if (zone.map.mapType == MapType.OFFLINE) {
                for (int i = humanoids.size() - 1; i >= 0; i--) {
                    Player pl = humanoids.get(i);
                    if (pl != null && (pl instanceof NonInteractiveNPC
                            || pl instanceof TrainingBoss && ((TrainingBoss) pl).playerAtt.equals(player))) {
                        infoPlayer(zone, player, pl);
                    }
                }
            } else {
                for (int i = humanoids.size() - 1; i >= 0; i--) {
                    Player pl = humanoids.get(i);
                    if (pl != null && !player.equals(pl)) {
                        infoPlayer(zone, player, pl);
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(ZonePacketWriter.class, e, "loadAnotherToMe error");
        }
    }

    public static void loadBoss(Zone zone, Boss boss) {
        try {
            List<Player> bosses = zone.getBosses();
            if (zone.map.mapType == MapType.OFFLINE) {
                for (Player pl : bosses) {
                    if (!boss.equals(pl) && !pl.isPl() && !pl.isPet && !pl.isNewPet) {
                        infoPlayer(zone, boss, pl);
                        infoPlayer(zone, pl, boss);
                    }
                }
            } else {
                for (Player pl : bosses) {
                    if (!boss.equals(pl)) {
                        infoPlayer(zone, boss, pl);
                        infoPlayer(zone, pl, boss);
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(ZonePacketWriter.class, e, "loadBoss error");
        }
    }

    public static void infoPlayer(Zone zone, Player plReceive, Player plInfo) {
        Message msg;
        try {
            msg = new Message(-5);
            msg.writer().writeInt((int) plInfo.id);
            if (plInfo.clan != null) {
                msg.writer().writeInt(plInfo.clan.id);
            } else if (plInfo.isBoss && (plInfo.id == BossID.MABU || plInfo.id == BossID.SUPERBU)) {
                msg.writer().writeInt(-100);
            } else if (plInfo.isCopy) {
                msg.writer().writeInt(-2);
            } else {
                msg.writer().writeInt(-1);
            }
            msg.writer().writeByte(Service.gI().getCurrLevel(plInfo));
            msg.writer().writeBoolean(false);
            msg.writer().writeByte(plInfo.typePk);
            msg.writer().writeByte(plInfo.gender);
            msg.writer().writeByte(plInfo.gender);
            msg.writer().writeShort(plInfo.getHead());
            msg.writer().writeUTF(Service.gI().name(plInfo));
            msg.writer().writeLong(plInfo.nPoint.hp);
            msg.writer().writeLong(plInfo.nPoint.hpMax);
            msg.writer().writeShort(plInfo.getBody());
            msg.writer().writeShort(plInfo.getLeg());
            int flagbag = plInfo.getFlagBag();
            if (plReceive.isPl() && plReceive.getSession() != null && plReceive.getSession().version >= 220) {
                switch (flagbag) {
                    case 83:
                        flagbag = 205;
                        break;
                }
            }
            msg.writer().writeByte(flagbag); //bag
            msg.writer().writeByte(-1);
            msg.writer().writeShort(plInfo.location.x);
            msg.writer().writeShort(plInfo.location.y);
            msg.writer().writeShort(0); // effbuffhp
            msg.writer().writeShort(0); // effbuffmp

            msg.writer().writeByte(0); // num eff

            //byte templateId, int timeStart, int timeLenght, short param
            msg.writer().writeByte(plInfo.idMark.getIdSpaceShip());

            msg.writer().writeByte(plInfo.effectSkill != null && plInfo.effectSkill.isMonkey ? 1 : 0);
            msg.writer().writeShort(plInfo.getMount());
            msg.writer().writeByte(plInfo.cFlag);

            msg.writer().writeByte(0);
            msg.writer().writeShort(plInfo.getAura()); //idauraeff
            msg.writer().writeByte(plInfo.getEffFront()); //seteff
            msg.writer().writeShort(plInfo.getHat()); //id hat

            plReceive.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LOG.error("infoPlayer packet -5 error", e);
        }
        Service.gI().sendFlagPlayerToMe(plReceive, plInfo);
        try {
            if (plInfo.isPl()) {
                if (plInfo.effectSkill != null && plInfo.effectSkill.isChibi) {
                    Service.gI().sendChibiFollowToMe(plReceive, plInfo);
                }
                if (plInfo.itemTime != null && plInfo.itemTime.hasBuff(ConstItem.TUI_CHUOT_PHAT_TAI)) {
                    Service.gI().sendLuckyMouseToMe(plReceive, plInfo);
                }
            }
        } catch (Exception e) {
            LOG.error("infoPlayer follow sync error", e);
        }

        try {
            if (plInfo.isDie()) {
                msg = new Message(-8);
                msg.writer().writeInt((int) plInfo.id);
                msg.writer().writeByte(0);
                msg.writer().writeShort(plInfo.location.x);
                msg.writer().writeShort(plInfo.location.y);
                plReceive.sendMessage(msg);
                msg.cleanup();
            }
        } catch (Exception e) {
            LOG.error("infoPlayer dead state packet -8 error", e);
        }
    }

    public static void mapInfo(Zone zone, Player pl) {
        Message msg;
        try {
            msg = new Message(-24);
            msg.writer().writeByte(zone.map.mapId);
            msg.writer().writeByte(zone.map.planetId);
            msg.writer().writeByte(zone.map.tileId);
            msg.writer().writeByte(zone.map.bgId);
            msg.writer().writeByte(zone.map.type);
            msg.writer().writeUTF(zone.map.mapName);
            msg.writer().writeByte(zone.zoneId);

            msg.writer().writeShort(pl.location.x);
            msg.writer().writeShort(pl.location.y);

            // waypoint
            try {
                List<WayPoint> wayPoints = new ArrayList<>();
                for (WayPoint wp : zone.map.wayPoints) {
                    if (wp != null && wp.isActiveForEvent()) {
                        wayPoints.add(wp);
                    }
                }
                msg.writer().writeByte(wayPoints.size());
                for (WayPoint wp : wayPoints) {
                    msg.writer().writeShort(wp.minX);
                    msg.writer().writeShort(wp.minY);
                    msg.writer().writeShort(wp.maxX);
                    msg.writer().writeShort(wp.maxY);
                    msg.writer().writeBoolean(wp.isEnter);
                    msg.writer().writeBoolean(wp.isOffline);
                    msg.writer().writeUTF(wp.name);
                }
            } catch (Exception e) {
                LOG.warn("mapInfo waypoint write error mapId={}", zone.map.mapId, e);
                msg.writer().writeByte(0);
            }

            // mob
            try {
                List<Mob> mobs = new ArrayList<>();
                for (Mob mob : zone.mobs) {
                    if (mob.isBigBoss() && mob.tempId != 70 && mob.isDie()) {
                        continue;
                    }
                    mobs.add(mob);
                }
                msg.writer().writeByte(mobs.size());
                for (Mob mob : mobs) {
                    msg.writer().writeBoolean(false); //is disable
                    msg.writer().writeBoolean(false); //is dont move
                    msg.writer().writeBoolean(false); //is fire
                    msg.writer().writeBoolean(false); //is ice
                    msg.writer().writeBoolean(false); //is wind
                    msg.writer().writeByte(mob.tempId);
                    msg.writer().writeByte(0); // sys
                    msg.writer().writeLong(mob.point.gethp());
                    msg.writer().writeByte(mob.level);
                    msg.writer().writeLong(mob.point.getHpFull());
                    msg.writer().writeShort(mob.location.x);
                    msg.writer().writeShort(mob.location.y);
                    msg.writer().writeByte(mob.status);
                    msg.writer().writeByte(mob.lvMob);
                    msg.writer().writeBoolean(mob.tempId == ConstMob.GAU_TUONG_CUOP
                            || (mob.tempId >= ConstMob.VOI_CHIN_NGA && mob.tempId <= ConstMob.PIANO)); //is bigboss
                }
            } catch (Exception e) {
                LOG.warn("mapInfo mob write error mapId={}", zone.map.mapId, e);
                msg.writer().writeByte(0);
            }

            msg.writer().writeByte(0);

            // npc
            try {
                List<Npc> npcs = NpcManager.getNpcsByMapPlayer(pl);
                msg.writer().writeByte(npcs.size());
                for (Npc npc : npcs) {
                    msg.writer().writeByte(npc.status);
                    msg.writer().writeShort(npc.cx);
                    msg.writer().writeShort(npc.cy);
                    msg.writer().writeByte(npc.tempId);
                    msg.writer().writeShort(npc.avartar);
                }
            } catch (Exception e) {
                LOG.warn("mapInfo npc write error mapId={}", zone.map.mapId, e);
                msg.writer().writeByte(0);
            }

            // item
            try {
                List<ItemMap> itemsMap = zone.getItemMapsForPlayer(pl);
                msg.writer().writeByte(itemsMap.size());
                for (ItemMap it : itemsMap) {
                    msg.writer().writeShort(it.itemMapId);
                    msg.writer().writeShort(it.itemTemplate.id);
                    msg.writer().writeShort(it.x);
                    msg.writer().writeShort(it.y);
                    msg.writer().writeInt((int) it.playerId);
                }
            } catch (Exception e) {
                LOG.warn("mapInfo item write error mapId={}", zone.map.mapId, e);
                msg.writer().writeByte(0);
            }

            // bg item
            try {
                final byte[] bgItem = FileIO.readFile("data/map/item_bg_map_data/" + zone.map.mapId);
                msg.writer().write(bgItem);
            } catch (Exception e) {
                msg.writer().writeShort(0);
            }

            // eff item
            try {
                final byte[] effItem = FileIO.readFile("data/map/eff_map/" + zone.map.mapId);
                msg.writer().write(effItem);
            } catch (Exception e) {
                msg.writer().writeShort(0);
            }

            msg.writer().writeByte(zone.map.bgType);
            msg.writer().writeByte(pl.idMark.getIdSpaceShip());
            msg.writer().writeByte(zone.map.mapId == 148 ? 1 : 0);
            pl.sendMessage(msg);

            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(ZonePacketWriter.class, e, "mapInfo error");
        }
    }

    public static void sendBigBoss(Zone zone, Player player) {
        for (Mob mob : zone.mobs) {
            if (!mob.isDie() && mob.tempId == ConstMob.HIRUDEGARN) {
                if (mob.lvMob >= 1) {
                    Service.gI().sendBigBoss2(player, 6, mob);
                }
                if (mob.lvMob >= 2) {
                    Service.gI().sendBigBoss2(player, 5, mob);
                }
                break;
            }
        }
    }
}
