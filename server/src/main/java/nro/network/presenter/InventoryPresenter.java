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

public class InventoryPresenter {
    private static final InventoryPresenter INSTANCE = new InventoryPresenter();

    public static InventoryPresenter gI() {
        return INSTANCE;
    }

    public void Send_Caitrang(Player player) {
        if (player != null) {
            Message msg;
            try {
                msg = new Message(-90);
                msg.writer().writeByte(1);// check type
                msg.writer().writeInt((int) player.id); //id player
                short head = player.getHead();
                short body = player.getBody();
                short leg = player.getLeg();

                msg.writer().writeShort(head);//set head
                msg.writer().writeShort(body);//setbody
                msg.writer().writeShort(leg);//set leg
                msg.writer().writeByte(player.effectSkill.isMonkey ? 1 : 0);//set khỉ
                Service.gI().sendMessAllPlayerInMap(player, msg);
                msg.cleanup();
            } catch (Exception e) {
                LoggerFactory.getLogger(InventoryPresenter.class).error("Unhandled exception", e);
            }
        }
    }

    public void sendFlagBag(Player pl) {
        Message msg;
        try {
            msg = new Message(-64);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeByte(pl.getFlagBag());
            Service.gI().sendMessAllPlayerInMap(pl, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(InventoryPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendMoney(Player pl) {
        Message msg;
        try {
            msg = new Message(6);
            if (pl.getSession().version >= 214) {
                msg.writer().writeLong(pl.inventory.gold);
            } else {
                msg.writer().writeInt((int) pl.inventory.gold);
            }
            msg.writer().writeInt(pl.inventory.gem);
            msg.writer().writeInt(pl.inventory.ruby);
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(InventoryPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendToAntherMePickItem(Player player, int itemMapId) {
        Message msg;
        try {
            msg = new Message(-19);
            msg.writer().writeShort(itemMapId);
            msg.writer().writeInt((int) player.id);
            Service.gI().sendMessAnotherNotMeInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(InventoryPresenter.class).error("Unhandled exception", e);

        }
    }

    public void dropItemMap(Zone zone, ItemMap item) {
        Message msg;
        try {
            msg = new Message(68);
            msg.writer().writeShort(item.itemMapId);
            msg.writer().writeShort(item.itemTemplate.id);
            msg.writer().writeShort(item.x);
            msg.writer().writeShort(item.y);
            msg.writer().writeInt(3);//
            Service.gI().sendMessAllPlayerInMap(zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(InventoryPresenter.class).error("Unhandled exception", e);
        }
    }

    public void dropItemMapForMe(Player player, ItemMap item) {
        Message msg;
        try {
            msg = new Message(68);
            msg.writer().writeShort(item.itemMapId);
            msg.writer().writeShort(item.itemTemplate.id);
            msg.writer().writeShort(item.x);
            msg.writer().writeShort(item.y);
            msg.writer().writeInt(3);//
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void stealMoney(Player pl, int stealMoney) {//danh cho boss an trom
        Message msg;
        try {
            msg = new Message(95);
            msg.writer().writeInt(stealMoney);
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(InventoryPresenter.class).error("Unhandled exception", e);
        }
    }

}
