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

public class EffectPresenter {
    private static final EffectPresenter INSTANCE = new EffectPresenter();

    public static EffectPresenter gI() {
        return INSTANCE;
    }

    public void SendImgSkill9(short SkillId, int IdAnhSKill) {
        Message msg = new Message(62);
        DataOutputStream ds = msg.writer();
        try {
            ds.writeShort(SkillId);
            ds.writeByte(1);
            ds.writeByte(IdAnhSKill);
            ds.flush();
            Service.gI().sendMessAllPlayer(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public void sendPetFollow(Player player, short smallId) {
        Message msg;
        try {
            msg = new Message(31);
            msg.writer().writeInt((int) player.id);
            if (smallId == 0) {
                msg.writer().writeByte(0);
            } else {
                msg.writer().writeByte(1);
                msg.writer().writeShort(smallId);
                msg.writer().writeByte(1);
                int[] fr = new int[]{0, 1, 2, 3, 4, 5, 6, 7};
                msg.writer().writeByte(fr.length);
                for (int i = 0; i < fr.length; i++) {
                    msg.writer().writeByte(fr[i]);
                }
                msg.writer().writeShort(smallId == 15067 ? 65 : 75);
                msg.writer().writeShort(smallId == 15067 ? 65 : 75);
            }
            Service.gI().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendChibi(Player player) {
        short smallId = (short) (player.effectSkill.isChibi ? player.typeChibi + 5000 : 0);
        if (!player.effectSkill.isChibi) {
            sendPetFollow(player, smallId);
            return;
        }
        Message msg;
        try {
            msg = new Message(31);
            msg.writer().writeInt((int) player.id);
            if (smallId == 0) {
                msg.writer().writeByte(0);
            } else {
                msg.writer().writeByte(1);
                msg.writer().writeShort(smallId);
                msg.writer().writeByte(1);
                int[] fr = new int[]{0, 1, 2};
                msg.writer().writeByte(fr.length);
                for (int i = 0; i < fr.length; i++) {
                    msg.writer().writeByte(fr[i]);
                }
                msg.writer().writeShort(32);
                msg.writer().writeShort(32);
            }
            Service.gI().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendChibiFollowToMe(Player me, Player pl) {
        short smallId = (short) (pl.effectSkill.isChibi ? pl.typeChibi + 5000 : 0);
        Message msg;
        try {
            msg = new Message(31);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeByte(1);
            msg.writer().writeShort(smallId);
            msg.writer().writeByte(1);
            int[] fr = new int[]{0, 1, 2};
            msg.writer().writeByte(fr.length);
            for (int i = 0; i < fr.length; i++) {
                msg.writer().writeByte(fr[i]);
            }
            msg.writer().writeShort(32);
            msg.writer().writeShort(32);
            me.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendLuckyMouse(Player player, boolean active) {
        if (player == null || player.zone == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(31);
            msg.writer().writeInt((int) player.id);
            if (active) {
                msg.writer().writeByte(1);
                msg.writer().writeShort(7094);
                msg.writer().writeByte(1);
                int[] fr = new int[]{0, 1, 2};
                msg.writer().writeByte(fr.length);
                for (int i = 0; i < fr.length; i++) {
                    msg.writer().writeByte(fr[i]);
                }
                msg.writer().writeShort(32);
                msg.writer().writeShort(32);
            } else {
                msg.writer().writeByte(2);
            }
            Service.gI().sendMessAllPlayerInMap(player, msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendLuckyMouseToMe(Player me, Player pl) {
        if (me == null || pl == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(31);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeByte(1);
            msg.writer().writeShort(7094);
            msg.writer().writeByte(1);
            int[] fr = new int[]{0, 1, 2};
            msg.writer().writeByte(fr.length);
            for (int i = 0; i < fr.length; i++) {
                msg.writer().writeByte(fr[i]);
            }
            msg.writer().writeShort(32);
            msg.writer().writeShort(32);
            me.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void Transport(Player pl) {
        Message msg = null;
        try {
            msg = new Message(-105);
            msg.writer().writeShort(pl.maxTime);
            msg.writer().writeByte(pl.type);
            pl.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void Transport(Player pl, int type) {
        Message msg = null;
        try {
            msg = new Message(-105);
            msg.writer().writeShort(pl.maxTime);
            msg.writer().writeByte(type);
            pl.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void releaseCooldownSkill(Player pl) {
        Message msg;
        try {
            msg = new Message(-94);
            for (Skill skill : pl.playerSkill.skills) {
                msg.writer().writeShort(skill.skillId);
                skill.lastTimeUseThisSkill = System.currentTimeMillis() - skill.coolDown;
                int leftTime = 0;
                msg.writer().writeInt(leftTime);
            }
            pl.sendMessage(msg);
            pl.nPoint.setMp(pl.nPoint.mpMax);
            PlayerService.gI().sendInfoHpMpMoney(pl);
            msg.cleanup();

        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendTimeSkill(Player pl) {
        Message msg;
        try {
            msg = new Message(-94);
            for (Skill skill : pl.playerSkill.skills) {
                msg.writer().writeShort(skill.skillId);
                long rawTimeLeft = skill.lastTimeUseThisSkill + skill.coolDown - System.currentTimeMillis();
                int timeLeft = (int) Math.max(0L, Math.min(rawTimeLeft, skill.coolDown));
                msg.writer().writeInt(timeLeft);
            }
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendTimeSkill(Player pl, Skill skill) {
        Message msg;
        try {
            msg = new Message(-94);
            msg.writer().writeShort(skill.skillId);
            long rawTimeLeft = skill.lastTimeUseThisSkill + skill.coolDown - System.currentTimeMillis();
            int timeLeft = (int) Math.max(0L, Math.min(rawTimeLeft, skill.coolDown));
            msg.writer().writeInt(timeLeft);
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void releaseCooldownSkill(Player pl, Skill skill) {
        Message msg;
        try {
            msg = new Message(-94);
            msg.writer().writeShort(skill.skillId);
            skill.lastTimeUseThisSkill = System.currentTimeMillis() - skill.coolDown;
            int leftTime = 0;
            msg.writer().writeInt(leftTime);
            pl.sendMessage(msg);
            pl.nPoint.setMp(pl.nPoint.mpMax);
            PlayerService.gI().sendInfoHpMpMoney(pl);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    private static final int[] BODY_EFFECT_SLOTS = {10, 13, 15};

    public static int resolveBodyEffectLayer(int slot, int idEff) {
        if (slot == 10) {
            return 5;
        }
        if (slot == 13) {
            return 6;
        }
        return idEff >= 201 ? -1 : 1;
    }

    public void sendEffPlayer(Player pl, Player plReceive, int idEff, int layer, int loop, int loopCount) {
        sendEffPlayer(pl, plReceive, idEff, layer, loop, loopCount, 1);
    }

    public void sendEffPlayer(Player pl, Player plReceive, int idEff, int layer, int loop, int loopCount, int isStand) {
        if (pl == null || plReceive == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-128);
            msg.writer().writeByte(0);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeShort(idEff);
            msg.writer().writeByte(layer);
            msg.writer().writeByte(loop);
            msg.writer().writeShort(loopCount);
            msg.writer().writeByte(isStand);
            plReceive.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendEffAllPlayer(Player pl, int idEff, int layer, int loop, int loopCount) {
        sendEffAllPlayer(pl, idEff, layer, loop, loopCount, 1);
    }

    public void sendEffAllPlayer(Player pl, int idEff, int layer, int loop, int loopCount, int isStand) {
        if (pl == null || pl.zone == null) {
            return;
        }
        try {
            Message msg = new Message(-128);
            msg.writer().writeByte(0);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeShort(idEff);
            msg.writer().writeByte(layer);
            msg.writer().writeByte(loop);
            msg.writer().writeShort(loopCount);
            msg.writer().writeByte(isStand);
            Service.gI().sendMessAllPlayerInMap(pl.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendEffCaiTrang(Player pl, int costumeId) {
        int headEffId = -1;
        int bodyEffId = -1;
        int legEffId = -1;

        switch (costumeId) {
            case 1794:
                headEffId = 281;
                bodyEffId = 282;
                legEffId = 283;
                break;
            default:
                return;
        }

        int[] effIds = {headEffId, bodyEffId, legEffId};

        try {
            for (int i = 0; i < effIds.length; i++) {
                if (effIds[i] == -1) {
                    continue;
                }
                Message msg = new Message(-128);
                msg.writer().writeByte(0); // type effect
                msg.writer().writeInt((int) pl.id); // player id
                msg.writer().writeShort(effIds[i]); // id eff
                msg.writer().writeByte(i); // 0: head, 1: body, 2: leg
                msg.writer().writeByte(0); // loop
                msg.writer().writeShort(0); // loopCount
                msg.writer().writeByte(0); // reserved
                Service.gI().sendMessAllPlayerInMap(pl.zone, msg);
                msg.cleanup();
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void removeEffAllPlayer(Player pl) {
        if (pl == null || pl.zone == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-128);
            msg.writer().writeByte(2);
            msg.writer().writeInt((int) pl.id);
            Service.gI().sendMessAllPlayerInMap(pl.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void removeEffPlayer(Player pl, int idEff) {
        if (pl == null || pl.zone == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-128);
            msg.writer().writeByte(1);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeShort(idEff);
            Service.gI().sendMessAllPlayerInMap(pl.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendBodyEquipmentEffects(Player pl, Player plReceive) {
        if (pl == null || !pl.isPl() || pl.inventory == null || pl.inventory.itemsBody == null) {
            return;
        }
        if (plReceive == null && pl.zone == null) {
            return;
        }
        List<Item> body = pl.inventory.itemsBody;
        for (int slot : BODY_EFFECT_SLOTS) {
            if (slot >= body.size()) {
                continue;
            }
            Item item = body.get(slot);
            if (item != null && item.isNotNullItem() && item.template != null && item.template.part > 0) {
                int idEff = item.template.part;
                int layer = resolveBodyEffectLayer(slot, idEff);
                if (plReceive == null) {
                    sendEffAllPlayer(pl, idEff, layer, -1, 1, 1);
                } else {
                    sendEffPlayer(pl, plReceive, idEff, layer, -1, 1, 1);
                }
            }
        }
    }

    public void sendEffPlayer(Player pl) {
        if (pl == null || !pl.isPl()) {
            return;
        }
        if (pl.setClothes != null) {
            if (pl.setClothes.songoku >= 5
                    || pl.setClothes.kaioken >= 5
                    || pl.setClothes.kirin >= 5
                    || pl.setClothes.thienXinHang >= 5) {
                Service.gI().sendEffAllPlayer(pl, 1200, 1, -1, 1);
            } else if (pl.setClothes.ocTieu >= 5
                    || pl.setClothes.pikkoroDaimao >= 5
                    || pl.setClothes.picolo >= 5) {
                Service.gI().sendEffAllPlayer(pl, 10277, 1, -1, 1);
            } else if (pl.setClothes.kakarot >= 5
                    || pl.setClothes.nappa >= 5
                    || pl.setClothes.cadic >= 5) {
                Service.gI().sendEffAllPlayer(pl, 1202, 1, -1, 1);
            }
        }
        sendBodyEquipmentEffects(pl, null);
    }

    public void sendEffAllPlayerMapToMe(Player pl) {
        if (pl == null || pl.zone == null) {
            return;
        }
        try {
            for (Player plM : pl.zone.getPlayers()) {
                if (plM != null && plM.isPl()) {
                    sendBodyEquipmentEffects(plM, pl);
                }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendEffMabuHoldAllPlayerMapToMe(Player pl) {
        if (pl == null || pl.zone == null) {
            return;
        }
        for (Player plM : pl.zone.getPlayers()) {
            if (plM.isPl()) {
                if (plM.maBuHold != null) {
                    Service.gI().sendMabuHoldToMe(plM, pl, 1, (short) plM.maBuHold.x, (short) plM.maBuHold.y);
                }
            }
        }
    }

    public void sendEffMabuEat(Player player, Player plTarget) {
        Message msg;
        try {
            msg = new Message(52);
            msg.writer().writeByte(2);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeInt((int) plTarget.id);
            Service.gI().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendMabuAttackSkill(Player player) {
        Message msg;
        try {
            int skillId[] = {0, 1, 3};
            int skill = skillId[Util.nextInt(3)];
            if (Util.isTrue(1, 10)) {
                skill = 2;
            }
            msg = new Message(51);
            msg.writer().writeInt((int) player.id); // charid
            msg.writer().writeByte(skill); // skill id 0 1 2 3
            msg.writer().writeShort(player.location.x); // x
            msg.writer().writeShort(player.location.y); // y
            msg.writer().writeByte(player.zone.getNotBosses().size()); // số player
            for (Player plM : player.zone.getNotBosses()) {
                msg.writer().writeInt((int) plM.id);
                long damage = plM.injured(player, player.nPoint.dame + plM.nPoint.hp / 10, true, false);
                msg.writer().writeInt(Util.maxIntValue(damage));
            }
            Service.gI().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

    public void LogicEffect(Player pl, int id, int layer, int loop, int loopcount, int stand, int times) {
        try {
            // Gửi hiệu ứng
            Message msg = new Message(-128);
            msg.writer().writeByte(0);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeShort(id);
            msg.writer().writeByte(layer);
            msg.writer().writeByte(loop);
            msg.writer().writeShort(loopcount);
            msg.writer().writeByte(stand);

            Service.gI().sendMessAllPlayerInMap(pl.zone, msg);
            ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
            scheduler.schedule(() -> Service.gI().removeEffectChar(pl, id), times, TimeUnit.MILLISECONDS);
        } catch (IOException e) {
            LoggerFactory.getLogger(EffectPresenter.class).error("Unhandled exception", e);
        }
    }

}
