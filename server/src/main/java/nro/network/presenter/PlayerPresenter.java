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
import nro.db.repository.common.ItemRepository.CaptionTemplate;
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

public class PlayerPresenter {
    private static final PlayerPresenter INSTANCE = new PlayerPresenter();

    public static PlayerPresenter gI() {
        return INSTANCE;
    }

    public void sendBadgesPlayer(Player player, int sec, int idImg) {
        Message msg;
        try {
            msg = new Message(24);
            msg.writer().writeByte(2);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeByte(sec);
            msg.writer().writeShort(idImg);
            Service.gI().sendMessAllPlayerInMap(player, msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void showListTop(Player player, List<TOP> tops) {
        Message msg;
        try {
            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Bảng Xếp Hạng");
            msg.writer().writeByte(tops.size());

            for (int i = 0; i < tops.size(); i++) {
                TOP top = tops.get(i);
                Player pl = PlayerRepository.loadById(top.getId_player());

                if (pl == null) {
                    continue;
                }

                msg.writer().writeInt(i + 1);
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeShort(pl.getHead());
                if (player.getSession().version > 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(pl.getBody());
                msg.writer().writeShort(pl.getLeg());
                msg.writer().writeUTF(pl.name);
                msg.writer().writeUTF(top.getInfo1());
                msg.writer().writeUTF(top.getInfo2());
            }

            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void showListTopTraiDat(Player player, List<TOP> tops) {
        Message msg;
        try {
            List<TOP> filteredTops = new ArrayList<>();
            for (TOP top : tops) {
                Player pl = PlayerRepository.loadById(top.getId_player());
                if (pl != null && pl.gender == 0) {
                    filteredTops.add(top);
                }
            }

            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Bảng Xếp Hạng");
            msg.writer().writeByte(filteredTops.size());
            for (int i = 0; i < filteredTops.size(); i++) {
                TOP top = filteredTops.get(i);
                Player pl = PlayerRepository.loadById(top.getId_player());
                msg.writer().writeInt(i + 1);
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeShort(pl.getHead());
                if (player.getSession().version > 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(pl.getBody());
                msg.writer().writeShort(pl.getLeg());
                msg.writer().writeUTF(pl.name);
                msg.writer().writeUTF(top.getInfo1());
                msg.writer().writeUTF(top.getInfo2());
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void showListTopNamek(Player player, List<TOP> tops) {
        Message msg;
        try {
            List<TOP> filteredTops = new ArrayList<>();
            for (TOP top : tops) {
                Player pl = PlayerRepository.loadById(top.getId_player());
                if (pl != null && pl.gender == 1) {
                    filteredTops.add(top);
                }
            }

            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Bảng Xếp Hạng");
            msg.writer().writeByte(filteredTops.size());
            for (int i = 0; i < filteredTops.size(); i++) {
                TOP top = filteredTops.get(i);
                Player pl = PlayerRepository.loadById(top.getId_player());
                msg.writer().writeInt(i + 1);
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeShort(pl.getHead());
                if (player.getSession().version > 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(pl.getBody());
                msg.writer().writeShort(pl.getLeg());
                msg.writer().writeUTF(pl.name);
                msg.writer().writeUTF(top.getInfo1());
                msg.writer().writeUTF(top.getInfo2());
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void showListTopXayda(Player player, List<TOP> tops) {
        Message msg;
        try {
            List<TOP> filteredTops = new ArrayList<>();
            for (TOP top : tops) {
                Player pl = PlayerRepository.loadById(top.getId_player());
                if (pl != null && pl.gender == 2) {
                    filteredTops.add(top);
                }
            }

            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Bảng Xếp Hạng");
            msg.writer().writeByte(filteredTops.size());
            for (int i = 0; i < filteredTops.size(); i++) {
                TOP top = filteredTops.get(i);
                Player pl = PlayerRepository.loadById(top.getId_player());
                msg.writer().writeInt(i + 1);
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeShort(pl.getHead());
                if (player.getSession().version > 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(pl.getBody());
                msg.writer().writeShort(pl.getLeg());
                msg.writer().writeUTF(pl.name);
                msg.writer().writeUTF(top.getInfo1());
                msg.writer().writeUTF(top.getInfo2());
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void showTopClanBDKB(Player player) {
        TopBanDoKhoBau.getInstance().load();
        List<Player> list = TopBanDoKhoBau.getInstance().getList();
        Message msg = new Message(-96);
        try {
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Top Bang Hội");
            msg.writer().writeByte(list.size());
            for (int i = 0; i < list.size(); i++) {
                Player pl = list.get(i);
                msg.writer().writeInt(i + 1); // thứ hạng
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeShort(pl.getHead());
                if (player.getSession().version > 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(pl.getBody());
                msg.writer().writeShort(pl.getLeg());
                msg.writer().writeUTF(pl.nameClan);
                msg.writer().writeUTF("Lv: 0 (" + Util.convertSecondsToTime(0L) + ")");
                msg.writer().writeUTF("Bang chủ " + pl.name + "\n[" + Util.convertMilliseconds(0L) + "]");
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void showMyTopClanBDKB(Player player) {
        MyClanTopBanDoKhoBau.getInstance().load2(player.clan.getLeader().id);
        List<Player> list = MyClanTopBanDoKhoBau.getInstance().getList();
        Message msg = new Message(-96);
        try {
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Thành tích bang");
            msg.writer().writeByte(list.size());
            for (int i = 0; i < list.size(); i++) {
                Player pl = list.get(i);
                msg.writer().writeInt(i + 1);
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeShort(pl.getHead());
                if (player.getSession().version > 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(pl.getBody());
                msg.writer().writeShort(pl.getLeg());
                msg.writer().writeUTF(pl.nameClan);
                msg.writer().writeUTF("Lv: 0 (" + Util.convertSecondsToTime(0L) + ")");
                msg.writer().writeUTF("Bang chủ: " + pl.name + "\n[" + Util.convertMilliseconds(0L) + "]");
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void showTopClanKhiGas(Player player) {
        TopKhiGasHuyDiet.getInstance().load();
        List<Player> list = TopKhiGasHuyDiet.getInstance().getList();
        Message msg = new Message(-96);
        try {
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Top Bang Hội");
            msg.writer().writeByte(list.size());
            for (int i = 0; i < list.size(); i++) {
                Player pl = list.get(i);
                msg.writer().writeInt(i + 1); // thứ hạng
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeShort(pl.getHead());
                if (player.getSession().version > 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(pl.getBody());
                msg.writer().writeShort(pl.getLeg());
                msg.writer().writeUTF(pl.nameClan);
                msg.writer().writeUTF("Lv: 0 (" + Util.convertSecondsToTime(0L) + ")");
                msg.writer().writeUTF("Bang chủ " + pl.name + "\n[" + Util.convertMilliseconds(0L) + "]");
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void showTopClanCDRD(Player player) {
        TopConDuongRanDoc.getInstance().load();
        List<Player> list = TopConDuongRanDoc.getInstance().getList();
        Message msg = new Message(-96);
        try {
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Top Bang Hội");
            msg.writer().writeByte(list.size());
            for (int i = 0; i < list.size(); i++) {
                Player pl = list.get(i);
                msg.writer().writeInt(i + 1); // thứ hạng
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeShort(pl.getHead());
                if (player.getSession().version > 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(pl.getBody());
                msg.writer().writeShort(pl.getLeg());
                msg.writer().writeUTF(pl.nameClan);
                msg.writer().writeUTF("Lv: 0 (" + Util.convertSecondsToTime(0L) + ")");
                msg.writer().writeUTF("Bang chủ " + pl.name + "\n[" + Util.convertMilliseconds(0L) + "]");
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void Send_Info_NV(Player pl) {
        Message msg;
        try {
            msg = Service.gI().messageSubCommand((byte) 14);//Cập nhật máu
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeLong(pl.nPoint.hp);
            msg.writer().writeByte(0);//Hiệu ứng Ăn Đậu
            msg.writer().writeLong(pl.nPoint.hpMax);
            Service.gI().sendMessAnotherNotMeInMap(pl, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);

        }
    }

    public void Send_Info_NV_do_Injure(Player pl) {
        Message msg;
        try {
            msg = Service.gI().messageSubCommand((byte) 14);//Cập nhật máu
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeLong(pl.nPoint.hp);
            msg.writer().writeByte(2);
            msg.writer().writeLong(pl.nPoint.hpMax);
            Service.gI().sendMessAnotherNotMeInMap(pl, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);

        }
    }

    public void sendInfoPlayerEatPea(Player pl) {
        Message msg;
        try {
            msg = Service.gI().messageSubCommand((byte) 14);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeLong(pl.nPoint.hp);
            msg.writer().writeByte(1);
            msg.writer().writeLong(pl.nPoint.hpMax);
            Service.gI().sendMessAnotherNotMeInMap(pl, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);

        }
    }

    public void reload_HP_NV(Player pl) {
        Message msg = null;
        try {
            msg = Service.gI().messageSubCommand((byte) 9);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeLong(pl.nPoint.hp);
            msg.writer().writeLong(pl.nPoint.hpMax);
            Service.gI().sendMessAnotherNotMeInMap(pl, msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void resetPoint(Player player, int x, int y) {
        Message msg;
        try {
            player.location.x = x;
            player.location.y = y;
            msg = new Message(46);
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
            player.sendMessage(msg);
            msg.cleanup();

        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void point(Player player) {
        if (player == null || player.nPoint == null) {
            return;
        }
        player.nPoint.calPoint();
        Send_Info_NV(player);
        if (!player.isPet && !player.isBot && !player.isBoss && !player.isNewPet) {
            Message msg;
            try {
                msg = new Message(-42);
                msg.writer().writeLong(player.nPoint.hpg);
                msg.writer().writeLong(player.nPoint.mpg);
                msg.writer().writeLong(player.nPoint.dameg);
                msg.writer().writeLong(player.nPoint.hpMax);
                msg.writer().writeLong(player.nPoint.mpMax);
                msg.writer().writeLong(player.nPoint.hp);
                msg.writer().writeLong(player.nPoint.mp);
                msg.writer().writeByte(player.nPoint.speed);
                msg.writer().writeByte(20);
                msg.writer().writeByte(20);
                msg.writer().writeByte(1);
                msg.writer().writeLong(player.nPoint.dame);
                msg.writer().writeInt(player.nPoint.def);
                msg.writer().writeByte(player.nPoint.crit);
                msg.writer().writeLong(player.nPoint.tiemNang);
                msg.writer().writeShort(100);
                msg.writer().writeInt(player.nPoint.defg);
                msg.writer().writeByte(player.nPoint.critg);
                player.sendMessage(msg);
                msg.cleanup();
            } catch (Exception e) {
                Logger.logException(Service.class, e);
            }
        }
    }

    public void player(Player pl) {
        if (pl == null) {
            return;
        }
        Message msg;
        try {
            msg = Service.gI().messageSubCommand((byte) 0);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeByte(pl.playerTask.taskMain.id);
            msg.writer().writeByte(pl.gender);
            msg.writer().writeShort(pl.head);
            msg.writer().writeUTF(pl.name);
            msg.writer().writeByte(0); //cPK
            msg.writer().writeByte(pl.typePk);
            msg.writer().writeLong(pl.nPoint.power);
            msg.writer().writeShort(0);
            msg.writer().writeShort(0);
            msg.writer().writeByte(pl.gender);
            ArrayList<Skill> skills = (ArrayList<Skill>) pl.playerSkill.skills;
            msg.writer().writeByte(pl.playerSkill.getSizeSkill());
            for (Skill skill : skills) {
                if (skill.skillId != -1) {
                    msg.writer().writeShort(skill.skillId);
                }
            }
            if (pl.getSession().version >= 214) {
                msg.writer().writeLong(pl.inventory.gold);
            } else {
                msg.writer().writeInt((int) pl.inventory.gold);
            }
            msg.writer().writeInt(pl.inventory.ruby);
            msg.writer().writeInt(pl.inventory.gem);
            ArrayList<Item> itemsBody = (ArrayList<Item>) pl.inventory.itemsBody;
            msg.writer().writeByte(itemsBody.size());
            for (Item item : itemsBody) {
                if (!item.isNotNullItem()) {
                    msg.writer().writeShort(-1);
                } else {
                    msg.writer().writeShort(item.template.id);
                    msg.writer().writeInt(item.quantity);
                    msg.writer().writeUTF(item.getInfo());
                    msg.writer().writeUTF(item.getContent());
                    List<ItemOption> itemOptions = item.itemOptions;
                    msg.writer().writeByte(itemOptions.size());
                    for (ItemOption itemOption : itemOptions) {
                        msg.writer().writeByte(itemOption.optionTemplate.id);
                        msg.writer().writeInt(itemOption.param);
                    }
                }

            }
            ArrayList<Item> itemsBag = (ArrayList<Item>) pl.inventory.itemsBag;
            msg.writer().writeByte(itemsBag.size());
            for (int i = 0; i < itemsBag.size(); i++) {
                Item item = itemsBag.get(i);
                if (!item.isNotNullItem()) {
                    msg.writer().writeShort(-1);
                } else {
                    msg.writer().writeShort(item.template.id);
                    msg.writer().writeInt(item.quantity);
                    msg.writer().writeUTF(item.getInfo());
                    msg.writer().writeUTF(item.getContent());
                    List<ItemOption> itemOptions = item.itemOptions;
                    msg.writer().writeByte(itemOptions.size());
                    for (ItemOption itemOption : itemOptions) {
                        msg.writer().writeByte(itemOption.optionTemplate.id);
                        msg.writer().writeInt(itemOption.param);
                    }
                }

            }
            ArrayList<Item> itemsBox = (ArrayList<Item>) pl.inventory.itemsBox;
            msg.writer().writeByte(itemsBox.size());
            for (int i = 0; i < itemsBox.size(); i++) {
                Item item = itemsBox.get(i);
                if (!item.isNotNullItem()) {
                    msg.writer().writeShort(-1);
                } else {
                    msg.writer().writeShort(item.template.id);
                    msg.writer().writeInt(item.quantity);
                    msg.writer().writeUTF(item.getInfo());
                    msg.writer().writeUTF(item.getContent());
                    List<ItemOption> itemOptions = item.itemOptions;
                    msg.writer().writeByte(itemOptions.size());
                    for (ItemOption itemOption : itemOptions) {
                        msg.writer().writeByte(itemOption.optionTemplate.id);
                        msg.writer().writeInt(itemOption.param);
                    }
                }
            }
            DataGame.sendHeadAvatar(msg);
            msg.writer().writeShort(514);
            msg.writer().writeShort(515);
            msg.writer().writeShort(537);
            msg.writer().writeByte(pl.fusion.typeFusion != ConstPlayer.NON_FUSION ? 1 : 0);
            msg.writer().writeInt(pl.deltaTime);
            msg.writer().writeByte(pl.isNewMember ? 1 : 0);
            msg.writer().writeShort(pl.getAura());
            msg.writer().writeByte(pl.getEffFront());
            msg.writer().writeShort(pl.getHat());
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void addSMTN(Player player, byte type, long param, boolean isOri) {
        if (player.nPoint == null) {
            return;
        }

        if (player.isPet) {
            player.nPoint.powerUp(param);
            player.nPoint.tiemNangUp(param);

            Player master = ((Pet) player).master;

            long masterParam = (long) (param * 0.5);
            masterParam = master.nPoint.calSubTNSM(masterParam);

            long maxPower = master.nPoint.getPowerLimit();
            if (master.nPoint.power >= maxPower) {
                return;
            }
            if (master.nPoint.power + masterParam > maxPower) {
                masterParam = maxPower - master.nPoint.power;
            }

            master.nPoint.powerUp(masterParam);
            master.nPoint.tiemNangUp(masterParam);

            addSMTN(master, type, masterParam, true);

        } else if (player.isBot) {
            player.nPoint.power += param;
            player.nPoint.tiemNang += param;

        } else {
            long maxPower = player.nPoint.getPowerLimit();

            if (player.nPoint.power >= maxPower) {
                return;
            }
            if (player.nPoint.power + param > maxPower) {
                param = maxPower - player.nPoint.power;
                if (param <= 0) {
                    return;
                }
            }

            switch (type) {
                case 1:
                    player.nPoint.tiemNangUp(param);
                    break;
                case 2:
                    player.nPoint.powerUp(param);
                    player.nPoint.tiemNangUp(param);
                    break;
                default:
                    player.nPoint.powerUp(param);
                    break;
            }

            PlayerService.gI().sendTNSM(player, type, param);

            if (isOri && player.clan != null) {
                player.clan.addSMTNClan(player, param);
            }
        }
    }

    public int getCurrLevel(Player pl) {
        if (pl.nPoint == null) {
            return 0;
        }
        long sucmanh = pl.nPoint.power;
        List<CaptionTemplate> captions = Manager.CAPTIONS;
        if (!captions.isEmpty()) {
            int level = 0;
            for (int i = 1; i < captions.size(); i++) {
                if (sucmanh >= captions.get(i).power()) {
                    level = i;
                } else {
                    break;
                }
            }
            return level;
        }
        if (sucmanh < 3000) {
            return 0;
        } else if (sucmanh < 15000) {
            return 1;
        } else if (sucmanh < 40000) {
            return 2;
        } else if (sucmanh < 90000) {
            return 3;
        } else if (sucmanh < 170000) {
            return 4;
        } else if (sucmanh < 340000) {
            return 5;
        } else if (sucmanh < 700000) {
            return 6;
        } else if (sucmanh < 1500000) {
            return 7;
        } else if (sucmanh < 15000000) {
            return 8;
        } else if (sucmanh < 150000000) {
            return 9;
        } else if (sucmanh < 1500000000) {
            return 10;
        } else if (sucmanh < 5000000000L) {
            return 11;
        } else if (sucmanh < 10000000000L) {
            return 12;
        } else if (sucmanh < 40000000000L) {
            return 13;
        } else if (sucmanh < 50010000000L) {
            return 14;
        } else if (sucmanh < 60010000000L) {
            return 15;
        } else if (sucmanh < 70010000000L) {
            return 16;
        } else if (sucmanh < 80010000000L) {
            return 17;
        } else if (sucmanh < 90010000000L) {
            return 18;
        }
        return 19;
    }

    public void sendFlagPlayerToMe(Player me, Player pl) {
        Message msg;
        try {
            msg = new Message(-103);
            msg.writer().writeByte(2);
            msg.writer().writeByte(pl.cFlag);
            msg.writer().writeShort(Service.gI().flagIconId[pl.cFlag]);
            me.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void showInfoPet(Player pl) {
        if (pl != null && pl.pet != null) {
            Message msg;
            try {
                msg = new Message(-107);
                msg.writer().writeByte(2);
                msg.writer().writeShort(pl.pet.getAvatar());
                msg.writer().writeByte(pl.pet.inventory.itemsBody.size());

                for (Item item : pl.pet.inventory.itemsBody) {
                    if (!item.isNotNullItem()) {
                        msg.writer().writeShort(-1);
                    } else {
                        msg.writer().writeShort(item.template.id);
                        msg.writer().writeInt(item.quantity);
                        msg.writer().writeUTF(item.getInfo());
                        msg.writer().writeUTF(item.getContent());

                        int countOption = item.itemOptions.size();
                        msg.writer().writeByte(countOption);
                        for (ItemOption iop : item.itemOptions) {
                            msg.writer().writeByte(iop.optionTemplate.id);
                            msg.writer().writeInt(iop.param);
                        }
                    }
                }

                msg.writer().writeLong(pl.pet.nPoint.hp); //hp
                msg.writer().writeLong(pl.pet.nPoint.hpMax); //hpfull
                msg.writer().writeLong(pl.pet.nPoint.mp); //mp
                msg.writer().writeLong(pl.pet.nPoint.mpMax); //mpfull
                msg.writer().writeLong(pl.pet.nPoint.dame); //damefull
                msg.writer().writeUTF(pl.pet.name); //name
                msg.writer().writeUTF(Service.gI().getCurrStrLevel(pl.pet)); //curr level
                msg.writer().writeLong(pl.pet.nPoint.power); //power
                msg.writer().writeLong(pl.pet.nPoint.tiemNang); //tiềm năng
                msg.writer().writeByte(pl.pet.getStatus()); //status
                msg.writer().writeShort(pl.pet.nPoint.stamina); //stamina
                msg.writer().writeShort(pl.pet.nPoint.maxStamina); //stamina full
                msg.writer().writeByte(pl.pet.nPoint.crit); //crit
                msg.writer().writeShort(pl.pet.nPoint.def); //def
                int sizeSkill = pl.pet.playerSkill.skills.size();
                msg.writer().writeByte(5); //count pet skill
                for (int i = 0; i < sizeSkill; i++) {
                    if (pl.pet.playerSkill.skills.get(i).skillId != -1) {
                        msg.writer().writeShort(pl.pet.playerSkill.skills.get(i).skillId);
                    } else {
                        switch (i) {
                            case 1:
                                msg.writer().writeShort(-1);
                                msg.writer().writeUTF("Cần đạt sức mạnh 150tr để mở");
                                break;
                            case 2:
                                msg.writer().writeShort(-1);
                                msg.writer().writeUTF("Cần đạt sức mạnh 1tỷ5 để mở");
                                break;
                            case 3:
                                msg.writer().writeShort(-1);
                                msg.writer().writeUTF("Cần đạt sức mạnh 20tỷ để mở");
                                break;
                            case 4:
                                msg.writer().writeShort(-1);
                                if (pl.pet.typePet == 2 || pl.pet.typePet == 3 || pl.pet.typePet == 4) {
                                    msg.writer().writeUTF("Cần đạt sức mạnh 40tỷ để mở");
                                } else {
                                    msg.writer().writeUTF("Không thể mở kỹ năng này");
                                }
                                break;
                            default:
                                msg.writer().writeShort(-1);
                                msg.writer().writeUTF("Cần đạt sức mạnh 60tỷ để mở");
                                break;
                        }
                    }
                }
                pl.sendMessage(msg);
                msg.cleanup();

            } catch (Exception e) {
                Logger.logException(Service.class, e);
            }
        }
    }

    public void sendSpeedPlayer(Player pl, int speed) {
        Message msg;
        try {
            msg = Service.gI().messageSubCommand((byte) 8);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeByte(speed != -1 ? speed : pl.nPoint.speed);
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void getPlayerMenu(Player player, int playerId) {

        Message msg;
        try {
            msg = new Message(-79);
            Player pl = player.zone.getPlayerInMap(playerId);
            if (pl != null && (pl.nPoint != null)) {
                msg.writer().writeInt(playerId);
                msg.writer().writeLong(pl.nPoint.power);
                msg.writer().writeUTF(Service.gI().getCurrStrLevel(pl));
                player.sendMessage(msg);
            }
            msg.cleanup();
            if (player.idMark.isAcpTrade()) {
                player.idMark.setAcpTrade(false);
                return;
            }
//            SubMenuService.gI().showMenu(player);
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void sendHavePet(Player player) {
        Message msg;
        try {
            msg = new Message(-107);
            msg.writer().writeByte(player.pet == null ? 0 : 1);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendNangDong(Player player) {
        Message msg;
        try {
            msg = new Message(-97);
            msg.writer().writeInt(0);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void sendPlayerVS(Player pVS1, Player pVS2, byte type) {
        Message msg = null;
        try {
            pVS1.typePk = type;
            msg = new Message(-30);
            msg.writer().writeByte((byte) 35);
            msg.writer().writeInt((int) pVS1.id); //ID PLAYER
            msg.writer().writeByte(type); //TYPE PK
            pVS1.sendMessage(msg);
            if (pVS2.isPl()) {
                pVS2.sendMessage(msg);
            }
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void SendPowerInfo(Player player) {
        Message msg = null;
        try {
            msg = new Message(-115);
            msg.writer().writeUTF("TL");
            msg.writer().writeShort(player.fightMabu.pointMabu);
            msg.writer().writeShort(player.fightMabu.POINT_MAX);
            msg.writer().writeShort(3);
            player.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void SendPercentPowerInfo(Player player) {
        Message msg = null;
        try {
            msg = new Message(-115);
            msg.writer().writeUTF("%");
            msg.writer().writeShort(player.fightMabu.pointPercent);
            msg.writer().writeShort(player.fightMabu.POINT_MAX * 2);
            msg.writer().writeShort(3);
            player.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendTopRank(Player pl) {
        Message msg = null;
        try {
            msg = new Message(-119);
            msg.writer().writeInt(pl.superRank.rank);
            pl.sendMessage(msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    public void sendTypePK(Player player, Player boss) {
        Message msg;
        try {
            msg = Service.gI().messageSubCommand((byte) 35);
            msg.writer().writeInt((int) boss.id);
            msg.writer().writeByte(3);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(PlayerPresenter.class).error("Unhandled exception", e);
        }
    }

    public void playerInfoUpdate(Player pl, Player plR, String plName, int plHead, int plBody, int plLeg) {
        if (pl == null) {
            return;
        }
        Message msg = null;
        try {
            msg = Service.gI().messageSubCommand((byte) 7);
            msg.writer().writeInt((int) pl.id);
            if (pl.clan != null) {
                msg.writer().writeInt(pl.clan.id);
            } else if (pl.isCopy) {
                msg.writer().writeInt(-2);
            } else {
                msg.writer().writeInt(-1);
            }
            msg.writer().writeByte(Service.gI().getCurrLevel(pl));
            msg.writer().writeBoolean(false);
            msg.writer().writeByte(pl.typePk);
            msg.writer().writeByte(pl.gender);
            msg.writer().writeByte(pl.gender);
            msg.writer().writeShort(plHead);
            msg.writer().writeUTF(plName);
            msg.writer().writeLong(pl.nPoint.hp);
            msg.writer().writeLong(pl.nPoint.hpMax);
            msg.writer().writeShort(plBody);
            msg.writer().writeShort(plLeg);
            int flagbag = pl.getFlagBag();
            if (pl.isPl() && plR.getSession().version >= 220) {
                switch (flagbag) {
                    case 83 ->
                        flagbag = 205;
                }
            }
            msg.writer().writeByte(flagbag); //bag
            msg.writer().writeByte(-1);
            msg.writer().writeShort(pl.location.x);
            msg.writer().writeShort(pl.location.y);
            msg.writer().writeShort(0);
            msg.writer().writeShort(0);
            msg.writer().writeByte(0);
            msg.writer().writeShort(pl.getAura()); //idauraeff
            msg.writer().writeByte(pl.getEffFront()); //seteff
            msg.writer().writeShort(pl.getHat()); //id hat
            plR.sendMessage(msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }

    }

    public void sendInfoCharMoiToMe(Player plReceive, BotAttackplayer bot) {
        if (plReceive == null || plReceive.session == null || bot == null) {
            return;
        }

        Message msg = null;
        try {
            msg = new Message(-5);
            msg.writer().writeInt((int) bot.id);
            msg.writer().writeInt(-1);

            msg.writer().writeByte(Service.gI().getCurrLevel(bot));

            msg.writer().writeBoolean(false);

            msg.writer().writeByte(bot.typePk);

            msg.writer().writeByte(bot.gender);
            msg.writer().writeByte(bot.gender);

            msg.writer().writeShort(bot.head);
            msg.writer().writeUTF(bot.name);
            msg.writer().writeLong(bot.nPoint.hp);
            msg.writer().writeLong(bot.nPoint.hpMax);
            msg.writer().writeShort(bot.body);
            msg.writer().writeShort(bot.leg);

            int flagbag = bot.getFlagBag();
            msg.writer().writeByte(flagbag);
            msg.writer().writeByte(-1);

            msg.writer().writeShort(bot.location.x);
            msg.writer().writeShort(bot.location.y);

            msg.writer().writeShort(0);
            msg.writer().writeShort(0);

            msg.writer().writeByte(0);

            msg.writer().writeByte(0);

            msg.writer().writeByte(bot.effectSkill != null && bot.effectSkill.isMonkey ? 1 : 0);

            msg.writer().writeShort(0);

            msg.writer().writeByte(bot.cFlag);

            msg.writer().writeByte(0);

            msg.writer().writeShort(bot.getAura());

            msg.writer().writeByte(bot.getEffFront());

            msg.writer().writeShort(bot.getHat());

            plReceive.sendMessage(msg);

            msg.cleanup();

            if (bot.isDie()) {
                msg = new Message(-8);
                msg.writer().writeInt((int) bot.id);
                msg.writer().writeByte(0);
                msg.writer().writeShort(bot.location.x);
                msg.writer().writeShort(bot.location.y);
                plReceive.sendMessage(msg);
                msg.cleanup();
            }
        } catch (Exception e) {
            Logger.logException(Service.class, e);
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendPlayerInfo(Player player) {
        if (player == null || player.session == null) {
            return;
        }

        Message msg = null;
        try {
            msg = Service.gI().messageSubCommand((byte) 7);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeInt(player.clan != null ? player.clan.id : -1);
            msg.writer().writeByte(player.typePk);
            msg.writer().writeByte(player.gender);
            msg.writer().writeShort(player.getHead());
            msg.writer().writeUTF(player.name);
            msg.writer().writeLong(player.nPoint.hp);
            msg.writer().writeLong(player.nPoint.hpMax);
            msg.writer().writeShort(player.getBody());
            msg.writer().writeShort(player.getLeg());
            msg.writer().writeByte(player.getFlagBag());
            msg.writer().writeByte(-1);
            msg.writer().writeShort(player.location.x);
            msg.writer().writeShort(player.location.y);
            msg.writer().writeShort(0);
            msg.writer().writeShort(0);
            msg.writer().writeByte(0);
            Service.gI().sendMessAllPlayer(msg);
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

}
