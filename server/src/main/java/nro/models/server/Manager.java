package nro.models.server;

import nro.models.radar.OptionCard;
import nro.models.services.RadarService;
import nro.models.radar.RadarCard;
import nro.models.data.LocalManager;
import nro.models.consts.ConstPlayer;
import nro.models.consts.ConstMap;
import nro.models.data.DataGame;
import nro.models.database.ShopDAO;
import nro.models.player_system.Template.*;
import nro.models.clan.Clan;
import nro.models.clan.ClanMember;
import static nro.models.data.DataGame.MAP_MOUNT_NUM;
import nro.models.player_system.GiftCode;
import nro.models.managers.GiftCodeManager;
import nro.models.intrinsic.Intrinsic;
import nro.models.item.Item;
import nro.models.item.Item.ItemOption;
import nro.models.map.WayPoint;
import nro.models.npc.Npc;
import nro.models.npc.NpcFactory;
import nro.models.shop.Shop;
import nro.models.skill.NClass;
import nro.models.skill.Skill;
import nro.models.task.SideTaskTemplate;
import nro.models.task.SubTaskMain;
import nro.models.task.TaskMain;
import nro.models.map.service.MapService;
import nro.models.utils.Logger;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import nro.models.map.Zone;
import nro.models.matches.TOP;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;
import org.slf4j.LoggerFactory;
import nro.models.npc.NonInteractiveNPC;
import nro.models.player.Player;
import nro.models.player_badges.BagesTemplate;
import nro.models.shop_ky_gui.ConsignItem;
import nro.models.shop_ky_gui.ConsignShopManager;
import nro.models.task.BadgesTaskTemplate;
import nro.models.task.ClanTaskTemplate;
import nro.models.utils.FileIO;
import nro.models.utils.Util;

/**
 *
 * @author By Mr Blue
 *
 */
public final class Manager {

    private static Manager instance;
    public static long timeRealTop = 0;
    public static byte SERVER = 1;
    public static byte SECOND_WAIT_LOGIN = 5;
    public static int MAX_PER_IP = 1000;
    public static int MAX_PLAYER = 2000;
    public static byte RATE_EXP_SERVER = 1;
    public static boolean LOCAL = false;
    public static boolean TEST = false;
    public static boolean DAO_AUTO_UPDATER = false;
    public static MapTemplate[] MAP_TEMPLATES;
    public static final List<nro.models.map.Map> MAPS = new ArrayList<>();
    private final ScheduledExecutorService mapUpdater = Executors.newSingleThreadScheduledExecutor();
    private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(Runtime.getRuntime().availableProcessors());
    private static final ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
    public static final List<ItemOptionTemplate> ITEM_OPTION_TEMPLATES = new ArrayList<>();
    public static final Map<Integer, ItemOptionTemplate> ITEM_OPTION_TEMPLATE_MAP = new HashMap<>();
    public static final List<ArrHead2Frames> ARR_HEAD_2_FRAMES = new ArrayList<>();
    public static final Map<String, Byte> IMAGES_BY_NAME = new HashMap<>();
    public static final List<ItemTemplate> ITEM_TEMPLATES = new ArrayList<>();
    public static final Map<Integer, ItemTemplate> ITEM_TEMPLATE_MAP = new HashMap<>();
    public static final List<MobTemplate> MOB_TEMPLATES = new ArrayList<>();
    public static final List<NpcTemplate> NPC_TEMPLATES = new ArrayList<>();
    public static final List<TaskMain> TASKS = new ArrayList<>();
    public static final List<SideTaskTemplate> SIDE_TASKS_TEMPLATE = new ArrayList<>();
    public static final List<ClanTaskTemplate> CLAN_TASKS_TEMPLATE = new ArrayList<>();
    public static final List<AchievementTemplate> ACHIEVEMENT_TEMPLATE = new ArrayList<>();
    public static final List<Intrinsic> INTRINSICS = new ArrayList<>();
    public static final List<Intrinsic> INTRINSIC_TD = new ArrayList<>();
    public static final List<Intrinsic> INTRINSIC_NM = new ArrayList<>();
    public static final List<Intrinsic> INTRINSIC_XD = new ArrayList<>();
    public static final List<HeadAvatar> HEAD_AVATARS = new ArrayList<>();
    public static final List<BgItem> BG_ITEMS = new ArrayList<>();
    public static final List<FlagBag> FLAGS_BAGS = new ArrayList<>();
    public static final List<NClass> NCLASS = new ArrayList<>();
    public static final List<Npc> NPCS = new ArrayList<>();
    public static List<Shop> SHOPS = new ArrayList<>();
    public static final List<Clan> CLANS = new ArrayList<>();
    public static final List<String> NOTIFY = new ArrayList<>();
    public static final List<BadgesTaskTemplate> TASKS_BADGES_TEMPLATE = new ArrayList<>();
    public static final List<BagesTemplate> BAGES_TEMPLATES = new ArrayList<>();
    public static final short[][] trangBiKichHoat = {{0, 6, 21, 27}, {1, 7, 22, 28}, {2, 8, 23, 29}};
    public static List<TOP> Topsukien;
    public static List<TOP> Topsukien1;
    public static List<TOP> Topsukien2 = new ArrayList<>();
    public static List<TOP> Topwhis;
    public static List<TOP> Topmaydam;
    public static final String queryTopmaydam = "SELECT id, point_maydam, total_damage_maydam FROM player ORDER BY point_maydam DESC LIMIT 100";
    public static final String queryTopsukien1 = "SELECT id, point_sukien1 FROM player ORDER BY point_sukien1 DESC LIMIT 100";
    public static final String queryTopsukien2 = "SELECT id, point_sukien2 FROM player ORDER BY point_sukien2 DESC LIMIT 100";
    public static final String queryTopwhis = "SELECT id, thachdauwhis FROM player ORDER BY thachdauwhis DESC LIMIT 100";
    public static final String queryTopsukien = "SELECT id, point_sukien FROM player ORDER BY point_sukien DESC LIMIT 100";
    public static boolean isTopMaydamChanged = false;
    public static boolean isTopSukienChanged = false;
    public static boolean isTopSukien1Changed = false;
    public static boolean isTopSukien2Changed = false;
    public static boolean isTopWhisChanged = false;

    public static Manager gI() {
        if (instance == null) {
            instance = new Manager();
        }
        return instance;
    }

    public static boolean hasNewTopScores() {
        return isTopMaydamChanged || isTopSukien2Changed || isTopSukienChanged || isTopSukien1Changed || isTopWhisChanged;
    }

    public static void resetTopFlags() {
        isTopMaydamChanged = false;
        isTopSukienChanged = false;
        isTopSukien1Changed = false;
        isTopSukien2Changed = false;
        isTopWhisChanged = false;
    }

    public class MapBgDataManager {

        private static final Map<Integer, byte[]> cacheBgItem = new ConcurrentHashMap<>();

        public static byte[] getBgItem(int mapId) {
            return cacheBgItem.computeIfAbsent(mapId, id -> {
                try {
                    return FileIO.readFile("data/map/item_bg_map_data1/" + id);
                } catch (Exception e) {
                    return null;
                }
            });
        }
    }

    public static boolean isExactly11AM() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);
        return hour == 8 && minute == 13;
    }

    private Manager() {
        try {
            loadProperties();

        } catch (IOException ex) {
            Logger.logException(Manager.class, ex, "Lỗi load properites");
            System.exit(0);
        }

        this.loadDatabase();
        NpcFactory.createNpcConMeo();
        NpcFactory.createNpcRongThieng();
        this.initMap();
    }

    private void initMap() {
        int[][] tileTyleTop = readTileIndexTileType(ConstMap.TILE_TOP);
        for (MapTemplate mapTemp : MAP_TEMPLATES) {
            int[][] tileMap = readTileMap(mapTemp.id);
            int[] tileTop = tileTyleTop[mapTemp.tileId - 1];
            nro.models.map.Map map = new nro.models.map.Map(
                    mapTemp.id, mapTemp.name, mapTemp.planetId, mapTemp.tileId,
                    mapTemp.bgId, mapTemp.bgType, mapTemp.type, tileMap, tileTop,
                    mapTemp.zones, mapTemp.maxPlayerPerZone, mapTemp.wayPoints
            );
            MAPS.add(map);
            map.initMob(mapTemp.mobTemp, mapTemp.mobLevel, mapTemp.mobHp, mapTemp.mobX, mapTemp.mobY);
            map.initNpc(mapTemp.npcId, mapTemp.npcX, mapTemp.npcY);
        }
        new NonInteractiveNPC().initNonInteractiveNPC();

        scheduler.scheduleAtFixedRate(() -> {
            try {
                List<Callable<Void>> tasks = new ArrayList<>();
                for (nro.models.map.Map map : MAPS) {
                    List<Zone> batch = new ArrayList<>();
                    for (Zone zone : map.zones) {
                        batch.add(zone);
                        if (batch.size() >= 10) {
                            List<Zone> finalBatch = new ArrayList<>(batch);
                            tasks.add(() -> {
                                for (Zone z : finalBatch) {
                                    z.update();
                                }
                                return null;
                            });
                            batch.clear();
                        }
                    }
                    if (!batch.isEmpty()) {
                        List<Zone> finalBatch = new ArrayList<>(batch);
                        tasks.add(() -> {
                            for (Zone z : finalBatch) {
                                z.update();
                            }
                            return null;
                        });
                    }
                }

                CompletionService<Void> completionService = new ExecutorCompletionService<>(executor);
                for (Callable<Void> task : tasks) {
                    completionService.submit(task);
                }
                for (int i = 0; i < tasks.size(); i++) {
                    completionService.take();
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 0, 1, TimeUnit.SECONDS);

        Logger.success(Logger.RED + "Update maps thread started success!\n");
    }

    public static void loadPart() {
        try (Connection con = LocalManager.getCommonConnection();
             PreparedStatement ps = con.prepareStatement("SELECT id, type, data FROM part");
             ResultSet rs = ps.executeQuery()) {
            List<Part> parts = new ArrayList<>();
            while (rs.next()) {
                Part part = new Part();
                part.id = rs.getShort("id");
                part.type = rs.getByte("type");
                JSONArray dataArray = (JSONArray) JSONValue.parse(rs.getString("data").replaceAll("\\\"", ""));
                if (dataArray != null) {
                    for (int j = 0; j < dataArray.size(); j++) {
                        JSONArray pd = (JSONArray) JSONValue.parse(String.valueOf(dataArray.get(j)));
                        if (pd != null && pd.size() >= 3) {
                            part.partDetails.add(new PartDetail(
                                    Short.parseShort(String.valueOf(pd.get(0))),
                                    Byte.parseByte(String.valueOf(pd.get(1))),
                                    Byte.parseByte(String.valueOf(pd.get(2)))));
                        }
                    }
                }
                parts.add(part);
            }
            try (DataOutputStream dos = new DataOutputStream(new FileOutputStream("data/update_data/part"))) {
                dos.writeShort(parts.size());
                for (Part part : parts) {
                    dos.writeByte(part.type);
                    for (PartDetail partDetail : part.partDetails) {
                        dos.writeShort(partDetail.iconId);
                        dos.writeByte(partDetail.dx);
                        dos.writeByte(partDetail.dy);
                    }
                }
                dos.flush();
            }
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error loading part");
        }
    }

    private void loadDatabase() {
        long st = System.currentTimeMillis();
        JSONArray dataArray;
        JSONObject dataObject;
        try (Connection commonCon = LocalManager.getCommonConnection();
             Connection serverCon = LocalManager.getServerConnection()) {
            // 1. Load part (nrobakhi_common)
            List<Part> parts = new ArrayList<>();
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT id, type, data FROM part");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Part part = new Part();
                    part.id = rs.getShort("id");
                    part.type = rs.getByte("type");
                    dataArray = (JSONArray) JSONValue.parse(rs.getString("data").replaceAll("\\\"", ""));
                    if (dataArray != null) {
                        for (int j = 0; j < dataArray.size(); j++) {
                            JSONArray pd = (JSONArray) JSONValue.parse(String.valueOf(dataArray.get(j)));
                            if (pd != null && pd.size() >= 3) {
                                part.partDetails.add(new PartDetail(
                                        Short.parseShort(String.valueOf(pd.get(0))),
                                        Byte.parseByte(String.valueOf(pd.get(1))),
                                        Byte.parseByte(String.valueOf(pd.get(2)))));
                            }
                        }
                    }
                    parts.add(part);
                }
            }
            try (DataOutputStream dos = new DataOutputStream(new FileOutputStream("data/update_data/part"))) {
                dos.writeShort(parts.size());
                for (Part part : parts) {
                    dos.writeByte(part.type);
                    for (PartDetail partDetail : part.partDetails) {
                        dos.writeShort(partDetail.iconId);
                        dos.writeByte(partDetail.dx);
                        dos.writeByte(partDetail.dy);
                    }
                }
                dos.flush();
            }
            Logger.success(Logger.PURPLE + "Successfully loaded part (" + parts.size() + ")\n");

            // 2. Load bg_item_template (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT id, image_id, layer, dx, dy FROM bg_item_template");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BgItem bgItem = new BgItem();
                    bgItem.id = rs.getInt("id");
                    bgItem.layer = rs.getByte("layer");
                    bgItem.dx = rs.getShort("dx");
                    bgItem.dy = rs.getShort("dy");
                    bgItem.idImage = rs.getShort("image_id");
                    BG_ITEMS.add(bgItem);
                }
            }
            Logger.success(Logger.RED + "Successfully loaded bg item template (" + BG_ITEMS.size() + ")\n");

            // 3. Load array_head_2_frames (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT id, data FROM array_head_2_frames");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ArrHead2Frames arrHead2Frames = new ArrHead2Frames();
                    dataArray = (JSONArray) JSONValue.parse(rs.getString("data"));
                    if (dataArray != null) {
                        for (int i = 0; i < dataArray.size(); i++) {
                            arrHead2Frames.frames.add(Integer.valueOf(dataArray.get(i).toString()));
                        }
                    }
                    ARR_HEAD_2_FRAMES.add(arrHead2Frames);
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded arr head 2 frames (" + ARR_HEAD_2_FRAMES.size() + ")\n");

            // 4. Load clan (nrobakhi_sv1)
            try (PreparedStatement ps = serverCon.prepareStatement(
                    "SELECT id, NAME, NAME_2, slogan, img_id, power_point, LEVEL, max_member, capsule_clan, create_time, members, dungeon_data FROM clan");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Clan clan = new Clan();
                    clan.id = rs.getInt("id");
                    clan.name = rs.getString("NAME");
                    clan.name2 = rs.getString("NAME_2");
                    clan.slogan = rs.getString("slogan");
                    clan.imgId = rs.getByte("img_id");
                    clan.powerPoint = rs.getLong("power_point");
                    clan.maxMember = rs.getByte("max_member");
                    clan.capsuleClan = rs.getInt("capsule_clan");
                    clan.level = rs.getByte("LEVEL");
                    if (clan.level < 1) {
                        clan.level = 1;
                    }
                    clan.createTime = (int) (rs.getTimestamp("create_time").getTime() / 1000);
                    dataArray = (JSONArray) JSONValue.parse(rs.getString("members"));
                    if (dataArray != null) {
                        for (int i = 0; i < dataArray.size(); i++) {
                            dataObject = (JSONObject) JSONValue.parse(String.valueOf(dataArray.get(i)));
                            if (dataObject == null) {
                                continue;
                            }
                            ClanMember cm = new ClanMember();
                            cm.clan = clan;
                            cm.id = parseIntSafe(dataObject.get("id"), 0);
                            cm.name = String.valueOf(dataObject.get("name"));
                            cm.head = (short) parseIntSafe(dataObject.get("head"), -1);
                            cm.body = (short) parseIntSafe(dataObject.get("body"), -1);
                            cm.leg = (short) parseIntSafe(dataObject.get("leg"), -1);
                            cm.role = (byte) parseIntSafe(dataObject.get("role"), 0);
                            cm.donate = parseIntSafe(dataObject.get("donate"), 0);
                            cm.receiveDonate = parseIntSafe(dataObject.get("receive_donate"), 0);
                            cm.memberPoint = parseIntSafe(dataObject.get("member_point"), 0);
                            cm.clanPoint = parseIntSafe(dataObject.get("clan_point"), 0);
                            cm.joinTime = parseIntSafe(dataObject.get("join_time"), 0);
                            cm.timeAskPea = parseLongSafe(dataObject.get("ask_pea_time"), 0L);
                            cm.powerPoint = parseLongSafe(dataObject.get("power"), 0L);
                            clan.addClanMember(cm);
                        }
                    }
                    Object dungeonObj = JSONValue.parse(rs.getString("dungeon_data"));
                    if (dungeonObj instanceof JSONObject dungeonJson) {
                        Object bdkbObj = dungeonJson.get("bdkb");
                        if (bdkbObj instanceof JSONObject bdkbJson) {
                            clan.levelDoneBanDoKhoBau = parseIntSafe(bdkbJson.get("level_done"), 0);
                            clan.thoiGianHoanThanhBDKB = parseLongSafe(bdkbJson.get("time_done"), 0L);
                        }
                    }
                    CLANS.add(clan);
                }
            }
            try (PreparedStatement ps = serverCon.prepareStatement("SELECT id FROM clan ORDER BY id DESC LIMIT 1");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Clan.NEXT_ID = rs.getInt("id") + 1;
                }
            }
            Logger.success(Logger.RED + "Successfully loaded clan (" + CLANS.size() + "), clan next id: " + Clan.NEXT_ID + "\n");

            // 5. Load skill_template (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT nclass_id, id, name, max_point, mana_use_type, type, icon_id, dam_info, skills FROM skill_template ORDER BY nclass_id, slot");
                 ResultSet rs = ps.executeQuery()) {
                byte nClassId = -1;
                NClass nClass = null;
                while (rs.next()) {
                    byte id = rs.getByte("nclass_id");
                    if (id != nClassId) {
                        nClassId = id;
                        nClass = new NClass();
                        nClass.name = id == ConstPlayer.TRAI_DAT ? "Trái Đất" : id == ConstPlayer.NAMEC ? "Namếc" : "Xayda";
                        nClass.classId = nClassId;
                        NCLASS.add(nClass);
                    }
                    SkillTemplate skillTemplate = new SkillTemplate();
                    skillTemplate.classId = nClassId;
                    skillTemplate.id = rs.getByte("id");
                    skillTemplate.name = rs.getString("name");
                    skillTemplate.maxPoint = rs.getByte("max_point");
                    skillTemplate.manaUseType = rs.getByte("mana_use_type");
                    skillTemplate.type = rs.getByte("type");
                    skillTemplate.iconId = rs.getShort("icon_id");
                    skillTemplate.damInfo = rs.getString("dam_info");
                    nClass.skillTemplatess.add(skillTemplate);

                    dataArray = (JSONArray) JSONValue.parse(
                            rs.getString("skills")
                                    .replaceAll("\\[\"", "[")
                                    .replaceAll("\"\\[", "[")
                                    .replaceAll("\"\\]", "]")
                                    .replaceAll("\\]\"", "]")
                                    .replaceAll("\\}\",\"\\{", "},{")
                    );
                    if (dataArray != null) {
                        for (int j = 0; j < dataArray.size(); j++) {
                            JSONObject dts = (JSONObject) JSONValue.parse(String.valueOf(dataArray.get(j)));
                            if (dts == null) {
                                continue;
                            }
                            Skill skill = new Skill();
                            skill.template = skillTemplate;
                            skill.skillId = Short.parseShort(String.valueOf(dts.get("id")));
                            skill.point = Byte.parseByte(String.valueOf(dts.get("point")));
                            skill.powRequire = Long.parseLong(String.valueOf(dts.get("power_require")));
                            skill.manaUse = Integer.parseInt(String.valueOf(dts.get("mana_use")));
                            skill.coolDown = Integer.parseInt(String.valueOf(dts.get("cool_down")));
                            skill.dx = Integer.parseInt(String.valueOf(dts.get("dx")));
                            skill.dy = Integer.parseInt(String.valueOf(dts.get("dy")));
                            skill.maxFight = Integer.parseInt(String.valueOf(dts.get("max_fight")));
                            skill.damage = Short.parseShort(String.valueOf(dts.get("damage")));
                            skill.price = Short.parseShort(String.valueOf(dts.get("price")));
                            skill.moreInfo = String.valueOf(dts.get("info"));
                            skillTemplate.skillss.add(skill);
                        }
                    }
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded skill (" + NCLASS.size() + ")\n");

            // 6. Load head_avatar (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT head_id, avatar_id FROM head_avatar");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HEAD_AVATARS.add(new HeadAvatar(rs.getInt("head_id"), rs.getInt("avatar_id")));
                }
            }
            Logger.success(Logger.RED + "Successfully loaded head avatar (" + HEAD_AVATARS.size() + ")\n");

            // 7. Load flag_bag (nrobakhi_common: id, icon_data)
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT id, icon_data FROM flag_bag ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FlagBag flagBag = new FlagBag();
                    flagBag.id = rs.getInt("id");
                    flagBag.name = "";
                    flagBag.gold = 0;
                    flagBag.gem = 0;
                    String rawIconData = rs.getString("icon_data");
                    if (rawIconData != null && !rawIconData.isBlank()) {
                        String[] iconData = rawIconData.split(",");
                        flagBag.iconEffect = new short[iconData.length];
                        for (int j = 0; j < iconData.length; j++) {
                            flagBag.iconEffect[j] = Short.parseShort(iconData[j].trim());
                        }
                        flagBag.iconId = flagBag.iconEffect.length > 0 ? flagBag.iconEffect[0] : -1;
                    } else {
                        flagBag.iconEffect = new short[0];
                        flagBag.iconId = -1;
                    }
                    FLAGS_BAGS.add(flagBag);
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded flag bag (" + FLAGS_BAGS.size() + ")\n");

            // 8. Load intrinsic (nrobakhi_common: param_from, param_to)
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT id, name, param_from, param_to, icon, gender FROM intrinsic ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Intrinsic intrinsic = new Intrinsic();
                    intrinsic.id = rs.getByte("id");
                    intrinsic.name = rs.getString("name");
                    intrinsic.paramFrom1 = rs.getShort("param_from");
                    intrinsic.paramTo1 = rs.getShort("param_to");
                    intrinsic.paramFrom2 = 0;
                    intrinsic.paramTo2 = 0;
                    intrinsic.icon = rs.getShort("icon");
                    intrinsic.gender = rs.getByte("gender");
                    switch (intrinsic.gender) {
                        case ConstPlayer.TRAI_DAT -> INTRINSIC_TD.add(intrinsic);
                        case ConstPlayer.NAMEC -> INTRINSIC_NM.add(intrinsic);
                        case ConstPlayer.XAYDA -> INTRINSIC_XD.add(intrinsic);
                        default -> {
                            INTRINSIC_TD.add(intrinsic);
                            INTRINSIC_NM.add(intrinsic);
                            INTRINSIC_XD.add(intrinsic);
                        }
                    }
                    INTRINSICS.add(intrinsic);
                }
            }
            Logger.success(Logger.RED + "Successfully loaded intrinsic (" + INTRINSICS.size() + ")\n");

            // 9. Load main tasks from task_main_template + task_sub_template + task_reward (nrobakhi_common)
            Map<Integer, TaskMain> taskMap = new LinkedHashMap<>();
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT id, code, name, detail FROM task_main_template WHERE is_active = 1 ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TaskMain task = new TaskMain();
                    task.id = rs.getInt("id");
                    task.code = rs.getString("code");
                    task.name = rs.getString("name");
                    task.detail = rs.getString("detail");
                    taskMap.put(task.id, task);
                }
            }
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT id, task_main_id, step, name, notify, objective_type, max_count, by_planet "
                            + "FROM task_sub_template ORDER BY task_main_id, step");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TaskMain task = taskMap.get(rs.getInt("task_main_id"));
                    if (task == null) {
                        continue;
                    }
                    SubTaskMain subTask = new SubTaskMain();
                    subTask.step = rs.getInt("step");
                    subTask.name = rs.getString("name");
                    subTask.notify = rs.getString("notify");
                    subTask.objectiveType = rs.getString("objective_type");
                    long rawMaxCount = rs.getLong("max_count");
                    subTask.maxCount = (short) Math.min(rawMaxCount, Short.MAX_VALUE);
                    applyByPlanetJson(subTask, rs.getString("by_planet"));
                    task.subTasks.add(subTask);
                }
            }
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT task_main_id, reward_type, amount FROM task_reward ORDER BY task_main_id, id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TaskMain task = taskMap.get(rs.getInt("task_main_id"));
                    if (task != null) {
                        task.rewards.add(new TaskMain.TaskReward(
                                rs.getString("reward_type"),
                                rs.getLong("amount")));
                    }
                }
            }
            TASKS.addAll(taskMap.values());
            Logger.success(Logger.PURPLE + "Successfully loaded task (" + TASKS.size() + ")\n");

            // 10. Load side_task_template (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT id, name, max_count_lv1, max_count_lv2, max_count_lv3, max_count_lv4, max_count_lv5 "
                            + "FROM side_task_template WHERE is_active = 1 ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SideTaskTemplate sideTask = new SideTaskTemplate();
                    sideTask.id = rs.getInt("id");
                    sideTask.name = rs.getString("name");
                    String[] mc1 = rs.getString("max_count_lv1").split("-");
                    String[] mc2 = rs.getString("max_count_lv2").split("-");
                    String[] mc3 = rs.getString("max_count_lv3").split("-");
                    String[] mc4 = rs.getString("max_count_lv4").split("-");
                    String[] mc5 = rs.getString("max_count_lv5").split("-");
                    sideTask.count[0][0] = Integer.parseInt(mc1[0]);
                    sideTask.count[0][1] = Integer.parseInt(mc1[1]);
                    sideTask.count[1][0] = Integer.parseInt(mc2[0]);
                    sideTask.count[1][1] = Integer.parseInt(mc2[1]);
                    sideTask.count[2][0] = Integer.parseInt(mc3[0]);
                    sideTask.count[2][1] = Integer.parseInt(mc3[1]);
                    sideTask.count[3][0] = Integer.parseInt(mc4[0]);
                    sideTask.count[3][1] = Integer.parseInt(mc4[1]);
                    sideTask.count[4][0] = Integer.parseInt(mc5[0]);
                    sideTask.count[4][1] = Integer.parseInt(mc5[1]);
                    SIDE_TASKS_TEMPLATE.add(sideTask);
                }
            }
            Logger.success(Logger.RED + "Successfully loaded side task (" + SIDE_TASKS_TEMPLATE.size() + ")\n");

            // 11. Load task_badges_template (nrobakhi_common: id_item)
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT id, name, maxCount, id_item FROM task_badges_template ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BadgesTaskTemplate badgesTaskTemplate = new BadgesTaskTemplate();
                    badgesTaskTemplate.id = rs.getInt("id");
                    badgesTaskTemplate.name = rs.getString("name");
                    badgesTaskTemplate.count = rs.getInt("maxCount");
                    badgesTaskTemplate.idbadgesReward = rs.getInt("id_item");
                    TASKS_BADGES_TEMPLATE.add(badgesTaskTemplate);
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded task badges (" + TASKS_BADGES_TEMPLATE.size() + ")\n");

            // 12. Load clan_task_template (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT id, name, max_count_lv1, max_count_lv2, max_count_lv3, max_count_lv4, max_count_lv5 "
                            + "FROM clan_task_template WHERE is_active = 1 ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClanTaskTemplate clanTask = new ClanTaskTemplate();
                    clanTask.id = rs.getInt("id");
                    clanTask.name = rs.getString("name");
                    String[] mc1 = rs.getString("max_count_lv1").split("-");
                    String[] mc2 = rs.getString("max_count_lv2").split("-");
                    String[] mc3 = rs.getString("max_count_lv3").split("-");
                    String[] mc4 = rs.getString("max_count_lv4").split("-");
                    String[] mc5 = rs.getString("max_count_lv5").split("-");
                    clanTask.count[0][0] = Integer.parseInt(mc1[0]);
                    clanTask.count[0][1] = Integer.parseInt(mc1[1]);
                    clanTask.count[1][0] = Integer.parseInt(mc2[0]);
                    clanTask.count[1][1] = Integer.parseInt(mc2[1]);
                    clanTask.count[2][0] = Integer.parseInt(mc3[0]);
                    clanTask.count[2][1] = Integer.parseInt(mc3[1]);
                    clanTask.count[3][0] = Integer.parseInt(mc4[0]);
                    clanTask.count[3][1] = Integer.parseInt(mc4[1]);
                    clanTask.count[4][0] = Integer.parseInt(mc5[0]);
                    clanTask.count[4][1] = Integer.parseInt(mc5[1]);
                    CLAN_TASKS_TEMPLATE.add(clanTask);
                }
            }
            Logger.success(Logger.RED + "Successfully loaded clan task (" + CLAN_TASKS_TEMPLATE.size() + ")\n");

            // 13. Load achievement_template (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT info1, info2, money, max_count FROM achievement_template ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ACHIEVEMENT_TEMPLATE.add(new AchievementTemplate(
                            rs.getString("info1"),
                            rs.getString("info2"),
                            rs.getInt("money"),
                            rs.getLong("max_count")));
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded achievement (" + ACHIEVEMENT_TEMPLATE.size() + ")\n");

            // 14. Load item_option_template FIRST (nrobakhi_common, ORDER BY id ASC) before any ItemOption is constructed
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT id, name, type FROM item_option_template ORDER BY id ASC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemOptionTemplate optionTemp = new ItemOptionTemplate();
                    optionTemp.id = rs.getInt("id");
                    optionTemp.name = rs.getString("name");
                    optionTemp.type = rs.getInt("type");
                    ITEM_OPTION_TEMPLATES.add(optionTemp);
                    ITEM_OPTION_TEMPLATE_MAP.put(optionTemp.id, optionTemp);
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded item option template (" + ITEM_OPTION_TEMPLATES.size() + ")\n");

            // 15. Load item_template + item_template_option (nrobakhi_common, ORDER BY id ASC)
            int batchSize = 750;
            int offset = 0;
            while (true) {
                try (PreparedStatement ps = commonCon.prepareStatement(
                        "SELECT id, type, gender, name, description, level, icon_id, part, is_up_to_up, head, body, leg "
                                + "FROM item_template ORDER BY id ASC LIMIT ? OFFSET ?")) {
                    ps.setInt(1, batchSize);
                    ps.setInt(2, offset);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            break;
                        }
                        do {
                            ItemTemplate itemTemp = new ItemTemplate();
                            itemTemp.id = rs.getShort("id");
                            itemTemp.type = rs.getByte("type");
                            itemTemp.gender = rs.getByte("gender");
                            itemTemp.name = rs.getString("name");
                            itemTemp.description = rs.getString("description");
                            itemTemp.level = rs.getByte("level");
                            itemTemp.iconID = rs.getShort("icon_id");
                            itemTemp.part = rs.getShort("part");
                            itemTemp.isUpToUp = rs.getBoolean("is_up_to_up");
                            itemTemp.strRequire = 0;
                            itemTemp.gold = 0;
                            itemTemp.gem = 0;
                            itemTemp.head = rs.getInt("head");
                            itemTemp.body = rs.getInt("body");
                            itemTemp.leg = rs.getInt("leg");
                            ITEM_TEMPLATES.add(itemTemp);
                            ITEM_TEMPLATE_MAP.put((int) itemTemp.id, itemTemp);
                        } while (rs.next());
                    }
                }
                offset += batchSize;
            }
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT item_id, option_id, param FROM item_template_option");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int itemId = rs.getShort("item_id");
                    int optionId = rs.getInt("option_id");
                    ItemTemplate itemTemp = ITEM_TEMPLATE_MAP.get(itemId);
                    if (itemTemp != null && ITEM_OPTION_TEMPLATE_MAP.containsKey(optionId)) {
                        itemTemp.itemOptions.add(new ItemOption(optionId, rs.getInt("param")));
                    }
                }
            }
            Logger.success(Logger.RED + "Successfully loaded item template (" + ITEM_TEMPLATES.size() + " items)\n");

            // 16. Load shop / tab_shop / item_shop (nrobakhi_common)
            SHOPS = ShopDAO.getShops(commonCon);
            Logger.success(Logger.RED + "Successfully loaded shop (" + SHOPS.size() + ")\n");

            // 17. Load notify (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT name, text FROM notify ORDER BY id DESC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NOTIFY.add(rs.getString("name") + "<>" + rs.getString("text"));
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded notify (" + NOTIFY.size() + ")\n");

            // 18. Load img_by_name (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT name, n_frame FROM img_by_name");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    IMAGES_BY_NAME.put(rs.getString("name"), rs.getByte("n_frame"));
                }
            }
            Logger.success(Logger.RED + "Successfully loaded images by name (" + IMAGES_BY_NAME.size() + ")\n");

            // 19. Load mount mapping
            for (ItemTemplate item : ITEM_TEMPLATES) {
                if (item.type == 23 && getNFrameImageByName("mount_" + item.part + "_0") != 0) {
                    MAP_MOUNT_NUM.put(item.id, (short) (item.part + 30000));
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded mount (" + MAP_MOUNT_NUM.size() + ")\n");

            // 20. Load shop_ky_gui (nrobakhi_sv1: thoi_vang)
            try (PreparedStatement ps = serverCon.prepareStatement(
                    "SELECT id, player_id, tab, item_id, thoi_vang, quantity, itemOption, isUpTop, isBuy FROM shop_ky_gui");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    int idPl = rs.getInt("player_id");
                    byte tab = rs.getByte("tab");
                    short itemId = rs.getShort("item_id");
                    int gold = rs.getInt("thoi_vang");
                    int gem = 0;
                    int quantity = rs.getInt("quantity");
                    byte isUp = rs.getByte("isUpTop");
                    boolean isBuy = rs.getByte("isBuy") == 1;
                    List<Item.ItemOption> op = new ArrayList<>();
                    JSONArray jsa2 = (JSONArray) JSONValue.parse(rs.getString("itemOption"));
                    if (jsa2 != null) {
                        for (Object entry : jsa2) {
                            if (entry instanceof JSONObject jso2 && jso2.get("id") != null && jso2.get("param") != null) {
                                op.add(new Item.ItemOption(
                                        Integer.parseInt(jso2.get("id").toString()),
                                        Integer.parseInt(jso2.get("param").toString())));
                            } else if (entry instanceof JSONArray optArr && optArr.size() >= 2) {
                                op.add(new Item.ItemOption(
                                        Integer.parseInt(optArr.get(0).toString()),
                                        Integer.parseInt(optArr.get(1).toString())));
                            }
                        }
                    }
                    ConsignShopManager.gI().listItem.add(new ConsignItem(id, itemId, idPl, tab, gold, gem, quantity, isUp, op, isBuy));
                }
            }
            Logger.success(Logger.RED + "Successfully loaded Consign Item (" + ConsignShopManager.gI().listItem.size() + ")\n");

            // 21. Load mob_template (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT id, type, name, range_move, dart_type, speed FROM mob_template ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MobTemplate mobTemp = new MobTemplate();
                    mobTemp.id = rs.getByte("id");
                    mobTemp.type = rs.getByte("type");
                    mobTemp.name = rs.getString("name");
                    mobTemp.hp = 100;
                    mobTemp.rangeMove = rs.getByte("range_move");
                    mobTemp.speed = rs.getByte("speed");
                    mobTemp.dartType = rs.getByte("dart_type");
                    mobTemp.percentDame = 5;
                    mobTemp.percentTiemNang = 50;
                    MOB_TEMPLATES.add(mobTemp);
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded mob template (" + MOB_TEMPLATES.size() + ")\n");

            // 22. Load npc_template (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT id, name, head, body, leg, avatar FROM npc_template ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NpcTemplate npcTemp = new NpcTemplate();
                    npcTemp.id = rs.getByte("id");
                    npcTemp.name = rs.getString("name");
                    npcTemp.head = rs.getShort("head");
                    npcTemp.body = rs.getShort("body");
                    npcTemp.leg = rs.getShort("leg");
                    npcTemp.avatar = rs.getInt("avatar");
                    NPC_TEMPLATES.add(npcTemp);
                }
            }
            Logger.success(Logger.RED + "Successfully loaded npc template (" + NPC_TEMPLATES.size() + ")\n");

            // 23. Legacy data_badges table is not present in nrobakhi_common
            LoggerFactory.getLogger(Manager.class).warn(
                    "Table `data_badges` is not present in nrobakhi_common; skipping legacy badges load (0 items).");

            // 24. Load maps from 4 normalized tables: map_template + map_waypoints + map_mobs + map_npcs (nrobakhi_common)
            loadMapTemplates(commonCon);

            // 25. Load radar (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement("SELECT * FROM radar");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RadarCard rd = new RadarCard();
                    rd.Id = rs.getShort("id");
                    rd.IconId = rs.getShort("iconId");
                    rd.Rank = rs.getByte("rank");
                    rd.Max = rs.getByte("max");
                    rd.Type = rs.getByte("type");
                    rd.Template = rs.getShort("mob_id");
                    rd.Name = rs.getString("name");
                    rd.Info = rs.getString("info");
                    JSONArray arr = (JSONArray) JSONValue.parse(rs.getString("body"));
                    if (arr != null) {
                        for (int i = 0; i < arr.size(); i++) {
                            JSONObject ob = (JSONObject) arr.get(i);
                            if (ob != null) {
                                rd.Head = Short.parseShort(ob.get("head").toString());
                                rd.Body = Short.parseShort(ob.get("body").toString());
                                rd.Leg = Short.parseShort(ob.get("leg").toString());
                                rd.Bag = Short.parseShort(ob.get("bag").toString());
                            }
                        }
                    }
                    rd.Options.clear();
                    arr = (JSONArray) JSONValue.parse(rs.getString("options"));
                    if (arr != null) {
                        for (int i = 0; i < arr.size(); i++) {
                            JSONObject ob = (JSONObject) arr.get(i);
                            if (ob != null) {
                                rd.Options.add(new OptionCard(
                                        Integer.parseInt(ob.get("id").toString()),
                                        Short.parseShort(ob.get("param").toString()),
                                        Byte.parseByte(ob.get("activeCard").toString())));
                            }
                        }
                    }
                    rd.Require = rs.getShort("require");
                    rd.RequireLevel = rs.getShort("require_level");
                    rd.AuraId = rs.getShort("aura_id");
                    RadarService.gI().RADAR_TEMPLATE.add(rd);
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded radar template (" + RadarService.gI().RADAR_TEMPLATE.size() + ")\n");

            // 26. Load giftcode (nrobakhi_common)
            try (PreparedStatement ps = commonCon.prepareStatement(
                    "SELECT id, code, count_left, detail, datecreate, expired FROM giftcode");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GiftCode giftcode = new GiftCode();
                    giftcode.code = rs.getString("code");
                    giftcode.id = rs.getInt("id");
                    giftcode.countLeft = rs.getInt("count_left");
                    if (giftcode.countLeft == -1) {
                        giftcode.countLeft = 999999999;
                    }
                    giftcode.datecreate = rs.getTimestamp("datecreate");
                    giftcode.dateexpired = rs.getTimestamp("expired");
                    JSONArray jar = (JSONArray) JSONValue.parse(rs.getString("detail"));
                    if (jar != null) {
                        for (int i = 0; i < jar.size(); ++i) {
                            JSONObject jsonObj = (JSONObject) jar.get(i);
                            if (jsonObj == null) {
                                continue;
                            }
                            int id = Integer.parseInt(jsonObj.get("id").toString());
                            int quantity = Integer.parseInt(jsonObj.get("quantity").toString());
                            JSONArray option = (JSONArray) jsonObj.get("options");
                            ArrayList<ItemOption> optionList = new ArrayList<>();
                            if (option != null) {
                                for (Object optEntry : option) {
                                    if (optEntry instanceof JSONObject jsonobject
                                            && jsonobject.get("id") != null && jsonobject.get("param") != null) {
                                        optionList.add(new Item.ItemOption(
                                                Integer.parseInt(jsonobject.get("id").toString()),
                                                Integer.parseInt(jsonobject.get("param").toString())));
                                    } else if (optEntry instanceof JSONArray optArr && optArr.size() >= 2) {
                                        optionList.add(new Item.ItemOption(
                                                Integer.parseInt(optArr.get(0).toString()),
                                                Integer.parseInt(optArr.get(1).toString())));
                                    }
                                }
                            }
                            giftcode.option.put(id, optionList);
                            giftcode.detail.put(id, quantity);
                        }
                    }
                    GiftCodeManager.gI().listGiftCode.add(giftcode);
                }
            }
            Logger.success(Logger.RED + "Successfully loaded giftcode (" + GiftCodeManager.gI().listGiftCode.size() + ")\n");

            // 27. Load leaderboard snapshots (nrobakhi_sv1)
            Topsukien = realTop(queryTopsukien, serverCon);
            Logger.success(Logger.PURPLE + "Successfully Top Su Kien (" + Topsukien.size() + ")\n");
            Topsukien1 = realTop(queryTopsukien1, serverCon);
            Topwhis = realTop(queryTopwhis, serverCon);
            Logger.success(Logger.RED + "Successfully top Thach Dau Whis (" + Topwhis.size() + ")\n");
            Topmaydam = realTop(queryTopmaydam, serverCon);
            Manager.timeRealTop = System.currentTimeMillis();

        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Database loading error");
            System.exit(0);
        }

        Logger.log(Logger.PURPLE, "Total database loading time: " + (System.currentTimeMillis() - st) + " (ms)\n");
    }

    private void loadMapTemplates(Connection commonCon) throws SQLException {
        List<MapTemplate> mapList = new ArrayList<>();
        Map<Integer, MapTemplate> mapById = new LinkedHashMap<>();

        String mapSql = "SELECT id, NAME, zones, max_player, type, planet_id, bg_type, tile_id, bg_id "
                + "FROM map_template WHERE is_active = 1 ORDER BY id";
        try (PreparedStatement ps = commonCon.prepareStatement(mapSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MapTemplate mapTemplate = new MapTemplate();
                mapTemplate.id = rs.getInt("id");
                mapTemplate.name = rs.getString("NAME");
                mapTemplate.zones = rs.getByte("zones");
                mapTemplate.maxPlayerPerZone = rs.getByte("max_player");
                mapTemplate.type = rs.getByte("type");
                mapTemplate.planetId = rs.getByte("planet_id");
                mapTemplate.bgType = rs.getByte("bg_type");
                mapTemplate.tileId = rs.getByte("tile_id");
                mapTemplate.bgId = rs.getByte("bg_id");
                mapList.add(mapTemplate);
                mapById.put(mapTemplate.id, mapTemplate);
            }
        }

        String wpSql = "SELECT map_id, name, min_x, min_y, max_x, max_y, is_enter, is_offline, go_map, go_x, go_y "
                + "FROM map_waypoints WHERE is_active = 1 ORDER BY map_id, sort_order, id";
        try (PreparedStatement ps = commonCon.prepareStatement(wpSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MapTemplate mapTemplate = mapById.get(rs.getInt("map_id"));
                if (mapTemplate == null) {
                    continue;
                }
                WayPoint wp = new WayPoint();
                wp.name = rs.getString("name");
                wp.minX = rs.getShort("min_x");
                wp.minY = rs.getShort("min_y");
                wp.maxX = rs.getShort("max_x");
                wp.maxY = rs.getShort("max_y");
                wp.isEnter = rs.getBoolean("is_enter");
                wp.isOffline = rs.getBoolean("is_offline");
                wp.goMap = rs.getShort("go_map");
                wp.goX = rs.getShort("go_x");
                wp.goY = rs.getShort("go_y");
                mapTemplate.wayPoints.add(wp);
            }
        }

        Map<Integer, List<int[]>> mobsByMap = new HashMap<>();
        String mobSql = "SELECT map_id, mob_id, level, hp, x, y FROM map_mobs WHERE is_active = 1 ORDER BY map_id, sort_order, id";
        try (PreparedStatement ps = commonCon.prepareStatement(mobSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int mapId = rs.getInt("map_id");
                if (!mapById.containsKey(mapId)) {
                    continue;
                }
                long rawHp = rs.getLong("hp");
                int clampedHp = (int) Math.min(rawHp, Integer.MAX_VALUE);
                mobsByMap.computeIfAbsent(mapId, k -> new ArrayList<>()).add(new int[]{
                        rs.getInt("mob_id"),
                        rs.getInt("level"),
                        clampedHp,
                        rs.getInt("x"),
                        rs.getInt("y")
                });
            }
        }

        Map<Integer, List<int[]>> npcsByMap = new HashMap<>();
        String npcSql = "SELECT map_id, npc_id, x, y FROM map_npcs WHERE is_active = 1 ORDER BY map_id, sort_order, id";
        try (PreparedStatement ps = commonCon.prepareStatement(npcSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int mapId = rs.getInt("map_id");
                if (!mapById.containsKey(mapId)) {
                    continue;
                }
                npcsByMap.computeIfAbsent(mapId, k -> new ArrayList<>()).add(new int[]{
                        rs.getInt("npc_id"),
                        rs.getInt("x"),
                        rs.getInt("y")
                });
            }
        }

        for (MapTemplate mapTemplate : mapList) {
            List<int[]> mobRows = mobsByMap.getOrDefault(mapTemplate.id, Collections.emptyList());
            mapTemplate.mobTemp = new byte[mobRows.size()];
            mapTemplate.mobLevel = new byte[mobRows.size()];
            mapTemplate.mobHp = new int[mobRows.size()];
            mapTemplate.mobX = new short[mobRows.size()];
            mapTemplate.mobY = new short[mobRows.size()];
            for (int j = 0; j < mobRows.size(); j++) {
                int[] m = mobRows.get(j);
                mapTemplate.mobTemp[j] = (byte) m[0];
                mapTemplate.mobLevel[j] = (byte) m[1];
                mapTemplate.mobHp[j] = m[2];
                mapTemplate.mobX[j] = (short) m[3];
                mapTemplate.mobY[j] = (short) m[4];
            }

            List<int[]> npcRows = npcsByMap.getOrDefault(mapTemplate.id, Collections.emptyList());
            mapTemplate.npcId = new byte[npcRows.size()];
            mapTemplate.npcX = new short[npcRows.size()];
            mapTemplate.npcY = new short[npcRows.size()];
            for (int j = 0; j < npcRows.size(); j++) {
                int[] n = npcRows.get(j);
                mapTemplate.npcId[j] = (byte) n[0];
                mapTemplate.npcX[j] = (short) n[1];
                mapTemplate.npcY[j] = (short) n[2];
            }
        }

        MAP_TEMPLATES = mapList.toArray(new MapTemplate[0]);
        Logger.success(Logger.RED + "Successfully loaded map template (" + MAP_TEMPLATES.length + ")\n");
    }

    private static void applyByPlanetJson(SubTaskMain subTask, String byPlanetJson) {
        subTask.byPlanetJson = byPlanetJson;
        if (byPlanetJson == null || byPlanetJson.isBlank()) {
            return;
        }
        Object parsed = JSONValue.parse(byPlanetJson);
        if (!(parsed instanceof JSONObject root)) {
            return;
        }
        fillPlanetValues(root.get("npc_id"), subTask.npcIdsByPlanet);
        fillPlanetValues(root.get("map_id"), subTask.mapIdsByPlanet);
        fillPlanetValues(root.get("target_id"), subTask.targetIdsByPlanet);
        fillPlanetValues(root.get("item_id"), subTask.itemIdsByPlanet);

        if (subTask.npcIdsByPlanet[0] >= 0) {
            subTask.npcId = (byte) subTask.npcIdsByPlanet[0];
        }
        if (subTask.mapIdsByPlanet[0] >= 0) {
            subTask.mapId = (short) subTask.mapIdsByPlanet[0];
        }
    }

    private static void fillPlanetValues(Object rawValue, int[] targetByPlanet) {
        if (rawValue == null) {
            return;
        }
        if (rawValue instanceof JSONObject obj) {
            for (int p = 0; p < targetByPlanet.length; p++) {
                Object val = obj.get(String.valueOf(p));
                if (val != null) {
                    targetByPlanet[p] = parseIntSafe(val, -1);
                }
            }
        } else {
            int single = parseIntSafe(rawValue, -1);
            Arrays.fill(targetByPlanet, single);
        }
    }

    private static int parseIntSafe(Object val, int fallback) {
        if (val == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(String.valueOf(val).trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static long parseLongSafe(Object val, long fallback) {
        if (val == null) {
            return fallback;
        }
        try {
            return Long.parseLong(String.valueOf(val).trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    public static List<TOP> realTop(String query, Connection con) {
        List<TOP> tops = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(query); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                TOP top = TOP.builder()
                        .id_player(rs.getInt("id"))
                        .build();

                if (query.equals(Manager.queryTopsukien)) {
                    int point = rs.getInt("point_sukien");
                    top.setInfo1(point + " điểm");
                    top.setInfo2(point + " điểm");

                } else if (query.equals(Manager.queryTopsukien1)) {
                    int point1 = rs.getInt("point_sukien1");
                    top.setInfo1(point1 + " điểm");
                    top.setInfo2(point1 + " điểm");

                } else if (query.equals(Manager.queryTopsukien2)) {
                    int point2 = rs.getInt("point_sukien2");
                    top.setInfo1(point2 + " điểm");
                    top.setInfo2(point2 + " điểm");

                } else if (query.equals(Manager.queryTopwhis)) {
                    int whis = rs.getInt("thachdauwhis");
                    top.setInfo1(whis + " Level");
                    top.setInfo2(whis + " Level");

                } else if (query.equals(Manager.queryTopmaydam)) {
                    int maydam = rs.getInt("point_maydam");
                    long totalDame = rs.getLong("total_damage_maydam");
                    top.setInfo1(maydam + " điểm");
                    top.setInfo2(Util.formatNumber(totalDame) + " sát thương");
                }

                tops.add(top);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (tops.isEmpty()) {
            System.out.println("No data found for the query: " + query);
        }

        return tops;
    }

    public void loadProperties() throws IOException {
        Properties properties = new Properties();
        properties.load(new FileInputStream("Config.properties"));
        Object value;
        if ((value = properties.get("server.sv")) != null) {
            SERVER = Byte.parseByte(String.valueOf(value));
        }
        if ((value = properties.get("server.name")) != null) {
            String name = String.valueOf(value);
            ServerManager.NAME = name.equals("Local") ? " Local" : name;
        }
        if ((value = properties.get("server.port")) != null) {
            ServerManager.PORT = Integer.parseInt(String.valueOf(value));
        }
        String linkServer = "";
        if ((value = properties.get("server.ip")) != null) {
            ServerManager.IP = String.valueOf(value);
            linkServer += ServerManager.NAME + ":" + ServerManager.IP + ":" + ServerManager.PORT + ":0,";
        }
        for (int i = 1; i <= 10; i++) {
            value = properties.get("server.sv" + i);
            if (value != null) {
                linkServer += String.valueOf(value) + ":0,";
            }
        }
        DataGame.LINK_IP_PORT = linkServer.substring(0, linkServer.length() - 1);
        if ((value = properties.get("server.waitlogin")) != null) {
            SECOND_WAIT_LOGIN = Byte.parseByte(String.valueOf(value));
        }
        if ((value = properties.get("server.maxperip")) != null) {
            MAX_PER_IP = Integer.parseInt(String.valueOf(value));
        }
        if ((value = properties.get("server.maxplayer")) != null) {
            MAX_PLAYER = Integer.parseInt(String.valueOf(value));
        }
        if ((value = properties.get("server.expserver")) != null) {
            RATE_EXP_SERVER = Byte.parseByte(String.valueOf(value));
        }
        if ((value = properties.get("server.local")) != null) {
            LOCAL = String.valueOf(value).toLowerCase().equals("true");
        }
        if ((value = properties.get("server.test")) != null) {
            TEST = String.valueOf(value).toLowerCase().equals("true");
        }
        if ((value = properties.get("server.daoautoupdater")) != null) {
            DAO_AUTO_UPDATER = String.valueOf(value).equalsIgnoreCase("true");
        }
    }

    /**
     * @param tileTypeFocus tile type: top, bot, left, right...
     * @return [tileMapId][tileType]
     */
    private int[][] readTileIndexTileType(int tileTypeFocus) {
        int[][] tileIndexTileType = null;
        try {
            DataInputStream dis = new DataInputStream(new FileInputStream("data/map/tile_set_info"));
            int numTileMap = dis.readByte();
            tileIndexTileType = new int[numTileMap][];
            for (int i = 0; i < numTileMap; i++) {
                int numTileOfMap = dis.readByte();
                for (int j = 0; j < numTileOfMap; j++) {
                    int tileType = dis.readInt();
                    int numIndex = dis.readByte();
                    if (tileType == tileTypeFocus) {
                        tileIndexTileType[i] = new int[numIndex];
                    }
                    for (int k = 0; k < numIndex; k++) {
                        int typeIndex = dis.readByte();
                        if (tileType == tileTypeFocus) {
                            tileIndexTileType[i][k] = typeIndex;

                        }
                    }
                }
            }
        } catch (IOException e) {
            Logger.logException(MapService.class, e);
        }
        return tileIndexTileType;
    }

    /**
     * @param mapId mapId
     * @return tile map for paint
     */
    private int[][] readTileMap(int mapId) {
        int[][] tileMap = null;
        try {
            try (DataInputStream dis = new DataInputStream(new FileInputStream("data/map/tile_map_data/" + mapId))) {
                int w = dis.readByte();
                int h = dis.readByte();
                tileMap = new int[h][w];
                for (int[] tm : tileMap) {
                    for (int j = 0; j < tm.length; j++) {
                        tm[j] = dis.readByte();
                    }
                }
            }
        } catch (IOException e) {
        }
        return tileMap;
    }

    public static Clan getClanById(int id) throws Exception {
        for (Clan clan : CLANS) {
            if (clan.id == id) {
                return clan;
            }
        }
        throw new Exception("Không tìm thấy clan id: " + id);
    }

    public static void addClan(Clan clan) {
        CLANS.add(clan);
    }

    public static int getNumClan() {
        return CLANS.size();

    }

    public static MobTemplate getMobTemplateByTemp(int mobTempId) {
        for (MobTemplate mobTemp : MOB_TEMPLATES) {
            if (mobTemp.id == mobTempId) {
                return mobTemp;
            }
        }
        return null;
    }

    public static byte getNFrameImageByName(String name) {
        Object n = IMAGES_BY_NAME.get(name);
        if (n != null) {
            return Byte.parseByte(String.valueOf(n));
        } else {
            return 0;
        }
    }

}
