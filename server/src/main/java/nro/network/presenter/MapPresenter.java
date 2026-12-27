package nro.network.presenter;


import org.slf4j.LoggerFactory;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import nro.app.Client;
import nro.app.Manager;
import nro.consts.ConstAchievement;
import nro.consts.ConstNpc;
import nro.consts.ConstPlayer;
import nro.data.DataGame;
import nro.db.repository.common.AccountRepository;
import nro.db.repository.server.PlayerRepository;
import nro.domain.boss.BossData;
import nro.domain.boss.training.NhanBan;
import nro.domain.boss.training.TrainingBoss;
import nro.domain.bot.BotAttackplayer;
import nro.domain.common.Service;
import nro.domain.dungeon.MyClanTopBanDoKhoBau;
import nro.domain.dungeon.TopBanDoKhoBau;
import nro.domain.dungeon.TopConDuongRanDoc;
import nro.domain.dungeon.TopKhiGasHuyDiet;
import nro.domain.item.Item.ItemOption;
import nro.domain.item.Item;
import nro.domain.player.AchievementService;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.PlayerService;
import nro.domain.player.system.Template.Part;
import nro.domain.pvp.TOP;
import nro.domain.skill.EffectSkillService;
import nro.domain.skill.Skill;
import nro.domain.skill.SkillService;
import nro.domain.world.map.ChangeMapService;
import nro.domain.world.map.ItemMap;
import nro.domain.world.map.MaBuHold;
import nro.domain.world.map.MapService;
import nro.domain.world.map.Zone;
import nro.domain.world.mob.Mob;
import nro.domain.world.mob.bigboss.GauTuongCuop;
import nro.domain.world.npc.NonInteractiveNPC;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcService;
import nro.domain.world.npc.SubMenuService;
import nro.domain.world.npc.scripts.DuaHau;
import nro.network.Message;
import nro.network.MySession;
import nro.utils.FileIO;
import nro.utils.Functions;
import nro.utils.Logger;
import nro.utils.PasswordUtil;
import nro.utils.TimeUtil;
import nro.utils.Util;

public class MapPresenter {
    private static final MapPresenter INSTANCE = new MapPresenter();

    public static MapPresenter gI() {
        return INSTANCE;
    }

    public void clearMap(Player player) {
        Message msg;
        try {
            msg = new Message(-22);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        }
    }

    public Npc getNpc(Player player) {
        Npc closestNpc = null;
        double closestDistance = Double.MAX_VALUE;
        for (Npc npc : player.zone.map.npcs) {
            double distance = Util.getDistance(player, npc);
            if (distance <= 150 && distance < closestDistance) {
                closestDistance = distance;
                closestNpc = npc;
            }
        }
        return closestNpc;
    }

    public void attackMob(Player pl, int mobId, boolean isMobMe, int masterId) {
        if (pl != null && pl.zone != null) {
            if (!isMobMe) {
                for (Mob mob : pl.zone.mobs) {
                    if (mob.id == mobId) {
                        SkillService.gI().useSkill(pl, null, mob, -1, null);
                        break;
                    }
                }
            } else {
                Player plAtt = pl.zone.getPlayerInMap(masterId);
                if (plAtt != null && SkillService.gI().canAttackPlayer(pl, plAtt)) {
                    Mob mob = plAtt.mobMe;
                    if (mob != null) {
                        mob.injured(pl, pl.nPoint.getDameAttack(false), true);
                    }
                }
            }
        }
    }

    public void setPos(Player player, int x, int y) {
        player.location.x = x;
        player.location.y = y;
        Message msg;
        try {
            msg = new Message(123);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
            msg.writer().writeByte(1);
            Service.gI().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        }
    }

    public void setPos2(Player player, int x, int y) {
        Message msg;
        try {
            msg = new Message(123);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
            msg.writer().writeByte(1);
            Service.gI().sendMessAnotherNotMeInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        }
    }

    public void setPos0(Player player, int x, int y) {
        player.location.x = x;
        player.location.y = y;
        Message msg;
        try {
            msg = new Message(123);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
            msg.writer().writeByte(0);
            Service.gI().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        }
    }

    public void dropSatellite(Player pl, Item item, Zone map, int x, int y) {
        ItemMap itemMap = new ItemMap(map, item.template, item.quantity, x, y, pl.id);
        itemMap.options = item.itemOptions;
        if (pl.clan != null) {
            itemMap.clanId = pl.clan.id;
        }
        map.addItem(itemMap);
        Message msg = null;
        try {
            msg = new Message(68);
            msg.writer().writeShort(itemMap.itemMapId);
            msg.writer().writeShort(itemMap.itemTemplate.id);
            msg.writer().writeShort(itemMap.x);
            msg.writer().writeShort(itemMap.y);
            msg.writer().writeInt(-2);
            msg.writer().writeShort(200);
            Service.gI().sendMessAllPlayerInMap(map, msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    public void Send_Body_Mob(Mob mob, int type, int idIcon) {
        Message msg = null;
        try {
            msg = new Message(-112);
            msg.writer().writeByte(type);
            msg.writer().writeByte(mob.id);
            if (type == 1) {
                msg.writer().writeShort(idIcon);//set body
            }
            Service.gI().sendMessAllPlayerInMap(mob.zone, msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    public void exitMap(Player player, long playerExitMapId) {
        Message msg;
        try {
            msg = new Message(-6);
            msg.writer().writeInt((int) playerExitMapId);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void sendBigBoss(Zone zone, int action, int size, int id, long dame) {
        Message msg = null;
        try {
            msg = new Message(102);
            msg.writer().writeByte(action);
            if (action != 6 && action != 7) {
                msg.writer().writeByte(size); // SIZE PLAYER ATTACK
                msg.writer().writeInt(id); // PLAYER ID
                msg.writer().writeInt(Util.maxIntValue(dame)); // DAME
            }
            Service.gI().sendMessAllPlayerInMap(zone, msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendBigBoss2(Zone zone, int action, Mob bigboss) {
        Message msg = null;
        try {
            msg = new Message(101);
            msg.writer().writeByte(action);
            msg.writer().writeShort(bigboss.location.x);
            msg.writer().writeShort(bigboss.location.y);
            Service.gI().sendMessAllPlayerInMap(zone, msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendBigBoss2(Player player, int action, Mob bigboss) {
        Message msg = null;
        try {
            msg = new Message(101);
            msg.writer().writeByte(action);
            msg.writer().writeShort(bigboss.location.x);
            msg.writer().writeShort(bigboss.location.y);
            player.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendHideNpc(Player player, int npcId, boolean isHide) {
        Message msg;
        try {
            msg = new Message(-73);
            msg.writer().writeByte(npcId);
            msg.writer().writeByte(isHide ? 0 : 1);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        }
    }

    public void moveFast(Player pl, int x, int y) {
        Message msg;
        try {
            msg = new Message(58);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
            msg.writer().writeInt((int) pl.id);
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        }
    }

    public void loadMob(Player p, GauTuongCuop gauTuong) {
        try {
            Message msg = new Message(-13);
            msg.writer().writeByte(5);
            msg.writer().writeByte(1);
            msg.writer().writeShort(gauTuong.id);
            msg.writer().writeByte(gauTuong.tempId);
            msg.writer().writeByte(gauTuong.status);
            msg.writer().writeShort(gauTuong.location.x);
            msg.writer().writeShort(gauTuong.location.y);
            msg.writer().writeInt(Util.maxIntValue(gauTuong.point.gethp()));
            msg.writer().writeInt(Util.maxIntValue(gauTuong.point.getHpFull()));
            msg.writer().writeByte(0);
            msg.writer().writeInt(gauTuong.level);
            msg.writer().writeBoolean(true);
            msg.writer().writeByte(gauTuong.type);
            p.session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(MapPresenter.class).error("Unhandled exception", e);
        }
    }

}
