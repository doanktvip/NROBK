package nro.domain.common;




import org.slf4j.LoggerFactory;
import nro.app.GameScheduler;
import nro.network.presenter.ChatPresenter;
import nro.network.presenter.EffectPresenter;
import nro.network.presenter.InventoryPresenter;
import nro.network.presenter.MapPresenter;
import nro.network.presenter.PlayerPresenter;
import nro.domain.world.npc.SubMenuService;
import nro.domain.player.AchievementService;
import nro.domain.player.PlayerService;
import nro.domain.skill.EffectSkillService;
import nro.domain.skill.SkillService;
import nro.domain.world.map.MapService;
import nro.domain.world.npc.NpcService;
import nro.utils.Functions;
import nro.db.repository.common.AccountRepository;
import nro.db.repository.common.ItemRepository.CaptionTemplate;
import nro.consts.ConstNpc;
import nro.consts.ConstPlayer;
import nro.utils.FileIO;
import nro.data.DataGame;
import nro.domain.boss.BossData;
import nro.domain.boss.training.NhanBan;
import nro.domain.boss.training.TrainingBoss;
import nro.consts.ConstAchievement;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import nro.domain.item.Item;
import nro.domain.world.map.ItemMap;
import nro.domain.world.mob.Mob;
import nro.domain.player.Pet;
import nro.domain.item.Item.ItemOption;
import java.io.DataOutputStream;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import nro.domain.bot.BotAttackplayer;
import nro.db.repository.server.PlayerRepository;
import nro.domain.dungeon.MyClanTopBanDoKhoBau;
import nro.domain.dungeon.TopBanDoKhoBau;
import nro.domain.dungeon.TopConDuongRanDoc;
import nro.domain.dungeon.TopKhiGasHuyDiet;
import nro.domain.world.map.Zone;
import nro.domain.player.Player;
import nro.network.MySession;
import nro.domain.skill.Skill;
import nro.network.Message;
import nro.app.Client;
import nro.domain.world.map.ChangeMapService;
import nro.utils.Logger;
import nro.utils.PasswordUtil;
import nro.utils.TimeUtil;
import nro.utils.Util;
import nro.domain.world.map.MaBuHold;
import nro.domain.pvp.TOP;
import nro.domain.world.mob.bigboss.GauTuongCuop;
import nro.domain.world.npc.NonInteractiveNPC;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.scripts.DuaHau;
import nro.domain.player.system.Template.Part;
import nro.app.Manager;

/**
 *
 * @author By Mr Blue
 *
 */
public class Service {

    public static final int[] flagTempId = {363, 364, 365, 366, 367, 368, 369, 370, 371, 519, 520, 747};
    public static final int[] flagIconId = {2761, 2330, 2323, 2327, 2326, 2324, 2329, 2328, 2331, 4386, 4385, 2325};

    private static Service instance;

    public static Service gI() {
        if (instance == null) {
            instance = new Service();
        }
        return instance;
    }

    public void showYourNumber(Player player, String Number, String result, String finish, int type) {
        ChatPresenter.gI().showYourNumber(player, Number, result, finish, type);
    }

    public void SendImgSkill9(short SkillId, int IdAnhSKill) {
        EffectPresenter.gI().SendImgSkill9(SkillId, IdAnhSKill);
    }

    public void sendPetFollow(Player player, short smallId) {
        EffectPresenter.gI().sendPetFollow(player, smallId);
    }

    public void sendBadgesPlayer(Player player, int sec, int idImg) {
        PlayerPresenter.gI().sendBadgesPlayer(player, sec, idImg);
    }

    public void sendChibi(Player player) {
        EffectPresenter.gI().sendChibi(player);
    }

    public void sendHaveChibiFollowToAllMap(Player pl) {
        if (pl.zone != null) {
            for (Player plMap : pl.zone.getPlayers()) {
                if (plMap.isPl()) {
                    sendChibiFollowToMe(plMap, pl);
                }
            }
        }
    }

    public void ClosePanel(Player pl) {
        ChatPresenter.gI().ClosePanel(pl);
    }

    public void sendChibiFollowToMe(Player me, Player pl) {
        EffectPresenter.gI().sendChibiFollowToMe(me, pl);
    }

    public void showListTop(Player player, List<TOP> tops) {
        PlayerPresenter.gI().showListTop(player, tops);
    }

    public void showListTopTraiDat(Player player, List<TOP> tops) {
        PlayerPresenter.gI().showListTopTraiDat(player, tops);
    }

    public void showListTopNamek(Player player, List<TOP> tops) {
        PlayerPresenter.gI().showListTopNamek(player, tops);
    }

    public void showListTopXayda(Player player, List<TOP> tops) {
        PlayerPresenter.gI().showListTopXayda(player, tops);
    }

    public void showTopClanBDKB(Player player) {
        PlayerPresenter.gI().showTopClanBDKB(player);
    }

    public void showMyTopClanBDKB(Player player) {
        PlayerPresenter.gI().showMyTopClanBDKB(player);
    }

    public void showTopClanKhiGas(Player player) {
        PlayerPresenter.gI().showTopClanKhiGas(player);
    }

    public void showTopClanCDRD(Player player) {
        PlayerPresenter.gI().showTopClanCDRD(player);
    }

    public void sendMessAllPlayer(Message msg) {
        PlayerService.gI().sendMessageAllPlayer(msg);
    }

    public void sendMessAllPlayerIgnoreMe(Player player, Message msg) {
        PlayerService.gI().sendMessageIgnore(player, msg);
    }

    public void sendMessAllPlayerInMap(Zone zone, Message msg) {
        ChatPresenter.gI().sendMessAllPlayerInMap(zone, msg);
    }

    public void sendMessAllPlayerInMap(Player player, Message msg) {
        ChatPresenter.gI().sendMessAllPlayerInMap(player, msg);
    }

    public void sendMessAnotherNotMeInMap(Player player, Message msg) {
        ChatPresenter.gI().sendMessAnotherNotMeInMap(player, msg);
    }

    public void Send_Info_NV(Player pl) {
        PlayerPresenter.gI().Send_Info_NV(pl);
    }

    public void Send_Info_NV_do_Injure(Player pl) {
        PlayerPresenter.gI().Send_Info_NV_do_Injure(pl);
    }

    public void sendInfoPlayerEatPea(Player pl) {
        PlayerPresenter.gI().sendInfoPlayerEatPea(pl);
    }

    public void reload_HP_NV(Player pl) {
        PlayerPresenter.gI().reload_HP_NV(pl);
    }

    public void resetPoint(Player player, int x, int y) {
        PlayerPresenter.gI().resetPoint(player, x, y);
    }

    public void clearMap(Player player) {
        MapPresenter.gI().clearMap(player);
    }

    public boolean isMessageContainsThang(String text) {
        return text.toLowerCase().contains("thang");
    }

    public void chat(Player player, String text) {
        ChatPresenter.gI().chat(player, text);
    }

    public void chatJustForMe(Player me, Player plChat, String text) {
        ChatPresenter.gI().chatJustForMe(me, plChat, text);
    }

    public Npc getNpc(Player player) {
        return MapPresenter.gI().getNpc(player);
    }

    public void Transport(Player pl) {
        EffectPresenter.gI().Transport(pl);
    }

    public void Transport(Player pl, int type) {
        EffectPresenter.gI().Transport(pl, type);
    }

    public void point(Player player) {
        PlayerPresenter.gI().point(player);
    }

    public String name(Player player) {
        if (player.isPl() && player.clan != null) {
            try {
                if (!player.clan.name2.isEmpty()) {
                    return "[" + player.clan.name2 + "] " + player.name;
                } else if (player.clan.name.length() > 3) {
                    return "[" + player.clan.name.substring(0, 3) + "] " + player.name;
                } else {
                    return "[" + player.clan.name + "] " + player.name;
                }
            } catch (Exception e) {
                LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
            }
        } else if (player.name == null) {
            return "";
        }
        return player.name;
    }

    public void player(Player pl) {
        PlayerPresenter.gI().player(pl);
    }

    public Message messageNotLogin(byte command) throws IOException {
        Message ms = new Message(-29);
        ms.writer().writeByte(command);
        return ms;
    }

    public Message messageNotMap(byte command) throws IOException {
        Message ms = new Message(-28);
        ms.writer().writeByte(command);
        return ms;
    }

    public Message messageSubCommand(byte command) throws IOException {
        Message ms = new Message(-30);
        ms.writer().writeByte(command);
        return ms;
    }

    public void addSMTN(Player player, byte type, long param, boolean isOri) {
        PlayerPresenter.gI().addSMTN(player, type, param, isOri);
    }

    public String get_HanhTinh(int hanhtinh) {
        switch (hanhtinh) {
            case 0:
                return "Trái Đất";
            case 1:
                return "Namếc";
            case 2:
                return "Xayda";
            default:
                return "";
        }
    }

    public List<String> ListCaption(int gender) {
        List<String> captions = new ArrayList<>();
        if (!Manager.CAPTIONS.isEmpty()) {
            for (CaptionTemplate tpl : Manager.CAPTIONS) {
                String label = switch (gender) {
                    case ConstPlayer.NAMEC -> tpl.namek();
                    case ConstPlayer.XAYDA -> tpl.saiya();
                    default -> tpl.earth();
                };
                captions.add(label != null ? label : "");
            }
            return captions;
        }
        captions.add("Tân thủ");
        captions.add("Tập sự sơ cấp");
        captions.add("Tập sự trung cấp");
        captions.add("Tập sự cao cấp");
        captions.add("Tân binh");
        captions.add("Chiến binh");
        captions.add("Chiến binh cao cấp");
        captions.add("Vệ binh");
        captions.add("Vệ binh hoàng gia");
        captions.add("Siêu " + (gender == 0 ? "nhân" : get_HanhTinh(gender)) + " cấp 1");
        captions.add("Siêu " + (gender == 0 ? "nhân" : get_HanhTinh(gender)) + " cấp 2");
        captions.add("Siêu " + (gender == 0 ? "nhân" : get_HanhTinh(gender)) + " cấp 3");
        captions.add("Siêu " + (gender == 0 ? "nhân" : get_HanhTinh(gender)) + " cấp 4");
        captions.add("Thần " + get_HanhTinh(gender) + " cấp 1");
        captions.add("Thần " + get_HanhTinh(gender) + " cấp 2");
        captions.add("Thần " + get_HanhTinh(gender) + " cấp 3");
        captions.add("Giới Vương Thần cấp 1");
        captions.add("Giới Vương Thần cấp 2");
        captions.add("Giới Vương Thần cấp 3");
        captions.add("Thiên đạo");
        captions.add("kẻ hũy diệt vũ trụ");
        captions.add("vô địch đa giới");
        return captions;
    }

    public String getCurrStrLevel(Player pl) {
        List<String> captions = ListCaption(pl.gender);
        if (captions.isEmpty()) {
            return "";
        }
        int level = Math.min(Math.max(0, getCurrLevel(pl)), captions.size() - 1);
        return captions.get(level);
    }

    public int getCurrLevel(Player pl) {
        return PlayerPresenter.gI().getCurrLevel(pl);
    }

    public void hsChar(Player pl, long hp, long mp) {
        Message msg;
        try {
            if (pl.isPl() && pl.effectSkill != null && pl.effectSkill.isBodyChangeTechnique) {
                PlayerService.gI().changeAndSendTypePK(pl, 5);
            }
            pl.setJustRevivaled();
            pl.nPoint.setHp(hp);
            pl.nPoint.setMp(mp);
            if (pl.isPl()) {
                msg = new Message(-16);
                pl.sendMessage(msg);
                msg.cleanup();
                PlayerService.gI().sendInfoHpMpMoney(pl);
            }

            msg = messageSubCommand((byte) 15);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeLong(hp);
            msg.writer().writeLong(mp);
            msg.writer().writeShort(pl.location.x);
            msg.writer().writeShort(pl.location.y);
            sendMessAllPlayerInMap(pl, msg);
            msg.cleanup();

            Send_Info_NV(pl);
            PlayerService.gI().sendInfoHpMp(pl);
            AchievementService.gI().checkDoneTask(pl, ConstAchievement.THANH_HOI_SINH);
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void charDie(Player pl) {
        if (pl == null || pl.location == null) {
            return;
        }
        Message msg;
        try {
            if (!pl.isPet && !pl.isBot && !pl.isNewPet && pl.isPl()) {
                msg = new Message(-17);
                msg.writer().writeByte((int) pl.id);
                msg.writer().writeShort(pl.location.x);
                msg.writer().writeShort(pl.location.y);
                pl.sendMessage(msg);
                msg.cleanup();
            } else if (pl.isPet) {
                ((Pet) pl).lastTimeDie = System.currentTimeMillis();
            }
            msg = new Message(-8);
            msg.writer().writeShort((int) pl.id);
            int cPk = 0;
            msg.writer().writeByte(cPk); //cpk
            msg.writer().writeShort(pl.location.x);
            msg.writer().writeShort(pl.location.y);
            sendMessAnotherNotMeInMap(pl, msg);
            msg.cleanup();

            Send_Info_NV(pl);
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void attackMob(Player pl, int mobId, boolean isMobMe, int masterId) {
        MapPresenter.gI().attackMob(pl, mobId, isMobMe, masterId);
    }

    public void Send_Caitrang(Player player) {
        InventoryPresenter.gI().Send_Caitrang(player);
    }

    public void setNotMonkey(Player player) {
        Message msg;
        try {
            msg = new Message(-90);
            msg.writer().writeByte(-1);
            msg.writer().writeInt((int) player.id);
            Service.gI().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void sendFlagBag(Player pl) {
        InventoryPresenter.gI().sendFlagBag(pl);
    }

    public void sendThongBaoOK(Player pl, String text) {
        ChatPresenter.gI().sendThongBaoOK(pl, text);
    }

    public void sendThongBaoOK(MySession session, String text) {
        ChatPresenter.gI().sendThongBaoOK(session, text);
    }

    public void sendThongBaoAllPlayer(String thongBao) {
        ChatPresenter.gI().sendThongBaoAllPlayer(thongBao);
    }

    public void sendBigMessage(Player player, int iconId, String text) {
        ChatPresenter.gI().sendBigMessage(player, iconId, text);
    }

    public void sendThongBaoFromAdmin(Player player, String text) {
        sendBigMessage(player, 1139, text);
    }

    public void sendThongBao(Player pl, String thongBao) {
        ChatPresenter.gI().sendThongBao(pl, thongBao);
    }

    public void sendThongBao(List<Player> pl, String thongBao) {
        for (int i = 0; i < pl.size(); i++) {
            Player ply = pl.get(i);
            if (ply != null) {
                this.sendThongBao(ply, thongBao);
            }
        }
    }

    public void sendThongBaoToAnotherNotMe(Player me, String text) {
        for (int i = 0; i < Client.gI().getPlayers().size(); i++) {
            Player pl = Client.gI().getPlayers().get(i);
            if (pl != null && !pl.equals(me)) {
                this.sendThongBao(pl, text);
            }
        }
    }

    public void sendMoney(Player pl) {
        InventoryPresenter.gI().sendMoney(pl);
    }

    public void sendToAntherMePickItem(Player player, int itemMapId) {
        InventoryPresenter.gI().sendToAntherMePickItem(player, itemMapId);
    }

    public void openFlagUI(Player pl) {
        Message msg;
        try {
            msg = new Message(-103);
            msg.writer().writeByte(0);
            msg.writer().writeByte(flagTempId.length);
            for (int i = 0; i < flagTempId.length; i++) {
                msg.writer().writeShort(flagTempId[i]);
                msg.writer().writeByte(1);
                switch (flagTempId[i]) {
                    case 363:
                        msg.writer().writeByte(73);
                        msg.writer().writeShort(0);
                        break;
                    case 371:
                        msg.writer().writeByte(88);
                        msg.writer().writeShort(10);
                        break;
                    default:
                        msg.writer().writeByte(88);
                        msg.writer().writeShort(5);
                        break;
                }
            }
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void changeFlag(Player pl, int index) {
        Message msg;
        try {
            pl.cFlag = (byte) index;
            msg = new Message(-103);
            msg.writer().writeByte(1);
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeByte(index);
            Service.gI().sendMessAllPlayerInMap(pl, msg);
            msg.cleanup();

            msg = new Message(-103);
            msg.writer().writeByte(2);
            msg.writer().writeByte(index);
            msg.writer().writeShort(flagIconId[index]);
            Service.gI().sendMessAllPlayerInMap(pl, msg);
            msg.cleanup();

            if (pl.pet != null) {
                pl.pet.cFlag = (byte) index;
                msg = new Message(-103);
                msg.writer().writeByte(1);
                msg.writer().writeInt((int) pl.pet.id);
                msg.writer().writeByte(index);
                Service.gI().sendMessAllPlayerInMap(pl.pet, msg);
                msg.cleanup();

                msg = new Message(-103);
                msg.writer().writeByte(2);
                msg.writer().writeByte(index);
                msg.writer().writeShort(index > -1 ? flagIconId[index] : index);
                Service.gI().sendMessAllPlayerInMap(pl.pet, msg);
                msg.cleanup();
            }
            pl.idMark.setLastTimeChangeFlag(System.currentTimeMillis());
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void sendFlagPlayerToMe(Player me, Player pl) {
        PlayerPresenter.gI().sendFlagPlayerToMe(me, pl);
    }

    public void chooseFlag(Player pl, int index) {
        if (index < 0) {
            return;
        }
        if (MapService.gI().isMapBlackBallWar(pl.zone.map.mapId) || MapService.gI().isMapMaBu(pl.zone.map.mapId)) {
            sendThongBao(pl, "Không được đổi cờ lúc này");
            return;
        }
        if (Util.canDoWithTime(pl.idMark.getLastTimeChangeFlag(), 60000)) {
            changeFlag(pl, index);
        } else {
            sendThongBao(pl, "Chỉ được đổi cờ sau " + TimeUtil.getTimeLeft(pl.idMark.getLastTimeChangeFlag(), 60) + " nữa");
        }
    }

    public void attackPlayer(Player pl, int idPlAnPem) {
        Player player;
        if (MapService.gI().isMapOffline(pl.zone.map.mapId)) {
            player = pl.zone.getPlayerInMapOffline(pl, idPlAnPem);
        } else {
            player = pl.zone.getPlayerInMap(idPlAnPem);
        }
        SkillService.gI().useSkill(pl, player, null, -1, null);
    }

    public void releaseCooldownSkill(Player pl) {
        EffectPresenter.gI().releaseCooldownSkill(pl);
    }

    public void sendTimeSkill(Player pl) {
        EffectPresenter.gI().sendTimeSkill(pl);
    }

    public void sendTimeSkill(Player pl, Skill skill) {
        EffectPresenter.gI().sendTimeSkill(pl, skill);
    }

    public void releaseCooldownSkill(Player pl, Skill skill) {
        EffectPresenter.gI().releaseCooldownSkill(pl, skill);
    }

    public void dropItemMap(Zone zone, ItemMap item) {
        InventoryPresenter.gI().dropItemMap(zone, item);
    }

    public void dropItemMapForMe(Player player, ItemMap item) {
        InventoryPresenter.gI().dropItemMapForMe(player, item);
    }

    public void showInfoPet(Player pl) {
        PlayerPresenter.gI().showInfoPet(pl);
    }

    public void sendSpeedPlayer(Player pl, int speed) {
        PlayerPresenter.gI().sendSpeedPlayer(pl, speed);
    }

    public void setPos(Player player, int x, int y) {
        MapPresenter.gI().setPos(player, x, y);
    }

    public void setPos2(Player player, int x, int y) {
        MapPresenter.gI().setPos2(player, x, y);
    }

    public void setPos0(Player player, int x, int y) {
        MapPresenter.gI().setPos0(player, x, y);
    }

    public void getPlayerMenu(Player player, int playerId) {
        PlayerPresenter.gI().getPlayerMenu(player, playerId);
    }

    public void hideWaitDialog(Player pl) {
        Message msg;
        try {
            msg = new Message(-99);
            msg.writer().writeByte(-1);
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void chatPrivate(Player plChat, Player plReceive, String text) {
        ChatPresenter.gI().chatPrivate(plChat, plReceive, text);
    }

    public void changePassword(Player player, String oldPass, String newPass, String rePass) {
        if (AccountRepository.verifyPassword(player.getSession().userId, oldPass)) {
            if (newPass.length() >= 6) {
                if (newPass.equals(rePass)) {
                    try {
                        String hashedPassword = PasswordUtil.hashPassword(rePass);
                        AccountRepository.updatePassword(player.getSession().userId, player.getSession().uu, hashedPassword);
                        Service.gI().sendThongBao(player, "Đổi mật khẩu thành công!");
                    } catch (Exception ex) {
                        Service.gI().sendThongBao(player, "Đổi mật khẩu thất bại!");
                        Logger.logException(Service.class, ex);
                    }
                } else {
                    Service.gI().sendThongBao(player, "Mật khẩu nhập lại không đúng!");
                }
            } else {
                Service.gI().sendThongBao(player, "Mật khẩu ít nhất 6 ký tự!");
            }
        } else {
            Service.gI().sendThongBao(player, "Mật khẩu cũ không đúng!");
        }
    }

    public void switchToCreateChar(MySession session) {
        Message msg;
        try {
            msg = new Message(2);
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void sendCaption(MySession session, byte gender) {
        Message msg;
        try {
            msg = new Message(-41);
            List<String> captions = ListCaption(gender);
            msg.writer().writeByte(captions.size());
            for (String caption : captions) {
                msg.writer().writeUTF(caption);
            }
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void sendHavePet(Player player) {
        PlayerPresenter.gI().sendHavePet(player);
    }

    public void sendWaitToLogin(MySession session, int secondsWait) {
        Message msg;
        try {
            msg = new Message(122);
            msg.writer().writeShort(secondsWait);
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public void sendMessage(MySession session, int cmd, String path) {
        ChatPresenter.gI().sendMessage(session, cmd, path);
    }

    public void sendNangDong(Player player) {
        PlayerPresenter.gI().sendNangDong(player);
    }

    public void setClientType(MySession session, Message msg) {
        try {
            session.typeClient = (msg.reader().readByte());//client_type
            session.zoomLevel = msg.reader().readByte();//zoom_level
            msg.reader().readBoolean();//is_gprs
            msg.reader().readInt();//width
            msg.reader().readInt();//height
            msg.reader().readBoolean();//is_qwerty
            msg.reader().readBoolean();//is_touch
            String platform = msg.reader().readUTF();
            String[] arrPlatform = platform.split("\\|");
            session.version = Integer.parseInt(arrPlatform[1].replaceAll("\\.", ""));
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        } finally {
            msg.cleanup();
        }
        DataGame.sendLinkIP(session);
    }

    public void dropSatellite(Player pl, Item item, Zone map, int x, int y) {
        MapPresenter.gI().dropSatellite(pl, item, map, x, y);
    }

    public void mabaove(Player player, int mbv) {
        if (Integer.toString(mbv).length() != 6) {
            Service.gI().sendThongBaoOK(player, "Mã bảo vệ phải có độ dài là 6 số.");
        } else if (player.security.mbv == 0) {
            player.idMark.setMbv(mbv);
            NpcService.gI().createMenuConMeo(player, ConstNpc.MA_BAO_VE, -1, "Bạn chưa từng kích hoạt chức năng mã bảo vệ để kích hoạt bạn cần có 30K vàng, mật khẩu của bạn là: " + mbv, "Đồng ý", "Từ chối");
        } else if (player.security.mbv != mbv) {
            Service.gI().sendThongBao(player, "Mật khẩu không đúng. Vui lòng kiểm tra lại");
        } else {
            if (player.security.enabled) {
                NpcService.gI().createMenuConMeo(player, ConstNpc.MA_BAO_VE, -1, "Tài khoản đang được bảo vệ\nBạn có muốn tắt bảo vệ không?", "Đồng ý", "Từ chối");
            } else {
                NpcService.gI().createMenuConMeo(player, ConstNpc.MA_BAO_VE, -1, "Tài khoản không được bảo vệ\nBạn muốn bật chứ năng bảo vệ tài khoản?", "Đồng ý", "Từ chối");
            }
        }
    }

    public void sendEffPlayer(Player pl, Player plReceive, int idEff, int layer, int loop, int loopCount) {
        EffectPresenter.gI().sendEffPlayer(pl, plReceive, idEff, layer, loop, loopCount);
    }

    public Message showInputText(String title, int maxLength) throws IOException {
        Message msg = new Message(-71);
        msg.writer().writeUTF(title);
        msg.writer().writeShort(maxLength);
        return msg;
    }

    public void sendEffAllPlayer(Player pl, int idEff, int layer, int loop, int loopCount) {
        EffectPresenter.gI().sendEffAllPlayer(pl, idEff, layer, loop, loopCount);
    }

    public void sendEffCaiTrang(Player pl, int costumeId) {
        EffectPresenter.gI().sendEffCaiTrang(pl, costumeId);
    }

    public void removeEffAllPlayer(Player pl) {
        EffectPresenter.gI().removeEffAllPlayer(pl);
    }

    public void removeEffPlayer(Player pl, int idEff) {
        EffectPresenter.gI().removeEffPlayer(pl, idEff);
    }

    public void sendEffPlayer(Player pl) {
        EffectPresenter.gI().sendEffPlayer(pl);
    }

    public void sendBodyEquipmentEffects(Player pl, Player plReceive) {
        EffectPresenter.gI().sendBodyEquipmentEffects(pl, plReceive);
    }

    public void sendLuckyMouse(Player player, boolean active) {
        EffectPresenter.gI().sendLuckyMouse(player, active);
    }

    public void sendLuckyMouseToMe(Player me, Player pl) {
        EffectPresenter.gI().sendLuckyMouseToMe(me, pl);
    }

    public void sendEffAllPlayerMapToMe(Player pl) {
        EffectPresenter.gI().sendEffAllPlayerMapToMe(pl);
    }

    public void Send_Body_Mob(Mob mob, int type, int idIcon) {
        MapPresenter.gI().Send_Body_Mob(mob, type, idIcon);
    }

    public void sendPlayerVS(Player pVS1, Player pVS2, byte type) {
        PlayerPresenter.gI().sendPlayerVS(pVS1, pVS2, type);
    }

    public void sendPVB(Player pVS1, Player pVS2, byte type) {
        Message msg = null;
        try {
            pVS1.typePk = type;
            msg = new Message(-30);
            msg.writer().writeByte((byte) 35);
            msg.writer().writeInt((int) pVS1.id); // ID PLAYER
            msg.writer().writeByte(type); // TYPE PK
            pVS1.sendMessage(msg);

            if (pVS2 != null) {
                msg = new Message(-30);
                msg.writer().writeByte((byte) 35);
                msg.writer().writeInt((int) pVS2.id); // ID PLAYER
                msg.writer().writeByte(type); // TYPE PK
                pVS1.sendMessage(msg);
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendPVP(Player p1, Player p2) {
        Message msg;
        try {
            msg = Service.gI().messageSubCommand((byte) 35);
            msg.writer().writeInt((int) p2.id);
            msg.writer().writeByte(3);
            p1.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void exitMap(Player player, long playerExitMapId) {
        MapPresenter.gI().exitMap(player, playerExitMapId);
    }

    public void SendPowerInfo(Player player) {
        PlayerPresenter.gI().SendPowerInfo(player);
    }

    public void SendPercentPowerInfo(Player player) {
        PlayerPresenter.gI().SendPercentPowerInfo(player);
    }

    public void SendMabu(Zone zone, int percent) {
        Message msg = null;
        try {
            msg = new Message(-117);
            msg.writer().writeByte(percent);
            sendMessAllPlayerInMap(zone, msg);
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void callNhanBan(Player player) {
        List<Skill> skillList = new ArrayList<>();
        for (byte i = 0; i < player.playerSkill.skills.size(); i++) {
            Skill skill = player.playerSkill.skills.get(i);
            if (skill.point > 0 && skill.template.id != Skill.TU_SAT && skill.template.id != Skill.TROI) {
                skillList.add(skill);
            }
        }
        int[][] skillTemp = new int[skillList.size()][3];
        for (byte i = 0; i < skillList.size(); i++) {
            Skill skill = skillList.get(i);
            if (skill.point > 0 && skill.template.id != Skill.TU_SAT && skill.template.id != Skill.TROI) {
                skillTemp[i][0] = skill.template.id;
                skillTemp[i][1] = skill.point;
                skillTemp[i][2] = skill.coolDown;
            }
        }
        BossData bossDataClone = BossData.builder()
                .name(player.name)
                .gender(player.gender)
                .outfit(new short[]{player.getHead(), player.getBody(), player.getLeg(), player.getFlagBag(), player.getAura(), player.getEffFront()})
                .dame(Functions.maxint(player.nPoint.dame * 10L))
                .hp(new long[]{Functions.maxint(player.nPoint.hpMax * 10L)})
                .mapJoin(new int[]{140})
                .skillTemp(skillTemp)
                .textS(new String[]{"|-2|Boss nhân bản đã xuất hiện rồi"})
                .textM(new String[]{"|-1|Ta sẽ thay thế ngươi, haha"})
                .textE(new String[]{"|-1|Lần khác ta sẽ xử đẹp ngươi"})
                .secondsRest(60)
                .build();

        try {
            new NhanBan(player, bossDataClone);
            EffectSkillService.gI().setPKCommeson(player, 300000);
            player.lastPkCommesonTime = System.currentTimeMillis();
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void sendBigBoss(Zone zone, int action, int size, int id, long dame) {
        MapPresenter.gI().sendBigBoss(zone, action, size, id, dame);
    }

    public void sendBigBoss2(Zone zone, int action, Mob bigboss) {
        MapPresenter.gI().sendBigBoss2(zone, action, bigboss);
    }

    public void sendBigBoss2(Player player, int action, Mob bigboss) {
        MapPresenter.gI().sendBigBoss2(player, action, bigboss);
    }

    public void sendMabuHold(Player player, int action, short x, short y) {
        Message msg;
        try {
            player.location.x = x;
            player.location.y = y;
            if (action == 0) {
                setPos(player, x, y);
            }
            msg = new Message(52);
            msg.writer().writeByte(action); // 0 false, 1 true
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
            sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void sendMabuHoldToMe(Player player, Player plReceive, int action, short x, short y) {
        Message msg;
        try {
            msg = new Message(52);
            msg.writer().writeByte(action); // 0 false, 1 true
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(x);
            msg.writer().writeShort(y);
            plReceive.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void sendEffMabuHoldAllPlayerMapToMe(Player pl) {
        EffectPresenter.gI().sendEffMabuHoldAllPlayerMapToMe(pl);
    }

    public void sendEffMabuEat(Player player, Player plTarget) {
        EffectPresenter.gI().sendEffMabuEat(player, plTarget);
    }

    public void sendMabuEat(Player player, Player plTarget) {
        if (plTarget.isPl() && plTarget.maBuHold == null) {
            MaBuHold mabuHold = player.zone.getMaBuHold();
            if (mabuHold != null) {
                GameScheduler.runVirtual("MabuEat-" + plTarget.id, () -> {
                    int zoneId = player.zone.zoneId;
                    player.zone.setMaBuHold(mabuHold.slot, zoneId, plTarget);
                    sendEffMabuEat(player, plTarget);
                    Functions.sleep(3000);
                    if (player.zone == null || player.zone.map.mapId != 127) {
                        return;
                    }
                    Zone zone = MapService.gI().getMapById(128).zones.get(zoneId);
                    ChangeMapService.gI().changeMap(plTarget, zone, -1, 336);
                    Functions.sleep(500);
                    plTarget.isMabuHold = false;
                    if (plTarget.effectSkill != null && !plTarget.effectSkill.isShielding) {
                        EffectSkillService.gI().setMabuHold(plTarget, mabuHold);
                        Functions.sleep(1500);
                        if (plTarget.fusion != null && plTarget.pet != null && plTarget.fusion.typeFusion != ConstPlayer.NON_FUSION) {
                            plTarget.pet.unFusion();
                        }
                    }
                });
            }
        }
    }

    public void sendMabuAttackSkill(Player player) {
        EffectPresenter.gI().sendMabuAttackSkill(player);
    }

    //========================READ OPT========================
    public Message messageReadOpt(byte command) throws IOException {
        Message ms = new Message(24);
        ms.writer().writeByte(command);
        return ms;
    }

    public void sendMessageServer(String data) {
        ChatPresenter.gI().sendMessageServer(data);
    }

    public void sendHideNpc(Player player, int npcId, boolean isHide) {
        MapPresenter.gI().sendHideNpc(player, npcId, isHide);
    }

    public void sendTopRank(Player pl) {
        PlayerPresenter.gI().sendTopRank(pl);
    }

    public void moveFast(Player pl, int x, int y) {
        MapPresenter.gI().moveFast(pl, x, y);
    }

    public void dropAndPickItemDNC(Player pl, int itemId) {
        ItemMap item = new ItemMap(pl.zone, itemId, 1, pl.location.x, pl.location.y, pl.id);
        item.options.add(new ItemOption(71 - (itemId - 220), 0));
        Service.gI().dropItemMap(pl.zone, item);
        pl.zone.pickItem(pl, item.itemMapId);
    }

    public void dropAndPickItem(Player pl, int itemId, int quantity) {
        ItemMap item = new ItemMap(pl.zone, itemId, quantity, pl.location.x, pl.location.y, pl.id);
        Service.gI().dropItemMap(pl.zone, item);
        pl.zone.pickItem(pl, item.itemMapId);
    }

    public void sendTypePK(Player player, Player boss) {
        PlayerPresenter.gI().sendTypePK(player, boss);
    }

    // Get Top
    public void playerInfoUpdate(Player pl, Player plR, String plName, int plHead, int plBody, int plLeg) {
        PlayerPresenter.gI().playerInfoUpdate(pl, plR, plName, plHead, plBody, plLeg);
    }

    public void sendLoginFail(MySession session, boolean isLoggingIn) {
        Message msg;
        try {
            msg = new Message(-102);
            msg.writer().writeByte(isLoggingIn ? 1 : 0);
            session.doSendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void stealMoney(Player pl, int stealMoney) {
        InventoryPresenter.gI().stealMoney(pl, stealMoney);
    }

    public void LogicEffect(Player pl, int id, int layer, int loop, int loopcount, int stand, int times) {
        EffectPresenter.gI().LogicEffect(pl, id, layer, loop, loopcount, stand, times);
    }

    public void removeEffectChar(Player pl, int id) {
        try {
            // Gửi thông báo xóa hiệu ứng
            Message msg = new Message(-128);
            msg.writer().writeByte(1); // Thông báo xóa hiệu ứng
            msg.writer().writeInt((int) pl.id);
            msg.writer().writeShort(id);

            sendMessAllPlayerInMap(pl.zone, msg);
        } catch (IOException e) {
            LoggerFactory.getLogger(Service.class).error("Unhandled exception", e);
        }
    }

    public void sendServerMessage(Player player, String text) {
        ChatPresenter.gI().sendServerMessage(player, text);
    }

    public void sendServerAlert(Player player, String text) {
        Message msg = null;
        try {
            msg = new Message(94);
            msg.writer().writeUTF(text);
            player.sendMessage(msg);
        } catch (IOException e) {
            Logger.logException(Service.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendDialogMessage(Player pl, String text) {
        ChatPresenter.gI().sendDialogMessage(pl, text);
    }

    public void sendDialogMessage(MySession session, String text) {
        ChatPresenter.gI().sendDialogMessage(session, text);
    }

    public void updatePlayerTotalDamage(Player pl) {
        // Legacy column `total_damage_maydam` removed from nrobakhi_sv1.player; no-op.
    }

    public void updatePlayerPointMayDam(Player pl) {
        // Legacy column `point_maydam` removed from nrobakhi_sv1.player; no-op.
    }

    public void sendDanhQuaiNhanNgoc(Player player) {
        if (player.event.luotNhanNgocMienPhi == 1) {
            Service.gI().sendThongBao(player, "Hôm nay bạn sẽ nhận được từ 1 đến 2 viên ngọc khi tiêu diệt 1 con quái");
        }
    }

    public static void sendIcon(MySession session, int id) {
        try {
            Message msg = new Message(-122);
            msg.writer().writeInt(id);
            if (id == 5427) {
                msg.writer().writeInt(0);
            } else {
                msg.writer().writeInt(0);
            }
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(DataGame.class, e);
        }
    }

    public void sendInfoCharMoiToMe(Player plReceive, BotAttackplayer bot) {
        PlayerPresenter.gI().sendInfoCharMoiToMe(plReceive, bot);
    }

    public void sendAppear(BotAttackplayer bot, Player player) {
        if (bot == null || bot.zone == null || player == null || player.session == null) {
            return;
        }

        sendInfoCharMoiToMe(player, bot);
    }

    public void sendDisappear(BotAttackplayer bot, Player player) {
        if (player == null || player.session == null || bot == null) {
            return;
        }

        Message msg = null;
        try {
            msg = new Message(-6);
            msg.writer().writeInt((int) bot.id);
            player.session.sendMessage(msg);
            Logger.error("Đã gửi hiệu ứng biến mất của bot " + bot.name + " tới " + player.name);
        } catch (Exception e) {
            Logger.logException(Service.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendPlayerInfo(Player player) {
        PlayerPresenter.gI().sendPlayerInfo(player);
    }

    public void loadMob(Player p, GauTuongCuop gauTuong) {
        MapPresenter.gI().loadMob(p, gauTuong);
    }

}
