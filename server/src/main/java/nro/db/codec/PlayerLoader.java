package nro.db.codec;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import nro.app.Client;
import nro.app.Manager;
import nro.consts.ConstPlayer;
import nro.db.LocalManager;
import nro.db.LocalResultSet;
import nro.db.repository.server.SuperRankRepository;
import nro.data.DataGame;
import nro.domain.clan.Clan;
import nro.domain.clan.ClanMember;
import nro.domain.clan.ClanService;
import nro.domain.common.Service;
import nro.domain.event.giftcode.DailyGiftData;
import nro.domain.event.giftcode.DailyGiftService;
import nro.domain.item.ItemService;
import nro.domain.player.Enemy;
import nro.domain.player.Friend;
import nro.domain.player.Fusion;
import nro.domain.player.IntrinsicService;
import nro.domain.player.Inventory;
import nro.domain.player.KOLProgressData;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.PlayerService;
import nro.domain.player.badges.BadgesData;
import nro.domain.player.radar.Card;
import nro.domain.player.radar.OptionCard;
import nro.domain.player.system.AntiLogin;
import nro.domain.player.system.Template.AchievementQuest;
import nro.domain.skill.Skill;
import nro.domain.task.BadgesTask;
import nro.domain.task.BadgesTaskService;
import nro.domain.task.TaskMain;
import nro.domain.task.TaskService;
import nro.domain.world.map.MapService;
import nro.domain.world.npc.DuaHauEgg;
import nro.domain.world.npc.LinhThuEgg;
import nro.domain.world.npc.MabuEgg;
import nro.domain.world.npc.MagicTree;
import nro.network.MySession;
import nro.utils.Logger;
import nro.utils.PasswordUtil;
import nro.utils.SkillUtil;
import nro.utils.TimeUtil;
import nro.utils.Util;

/**
 * Nạp nhân vật từ {@code nrobakhi_sv1.player} (schema chuẩn hóa 30 cột, 100% Gson native JSON).
 */
public class PlayerLoader {

    private static final String SELECT_PLAYER_COLUMNS =
            "id, account_id, name, head, gender, clan_id, total_power, power_updated_at, "
            + "task_id, sub_task, task_time, vip, time_vip, event_point, create_time, first_time_login, "
            + "items_body, items_bag, items_box, items_box_caitrang, items_box_lucky_round, items_daban, "
            + "data_inventory, data_point, data_location, data_skills, data_character, "
            + "data_eggs, data_tasks, data_activities, pet";

    public static void applyDataInventory(Inventory inv, JsonObject obj) {
        if (inv == null || obj == null) {
            return;
        }
        inv.setLimitGold(JsonCodec.getLong(obj.get("limitGold"), Inventory.DEFAULT_LIMIT_GOLD));
        inv.gold = Math.max(0L, Math.min(JsonCodec.getLong(obj.get("gold"), 0L), inv.getLimitGold()));
        inv.gem = Math.max(0, Math.min(JsonCodec.getInt(obj.get("gem"), 0), Inventory.LIMIT_CURRENCY));
        inv.ruby = Math.max(0, Math.min(JsonCodec.getInt(obj.get("ruby"), 0), Inventory.LIMIT_CURRENCY));
        inv.capsuleBang = Math.max(0, Math.min(JsonCodec.getInt(obj.get("capsuleBang"), 0), Inventory.LIMIT_CURRENCY));
        inv.diemNap = Math.max(0, Math.min(JsonCodec.getInt(obj.get("diemNap"), 0), Inventory.LIMIT_CURRENCY));
        inv.diemSanBoss = Math.max(0, Math.min(JsonCodec.getInt(obj.get("diemSanBoss"), 0), Inventory.LIMIT_CURRENCY));
    }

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
                        rs = LocalManager.executeServerQuery(
                                "SELECT " + SELECT_PLAYER_COLUMNS + " FROM player WHERE account_id = ? LIMIT 1",
                                session.userId);
                        if (!rs.first()) {
                            DataGame.sendVersionGame(session);
                            DataGame.sendSmallVersion(session);
                            DataGame.sendBgItemVersion(session);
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
            rs = LocalManager.executeServerQuery(
                    "SELECT " + SELECT_PLAYER_COLUMNS + " FROM player WHERE id = ? LIMIT 1", id);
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
            player = new Player();

            // 1. Base scalar info
            player.id = rs.getInt("id");
            player.name = rs.getString("name");
            player.head = rs.getShort("head");
            player.gender = rs.getByte("gender");
            if (player.head == -1) {
                switch (player.gender) {
                    case 0 -> player.head = 64;
                    case 1 -> player.head = 9;
                    case 2 -> player.head = 6;
                }
            }

            int clanId = rs.getInt("clan_id");
            if (clanId != -1) {
                try {
                    Clan clan = ClanService.gI().getClanById(clanId);
                    if (clan != null) {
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
                    }
                } catch (Exception e) {
                    player.clan = null;
                }
            }

            player.vip = rs.getByte("vip");
            player.timevip = rs.getLong("time_vip");
            player.kolTask.vipPurchaseCount = 0;

            try {
                Timestamp firstLoginTs = rs.getTimestamp("first_time_login");
                player.firstTimeLogin = firstLoginTs != null ? firstLoginTs : new Timestamp(System.currentTimeMillis());
            } catch (Exception e) {
                player.firstTimeLogin = new Timestamp(System.currentTimeMillis());
            }

            // 2. data_inventory (6 key)
            applyDataInventory(player.inventory, JsonCodec.parseObject(rs.getString("data_inventory")));

            player.event.luotNhanNgocMienPhi = 1;
            player.event.luotNhanCapsuleBang = 1;

            // 3. data_location
            loadLocation(player, JsonCodec.parseObject(rs.getString("data_location")));

            // 4. data_point
            long[] hpMp = loadPoint(player, JsonCodec.parseObject(rs.getString("data_point")));
            long plHp = hpMp[0];
            long plMp = hpMp[1];

            // 5. 6 cột items_*
            loadItems(player,
                    rs.getString("items_body"),
                    rs.getString("items_bag"),
                    rs.getString("items_box"),
                    rs.getString("items_box_caitrang"),
                    rs.getString("items_box_lucky_round"),
                    rs.getString("items_daban"));

            // 6. Main task (task_id, sub_task, task_time)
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

            // 7. data_skills
            loadSkills(player, JsonCodec.parseObject(rs.getString("data_skills")));

            // 8. data_character
            loadCharacter(player, JsonCodec.parseObject(rs.getString("data_character")));

            // 9. data_eggs
            loadEggs(player, JsonCodec.parseObject(rs.getString("data_eggs")));

            // 10. data_tasks
            loadTasks(player, JsonCodec.parseObject(rs.getString("data_tasks")));

            // 11. data_activities
            loadActivities(player, JsonCodec.parseObject(rs.getString("data_activities")));

            // 12. pet (nullable)
            String petRaw = rs.getString("pet");
            if (petRaw != null && !petRaw.isBlank() && !"null".equalsIgnoreCase(petRaw.trim())) {
                JsonObject petObj = JsonCodec.parseObject(petRaw);
                if (!petObj.isEmpty()) {
                    loadPet(player, petObj);
                }
            }

            // Runtime defaults for transient session-only flags
            player.lastPkCommesonTime = 0L;
            player.joinCDRD = false;
            player.talkToThuongDe = false;
            player.talkToThanMeo = false;
            player.doesNotAttack = false;
            player.lastTimePlayerNotAttack = System.currentTimeMillis();
            player.winSTT = false;
            player.lastTimeWinSTT = 0L;
            player.callBossPocolo = false;
            player.lastTimeShenronAppeared = 0L;
            int evPoint = Math.max(0, rs.getInt("event_point"));
            player.event.setEventPoint(evPoint);
            if (player.getSession() != null) {
                player.getSession().eventPoint = evPoint;
            }

            SuperRankRepository.loadData(player);
            if (Util.isAfterMidnight(player.superRank.lastPKTime)) {
                if (player.superRank.ticket < 3) {
                    player.superRank.ticket++;
                }
                player.superRank.lastPKTime = System.currentTimeMillis();
            }

            if (player.dailyLimit.dailyGiftData.isEmpty()) {
                DailyGiftService.addAndReset(player);
            }
            if (player.dataTaskBadges.isEmpty()) {
                BadgesTaskService.createAndResetTask(player);
            }

            PlayerService.gI().dailyLogin(player);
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

    public static void loadItems(Player player, String bodyRaw, String bagRaw, String boxRaw,
                                 String boxCaiTrangRaw, String luckyRaw, String daBanRaw) {
        player.inventory.itemsBody.addAll(
                ItemJsonCodec.deserializeItemList(JsonCodec.parseArray(bodyRaw), true, true, 0));
        while (player.inventory.itemsBody.size() < Inventory.BODY_SLOT_COUNT) {
            player.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }

        player.inventory.itemsBag.addAll(
                ItemJsonCodec.deserializeItemList(JsonCodec.parseArray(bagRaw), true, true, 0));
        player.inventory.itemsBox.addAll(
                ItemJsonCodec.deserializeItemList(JsonCodec.parseArray(boxRaw), true, true, 0));
        player.inventory.itemsBoxCaiTrang.addAll(
                ItemJsonCodec.deserializeItemList(JsonCodec.parseArray(boxCaiTrangRaw), true, true, 0));
        player.inventory.itemsBoxLuckyRound.addAll(
                ItemJsonCodec.deserializeItemList(JsonCodec.parseArray(luckyRaw), false, false, Inventory.MAX_ITEMS_BOX_LUCKY_ROUND));
        player.inventory.itemsDaBan.addAll(
                ItemJsonCodec.deserializeItemList(JsonCodec.parseArray(daBanRaw), false, true, Inventory.MAX_ITEMS_DA_BAN));
    }

    public static void loadLocation(Player player, JsonObject obj) {
        int defaultStartMap = 39 + player.gender;
        try {
            int mapId = obj != null ? JsonCodec.getInt(obj.get("map"), defaultStartMap) : defaultStartMap;
            player.location.x = obj != null ? JsonCodec.getInt(obj.get("x"), 100) : 100;
            player.location.y = obj != null ? JsonCodec.getInt(obj.get("y"), 384) : 384;
            player.location.lastTimeplayerMove = System.currentTimeMillis();
            if (mapId == 51
                    || MapService.gI().isMapDoanhTrai(mapId)
                    || MapService.gI().isMapBlackBallWar(mapId)
                    || MapService.gI().isMapSieuThanhThuy(mapId)
                    || MapService.gI().isMapMabu2H(mapId)) {
                mapId = player.gender + 21;
                player.location.x = 300;
                player.location.y = 336;
            }
            if (MapService.gI().isMapMaBu(mapId) && !TimeUtil.isMabuOpen()) {
                mapId = player.gender + 21;
                player.location.x = 300;
                player.location.y = 336;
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
    }

    public static long[] loadPoint(Player player, JsonObject obj) {
        long defaultHp = NewPlayerConfig.INITIAL_HP;
        long defaultMp = NewPlayerConfig.INITIAL_MP;
        long defaultDame = NewPlayerConfig.INITIAL_DAME;

        player.nPoint.limitPower = (byte) JsonCodec.getInt(obj != null ? obj.get("limitPower") : null, 0);
        player.nPoint.power = JsonCodec.getLong(obj != null ? obj.get("power") : null, 2000L);
        player.nPoint.tiemNang = JsonCodec.getLong(obj != null ? obj.get("tiemNang") : null, 2000L);
        player.nPoint.stamina = (short) JsonCodec.getInt(obj != null ? obj.get("stamina") : null, 1000);
        player.nPoint.maxStamina = (short) JsonCodec.getInt(obj != null ? obj.get("maxStamina") : null, 1000);
        player.nPoint.hpg = JsonCodec.getLong(obj != null ? obj.get("hpg") : null, defaultHp);
        player.nPoint.mpg = JsonCodec.getLong(obj != null ? obj.get("mpg") : null, defaultMp);
        player.nPoint.dameg = JsonCodec.getLong(obj != null ? obj.get("dameg") : null, defaultDame);
        if (player.nPoint.hpg <= 0) {
            player.nPoint.hpg = defaultHp;
        }
        if (player.nPoint.mpg <= 0) {
            player.nPoint.mpg = defaultMp;
        }
        if (player.nPoint.dameg <= 0) {
            player.nPoint.dameg = defaultDame;
        }
        player.nPoint.defg = JsonCodec.getInt(obj != null ? obj.get("defg") : null, 0);
        player.nPoint.critg = (byte) JsonCodec.getInt(obj != null ? obj.get("critg") : null, 0);
        player.nPoint.critdragon = (byte) JsonCodec.getInt(obj != null ? obj.get("critDragon") : null, 0);
        long plHp = JsonCodec.getLong(obj != null ? obj.get("hp") : null, player.nPoint.hpg);
        long plMp = JsonCodec.getLong(obj != null ? obj.get("mp") : null, player.nPoint.mpg);
        if (plHp <= 0) {
            plHp = player.nPoint.hpg;
        }
        if (plMp <= 0) {
            plMp = player.nPoint.mpg;
        }
        return new long[]{plHp, plMp};
    }

    public static void loadSkills(Player player, JsonObject obj) {
        if (obj != null && obj.has("list") && obj.get("list").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("list")) {
                if (el == null || !el.isJsonArray()) {
                    continue;
                }
                JsonArray row = el.getAsJsonArray();
                if (row.size() < 2) {
                    continue;
                }
                int tempId = JsonCodec.getInt(row.get(0), 0);
                byte point = (byte) JsonCodec.getInt(row.get(1), 0);
                Skill skill = point != 0
                        ? SkillUtil.createSkill(tempId, point)
                        : SkillUtil.createSkillLevel0(tempId);
                long lastUse = row.size() > 2 ? JsonCodec.getLong(row.get(2), 0L) : 0L;
                skill.lastTimeUseThisSkill = lastUse > System.currentTimeMillis() ? 0L : lastUse;
                if (row.size() > 3) {
                    skill.currLevel = (short) JsonCodec.getInt(row.get(3), 0);
                }
                player.playerSkill.skills.add(skill);
            }
        }

        if (player.playerSkill.skills.isEmpty()) {
            int baseSkillId = player.gender == ConstPlayer.TRAI_DAT
                    ? Skill.DRAGON : (player.gender == ConstPlayer.NAMEC ? Skill.DEMON : Skill.GALICK);
            Skill baseSkill = SkillUtil.createSkill(baseSkillId, 1);
            player.playerSkill.skills.add(baseSkill);
            player.playerSkill.skillShortCut[0] = (byte) baseSkillId;
            player.playerSkill.skillSelect = baseSkill;
        }

        if (obj != null && obj.has("shortcut") && obj.get("shortcut").isJsonArray()) {
            JsonArray scArr = obj.getAsJsonArray("shortcut");
            int max = Math.min(scArr.size(), player.playerSkill.skillShortCut.length);
            for (int i = 0; i < max; i++) {
                player.playerSkill.skillShortCut[i] = (byte) JsonCodec.getInt(scArr.get(i), -1);
            }
        }
        for (int i : player.playerSkill.skillShortCut) {
            Skill sk = player.playerSkill.getSkillbyId(i);
            if (sk != null && sk.damage > 0) {
                player.playerSkill.skillSelect = sk;
                break;
            }
        }
        if (player.playerSkill.skillSelect == null) {
            int baseSkillId = player.gender == ConstPlayer.TRAI_DAT
                    ? Skill.DRAGON : (player.gender == ConstPlayer.NAMEC ? Skill.DEMON : Skill.GALICK);
            player.playerSkill.skillSelect = player.playerSkill.getSkillbyId(baseSkillId);
        }

        if (obj != null && obj.has("learn") && obj.get("learn").isJsonObject()) {
            JsonObject learnObj = obj.getAsJsonObject("learn");
            if (learnObj.has("learn") && learnObj.get("learn").isJsonArray()) {
                JsonArray learnArr = learnObj.getAsJsonArray("learn");
                if (learnArr.size() >= 3) {
                    player.LearnSkill.Time = JsonCodec.getLong(learnArr.get(0), -1L);
                    player.LearnSkill.ItemTemplateSkillId = (short) JsonCodec.getInt(learnArr.get(1), -1);
                    player.LearnSkill.Potential = JsonCodec.getInt(learnArr.get(2), 0);
                }
            }
            if (learnObj.has("bought") && learnObj.get("bought").isJsonArray()) {
                for (JsonElement el : learnObj.getAsJsonArray("bought")) {
                    int skillId = JsonCodec.getInt(el, -1);
                    if (skillId >= 0) {
                        player.BoughtSkill.add(skillId);
                    }
                }
            }
        }
    }

    public static void loadCharacter(Player player, JsonObject obj) {
        // magicTree
        JsonArray mt = obj != null && obj.has("magicTree") && obj.get("magicTree").isJsonArray()
                ? obj.getAsJsonArray("magicTree") : new JsonArray();
        byte level = MagicTree.clampLevel(mt.size() > 0 ? JsonCodec.getInt(mt.get(0), 1) : 1);
        byte currPea = (byte) (mt.size() > 1 ? JsonCodec.getInt(mt.get(1), 5) : 5);
        boolean isUpgrade = mt.size() > 2 && JsonCodec.getInt(mt.get(2), 0) == 1;
        long lastTimeHarvest = mt.size() > 3 ? JsonCodec.getLong(mt.get(3), System.currentTimeMillis()) : System.currentTimeMillis();
        long lastTimeUpgrade = mt.size() > 4 ? JsonCodec.getLong(mt.get(4), System.currentTimeMillis()) : System.currentTimeMillis();
        player.magicTree = new MagicTree(player, level, currPea, lastTimeHarvest, isUpgrade, lastTimeUpgrade);

        // intrinsic
        if (obj != null && obj.has("intrinsic") && obj.get("intrinsic").isJsonArray()) {
            JsonArray intr = obj.getAsJsonArray("intrinsic");
            if (!intr.isEmpty()) {
                byte intrinsicId = (byte) JsonCodec.getInt(intr.get(0), 0);
                player.playerIntrinsic.intrinsic = IntrinsicService.gI().getIntrinsicById(intrinsicId);
                if (player.playerIntrinsic.intrinsic != null) {
                    player.playerIntrinsic.intrinsic.param1 = (short) (intr.size() > 1 ? JsonCodec.getInt(intr.get(1), 0) : 0);
                    player.playerIntrinsic.intrinsic.param2 = (short) (intr.size() > 2 ? JsonCodec.getInt(intr.get(2), 0) : 0);
                }
                player.playerIntrinsic.countOpen = (byte) (intr.size() > 3 ? JsonCodec.getInt(intr.get(3), 0) : 0);
                if (intr.size() > 7) {
                    player.effectSkill.isIntrinsic = JsonCodec.getBoolean(intr.get(4), false);
                    player.effectSkill.skillID = JsonCodec.getInt(intr.get(5), 0);
                    player.effectSkill.cooldown = JsonCodec.getInt(intr.get(6), 0);
                    player.effectSkill.lastTimeUseSkill = JsonCodec.getLong(intr.get(7), 0L);
                }
            }
        }

        // charm
        if (obj != null && obj.has("charm") && obj.get("charm").isJsonObject()) {
            player.charms.loadFromJson(obj.getAsJsonObject("charm").toString());
        } else {
            player.charms.loadFromJson("{}");
        }

        // itemTime
        if (obj != null && obj.has("itemTime") && obj.get("itemTime").isJsonObject()) {
            player.itemTime.loadFromJson(obj.getAsJsonObject("itemTime").toString());
        } else {
            player.itemTime.loadFromJson("{}");
        }

        // badges
        if (obj != null && obj.has("badges") && obj.get("badges").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("badges")) {
                if (el == null || !el.isJsonObject()) {
                    continue;
                }
                JsonObject bd = el.getAsJsonObject();
                int id = JsonCodec.getInt(bd.get("id"), -1);
                long timeOfUse = JsonCodec.getLong(bd.get("timeOfUseBadges"), -1L);
                boolean isUse = JsonCodec.getBoolean(bd.get("isUse"), false);
                if (id >= 0) {
                    player.dataBadges.add(new BadgesData(id, timeOfUse, isUse));
                }
            }
        }

        // cards
        if (obj != null && obj.has("cards") && obj.get("cards").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("cards")) {
                if (el == null || !el.isJsonObject()) {
                    continue;
                }
                try {
                    JsonObject cObj = el.getAsJsonObject();
                    short cardId = (short) JsonCodec.getInt(cObj.get("id"), 0);
                    byte amount = (byte) JsonCodec.getInt(cObj.get("amount"), 0);
                    byte max = (byte) JsonCodec.getInt(cObj.get("max"), 0);
                    byte cardLevel = (byte) JsonCodec.getInt(cObj.get("level"), 0);
                    List<OptionCard> ops = loadOptionCard(
                            cObj.has("option") && cObj.get("option").isJsonArray() ? cObj.getAsJsonArray("option") : null);
                    byte used = (byte) JsonCodec.getInt(cObj.get("used"), 0);
                    player.Cards.add(new Card(cardId, amount, max, cardLevel, ops, used));
                } catch (Exception e) {
                    Logger.logException(PlayerLoader.class, e);
                }
            }
        }

        // tennis
        player.haveTennisSpaceShip = obj != null && JsonCodec.getBoolean(obj.get("tennis"), false);
    }

    public static void loadEggs(Player player, JsonObject obj) {
        if (obj == null) {
            player.linhThuEgg = null;
            return;
        }
        if (obj.has("mabu") && obj.get("mabu").isJsonArray()) {
            JsonArray arr = obj.getAsJsonArray("mabu");
            if (arr.size() >= 2) {
                player.mabuEgg = new MabuEgg(player, JsonCodec.getLong(arr.get(0), 0L), JsonCodec.getLong(arr.get(1), 0L));
            }
        }
        if (obj.has("duahau") && obj.get("duahau").isJsonArray()) {
            JsonArray arr = obj.getAsJsonArray("duahau");
            if (arr.size() >= 2) {
                player.DuaHauEgg = new DuaHauEgg(player, JsonCodec.getLong(arr.get(0), 0L), JsonCodec.getLong(arr.get(1), 0L));
            }
        }
        if (obj.has("linhthu") && obj.get("linhthu").isJsonArray()) {
            JsonArray arr = obj.getAsJsonArray("linhthu");
            if (arr.size() >= 2) {
                player.linhThuEgg = new LinhThuEgg(player, JsonCodec.getLong(arr.get(0), 0L), JsonCodec.getLong(arr.get(1), 0L));
            } else {
                player.linhThuEgg = null;
            }
        } else {
            player.linhThuEgg = null;
        }
    }

    public static void loadTasks(Player player, JsonObject obj) {
        String todayStr = TimeUtil.formatTime(new Date(), "dd-MM-yyyy");

        // side task
        if (obj != null && obj.has("side") && obj.get("side").isJsonObject()) {
            JsonObject side = obj.getAsJsonObject("side");
            long receivedTime = JsonCodec.getLong(side.get("receivedTime"), 0L);
            if (receivedTime > 0 && TimeUtil.formatTime(new Date(receivedTime), "dd-MM-yyyy").equals(todayStr)) {
                int tplId = JsonCodec.getInt(side.get("templateId"), -1);
                if (tplId >= 0) {
                    player.playerTask.sideTask.template = TaskService.gI().getSideTaskTemplateById(tplId);
                }
                player.playerTask.sideTask.count = JsonCodec.getInt(side.get("count"), 0);
                player.playerTask.sideTask.maxCount = JsonCodec.getInt(side.get("maxCount"), 0);
                player.playerTask.sideTask.leftTask = JsonCodec.getInt(side.get("leftTask"), 20);
                player.playerTask.sideTask.level = JsonCodec.getInt(side.get("level"), 0);
                player.playerTask.sideTask.receivedTime = receivedTime;
            }
        }

        // clan task
        if (obj != null && obj.has("clan") && obj.get("clan").isJsonObject()) {
            JsonObject clan = obj.getAsJsonObject("clan");
            long receivedTime = JsonCodec.getLong(clan.get("receivedTime"), 0L);
            if (receivedTime > 0 && TimeUtil.formatTime(new Date(receivedTime), "dd-MM-yyyy").equals(todayStr)) {
                int tplId = JsonCodec.getInt(clan.get("templateId"), -1);
                if (tplId >= 0) {
                    player.playerTask.clanTask.template = TaskService.gI().getClanTaskTemplateById(tplId);
                }
                player.playerTask.clanTask.count = JsonCodec.getInt(clan.get("count"), 0);
                player.playerTask.clanTask.maxCount = JsonCodec.getInt(clan.get("maxCount"), 0);
                player.playerTask.clanTask.leftTask = JsonCodec.getInt(clan.get("leftTask"), 20);
                player.playerTask.clanTask.level = JsonCodec.getInt(clan.get("level"), 0);
                player.playerTask.clanTask.receivedTime = receivedTime;
            }
        }

        // achievement
        JsonArray achArr = obj != null && obj.has("achievement") && obj.get("achievement").isJsonArray()
                ? obj.getAsJsonArray("achievement") : new JsonArray();
        for (int i = 0; i < Manager.ACHIEVEMENT_TEMPLATE.size(); i++) {
            AchievementQuest aq;
            if (i < achArr.size() && achArr.get(i).isJsonArray()) {
                JsonArray row = achArr.get(i).getAsJsonArray();
                aq = new AchievementQuest(
                        row.size() > 0 ? JsonCodec.getLong(row.get(0), 0L) : 0L,
                        row.size() > 1 && JsonCodec.getBoolean(row.get(1), false));
            } else {
                aq = new AchievementQuest(0, false);
            }
            player.achievement.add(aq);
        }

        // kol
        try {
            if (obj != null && obj.has("kol") && obj.get("kol").isJsonObject()) {
                KOLProgressData kolData = JsonCodec.gson().fromJson(obj.getAsJsonObject("kol"), KOLProgressData.class);
                if (kolData != null) {
                    kolData.ensureCurrentMonth();
                    player.kolTask.copyFrom(kolData);
                } else {
                    player.kolTask.ensureCurrentMonth();
                }
            } else {
                player.kolTask.ensureCurrentMonth();
            }
        } catch (Exception e) {
            Logger.logException(PlayerLoader.class, e);
            player.kolTask.resetDefaults();
        }

        // badgeTasks
        if (obj != null && obj.has("badgeTasks") && obj.get("badgeTasks").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("badgeTasks")) {
                if (el == null || !el.isJsonObject()) {
                    continue;
                }
                JsonObject bt = el.getAsJsonObject();
                BadgesTask data = new BadgesTask();
                data.id = JsonCodec.getInt(bt.get("id"), 0);
                data.count = JsonCodec.getInt(bt.get("count"), 0);
                data.countMax = JsonCodec.getInt(bt.get("countMax"), 0);
                data.idBadgesReward = JsonCodec.getInt(bt.get("idBadgesReward"), 0);
                player.dataTaskBadges.add(data);
            }
        }
    }

    public static void loadActivities(Player player, JsonObject obj) {
        if (obj == null) {
            return;
        }

        // blackBall
        if (obj.has("blackBall") && obj.get("blackBall").isJsonArray()) {
            JsonArray arr = obj.getAsJsonArray("blackBall");
            int maxBalls = Math.min(arr.size(), player.rewardBlackBall.timeOutOfDateReward.length);
            for (int i = 0; i < maxBalls; i++) {
                JsonElement el = arr.get(i);
                if (el != null && el.isJsonArray()) {
                    JsonArray row = el.getAsJsonArray();
                    player.rewardBlackBall.timeOutOfDateReward[i] = row.size() > 0 ? JsonCodec.getLong(row.get(0), 0L) : 0L;
                    player.rewardBlackBall.lastTimeGetReward[i] = row.size() > 1 ? JsonCodec.getLong(row.get(1), 0L) : 0L;
                    int defaultQty = player.rewardBlackBall.timeOutOfDateReward[i] != 0 ? 1 : 0;
                    player.rewardBlackBall.quantilyBlackBall[i] = row.size() > 2 ? JsonCodec.getInt(row.get(2), defaultQty) : defaultQty;
                }
            }
        }

        // vodai
        if (obj.has("vodai") && obj.get("vodai").isJsonObject()) {
            JsonObject vd = obj.getAsJsonObject("vodai");
            player.deathArena.haveRewardVDST = JsonCodec.getBoolean(vd.get("haveReward"), false);
            player.deathArena.thoiVangVoDaiSinhTu = JsonCodec.getInt(vd.get("thoiVang"), 0);
            player.deathArena.lastTimePKVoDaiSinhTu = JsonCodec.getLong(vd.get("lastTimePK"), 0L);
            player.deathArena.timePKVDST = JsonCodec.getLong(vd.get("timePK"), 0L);
        }

        // ruongGo
        if (obj.has("ruongGo") && obj.get("ruongGo").isJsonObject()) {
            JsonObject rg = obj.getAsJsonObject("ruongGo");
            player.woodChest.levelWoodChest = JsonCodec.getInt(rg.get("level"), 0);
            player.woodChest.goldChallenge = JsonCodec.getLong(rg.get("goldChallenge"), 50_000_000L);
            player.woodChest.rubyChallenge = JsonCodec.getLong(rg.get("rubyChallenge"), 100L);
            player.woodChest.lastTimeRewardWoodChest = JsonCodec.getLong(rg.get("lastTimeReward"), System.currentTimeMillis());
            player.lastTimePKDHVT23 = JsonCodec.getLong(rg.get("lastTimePKDHVT23"), 0L);
        }

        // luyenTap
        if (obj.has("luyenTap") && obj.get("luyenTap").isJsonObject()) {
            JsonObject lt = obj.getAsJsonObject("luyenTap");
            player.traning.levelLuyenTap = JsonCodec.getInt(lt.get("level"), 0);
            player.traning.dangKyTapTuDong = JsonCodec.getBoolean(lt.get("auto"), false);
            player.traning.mapIdDangTapTuDong = JsonCodec.getInt(lt.get("mapId"), -1);
            player.traning.tnsmLuyenTap = JsonCodec.getInt(lt.get("tnsm"), 0);
            player.traning.lastTimeOffline = JsonCodec.getLong(lt.get("lastTimeOffline"), System.currentTimeMillis());
            player.traning.setTop(JsonCodec.getInt(lt.get("top"), 0));
            player.traning.setTime(JsonCodec.getInt(lt.get("time"), 0));
            player.traning.setLastTime(JsonCodec.getLong(lt.get("lastTime"), 0L));
            player.traning.setLastTop(JsonCodec.getInt(lt.get("lastTop"), 0));
            player.traning.setLastRewardTime(JsonCodec.getLong(lt.get("lastRewardTime"), 0L));
        }

        // daily
        if (obj.has("daily") && obj.get("daily").isJsonObject()) {
            JsonObject dl = obj.getAsJsonObject("daily");
            if (dl.has("dailyGiftData") && dl.get("dailyGiftData").isJsonArray()) {
                for (JsonElement el : dl.getAsJsonArray("dailyGiftData")) {
                    if (el != null && el.isJsonObject()) {
                        JsonObject gObj = el.getAsJsonObject();
                        DailyGiftData data = new DailyGiftData();
                        data.id = (byte) JsonCodec.getInt(gObj.get("id"), -1);
                        data.daNhan = JsonCodec.getBoolean(gObj.get("daNhan"), false);
                        if (data.id >= 0) {
                            player.dailyLimit.dailyGiftData.add(data);
                        }
                    }
                }
            }
            String checkInStr = JsonCodec.getString(dl.get("lastCheckIn"), "");
            if (!checkInStr.isBlank()) {
                try {
                    player.dailyLimit.lastCheckIn = LocalDateTime.parse(checkInStr);
                } catch (Exception ex) {
                    Logger.logException(PlayerLoader.class, ex);
                }
            }
            player.dailyLimit.timesPerDayBDKB = JsonCodec.getInt(dl.get("timesPerDayBDKB"), 0);
            player.dailyLimit.lastTimeJoinBDKB = JsonCodec.getLong(dl.get("lastTimeJoinBDKB"), 0L);
            player.dailyLimit.lastTimeJoinCDRD = JsonCodec.getLong(dl.get("lastTimeJoinCDRD"), 0L);
            player.dailyLimit.lastTimeJoinDT = JsonCodec.getLong(dl.get("lastTimeJoinDT"), 0L);
            player.dailyLimit.timesPerDayCuuSat = JsonCodec.getInt(dl.get("timesPerDayCuuSat"), 0);
            player.dailyLimit.lastTimeCuuSat = JsonCodec.getLong(dl.get("lastTimeCuuSat"), 0L);
            player.dailyLimit.thachdauwhis = JsonCodec.getInt(dl.get("thachdauwhis"), 0);
        }

        // friends
        if (obj.has("friends") && obj.get("friends").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("friends")) {
                if (el != null && el.isJsonObject()) {
                    JsonObject fo = el.getAsJsonObject();
                    Friend f = new Friend();
                    f.id = JsonCodec.getInt(fo.get("id"), 0);
                    f.name = JsonCodec.getString(fo.get("name"), "");
                    f.head = (short) JsonCodec.getInt(fo.get("head"), 0);
                    f.body = (short) JsonCodec.getInt(fo.get("body"), 0);
                    f.leg = (short) JsonCodec.getInt(fo.get("leg"), 0);
                    f.bag = (byte) JsonCodec.getInt(fo.get("bag"), -1);
                    f.power = JsonCodec.getLong(fo.get("power"), 0L);
                    player.friends.add(f);
                }
            }
        }

        // enemies
        if (obj.has("enemies") && obj.get("enemies").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("enemies")) {
                if (el != null && el.isJsonObject()) {
                    JsonObject eo = el.getAsJsonObject();
                    Enemy e = new Enemy();
                    e.id = JsonCodec.getInt(eo.get("id"), 0);
                    e.name = JsonCodec.getString(eo.get("name"), "");
                    e.head = (short) JsonCodec.getInt(eo.get("head"), 0);
                    e.body = (short) JsonCodec.getInt(eo.get("body"), 0);
                    e.leg = (short) JsonCodec.getInt(eo.get("leg"), 0);
                    e.bag = (byte) JsonCodec.getInt(eo.get("bag"), -1);
                    e.power = JsonCodec.getLong(eo.get("power"), 0L);
                    player.enemies.add(e);
                }
            }
        }

        // giftcodes
        if (obj.has("giftcodes") && obj.get("giftcodes").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("giftcodes")) {
                String code = JsonCodec.getString(el, "");
                if (!code.isEmpty()) {
                    player.giftCode.add(code);
                }
            }
        }

        // notify
        JsonElement notifyEl = obj.get("notify");
        player.notify = (notifyEl != null && notifyEl.isJsonPrimitive()) ? notifyEl.getAsString() : null;

        // pin
        if (obj.has("pin") && obj.get("pin").isJsonObject()) {
            JsonObject pin = obj.getAsJsonObject("pin");
            player.security.mbv = JsonCodec.getInt(pin.get("mbv"), 0);
            player.security.enabled = JsonCodec.getBoolean(pin.get("enabled"), false);
            player.security.mbvtime = JsonCodec.getLong(pin.get("mbvtime"), System.currentTimeMillis());
        }
    }

    public static void loadPet(Player player, JsonObject petObj) {
        if (petObj == null || petObj.isEmpty()) {
            return;
        }
        Pet pet = new Pet(player);
        pet.id = -player.id;

        JsonObject info = petObj.has("info") && petObj.get("info").isJsonObject()
                ? petObj.getAsJsonObject("info") : new JsonObject();
        pet.typePet = (byte) JsonCodec.getInt(info.get("typePet"), 0);
        pet.type = pet.typePet;
        pet.gender = (byte) JsonCodec.getInt(info.get("gender"), 0);
        pet.name = JsonCodec.getString(info.get("name"), "Đệ tử");
        if (player.fusion != null) {
            player.fusion.typeFusion = (byte) JsonCodec.getInt(info.get("fusionType"), 0);
            player.fusion.lastTimeFusion = System.currentTimeMillis()
                    - (Fusion.TIME_FUSION - JsonCodec.getInt(info.get("fusionTimeLeft"), 0));
        }
        pet.status = (byte) JsonCodec.getInt(info.get("status"), 0);

        JsonObject pt = petObj.has("point") && petObj.get("point").isJsonObject()
                ? petObj.getAsJsonObject("point") : new JsonObject();
        pet.nPoint.limitPower = (byte) JsonCodec.getInt(pt.get("limitPower"), 0);
        pet.nPoint.power = JsonCodec.getLong(pt.get("power"), 2000L);
        pet.nPoint.tiemNang = JsonCodec.getLong(pt.get("tiemNang"), 0L);
        pet.nPoint.stamina = (short) JsonCodec.getInt(pt.get("stamina"), 1000);
        pet.nPoint.maxStamina = (short) JsonCodec.getInt(pt.get("maxStamina"), 1000);
        pet.nPoint.hpg = Math.max(100L, JsonCodec.getLong(pt.get("hpg"), 1000L));
        pet.nPoint.mpg = Math.max(100L, JsonCodec.getLong(pt.get("mpg"), 1000L));
        pet.nPoint.dameg = Math.max(10L, JsonCodec.getLong(pt.get("dameg"), 50L));
        pet.nPoint.defg = JsonCodec.getInt(pt.get("defg"), 0);
        pet.nPoint.critg = JsonCodec.getInt(pt.get("critg"), 0);
        long hp = JsonCodec.getLong(pt.get("hp"), pet.nPoint.hpg);
        long mp = JsonCodec.getLong(pt.get("mp"), pet.nPoint.mpg);

        if (petObj.has("body") && petObj.get("body").isJsonArray()) {
            pet.inventory.itemsBody.addAll(
                    ItemJsonCodec.deserializeItemList(petObj.getAsJsonArray("body"), true, true, 0));
        }
        int requiredSize = switch (pet.typePet) {
            case 2, 3, 4 -> 9;
            default -> 7;
        };
        while (pet.inventory.itemsBody.size() < requiredSize) {
            pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }

        if (petObj.has("skills") && petObj.get("skills").isJsonArray()) {
            for (JsonElement el : petObj.getAsJsonArray("skills")) {
                if (el == null || !el.isJsonArray()) {
                    continue;
                }
                JsonArray row = el.getAsJsonArray();
                if (row.size() < 2) {
                    continue;
                }
                int tempId = JsonCodec.getInt(row.get(0), -1);
                byte point = (byte) JsonCodec.getInt(row.get(1), 0);
                Skill skill = point != 0
                        ? SkillUtil.createSkill(tempId, point)
                        : SkillUtil.createSkillLevel0(tempId);
                if (row.size() > 2) {
                    skill.lastTimeUseThisSkill = JsonCodec.getLong(row.get(2), 0L);
                }
                if (row.size() > 3) {
                    skill.currLevel = (short) JsonCodec.getInt(row.get(3), 0);
                }
                if (skill.template != null) {
                    switch (skill.template.id) {
                        case Skill.KAMEJOKO, Skill.MASENKO, Skill.ANTOMIC -> skill.coolDown = 1000;
                    }
                }
                pet.playerSkill.skills.add(skill);
            }
        }
        int maxSkillCount = (pet.typePet == 3 || pet.typePet == 4) ? 5 : 4;
        while (pet.playerSkill.skills.size() < maxSkillCount) {
            pet.playerSkill.skills.add(SkillUtil.createSkillLevel0(-1));
        }

        pet.nPoint.hp = hp;
        pet.nPoint.mp = mp;
        player.pet = pet;
    }

    private static List<OptionCard> loadOptionCard(JsonArray arr) {
        List<OptionCard> ops = new ArrayList<>();
        if (arr == null) {
            return ops;
        }
        for (JsonElement el : arr) {
            if (el != null && el.isJsonObject()) {
                JsonObject obj = el.getAsJsonObject();
                ops.add(new OptionCard(
                        JsonCodec.getInt(obj.get("id"), 0),
                        JsonCodec.getInt(obj.get("param"), 0),
                        (byte) JsonCodec.getInt(obj.get("active"), 0)));
            }
        }
        return ops;
    }
}
