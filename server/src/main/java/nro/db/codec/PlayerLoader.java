package nro.db.codec;


import org.slf4j.LoggerFactory;
import nro.db.LocalManager;
import nro.db.LocalResultSet;
import nro.db.codec.JsonCodec.JsonList;
import nro.db.codec.JsonCodec.JsonMap;
import nro.db.repository.server.SuperRankRepository;

import com.google.gson.Gson;
import nro.domain.player.radar.OptionCard;
import nro.domain.player.radar.Card;
import nro.consts.ConstPlayer;
import nro.data.DataGame;
import nro.domain.clan.Clan;
import nro.domain.clan.ClanMember;
import nro.domain.event.giftcode.DailyGiftData;
import nro.domain.event.giftcode.DailyGiftService;
import nro.domain.item.Item;
import nro.domain.item.ItemTime;
import nro.domain.world.npc.MabuEgg;
import nro.domain.world.npc.MagicTree;
import nro.domain.player.Enemy;
import nro.domain.player.Friend;
import nro.domain.player.Fusion;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.skill.Skill;
import nro.domain.task.TaskMain;
import nro.app.Client;
import nro.app.Manager;
import nro.network.MySession;
import nro.domain.player.system.AntiLogin;
import nro.domain.clan.ClanService;
import nro.domain.player.IntrinsicService;
import nro.domain.item.ItemService;
import nro.domain.world.map.MapService;
import nro.domain.common.Service;
import nro.domain.task.TaskService;
import nro.utils.Logger;
import nro.utils.SkillUtil;
import nro.utils.TimeUtil;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import nro.domain.player.system.Template.AchievementQuest;
import nro.utils.Util;
import nro.domain.player.badges.BadgesData;
import nro.domain.player.PlayerService;
import nro.domain.task.BadgesTask;
import nro.domain.task.BadgesTaskService;
import nro.domain.world.npc.DuaHauEgg;
import nro.domain.player.KOLProgressData;
import nro.utils.PasswordUtil;

public class PlayerLoader {

    private static final String SELECT_PLAYER_COLUMNS =
            "id, account_id, name, head, gender, clan_id, create_time, firstTimeLogin, "
            + "power_updated_at, total_power, task_id, sub_task, task_time, "
            + "data_location, data_point, data_inventory, items_body, items_bag, items_box, "
            + "items_box_caitrang, items_box_lucky_round, items_daban, "
            + "skills, skills_shortcut, data_learn_skill, data_intrinsic, data_charm, data_item_time, "
            + "pet, data_magic_tree, data_mabu_egg, data_duahau_egg, data_linh_thu_egg, "
            + "data_black_ball, data_side_task, data_clan_task, data_achievement, "
            + "dataTaskBadges, data_badges, kol_task_data, data_card, data_luyentap, "
            + "data_daily_limit, vodaisinhtu, ruonggo, friends, enemies, baovetaikhoan, "
            + "giftcode, notify, have_tennis_space_ship, vip, time_vip";

    public static Player login(MySession session, String password, AntiLogin al) {
        return login(session, password, al, false);
    }

    public static Player loginAuthenticated(MySession session) {
        return login(session, null, null, true);
    }

    private static Player login(MySession session, String password, AntiLogin al, boolean skipPasswordCheck) {
        Player player = null;
        LocalResultSet rs = null;
        Player plInGame;
        try {
            rs = LocalManager.executeCommonQuery(
                    "SELECT id, username, password, is_admin, last_time_login, last_time_logout, create_time, ban, active, vnd, tongnap, hong_ngoc "
                            + "FROM account WHERE username = ? LIMIT 1",
                    session.uu);
            if (rs.first()) {
                if (!skipPasswordCheck) {
                    String storedPassword = rs.getString("password");
                    if (!PasswordUtil.verifyPassword(password, storedPassword)) {
                        Service.gI().sendThongBaoOK(session, "Thông tin tài khoản hoặc mật khẩu không chính xác");
                        Service.gI().sendLoginFail(session, false);
                        if (al != null) {
                            al.wrong();
                        }
                        return null;
                    }
                } else if (session.userId <= 0 || session.userId != rs.getInt("id")) {
                    return null;
                }
                session.userId = rs.getInt("id");
                session.isAdmin = rs.getBoolean("is_admin");
                Timestamp tsLogout = rs.getTimestamp("last_time_logout");
                Timestamp tsLogin = rs.getTimestamp("last_time_login");
                Timestamp tsCreate = rs.getTimestamp("create_time");
                long lastTimeLogout = tsLogout != null ? tsLogout.getTime() : 0L;
                long lastTimeLogin = tsLogin != null ? tsLogin.getTime() : 0L;
                long createTime = tsCreate != null ? tsCreate.getTime() : System.currentTimeMillis();

                session.lastTimeLogout = lastTimeLogout;
                session.actived = rs.getBoolean("active");
                session.goldBar = 0;
                session.luotquay = 0;
                session.gold = 0L;
                session.eventPoint = 0;
                session.bdPlayer = 1.0;
                session.vnd = rs.getInt("vnd");
                session.tongnap = rs.getInt("tongnap");
                session.vip = 0;
                int secondsPass1 = (int) ((System.currentTimeMillis() - lastTimeLogin) / 1000);
                int secondsPass = (int) ((System.currentTimeMillis() - lastTimeLogout) / 1000);
                int deltaTime = (int) ((System.currentTimeMillis() - createTime) / 1000);

                if (rs.getBoolean("ban")) {
                    Service.gI().sendThongBaoOK(session, "Tài khoản này đang bị khóa. Liên hệ Admin để biết thêm thông tin");
                } else if (secondsPass1 < Manager.SECOND_WAIT_LOGIN) {
                    if (secondsPass < secondsPass1) {
                        Service.gI().sendWaitToLogin(session, Manager.SECOND_WAIT_LOGIN - secondsPass);
                        return null;
                    }
                    Service.gI().sendWaitToLogin(session, Manager.SECOND_WAIT_LOGIN - secondsPass1);
                    return null;
                } else if (lastTimeLogin > session.lastTimeLogout
                        && (plInGame = Client.gI().getPlayerByUser(session.userId)) != null) {
                    Client.gI().kickSession(plInGame.getSession());
                } else {
                    if (secondsPass < Manager.SECOND_WAIT_LOGIN) {
                        Service.gI().sendWaitToLogin(session, Manager.SECOND_WAIT_LOGIN - secondsPass);
                    } else {
                        rs.dispose();
                        rs = LocalManager.executeServerQuery("SELECT " + SELECT_PLAYER_COLUMNS + " FROM player WHERE account_id = ? LIMIT 1", session.userId);
                        if (!rs.first()) {
                            //-28 -4 version data game
                            DataGame.sendVersionGame(session);
                            //-77 small image version (khởi tạo SmallImage.imgNew cho màn hình tạo nhân vật)
                            DataGame.sendSmallVersion(session);
                            //-93 bg item version
                            DataGame.sendBgItemVersion(session);
                            //-31 data item background
                            DataGame.sendDataItemBG(session);
                            Service.gI().switchToCreateChar(session);
                        } else {
                            plInGame = Client.gI().getPlayerByUser(session.userId);
                            if (plInGame != null) {
                                Client.gI().kickSession(plInGame.getSession());
                            }
                            if ((player = loadPlayer(rs, false)) != null) {
                                player.deltaTime = deltaTime;
                                player.isNewMember = !Util.isTimeDifferenceGreaterThanNDays(createTime, 35);
                                LocalManager.executeCommonUpdate(
                                        "UPDATE account SET last_time_login = ?, ip_address = ?, server_login = ? WHERE id = ?",
                                        new Timestamp(System.currentTimeMillis()), session.ipAddress, Manager.SERVER, session.userId);
                            }
                        }
                    }
                }
                if (al != null) {
                    al.reset();
                }
            } else {
                Service.gI().sendThongBaoOK(session, "Thông tin tài khoản hoặc mật khẩu không chính xác");
                Service.gI().sendLoginFail(session, false);
                if (al != null) {
                    al.wrong();
                }
            }
        } catch (Exception e) {
            Logger.error(session.uu);
            if (player != null) {
                player.dispose();
                player = null;
            }
            Logger.logException(PlayerLoader.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
            }
        }
        return player;
    }

    public static Player loadById(long id) {
        Player player = null;
        LocalResultSet rs = null;
        try {
            rs = LocalManager.executeServerQuery("SELECT " + SELECT_PLAYER_COLUMNS + " FROM player WHERE id = ? LIMIT 1", id);
            if (rs.first() && (player = loadPlayer(rs, true)) != null) {
                player.isOffline = true;
                player.idMark.setLoadedAllDataPlayer(true);
            }
        } catch (Exception e) {
            if (player != null) {
                player.dispose();
                player = null;
            }
            Logger.logException(PlayerLoader.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
            }
        }
        return player;
    }

    private static Player loadPlayer(LocalResultSet rs, boolean isOffline) throws Exception {
        Player player = null;
        try {
            long plHp;
            long plMp;
            JsonList dataArray;

            player = new Player();

            //base info
            player.id = rs.getInt("id");
            player.name = rs.getString("name");
            player.head = rs.getShort("head");
            player.gender = rs.getByte("gender");
            if (player.head == -1) {
                switch (player.gender) {
                    case 0 ->
                        player.head = 64;
                    case 1 ->
                        player.head = 9;
                    case 2 ->
                        player.head = 6;
                }
            }
            player.haveTennisSpaceShip = rs.getBoolean("have_tennis_space_ship");

            int clanId = rs.getInt("clan_id");
            if (clanId != -1) {
                try {
                    Clan clan = ClanService.gI().getClanById(clanId);
                    for (ClanMember cm : clan.getMembers()) {
                        if (cm.id == player.id) {
                            if (!isOffline) {
                                clan.addMemberOnline(player);
                            }
                            player.clan = clan;
                            player.clanMember = cm;
                            break;
                        }
                    }
                } catch (Exception e) {
                    player.clan = null;
                }
            }

            //data kim lượng
            dataArray = parseArray(rs.getString("data_inventory"));
            if (dataArray.size() >= 3) {
                player.inventory.gold = getLong(dataArray, 0, 2000L);
                player.inventory.gem = getInt(dataArray, 1, 0);
                player.inventory.ruby = getInt(dataArray, 2, 0);
                player.inventory.coupon = getInt(dataArray, 3, 0);
                player.inventory.event = 0;
            }
            dataArray.clear();

            // Legacy column `checkNhanQua` removed from nrobakhi_sv1.player
            player.event.luotNhanNgocMienPhi = 1;
            player.event.luotNhanCapsuleBang = 1;

            //data tọa độ
            int defaultStartMap = 39 + player.gender;
            try {
                dataArray = parseArray(rs.getString("data_location"));
                int mapId = dataArray.size() >= 3 ? getInt(dataArray, 0, defaultStartMap) : defaultStartMap;
                player.location.x = dataArray.size() >= 3 ? getInt(dataArray, 1, 100) : 100;
                player.location.y = dataArray.size() >= 3 ? getInt(dataArray, 2, 384) : 384;
                player.location.lastTimeplayerMove = System.currentTimeMillis();
                if (mapId == 51 || MapService.gI().isMapDoanhTrai(mapId) || MapService.gI().isMapBlackBallWar(mapId) || MapService.gI().isMapSieuThanhThuy(mapId) || MapService.gI().isMapMabu2H(mapId)) {
                    mapId = player.gender + 21;
                    player.location.x = 300;
                    player.location.y = 336;
                }
                if (MapService.gI().isMapMaBu(mapId)) {
                    if (!TimeUtil.isMabuOpen()) {
                        mapId = player.gender + 21;
                        player.location.x = 300;
                        player.location.y = 336;
                    }
                }
                if (mapId == 112) {
                    player.location.y = 408;
                } else if (mapId == 129 || mapId == 113) {
                    player.location.y = 360;
                }
                if (mapId == 49) {
                    mapId = 45;
                    player.location.x = 359;
                    player.location.y = 408;
                }

                player.zone = MapService.gI().getMapCanJoin(player, mapId, -1);
            } catch (Exception e) {
                Logger.error(e + "\n");
                player.location.x = 100;
                player.location.y = 384;
                player.zone = MapService.gI().getMapCanJoin(player, defaultStartMap, -1);
            }
            dataArray.clear();

            //data chỉ số
            long defaultHp = player.gender == ConstPlayer.TRAI_DAT ? 200L : 100L;
            long defaultMp = player.gender == ConstPlayer.NAMEC ? 200L : 100L;
            long defaultDame = player.gender == ConstPlayer.XAYDA ? 15L : 12L;
            dataArray = parseArray(rs.getString("data_point"));
            player.nPoint.limitPower = (byte) getInt(dataArray, 0, 0);
            player.nPoint.power = getLong(dataArray, 1, 2000L);
            player.nPoint.tiemNang = getLong(dataArray, 2, 2000L);
            player.nPoint.stamina = (short) getInt(dataArray, 3, 1000);
            player.nPoint.maxStamina = (short) getInt(dataArray, 4, 1000);
            player.nPoint.hpg = getLong(dataArray, 5, defaultHp);
            player.nPoint.mpg = getLong(dataArray, 6, defaultMp);
            player.nPoint.dameg = getLong(dataArray, 7, defaultDame);
            if (player.nPoint.hpg <= 0) {
                player.nPoint.hpg = defaultHp;
            }
            if (player.nPoint.mpg <= 0) {
                player.nPoint.mpg = defaultMp;
            }
            if (player.nPoint.dameg <= 0) {
                player.nPoint.dameg = defaultDame;
            }
            player.nPoint.defg = getInt(dataArray, 8, 0);
            player.nPoint.critg = (byte) getInt(dataArray, 9, 0);
            player.nPoint.critdragon = (byte) getInt(dataArray, 10, 0);
            // index 11: Năng động
            plHp = getLong(dataArray, 12, player.nPoint.hpg);
            plMp = getLong(dataArray, 13, player.nPoint.mpg);
            if (plHp <= 0) {
                plHp = player.nPoint.hpg;
            }
            if (plMp <= 0) {
                plMp = player.nPoint.mpg;
            }
            dataArray.clear();

            //data đậu thần
            dataArray = parseArray(rs.getString("data_magic_tree"));
            byte level = (byte) Math.max(1, getInt(dataArray, 0, 1));
            byte currPea = (byte) getInt(dataArray, 1, 5);
            boolean isUpgrade = getInt(dataArray, 2, 0) == 1;
            long lastTimeHarvest = getLong(dataArray, 3, System.currentTimeMillis());
            long lastTimeUpgrade = getLong(dataArray, 4, System.currentTimeMillis());
            player.magicTree = new MagicTree(player, level, currPea, lastTimeHarvest, isUpgrade, lastTimeUpgrade);
            dataArray.clear();

            //data phần thưởng sao đen (hỗ trợ cả [s1..s7] lẫn [[timeOut, lastTime, qty], ...])
            dataArray = parseArray(rs.getString("data_black_ball"));
            int maxBalls = Math.min(dataArray.size(), player.rewardBlackBall.timeOutOfDateReward.length);
            for (int i = 0; i < maxBalls; i++) {
                Object entry = dataArray.get(i);
                Object parsedEntry = entry instanceof String ? JsonCodec.parseDynamic((String) entry) : entry;
                if (parsedEntry instanceof JsonList dataBlackBall && dataBlackBall.size() >= 2) {
                    player.rewardBlackBall.timeOutOfDateReward[i] = getLong(dataBlackBall, 0, 0L);
                    player.rewardBlackBall.lastTimeGetReward[i] = getLong(dataBlackBall, 1, 0L);
                    int defaultQty = player.rewardBlackBall.timeOutOfDateReward[i] != 0 ? 1 : 0;
                    player.rewardBlackBall.quantilyBlackBall[i] = getInt(dataBlackBall, 2, defaultQty);
                } else if (parsedEntry != null) {
                    long timeOut = getLong(dataArray, i, 0L);
                    player.rewardBlackBall.timeOutOfDateReward[i] = timeOut;
                    player.rewardBlackBall.lastTimeGetReward[i] = 0L;
                    player.rewardBlackBall.quantilyBlackBall[i] = timeOut > 0 ? 1 : 0;
                }
            }
            dataArray.clear();

            //data body
            dataArray = parseArray(rs.getString("items_body"));
            for (int i = 0; i < dataArray.size(); i++) {
                Item item;
                JsonList dataItem = parseNestedArray(dataArray.get(i));
                short tempId = (short) getInt(dataItem, 0, -1);
                if (tempId != -1) {
                    item = ItemService.gI().createNewItem(tempId, getInt(dataItem, 1, 1));
                    JsonList options = parseArray(getString(dataItem, 2, "[]").replaceAll("\"", ""));
                    for (int j = 0; j < options.size(); j++) {
                        JsonList opt = parseNestedArray(options.get(j));
                        if (opt.size() >= 2) {
                            item.itemOptions.add(new Item.ItemOption(getInt(opt, 0, 0), getInt(opt, 1, 0)));
                        }
                    }
                    item.createTime = getLong(dataItem, 3, System.currentTimeMillis());
                    if (ItemService.gI().isOutOfDateTime(item)) {
                        item = ItemService.gI().createItemNull();
                    }
                } else {
                    item = ItemService.gI().createItemNull();
                }
                player.inventory.itemsBody.add(item);
            }
            if (player.inventory.itemsBody.size() == 10) {
                player.inventory.itemsBody.add(ItemService.gI().createItemNull());
            }
            dataArray.clear();

            //data bag
            dataArray = parseArray(rs.getString("items_bag"));
            for (int i = 0; i < dataArray.size(); i++) {
                Item item;
                JsonList dataItem = parseNestedArray(dataArray.get(i));
                short tempId = (short) getInt(dataItem, 0, -1);
                if (tempId != -1) {
                    item = ItemService.gI().createNewItem(tempId, getInt(dataItem, 1, 1));
                    JsonList options = parseArray(getString(dataItem, 2, "[]").replaceAll("\"", ""));
                    for (int j = 0; j < options.size(); j++) {
                        JsonList opt = parseNestedArray(options.get(j));
                        if (opt.size() >= 2) {
                            item.itemOptions.add(new Item.ItemOption(getInt(opt, 0, 0), getInt(opt, 1, 0)));
                        }
                    }
                    item.createTime = getLong(dataItem, 3, System.currentTimeMillis());
                    if (ItemService.gI().isOutOfDateTime(item)) {
                        item = ItemService.gI().createItemNull();
                    }
                } else {
                    item = ItemService.gI().createItemNull();
                }
                player.inventory.itemsBag.add(item);
            }
            dataArray.clear();

            //data box
            dataArray = parseArray(rs.getString("items_box"));
            for (int i = 0; i < dataArray.size(); i++) {
                Item item;
                JsonList dataItem = parseNestedArray(dataArray.get(i));
                short tempId = (short) getInt(dataItem, 0, -1);
                if (tempId != -1) {
                    item = ItemService.gI().createNewItem(tempId, getInt(dataItem, 1, 1));
                    JsonList options = parseArray(getString(dataItem, 2, "[]").replaceAll("\"", ""));
                    for (int j = 0; j < options.size(); j++) {
                        JsonList opt = parseNestedArray(options.get(j));
                        if (opt.size() >= 2) {
                            item.itemOptions.add(new Item.ItemOption(getInt(opt, 0, 0), getInt(opt, 1, 0)));
                        }
                    }
                    item.createTime = getLong(dataItem, 3, System.currentTimeMillis());
                    if (item.template != null && item.template.id == 2132) {
                        SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");
                        try {
                            Date currentDate = new Date(item.createTime);
                            Date startDate = formatter.parse("15/03/2024");
                            Date endDate = formatter.parse("28/03/2024");
                            if (currentDate.compareTo(startDate) >= 0 && currentDate.compareTo(endDate) <= 0) {
                                LoggerFactory.getLogger(PlayerLoader.class).info("{}", (Object) ("Thu hồi cải trang rồng lộn bug."));
                                item = ItemService.gI().createItemNull();
                            }
                        } catch (ParseException e) {
                            Logger.logException(PlayerLoader.class, e);
                        }
                    }
                    if (ItemService.gI().isOutOfDateTime(item)) {
                        item = ItemService.gI().createItemNull();
                    }
                } else {
                    item = ItemService.gI().createItemNull();
                }
                player.inventory.itemsBox.add(item);
            }
            dataArray.clear();

            //data box caitrang (tủ cải trang)
            dataArray = parseArray(rs.getString("items_box_caitrang"));
            for (int i = 0; i < dataArray.size(); i++) {
                Item item;
                JsonList dataItem = parseNestedArray(dataArray.get(i));
                short tempId = (short) getInt(dataItem, 0, -1);
                if (tempId != -1) {
                    item = ItemService.gI().createNewItem(tempId, getInt(dataItem, 1, 1));
                    JsonList options = parseArray(getString(dataItem, 2, "[]").replaceAll("\"", ""));
                    for (int j = 0; j < options.size(); j++) {
                        JsonList opt = parseNestedArray(options.get(j));
                        if (opt.size() >= 2) {
                            item.itemOptions.add(new Item.ItemOption(getInt(opt, 0, 0), getInt(opt, 1, 0)));
                        }
                    }
                    item.createTime = getLong(dataItem, 3, System.currentTimeMillis());
                    if (ItemService.gI().isOutOfDateTime(item)) {
                        item = ItemService.gI().createItemNull();
                    }
                } else {
                    item = ItemService.gI().createItemNull();
                }
                player.inventory.itemsBoxCaiTrang.add(item);
            }
            dataArray.clear();

            //data box lucky round
            dataArray = parseArray(rs.getString("items_box_lucky_round"));
            for (int i = 0; i < dataArray.size(); i++) {
                JsonList dataItem = parseNestedArray(dataArray.get(i));
                short tempId = (short) getInt(dataItem, 0, -1);
                if (tempId != -1) {
                    Item item = ItemService.gI().createNewItem(tempId, getInt(dataItem, 1, 1));
                    JsonList options = parseArray(getString(dataItem, 2, "[]").replaceAll("\"", ""));
                    for (int j = 0; j < options.size(); j++) {
                        JsonList opt = parseNestedArray(options.get(j));
                        if (opt.size() >= 2) {
                            item.itemOptions.add(new Item.ItemOption(getInt(opt, 0, 0), getInt(opt, 1, 0)));
                        }
                    }
                    player.inventory.itemsBoxCrackBall.add(item);
                }
            }
            dataArray.clear();

            //data item da ban
            dataArray = parseArray(rs.getString("items_daban"));
            for (int i = 0; i < dataArray.size() && i < 20; i++) {
                JsonList dataItem = parseNestedArray(dataArray.get(i));
                short tempId = (short) getInt(dataItem, 0, -1);
                if (tempId != -1) {
                    Item item = ItemService.gI().createNewItem(tempId, getInt(dataItem, 1, 1));
                    JsonList options = parseArray(getString(dataItem, 2, "[]").replaceAll("\"", ""));
                    for (int j = 0; j < options.size(); j++) {
                        JsonList opt = parseNestedArray(options.get(j));
                        if (opt.size() >= 2) {
                            item.itemOptions.add(new Item.ItemOption(getInt(opt, 0, 0), getInt(opt, 1, 0)));
                        }
                    }
                    item.createTime = getLong(dataItem, 3, System.currentTimeMillis());
                    if (item.template != null && item.template.id == 2322) {
                        SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");
                        try {
                            Date currentDate = new Date(item.createTime);
                            Date startDate = formatter.parse("06/02/2025");
                            Date endDate = formatter.parse("28/06/2025");
                            if (currentDate.compareTo(startDate) >= 0 && currentDate.compareTo(endDate) <= 0) {
                                LoggerFactory.getLogger(PlayerLoader.class).info("{}", (Object) ("Thu hồi đệ tử dám mặc ván bay."));
                                item = ItemService.gI().createItemNull();
                            }
                        } catch (ParseException e) {
                            Logger.logException(PlayerLoader.class, e);
                        }
                    }
                    if (!ItemService.gI().isOutOfDateTime(item)) {
                        player.inventory.itemsDaBan.add(item);
                    }
                }
            }
            dataArray.clear();

            //data friends
            dataArray = parseArray(rs.getString("friends"));
            for (int i = 0; i < dataArray.size(); i++) {
                JsonList dataFE = parseNestedArray(dataArray.get(i));
                if (dataFE.size() >= 7) {
                    Friend friend = new Friend();
                    friend.id = getInt(dataFE, 0, 0);
                    friend.name = getString(dataFE, 1, "");
                    friend.head = (short) getInt(dataFE, 2, 0);
                    friend.body = (short) getInt(dataFE, 3, 0);
                    friend.leg = (short) getInt(dataFE, 4, 0);
                    friend.bag = (byte) getInt(dataFE, 5, -1);
                    friend.power = getLong(dataFE, 6, 0L);
                    player.friends.add(friend);
                }
            }
            dataArray.clear();

            //data enemies
            dataArray = parseArray(rs.getString("enemies"));
            for (int i = 0; i < dataArray.size(); i++) {
                JsonList dataFE = parseNestedArray(dataArray.get(i));
                if (dataFE.size() >= 7) {
                    Enemy enemy = new Enemy();
                    enemy.id = getInt(dataFE, 0, 0);
                    enemy.name = getString(dataFE, 1, "");
                    enemy.head = (short) getInt(dataFE, 2, 0);
                    enemy.body = (short) getInt(dataFE, 3, 0);
                    enemy.leg = (short) getInt(dataFE, 4, 0);
                    enemy.bag = (byte) getInt(dataFE, 5, -1);
                    enemy.power = getLong(dataFE, 6, 0L);
                    player.enemies.add(enemy);
                }
            }
            dataArray.clear();

            //data nội tại
            dataArray = parseArray(rs.getString("data_intrinsic"));
            if (!dataArray.isEmpty()) {
                byte intrinsicId = (byte) getInt(dataArray, 0, 0);
                player.playerIntrinsic.intrinsic = IntrinsicService.gI().getIntrinsicById(intrinsicId);
                if (player.playerIntrinsic.intrinsic != null) {
                    player.playerIntrinsic.intrinsic.param1 = (short) getInt(dataArray, 1, 0);
                    player.playerIntrinsic.intrinsic.param2 = (short) getInt(dataArray, 2, 0);
                }
                player.playerIntrinsic.countOpen = (byte) getInt(dataArray, 3, 0);
                if (dataArray.size() > 7) {
                    player.effectSkill.isIntrinsic = getBool(dataArray, 4, false);
                    player.effectSkill.skillID = getInt(dataArray, 5, 0);
                    player.effectSkill.cooldown = getInt(dataArray, 6, 0);
                    player.effectSkill.lastTimeUseSkill = getLong(dataArray, 7, 0L);
                }
            }
            dataArray.clear();

            //data item time
            dataArray = parseArray(rs.getString("data_item_time"));
            int timeBoHuyet = getInt(dataArray, 0, 0);
            int timeBoHuyet2 = getInt(dataArray, 1, 0);
            int timeBoKhi = getInt(dataArray, 2, 0);
            int timeBoKhi2 = getInt(dataArray, 3, 0);
            int timeGiapXen = getInt(dataArray, 4, 0);
            int timeGiapXen2 = getInt(dataArray, 5, 0);
            int timeCuongNo = getInt(dataArray, 6, 0);
            int timeCuongNo2 = getInt(dataArray, 7, 0);
            int timeAnDanh = getInt(dataArray, 8, 0);
            int timeAnDanh2 = getInt(dataArray, 9, 0);
            int timeOpenPower = getInt(dataArray, 10, 0);
            int timeMayDo = getInt(dataArray, 11, 0);
            int timeKhoBauX2 = getInt(dataArray, 12, 0);
            long timeCoBonLa = 0L;
            int timeMeal = getInt(dataArray, 14, 0);
            int iconMeal = getInt(dataArray, 15, 0);
            int timeUseTDLT = getInt(dataArray, 16, 0);
            int timeUseCMS = getInt(dataArray, 17, 0);
            int timeUseGTPT = getInt(dataArray, 18, 0);
            int timeUseDK = getInt(dataArray, 19, 0);
            int timeUseRX = getInt(dataArray, 20, 0);
            int timeMeal2 = getInt(dataArray, 21, 0);
            int iconMeal2 = getInt(dataArray, 22, 0);
            int timeUseNCD = getInt(dataArray, 24, 0);
            int timeBuaSanta = getInt(dataArray, 25, 0);
            long timeKilis = getLong(dataArray, 26, 0L);
            long timeNuocMia1 = getLong(dataArray, 27, 0L);
            long timeNuocMia2 = getLong(dataArray, 28, 0L);
            long timeNuocMia3 = getLong(dataArray, 29, 0L);

            player.itemTime.lastTimeBoHuyet = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeBoHuyet);
            player.itemTime.lastTimeBoKhi = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeBoKhi);
            player.itemTime.lastTimeGiapXen = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeGiapXen);
            player.itemTime.lastTimeCuongNo = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeCuongNo);
            player.itemTime.lastTimeAnDanh = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeAnDanh);
            player.itemTime.lastTimeBoHuyet2 = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeBoHuyet2);
            player.itemTime.lastTimeBoKhi2 = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeBoKhi2);
            player.itemTime.lastTimeGiapXen2 = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeGiapXen2);
            player.itemTime.lastTimeCuongNo2 = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeCuongNo2);
            player.itemTime.lastTimeAnDanh2 = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeAnDanh2);
            player.itemTime.lastTimeOpenPower = System.currentTimeMillis() - (ItemTime.TIME_OPEN_POWER - timeOpenPower);
            player.itemTime.lastTimeUseMayDo = System.currentTimeMillis() - (ItemTime.TIME_MAY_DO - timeMayDo);
            player.itemTime.lastTimeUseCoBonLa = System.currentTimeMillis() - (ItemTime.TIME_CO_BON_LA - timeCoBonLa);
            player.itemTime.lastTimeUseKhoBauX2 = System.currentTimeMillis() - (ItemTime.TIME_MAY_DO2 - timeKhoBauX2);
            player.itemTime.lastTimeBuaSanta = System.currentTimeMillis() - (ItemTime.TIME_BUA_SANTA - timeBuaSanta);
            player.itemTime.lastTimeEatMeal = System.currentTimeMillis() - (ItemTime.TIME_EAT_MEAL - timeMeal);
            player.itemTime.timeTDLT = timeUseTDLT * 60 * 1000;
            player.itemTime.lastTimeUseTDLT = System.currentTimeMillis();
            player.itemTime.lastTimeUseCMS = System.currentTimeMillis() - (ItemTime.TIME_CMS - timeUseCMS);
            player.itemTime.lastTimeUseGTPT = System.currentTimeMillis() - (ItemTime.TIME_ITEM - timeUseGTPT);
            player.itemTime.lastTimeUseDK = System.currentTimeMillis() - (ItemTime.TIME_DK - timeUseDK);
            player.itemTime.timeRX = timeUseRX * 60 * 1000;
            player.itemTime.lastTimeUseRX = System.currentTimeMillis();
            player.itemTime.lastTimeEatMeal2 = System.currentTimeMillis() - (ItemTime.TIME_EAT_MEAL - timeMeal2);
            player.itemTime.lastTimeUseNCD = System.currentTimeMillis() - (ItemTime.TIME_NCD - timeUseNCD);

            player.itemTime.iconMeal = iconMeal;
            player.itemTime.isEatMeal = timeMeal != 0;
            player.itemTime.isUseBoHuyet = timeBoHuyet != 0;
            player.itemTime.isUseBoKhi = timeBoKhi != 0;
            player.itemTime.isUseGiapXen = timeGiapXen != 0;
            player.itemTime.isUseCuongNo = timeCuongNo != 0;
            player.itemTime.isUseAnDanh = timeAnDanh != 0;
            player.itemTime.isUseBoHuyet2 = timeBoHuyet2 != 0;
            player.itemTime.isUseBoKhi2 = timeBoKhi2 != 0;
            player.itemTime.isUseGiapXen2 = timeGiapXen2 != 0;
            player.itemTime.isUseCuongNo2 = timeCuongNo2 != 0;
            player.itemTime.isUseAnDanh2 = timeAnDanh2 != 0;
            player.itemTime.isOpenPower = timeOpenPower != 0;
            player.itemTime.isUseMayDo = timeMayDo != 0;
            player.itemTime.isUseKhoBauX2 = timeKhoBauX2 != 0;
            player.itemTime.isUseBuaSanta = timeBuaSanta != 0;
            player.itemTime.isUseTDLT = timeUseTDLT != 0;
            player.itemTime.isUseCMS = timeUseCMS != 0;
            player.itemTime.isUseGTPT = timeUseGTPT != 0;
            player.itemTime.isUseDK = timeUseDK != 0;
            player.itemTime.isUseRX = timeUseRX != 0;
            player.itemTime.iconMeal2 = iconMeal2;
            player.itemTime.isEatMeal2 = timeMeal2 != 0;
            player.itemTime.isUseNCD = timeUseNCD != 0;
            player.itemTime.isUseKilis = timeKilis != 0;
            player.itemTime.isUseNuocMia1 = timeNuocMia1 != 0;
            player.itemTime.isUseNuocMia2 = timeNuocMia2 != 0;
            player.itemTime.isUseNuocMia3 = timeNuocMia3 != 0;
            dataArray.clear();

            //data nhiệm vụ (tách 3 cột task_id, sub_task, task_time trong nrobakhi_sv1.player)
            int taskId = rs.getInt("task_id");
            int subTask = rs.getInt("sub_task");
            long taskTime = rs.getLong("task_time");
            TaskMain taskMain = TaskService.gI().getTaskMainById(player, taskId);
            if (taskMain != null) {
                if (!taskMain.subTasks.isEmpty()) {
                    taskMain.index = Math.max(0, Math.min(subTask, taskMain.subTasks.size() - 1));
                    taskMain.subTasks.get(taskMain.index).count = 0;
                } else {
                    taskMain.index = 0;
                }
                taskMain.lastTime = taskTime > 0 ? taskTime : System.currentTimeMillis();
            }
            player.playerTask.taskMain = taskMain;

            //data nhiệm vụ hàng ngày
            dataArray = parseArray(rs.getString("data_side_task"));
            String format = "dd-MM-yyyy";
            long receivedTime = 0L;
            Date date = new Date(0L);
            if (dataArray.size() >= 6) {
                receivedTime = getLong(dataArray, 1, 0L);
                date = new Date(receivedTime);
                if (TimeUtil.formatTime(date, format).equals(TimeUtil.formatTime(new Date(), format))) {
                    player.playerTask.sideTask.template = TaskService.gI().getSideTaskTemplateById(getInt(dataArray, 0, 0));
                    player.playerTask.sideTask.count = getInt(dataArray, 2, 0);
                    player.playerTask.sideTask.maxCount = getInt(dataArray, 3, 0);
                    player.playerTask.sideTask.leftTask = getInt(dataArray, 4, 0);
                    player.playerTask.sideTask.level = getInt(dataArray, 5, 0);
                    player.playerTask.sideTask.receivedTime = receivedTime;
                }
            }
            dataArray.clear();

            //data trứng bư
            dataArray = parseArray(rs.getString("data_mabu_egg"));
            if (dataArray.size() >= 2) {
                player.mabuEgg = new MabuEgg(player, getLong(dataArray, 0, 0L), getLong(dataArray, 1, 0L));
            }
            dataArray.clear();

            //data dua hau
            dataArray = parseArray(rs.getString("data_duahau_egg"));
            if (dataArray.size() >= 2) {
                player.DuaHauEgg = new DuaHauEgg(player, getLong(dataArray, 0, 0L), getLong(dataArray, 1, 0L));
            }
            dataArray.clear();

            //data trứng linh thú
            String linhThuEggRaw = rs.getString("data_linh_thu_egg");
            player.dataLinhThuEgg = (linhThuEggRaw != null && !linhThuEggRaw.isBlank()) ? linhThuEggRaw : "[]";

            //data bùa
            dataArray = parseArray(rs.getString("data_charm"));
            player.charms.tdTriTue = getLong(dataArray, 0, 0L);
            player.charms.tdManhMe = getLong(dataArray, 1, 0L);
            player.charms.tdDaTrau = getLong(dataArray, 2, 0L);
            player.charms.tdOaiHung = getLong(dataArray, 3, 0L);
            player.charms.tdBatTu = getLong(dataArray, 4, 0L);
            player.charms.tdDeoDai = getLong(dataArray, 5, 0L);
            player.charms.tdThuHut = getLong(dataArray, 6, 0L);
            player.charms.tdDeTu = getLong(dataArray, 7, 0L);
            player.charms.tdTriTue3 = getLong(dataArray, 8, 0L);
            player.charms.tdTriTue4 = getLong(dataArray, 9, 0L);
            dataArray.clear();

            //data skill
            dataArray = parseArray(rs.getString("skills"));
            for (int i = 0; i < dataArray.size(); i++) {
                JsonList dataSkill = parseNestedArray(dataArray.get(i));
                if (dataSkill.size() < 2) {
                    continue;
                }
                int tempId = getInt(dataSkill, 0, 0);
                byte point = (byte) getInt(dataSkill, 1, 0);
                Skill skill;
                if (point != 0) {
                    skill = SkillUtil.createSkill(tempId, point);
                } else {
                    skill = SkillUtil.createSkillLevel0(tempId);
                }
                long lastUse = getLong(dataSkill, 2, 0L);
                skill.lastTimeUseThisSkill = lastUse > System.currentTimeMillis() ? 0L : lastUse;
                if (dataSkill.size() > 3) {
                    skill.currLevel = (short) getInt(dataSkill, 3, 0);
                }
                player.playerSkill.skills.add(skill);
            }
            if (player.playerSkill.skills.isEmpty()) {
                int baseSkillId = player.gender == ConstPlayer.TRAI_DAT
                        ? Skill.DRAGON : (player.gender == ConstPlayer.NAMEC ? Skill.DEMON : Skill.GALICK);
                Skill baseSkill = SkillUtil.createSkill(baseSkillId, 1);
                player.playerSkill.skills.add(baseSkill);
                player.playerSkill.skillShortCut[0] = (byte) baseSkillId;
                player.playerSkill.skillSelect = baseSkill;
            }
            dataArray.clear();

            //data skill shortcut
            dataArray = parseArray(rs.getString("skills_shortcut"));
            int maxShortcut = Math.min(dataArray.size(), player.playerSkill.skillShortCut.length);
            for (int i = 0; i < maxShortcut; i++) {
                player.playerSkill.skillShortCut[i] = (byte) getInt(dataArray, i, -1);
            }

            for (int i : player.playerSkill.skillShortCut) {
                if (player.playerSkill.getSkillbyId(i) != null && player.playerSkill.getSkillbyId(i).damage > 0) {
                    player.playerSkill.skillSelect = player.playerSkill.getSkillbyId(i);
                    break;
                }
            }
            if (player.playerSkill.skillSelect == null) {
                player.playerSkill.skillSelect = player.playerSkill.getSkillbyId(player.gender == ConstPlayer.TRAI_DAT
                        ? Skill.DRAGON : (player.gender == ConstPlayer.NAMEC ? Skill.DEMON : Skill.GALICK));
            }
            dataArray.clear();

            //notify
            player.notify = rs.getString("notify");
            // data pet
            JsonList petData = parseArray(rs.getString("pet"));
            if (petData.size() >= 4) {
                dataArray = parseNestedArray(petData.get(0));
                Pet pet = new Pet(player);
                pet.id = -player.id;
                pet.typePet = (byte) getInt(dataArray, 0, 0);
                pet.type = (byte) getInt(dataArray, 0, 0);
                pet.gender = (byte) getInt(dataArray, 1, 0);
                pet.name = getString(dataArray, 2, "Đệ tử");
                player.fusion.typeFusion = (byte) getInt(dataArray, 3, 0);
                player.fusion.lastTimeFusion = System.currentTimeMillis()
                        - (Fusion.TIME_FUSION - getInt(dataArray, 4, 0));
                pet.status = (byte) getInt(dataArray, 5, 0);

                // data chỉ số
                dataArray = parseNestedArray(petData.get(1));
                pet.nPoint.limitPower = (byte) getInt(dataArray, 0, 0);
                pet.nPoint.power = getLong(dataArray, 1, 2000L);
                pet.nPoint.tiemNang = getLong(dataArray, 2, 0L);
                pet.nPoint.stamina = (short) getInt(dataArray, 3, 1000);
                pet.nPoint.maxStamina = (short) getInt(dataArray, 4, 1000);
                pet.nPoint.hpg = Math.max(100L, getLong(dataArray, 5, 1000L));
                pet.nPoint.mpg = Math.max(100L, getLong(dataArray, 6, 1000L));
                pet.nPoint.dameg = Math.max(10L, getLong(dataArray, 7, 50L));
                pet.nPoint.defg = getInt(dataArray, 8, 0);
                pet.nPoint.critg = getInt(dataArray, 9, 0);
                long hp = getLong(dataArray, 10, pet.nPoint.hpg);
                long mp = getLong(dataArray, 11, pet.nPoint.mpg);

                //data body
                dataArray = parseNestedArray(petData.get(2));
                for (int i = 0; i < dataArray.size(); i++) {
                    Item item;
                    JsonList dataItem = parseNestedArray(dataArray.get(i));
                    short tempId = (short) getInt(dataItem, 0, -1);
                    if (tempId != -1) {
                        item = ItemService.gI().createNewItem(tempId, getInt(dataItem, 1, 1));
                        JsonList options = parseArray(getString(dataItem, 2, "[]").replaceAll("\"", ""));
                        for (int j = 0; j < options.size(); j++) {
                            JsonList opt = parseNestedArray(options.get(j));
                            if (opt.size() >= 2) {
                                item.itemOptions.add(new Item.ItemOption(getInt(opt, 0, 0), getInt(opt, 1, 0)));
                            }
                        }
                        item.createTime = getLong(dataItem, 3, System.currentTimeMillis());
                        if (item.template != null && item.template.id == 2132) {
                            SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");
                            try {
                                Date currentDate = new Date(item.createTime);
                                Date startDate = formatter.parse("15/03/2024");
                                Date endDate = formatter.parse("28/03/2024");
                                if (currentDate.compareTo(startDate) >= 0 && currentDate.compareTo(endDate) <= 0) {
                                    LoggerFactory.getLogger(PlayerLoader.class).info("{}", (Object) ("Thu hồi cải trang rồng lộn bug."));
                                    item = ItemService.gI().createItemNull();
                                }
                            } catch (ParseException e) {
                                Logger.logException(PlayerLoader.class, e);
                            }
                        }
                        if (ItemService.gI().isOutOfDateTime(item)) {
                            item = ItemService.gI().createItemNull();
                        }
                    } else {
                        item = ItemService.gI().createItemNull();
                    }
                    pet.inventory.itemsBody.add(item);
                }
                int requiredSize;
                switch (pet.typePet) {
                    case 2: // Uub
                    case 3: // kid beer
                    case 4: // kid jiren
                        requiredSize = 9;
                        break;
                    default:
                        requiredSize = 7;
                        break;
                }
                while (pet.inventory.itemsBody.size() < requiredSize) {
                    pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
                }
                // data skills
                dataArray = parseNestedArray(petData.get(3));
                for (int i = 0; i < dataArray.size(); i++) {
                    JsonList skillTemp = parseNestedArray(dataArray.get(i));
                    if (skillTemp.size() < 2) {
                        continue;
                    }
                    int tempId = getInt(skillTemp, 0, -1);
                    byte point = (byte) getInt(skillTemp, 1, 0);
                    Skill skill;
                    if (point != 0) {
                        skill = SkillUtil.createSkill(tempId, point);
                    } else {
                        skill = SkillUtil.createSkillLevel0(tempId);
                    }
                    if (skillTemp.size() > 2) {
                        skill.lastTimeUseThisSkill = getLong(skillTemp, 2, 0L);
                    }
                    if (skillTemp.size() > 3) {
                        skill.currLevel = (short) getInt(skillTemp, 3, 0);
                    }
                    if (skill.template != null) {
                        switch (skill.template.id) {
                            case Skill.KAMEJOKO, Skill.MASENKO, Skill.ANTOMIC ->
                                skill.coolDown = 1000;
                        }
                    }
                    pet.playerSkill.skills.add(skill);
                }

                int maxSkillCount = 4;
                if (pet.typePet == 3 || pet.typePet == 4) {
                    maxSkillCount = 5;
                }
                while (pet.playerSkill.skills.size() < maxSkillCount) {
                    pet.playerSkill.skills.add(SkillUtil.createSkillLevel0(-1));
                }

                pet.nPoint.hp = hp;
                pet.nPoint.mp = mp;
                player.pet = pet;
            }

            //Data bảo vệ tài khoản
            dataArray = parseArray(rs.getString("baovetaikhoan"));
            player.security.mbv = getInt(dataArray, 0, 0);
            player.security.enabled = getBool(dataArray, 1, false);
            player.security.mbvtime = getLong(dataArray, 2, System.currentTimeMillis());
            dataArray.clear();

            // data rada card
            dataArray = parseArray(rs.getString("data_card"));
            for (int i = 0; i < dataArray.size(); i++) {
                if (dataArray.get(i) instanceof JsonMap obj) {
                    try {
                        short cardId = Short.parseShort(String.valueOf(obj.get("id")));
                        byte amount = Byte.parseByte(String.valueOf(obj.get("amount")));
                        byte max = Byte.parseByte(String.valueOf(obj.get("max")));
                        byte cardLevel = Byte.parseByte(String.valueOf(obj.get("level")));
                        JsonList optArr = parseNestedArray(obj.get("option"));
                        byte used = Byte.parseByte(String.valueOf(obj.get("used")));
                        player.Cards.add(new Card(cardId, amount, max, cardLevel, loadOptionCard(optArr), used));
                    } catch (Exception e) {
                        Logger.logException(PlayerLoader.class, e);
                    }
                }
            }
            dataArray.clear();

            // Runtime defaults for transient session-only flags
            player.lastPkCommesonTime = 0L;
            player.joinCDRD = false;
            player.talkToThuongDe = false;
            player.talkToThanMeo = false;
            player.doesNotAttack = false;
            player.lastTimePlayerNotAttack = System.currentTimeMillis();

            //data Rương gỗ
            dataArray = parseArray(rs.getString("ruonggo"));
            player.woodChest.levelWoodChest = getInt(dataArray, 0, 0);
            player.woodChest.goldChallenge = getLong(dataArray, 1, 50000000L);
            player.woodChest.rubyChallenge = getLong(dataArray, 2, 100L);
            player.woodChest.lastTimeRewardWoodChest = getLong(dataArray, 3, System.currentTimeMillis());
            player.lastTimePKDHVT23 = getLong(dataArray, 4, 0L);
            dataArray.clear();

            // Runtime defaults for Siêu thần thủy
            player.winSTT = false;
            player.lastTimeWinSTT = 0L;
            player.callBossPocolo = false;

            //data Võ đài sinh tử
            dataArray = parseArray(rs.getString("vodaisinhtu"));
            if (dataArray.size() >= 4) {
                player.deathArena.haveRewardVDST = getBool(dataArray, 0, false);
                player.deathArena.thoiVangVoDaiSinhTu = getInt(dataArray, 1, 0);
                player.deathArena.lastTimePKVoDaiSinhTu = getLong(dataArray, 2, 0L);
                player.deathArena.timePKVDST = getLong(dataArray, 3, 0L);
            }
            dataArray.clear();

            player.lastTimeShenronAppeared = 0L;
            player.event.setEventPoint(0);

            //data luyện tập
            dataArray = parseArray(rs.getString("data_luyentap"));
            player.traning.levelLuyenTap = getInt(dataArray, 0, 0);
            player.traning.dangKyTapTuDong = getBool(dataArray, 1, false);
            player.traning.mapIdDangTapTuDong = getInt(dataArray, 2, -1);
            player.traning.tnsmLuyenTap = getInt(dataArray, 3, 0);
            player.traning.lastTimeOffline = getLong(dataArray, 4, System.currentTimeMillis());
            if (dataArray.size() > 9) {
                player.traning.setTop(getInt(dataArray, 5, 0));
                player.traning.setTime(getInt(dataArray, 6, 0));
                player.traning.setLastTime(getLong(dataArray, 7, 0L));
                player.traning.setLastTop(getInt(dataArray, 8, 0));
                player.traning.setLastRewardTime(getLong(dataArray, 9, 0L));
            }
            dataArray.clear();

            //data giới hạn ngày (data_daily_limit — tương thích ngược khi NULL)
            loadDailyLimit(player, rs.getString("data_daily_limit"));

            //data nhiệm vụ bang hàng ngày
            dataArray = parseArray(rs.getString("data_clan_task"));
            if (dataArray.size() >= 6) {
                format = "dd-MM-yyyy";
                receivedTime = getLong(dataArray, 1, 0L);
                date = new Date(receivedTime);
                if (TimeUtil.formatTime(date, format).equals(TimeUtil.formatTime(new Date(), format))) {
                    player.playerTask.clanTask.template = TaskService.gI().getClanTaskTemplateById(getInt(dataArray, 0, 0));
                    player.playerTask.clanTask.count = getInt(dataArray, 2, 0);
                    player.playerTask.clanTask.maxCount = getInt(dataArray, 3, 0);
                    player.playerTask.clanTask.leftTask = getInt(dataArray, 4, 0);
                    player.playerTask.clanTask.level = getInt(dataArray, 5, 0);
                    player.playerTask.clanTask.receivedTime = receivedTime;
                }
            }
            dataArray.clear();

            // VIP (cột vip & time_vip trong nrobakhi_sv1.player)
            player.vip = rs.getByte("vip");
            player.timevip = rs.getLong("time_vip");
            player.kolTask.vipPurchaseCount = 0;

            //data học bí kíp & kỹ năng đã mua (data_learn_skill — tương thích ngược khi NULL)
            loadLearnSkill(player, rs.getString("data_learn_skill"));

            //data super rank
            SuperRankRepository.loadData(player);

            if (Util.isAfterMidnight(player.superRank.lastPKTime)) {
                if (player.superRank.ticket < 3) {
                    player.superRank.ticket++;
                }
                player.superRank.lastPKTime = System.currentTimeMillis();
            }

            //data achievement
            dataArray = parseArray(rs.getString("data_achievement"));
            for (int i = 0; i < Manager.ACHIEVEMENT_TEMPLATE.size(); i++) {
                AchievementQuest aq;
                if (i < dataArray.size()) {
                    JsonList data = parseNestedArray(dataArray.get(i));
                    aq = new AchievementQuest(getLong(data, 0, 0L), getBool(data, 1, false));
                } else {
                    aq = new AchievementQuest(0, false);
                }
                player.achievement.add(aq);
            }
            dataArray.clear();

            //Giftcode
            dataArray = parseArray(rs.getString("giftcode"));
            for (int i = 0; i < dataArray.size(); i++) {
                String code = getString(dataArray, i, "");
                if (!code.isEmpty()) {
                    player.giftCode.add(code);
                }
            }
            dataArray.clear();
            try {
                Timestamp firstLoginTs = rs.getTimestamp("firstTimeLogin");
                player.firstTimeLogin = firstLoginTs != null ? firstLoginTs : new Timestamp(System.currentTimeMillis());
            } catch (Exception e) {
                player.firstTimeLogin = new Timestamp(System.currentTimeMillis());
            }

            if (player.dailyLimit.dailyGiftData.isEmpty()) {
                DailyGiftService.addAndReset(player);
            }

            //data danh hiệu đã mua & đang đeo (data_badges — tương thích ngược khi NULL)
            loadBadges(player, rs.getString("data_badges"));

            dataArray = parseArray(rs.getString("dataTaskBadges"));
            if (!dataArray.isEmpty()) {
                for (int i = 0; i < dataArray.size(); i++) {
                    if (dataArray.get(i) instanceof JsonMap obj) {
                        try {
                            BadgesTask data = new BadgesTask();
                            data.id = Integer.parseInt(String.valueOf(obj.get("id")));
                            data.count = Integer.parseInt(String.valueOf(obj.get("count")));
                            data.countMax = Integer.parseInt(String.valueOf(obj.get("countMax")));
                            data.idBadgesReward = Integer.parseInt(String.valueOf(obj.get("idBadgesReward")));
                            player.dataTaskBadges.add(data);
                        } catch (Exception e) {
                            Logger.logException(PlayerLoader.class, e);
                        }
                    }
                }
                dataArray.clear();
            }
            if (player.dataTaskBadges.isEmpty()) {
                BadgesTaskService.createAndResetTask(player);
            }

            // Data KOL (mapped to `kol_task_data` in nrobakhi_sv1.player)
            try {
                String kolJson = rs.getString("kol_task_data");
                if (kolJson != null && !kolJson.isBlank() && kolJson.trim().startsWith("{")) {
                    KOLProgressData kolData = new Gson().fromJson(kolJson, KOLProgressData.class);
                    if (kolData != null) {
                        kolData.ensureCurrentMonth();
                        player.kolTask.copyFrom(kolData);
                    }
                } else {
                    player.kolTask.ensureCurrentMonth();
                }
            } catch (Exception e) {
                Logger.logException(PlayerLoader.class, e);
                player.kolTask.resetDefaults();
            }

            PlayerService.gI().dailyLogin(player);// RESET DATA KHI QUA 12H ĐÊM
            if (player.getSession() != null && player.getSession().actived && player.getSession().vnd < 0) {
                player.getSession().actived = false;
                player.getSession().vnd = 0;
            }
            player.nPoint.hp = plHp;
            player.nPoint.mp = plMp;
            player.idMark.setLoadedAllDataPlayer(true);
        } catch (Exception e) {
            if (player != null) {
                player.dispose();
                player = null;
            }
            Logger.logException(PlayerLoader.class, e);
        }
        return player;
    }

    public static List<OptionCard> loadOptionCard(JsonList json) {
        List<OptionCard> ops = new ArrayList<>();
        if (json == null) {
            return ops;
        }
        for (Object o : json) {
            if (o instanceof JsonMap ob) {
                try {
                    int id = Integer.parseInt(String.valueOf(ob.get("id")));
                    int param = Integer.parseInt(String.valueOf(ob.get("param")));
                    byte active = Byte.parseByte(String.valueOf(ob.get("active")));
                    ops.add(new OptionCard(id, param, active));
                } catch (Exception e) {
                    Logger.logException(PlayerLoader.class, e);
                }
            }
        }
        return ops;
    }

    private static JsonList parseArray(String raw) {
        if (raw == null || raw.isBlank()) {
            return new JsonList();
        }
        try {
            Object parsed = JsonCodec.parseDynamic(raw);
            if (parsed instanceof JsonList arr) {
                return arr;
            }
        } catch (Exception e) {
            Logger.logException(PlayerLoader.class, e);
        }
        return new JsonList();
    }

    private static JsonList parseNestedArray(Object entry) {
        if (entry == null) {
            return new JsonList();
        }
        if (entry instanceof JsonList arr) {
            return arr;
        }
        return parseArray(String.valueOf(entry));
    }

    private static int getInt(JsonList arr, int idx, int def) {
        if (arr == null || idx < 0 || idx >= arr.size()) {
            return def;
        }
        Object val = arr.get(idx);
        if (val == null) {
            return def;
        }
        if (val instanceof Number num) {
            return num.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(val).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static long getLong(JsonList arr, int idx, long def) {
        if (arr == null || idx < 0 || idx >= arr.size()) {
            return def;
        }
        Object val = arr.get(idx);
        if (val == null) {
            return def;
        }
        if (val instanceof Number num) {
            return num.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(val).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static String getString(JsonList arr, int idx, String def) {
        if (arr == null || idx < 0 || idx >= arr.size()) {
            return def;
        }
        Object val = arr.get(idx);
        return val != null ? String.valueOf(val) : def;
    }

    private static boolean getBool(JsonList arr, int idx, boolean def) {
        if (arr == null || idx < 0 || idx >= arr.size()) {
            return def;
        }
        Object val = arr.get(idx);
        if (val == null) {
            return def;
        }
        if (val instanceof Boolean b) {
            return b;
        }
        if (val instanceof Number num) {
            return num.intValue() != 0;
        }
        String s = String.valueOf(val).trim();
        if ("true".equalsIgnoreCase(s) || "1".equals(s)) {
            return true;
        }
        if ("false".equalsIgnoreCase(s) || "0".equals(s)) {
            return false;
        }
        return def;
    }

    private static void loadBadges(Player player, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        JsonList arr = parseArray(raw);
        for (int i = 0; i < arr.size(); i++) {
            if (arr.get(i) instanceof JsonMap obj) {
                try {
                    Object idRaw = obj.containsKey("id") ? obj.get("id") : obj.get("idBadGes");
                    Object timeRaw = obj.containsKey("timeOfUseBadges") ? obj.get("timeOfUseBadges") : obj.get("timeofUseBadges");
                    Object useRaw = obj.get("isUse");
                    if (idRaw == null) {
                        continue;
                    }
                    int id = parseIntObj(idRaw, -1);
                    long timeOfUse = parseLongObj(timeRaw, -1L);
                    boolean isUse = parseBoolObj(useRaw, false);
                    if (id >= 0) {
                        player.dataBadges.add(new BadgesData(id, timeOfUse, isUse));
                    }
                } catch (Exception e) {
                    Logger.logException(PlayerLoader.class, e);
                }
            }
        }
    }

    private static void loadLearnSkill(Player player, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        try {
            Object parsed = JsonCodec.parseDynamic(raw);
            if (parsed instanceof JsonMap obj) {
                JsonList learnArr = parseNestedArray(obj.get("learn"));
                if (learnArr.size() >= 3) {
                    player.LearnSkill.Time = getLong(learnArr, 0, -1L);
                    player.LearnSkill.ItemTemplateSkillId = (short) getInt(learnArr, 1, -1);
                    player.LearnSkill.Potential = getInt(learnArr, 2, 0);
                }
                JsonList boughtArr = parseNestedArray(obj.get("bought"));
                for (int i = 0; i < boughtArr.size(); i++) {
                    int skillId = getInt(boughtArr, i, -1);
                    if (skillId >= 0) {
                        player.BoughtSkill.add(skillId);
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(PlayerLoader.class, e);
        }
    }

    private static void loadDailyLimit(Player player, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        try {
            Object parsed = JsonCodec.parseDynamic(raw);
            if (parsed instanceof JsonMap obj) {
                JsonList giftArr = parseNestedArray(obj.get("dailyGiftData"));
                for (int i = 0; i < giftArr.size(); i++) {
                    if (giftArr.get(i) instanceof JsonMap gObj) {
                        DailyGiftData data = new DailyGiftData();
                        data.id = (byte) parseIntObj(gObj.get("id"), -1);
                        data.daNhan = parseBoolObj(gObj.get("daNhan"), false);
                        if (data.id >= 0) {
                            player.dailyLimit.dailyGiftData.add(data);
                        }
                    }
                }
                Object checkInRaw = obj.get("lastCheckIn");
                if (checkInRaw != null) {
                    String s = String.valueOf(checkInRaw).trim();
                    if (!s.isEmpty() && !"null".equalsIgnoreCase(s)) {
                        try {
                            player.dailyLimit.lastCheckIn = LocalDateTime.parse(s);
                        } catch (Exception ex) {
                            Logger.logException(PlayerLoader.class, ex);
                        }
                    }
                }
                player.dailyLimit.timesPerDayBDKB = parseIntObj(obj.get("timesPerDayBDKB"), 0);
                player.dailyLimit.lastTimeJoinBDKB = parseLongObj(obj.get("lastTimeJoinBDKB"), 0L);
                player.dailyLimit.lastTimeJoinCDRD = parseLongObj(obj.get("lastTimeJoinCDRD"), 0L);
                player.dailyLimit.lastTimeJoinDT = parseLongObj(obj.get("lastTimeJoinDT"), 0L);
                player.dailyLimit.timesPerDayCuuSat = parseIntObj(obj.get("timesPerDayCuuSat"), 0);
                player.dailyLimit.lastTimeCuuSat = parseLongObj(obj.get("lastTimeCuuSat"), 0L);
                player.dailyLimit.thachdauwhis = parseIntObj(obj.get("thachdauwhis"), 0);
            }
        } catch (Exception e) {
            Logger.logException(PlayerLoader.class, e);
        }
    }

    private static int parseIntObj(Object val, int def) {
        if (val == null) {
            return def;
        }
        if (val instanceof Number num) {
            return num.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(val).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static long parseLongObj(Object val, long def) {
        if (val == null) {
            return def;
        }
        if (val instanceof Number num) {
            return num.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(val).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static boolean parseBoolObj(Object val, boolean def) {
        if (val == null) {
            return def;
        }
        if (val instanceof Boolean b) {
            return b;
        }
        if (val instanceof Number num) {
            return num.intValue() != 0;
        }
        String s = String.valueOf(val).trim();
        if ("true".equalsIgnoreCase(s) || "1".equals(s)) {
            return true;
        }
        if ("false".equalsIgnoreCase(s) || "0".equals(s)) {
            return false;
        }
        return def;
    }
}
