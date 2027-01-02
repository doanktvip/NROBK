package nro.app;

import nro.domain.player.radar.OptionCard;
import nro.domain.player.RadarService;
import nro.domain.player.radar.RadarCard;
import nro.db.pool.CommonDataSource;
import nro.db.pool.ServerDataSource;
import nro.db.repository.common.BossRepository;
import nro.db.repository.common.ClanFlagRepository;
import nro.db.repository.common.CombineRepository;
import nro.db.repository.common.EventRepository;
import nro.domain.event.EventManager;
import nro.db.repository.common.GiftCodeRepository;
import java.util.concurrent.ConcurrentHashMap;
import nro.db.repository.common.ItemBuffRepository;
import nro.db.repository.common.ItemRepository;
import nro.db.repository.common.MapRepository;
import nro.db.repository.common.MobRepository;
import nro.db.repository.common.NpcRepository;
import nro.db.repository.common.SettingsRepository;
import nro.db.repository.common.ShopRepository;
import nro.db.repository.common.SkillRepository;
import nro.db.repository.common.TaskRepository;
import nro.db.repository.server.ClanRepository;
import nro.db.repository.server.ConsignShopRepository;
import nro.consts.ConstPlayer;
import nro.consts.ConstMap;
import nro.data.DataGame;
import nro.domain.player.system.Template.*;
import nro.domain.boss.BossData;
import nro.domain.clan.Clan;
import nro.domain.common.Service;
import nro.domain.clan.FlagBagService;
import nro.domain.clan.ClanMember;
import static nro.data.DataGame.MAP_MOUNT_NUM;
import nro.domain.player.system.GiftCode;
import nro.domain.event.giftcode.GiftCodeManager;
import nro.domain.player.intrinsic.Intrinsic;
import nro.domain.item.Item;
import nro.domain.item.Item.ItemOption;
import nro.domain.item.ItemBuffTemplate;
import nro.domain.world.map.WayPoint;
import nro.domain.world.npc.MagicTree;
import nro.domain.world.npc.Npc;
import nro.domain.world.npc.NpcFactory;
import nro.domain.shop.Shop;
import nro.domain.shop.ShopService;
import nro.domain.skill.NClass;
import nro.domain.skill.Skill;
import nro.domain.task.SideTaskTemplate;
import nro.domain.task.SubTaskMain;
import nro.domain.task.TaskService;
import nro.domain.task.TaskMain;
import nro.domain.world.map.ChangeMapService;
import nro.domain.world.map.MapService;
import nro.utils.Logger;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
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
import nro.domain.world.map.Zone;
import nro.domain.world.mob.Mob;
import nro.domain.pvp.TOP;
import org.slf4j.LoggerFactory;
import nro.domain.world.npc.NonInteractiveNPC;
import nro.domain.player.Player;
import nro.domain.player.badges.BagesTemplate;
import nro.domain.shop.consign.ConsignItem;
import nro.domain.shop.consign.ConsignShopManager;
import java.util.concurrent.ConcurrentHashMap;
import nro.consts.MapType;
import nro.domain.boss.manager.BossSyncService;
import nro.domain.task.BadgesTaskTemplate;
import nro.domain.task.ClanTaskTemplate;
import nro.utils.FileIO;
import nro.utils.Util;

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
    public static int MAX_PER_IP = 5;
    public static int MAX_PLAYER = 2000;
    public static byte RATE_EXP_SERVER = 1;
    public static boolean LOCAL = false;
    public static boolean TEST = false;
    public static boolean DAO_AUTO_UPDATER = false;
    public static boolean ADMIN_API_ENABLED = true;
    public static String ADMIN_API_HOST = "127.0.0.1";
    public static int ADMIN_API_PORT = 14446;
    public static String ADMIN_API_SECRET = "";
    public static String WELCOME_NOTICE = "";
    public static volatile int MEMBERSHIP_ACTIVATION_COST = SettingsRepository.DEFAULT_MEMBERSHIP_ACTIVATION_COST;
    public static volatile int MEMBERSHIP_FREE_TASK_ID = SettingsRepository.DEFAULT_MEMBERSHIP_FREE_TASK_ID;
    public static MapTemplate[] MAP_TEMPLATES;
    public static final List<nro.domain.world.map.Map> MAPS = new ArrayList<>();
    public static volatile nro.domain.world.map.Map[] MAPS_BY_ID = new nro.domain.world.map.Map[0];
    public static final Map<Integer, nro.domain.world.map.Map> MAPS_BY_ID_OVERFLOW = new ConcurrentHashMap<>();
    private static final int MAX_DIRECT_MAP_ID = 4096;
    private static final long CLAN_ZONE_IDLE_TTL_MS = 300_000L;
    private static final long CLAN_ZONE_EVICT_INTERVAL_MS = 30_000L;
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
    public static final List<ClanFlagRepository.ClanFlagTemplate> CLAN_FLAGS = new ArrayList<>();
    public static final List<ItemRepository.PowerLimitTemplate> POWER_LIMITS = new ArrayList<>();
    public static final List<ItemRepository.BlackBallRewardTemplate> REWARD_BLACK_BALLS = new ArrayList<>();
    public static final List<ItemRepository.CaptionTemplate> CAPTIONS = new ArrayList<>();
    public static final Map<Byte, Map<String, String>> PLANET_TERMS = new HashMap<>();
    public static final List<TaskRepository.DailyTaskRewardTemplate> DAILY_TASK_REWARDS = new ArrayList<>();
    public static final List<TaskRepository.KolTaskTemplate> KOL_TASKS_TEMPLATE = new ArrayList<>();
    public static final Map<Integer, TaskRepository.KolMonthlyBox> KOL_MONTHLY_BOXES = new HashMap<>();
    public static final List<MobRepository.MobDropTemplate> MOB_DROP_TEMPLATES = new ArrayList<>();
    public static final Map<Integer, List<ItemRepository.ItemBoxDropTemplate>> ITEM_BOX_DROP_TEMPLATES = new HashMap<>();
    public static final Map<Integer, ItemBuffTemplate> ITEM_BUFF_TEMPLATES = new ConcurrentHashMap<>();
    public static final List<CombineRepository.CombineRecipeTemplate> COMBINE_RECIPES = new ArrayList<>();
    public static volatile Map<Integer, List<BossData>> BOSS_TEMPLATES = new ConcurrentHashMap<>();
    public static volatile Map<Integer, List<BossRepository.BossDropTemplate>> BOSS_DROP_TEMPLATES = new ConcurrentHashMap<>();
    public static final List<NClass> NCLASS = new ArrayList<>();
    public static final List<Npc> NPCS = new ArrayList<>();
    public static List<Shop> SHOPS = new ArrayList<>();
    public static final List<Clan> CLANS = new ArrayList<>();
    public static final List<String> NOTIFY = new ArrayList<>();
    public static final List<BadgesTaskTemplate> TASKS_BADGES_TEMPLATE = new ArrayList<>();
    public static final List<BagesTemplate> BAGES_TEMPLATES = new ArrayList<>();
    public static final short[][] trangBiKichHoat = {{0, 6, 21, 27}, {1, 7, 22, 28}, {2, 8, 23, 29}};
    public static List<TOP> Topsukien = new ArrayList<>();
    public static List<TOP> Topsukien1 = new ArrayList<>();
    public static List<TOP> Topsukien2 = new ArrayList<>();
    public static List<TOP> Topwhis = new ArrayList<>();
    public static List<TOP> Topmaydam = new ArrayList<>();
    public static final String queryTopmaydam = "";
    public static final String queryTopsukien1 = "";
    public static final String queryTopsukien2 = "";
    public static final String queryTopwhis = "";
    public static final String queryTopsukien = "";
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
            nro.domain.world.map.Map map = new nro.domain.world.map.Map(
                    mapTemp.id, mapTemp.name, mapTemp.planetId, mapTemp.tileId,
                    mapTemp.bgId, mapTemp.bgType, mapTemp.type, tileMap, tileTop,
                    mapTemp.zones, mapTemp.maxPlayerPerZone, mapTemp.wayPoints
            );
            map.genderType = mapTemp.genderType;
            map.eventCode = mapTemp.eventCode;
            MAPS.add(map);
            map.initMob(
                    mapTemp.mobTemp, mapTemp.mobLevel, mapTemp.mobHp,
                    mapTemp.mobDame, mapTemp.mobDef, mapTemp.mobDodge,
                    mapTemp.mobDamageMode, mapTemp.mobDamageCapValue, mapTemp.mobRespawnMs,
                    mapTemp.mobX, mapTemp.mobY
            );
            map.initNpc(mapTemp.npcId, mapTemp.npcX, mapTemp.npcY, mapTemp.npcEventCode);
        }
        rebuildMapIndex();
        new NonInteractiveNPC().initNonInteractiveNPC();

        final long[] lastClanEvictMs = {System.currentTimeMillis()};
        scheduler.scheduleAtFixedRate(() -> {
            try {
                long nowMs = System.currentTimeMillis();
                boolean shouldEvictClan = (nowMs - lastClanEvictMs[0]) >= CLAN_ZONE_EVICT_INTERVAL_MS;
                if (shouldEvictClan) {
                    lastClanEvictMs[0] = nowMs;
                }

                List<Callable<Void>> tasks = new ArrayList<>();
                for (nro.domain.world.map.Map map : MAPS) {
                    if (shouldEvictClan && map.mapType == MapType.CLAN) {
                        map.evictIdleClanZones(nowMs, CLAN_ZONE_IDLE_TTL_MS);
                    } else if (shouldEvictClan && map.mapType == MapType.SOLO_DUNGEON) {
                        map.evictIdleSoloZones(nowMs, 60_000L);
                    }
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
                    for (Zone zone : map.getDynamicZones()) {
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
                LoggerFactory.getLogger(Manager.class).error("Unhandled exception", e);
            }
        }, 0, 1, TimeUnit.SECONDS);

        Logger.success(Logger.RED + "Update maps thread started success!\n");
    }

    /**
     * Rebuilds the O(1) map lookup table from {@link #MAPS}.
     * Uses a flat array for IDs in {@code 0..4096} (zero boxing) and an overflow map for larger IDs.
     */
    public static void rebuildMapIndex() {
        int maxId = -1;
        for (nro.domain.world.map.Map map : MAPS) {
            if (map != null && map.mapId >= 0 && map.mapId <= MAX_DIRECT_MAP_ID && map.mapId > maxId) {
                maxId = map.mapId;
            }
        }
        nro.domain.world.map.Map[] table = maxId >= 0 ? new nro.domain.world.map.Map[maxId + 1] : new nro.domain.world.map.Map[0];
        MAPS_BY_ID_OVERFLOW.clear();
        for (nro.domain.world.map.Map map : MAPS) {
            if (map == null) {
                continue;
            }
            if (map.mapId >= 0 && map.mapId < table.length) {
                table[map.mapId] = map;
            } else {
                MAPS_BY_ID_OVERFLOW.put(map.mapId, map);
            }
        }
        MAPS_BY_ID = table;
    }

    public static void loadPart() {
        try (Connection con = CommonDataSource.getConnection()) {
            ItemRepository.loadAndWriteParts(con);
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error loading part");
        }
    }

    private void loadDatabase() {
        long st = System.currentTimeMillis();
        try (Connection commonCon = CommonDataSource.getConnection();
             Connection serverCon = ServerDataSource.getConnection()) {
            // 0. Load common settings (nrobakhi_common.settings)
            SettingsRepository.GameSettings gameSettings = SettingsRepository.load(commonCon);
            MEMBERSHIP_ACTIVATION_COST = gameSettings.membershipActivationCost();
            MEMBERSHIP_FREE_TASK_ID = gameSettings.membershipFreeTaskId();
            Logger.success(Logger.PURPLE + "Successfully loaded settings (membership_cost="
                    + MEMBERSHIP_ACTIVATION_COST + ", membership_free_task_id=" + MEMBERSHIP_FREE_TASK_ID + ")\n");

            // 1. Load part (nrobakhi_common)
            List<Part> parts = ItemRepository.loadAndWriteParts(commonCon);
            Logger.success(Logger.PURPLE + "Successfully loaded part (" + parts.size() + ")\n");

            // 2. Load bg_item_template (nrobakhi_common)
            BG_ITEMS.addAll(ItemRepository.loadBgItems(commonCon));
            Logger.success(Logger.RED + "Successfully loaded bg item template (" + BG_ITEMS.size() + ")\n");

            // 3. Load array_head_2_frames (nrobakhi_common)
            ARR_HEAD_2_FRAMES.addAll(ItemRepository.loadArrHead2Frames(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded arr head 2 frames (" + ARR_HEAD_2_FRAMES.size() + ")\n");

            // 4. Load clan (nrobakhi_sv1)
            CLANS.addAll(ClanRepository.loadAll(serverCon));
            Logger.success(Logger.RED + "Successfully loaded clan (" + CLANS.size() + "), clan next id: " + Clan.NEXT_ID + "\n");

            // 5. Load nclass + skill_template (nrobakhi_common, Group A: nclass)
            NCLASS.addAll(SkillRepository.loadSkills(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded skill (" + NCLASS.size() + ")\n");

            // 6. Load head_avatar (nrobakhi_common)
            HEAD_AVATARS.addAll(ItemRepository.loadHeadAvatars(commonCon));
            Logger.success(Logger.RED + "Successfully loaded head avatar (" + HEAD_AVATARS.size() + ")\n");

            // 7. Load flag_bag + clan_flag (nrobakhi_common, Group A: clan_flag)
            FLAGS_BAGS.addAll(ClanFlagRepository.loadFlagBags(commonCon));
            CLAN_FLAGS.addAll(ClanFlagRepository.loadClanFlags(commonCon, FLAGS_BAGS));
            Logger.success(Logger.PURPLE + "Successfully loaded flag bag (" + FLAGS_BAGS.size() + "), clan flags (" + CLAN_FLAGS.size() + ")\n");

            // 8. Load intrinsic (nrobakhi_common)
            INTRINSICS.addAll(ItemRepository.loadIntrinsics(commonCon, INTRINSIC_TD, INTRINSIC_NM, INTRINSIC_XD));
            Logger.success(Logger.RED + "Successfully loaded intrinsic (" + INTRINSICS.size() + ")\n");

            // 9. Load main tasks (task_main_template + task_sub_template + task_reward)
            TASKS.addAll(TaskRepository.loadMainTasks(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded task (" + TASKS.size() + ")\n");

            // 10. Load side_task_template
            SIDE_TASKS_TEMPLATE.addAll(TaskRepository.loadSideTasks(commonCon));
            Logger.success(Logger.RED + "Successfully loaded side task (" + SIDE_TASKS_TEMPLATE.size() + ")\n");

            // 11. Load task_badges_template
            TASKS_BADGES_TEMPLATE.addAll(TaskRepository.loadBadgesTasks(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded task badges (" + TASKS_BADGES_TEMPLATE.size() + ")\n");

            // 12. Load clan_task_template
            CLAN_TASKS_TEMPLATE.addAll(TaskRepository.loadClanTasks(commonCon));
            Logger.success(Logger.RED + "Successfully loaded clan task (" + CLAN_TASKS_TEMPLATE.size() + ")\n");

            // 13. Load achievement_template
            ACHIEVEMENT_TEMPLATE.addAll(TaskRepository.loadAchievements(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded achievement (" + ACHIEVEMENT_TEMPLATE.size() + ")\n");

            // 14. Load item_option_template FIRST
            ITEM_OPTION_TEMPLATES.addAll(ItemRepository.loadItemOptionTemplates(commonCon, ITEM_OPTION_TEMPLATE_MAP));
            Logger.success(Logger.PURPLE + "Successfully loaded item option template (" + ITEM_OPTION_TEMPLATES.size() + ")\n");

            // 15. Load item_template + item_template_option
            ITEM_TEMPLATES.addAll(ItemRepository.loadItemTemplates(commonCon, ITEM_TEMPLATE_MAP, ITEM_OPTION_TEMPLATE_MAP));
            Logger.success(Logger.RED + "Successfully loaded item template (" + ITEM_TEMPLATES.size() + " items)\n");

            // 16. Load shop / tab_shop / item_shop
            SHOPS = ShopRepository.loadShops(commonCon);
            ShopService.syncTemplatePricesFromShops(ITEM_TEMPLATES, SHOPS);
            Logger.success(Logger.RED + "Successfully loaded shop (" + SHOPS.size() + ")\n");

            // 17. Load notify & event states
            NOTIFY.addAll(EventRepository.loadNotifications(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded notify (" + NOTIFY.size() + ")\n");

            List<EventRepository.EventTemplate> events = EventRepository.loadEvents(commonCon);
            EventManager.syncFromDb(events);
            Logger.success(Logger.PURPLE + "Successfully loaded events (" + events.size() + ")\n");

            // 18. Load img_by_name
            IMAGES_BY_NAME.putAll(ItemRepository.loadImagesByName(commonCon));
            Logger.success(Logger.RED + "Successfully loaded images by name (" + IMAGES_BY_NAME.size() + ")\n");

            // 19. Load mount mapping
            for (ItemTemplate item : ITEM_TEMPLATES) {
                if (item.type == 9 && item.part > 0 && getNFrameImageByName("mount_" + item.part + "_0") != 0) {
                    MAP_MOUNT_NUM.put(item.id, (short) (item.part + 30000));
                }
            }
            Logger.success(Logger.PURPLE + "Successfully loaded mount (" + MAP_MOUNT_NUM.size() + ")\n");

            // 20. Load shop_ky_gui (nrobakhi_sv1)
            ConsignShopManager.gI().listItem.addAll(ConsignShopRepository.loadAll(serverCon));
            Logger.success(Logger.RED + "Successfully loaded Consign Item (" + ConsignShopManager.gI().listItem.size() + ")\n");

            // 21. Load mob_template
            MOB_TEMPLATES.addAll(MobRepository.loadMobTemplates(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded mob template (" + MOB_TEMPLATES.size() + ")\n");

            // 22. Load npc_template
            NPC_TEMPLATES.addAll(NpcRepository.loadNpcTemplates(commonCon));
            Logger.success(Logger.RED + "Successfully loaded npc template (" + NPC_TEMPLATES.size() + ")\n");

            // 23. Legacy data_badges table is not present in nrobakhi_common
            Logger.success(Logger.PURPLE + "Successfully loaded badges template (" + BAGES_TEMPLATES.size() + ")\n");

            // 24. Load maps (map_template + map_waypoints + map_mobs + map_npcs)
            MAP_TEMPLATES = MapRepository.loadMapTemplates(commonCon);
            Logger.success(Logger.RED + "Successfully loaded map template (" + MAP_TEMPLATES.length + ")\n");

            // 25. Load radar
            RadarService.gI().RADAR_TEMPLATE.addAll(ItemRepository.loadRadarTemplates(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded radar template (" + RadarService.gI().RADAR_TEMPLATE.size() + ")\n");

            // 26. Load giftcode
            GiftCodeManager.gI().listGiftCode.addAll(GiftCodeRepository.loadAll(commonCon));
            Logger.success(Logger.RED + "Successfully loaded giftcode (" + GiftCodeManager.gI().listGiftCode.size() + ")\n");

            // 27. Load Group A common templates: power_limit, reward_black_ball & caption
            POWER_LIMITS.addAll(ItemRepository.loadPowerLimits(commonCon));
            REWARD_BLACK_BALLS.addAll(ItemRepository.loadBlackBallRewards(commonCon));
            CAPTIONS.addAll(ItemRepository.loadCaptions(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded power_limit (" + POWER_LIMITS.size()
                    + "), reward_black_ball (" + REWARD_BLACK_BALLS.size()
                    + "), caption (" + CAPTIONS.size() + ")\n");

            // 28. Load Group B common templates: planet_terms, daily_task_reward, task_kol_template, kol_monthly_boxes
            PLANET_TERMS.putAll(TaskRepository.loadPlanetTerms(commonCon));
            DAILY_TASK_REWARDS.addAll(TaskRepository.loadDailyTaskRewards(commonCon));
            KOL_TASKS_TEMPLATE.addAll(TaskRepository.loadKolTasks(commonCon));
            KOL_MONTHLY_BOXES.putAll(TaskRepository.loadKolMonthlyBoxes(commonCon));
            Logger.success(Logger.RED + "Successfully loaded planet_terms (" + PLANET_TERMS.size()
                    + "), daily_task_reward (" + DAILY_TASK_REWARDS.size()
                    + "), task_kol (" + KOL_TASKS_TEMPLATE.size()
                    + "), kol_monthly_boxes (" + KOL_MONTHLY_BOXES.size() + ")\n");

            // 29. Load Group C common templates: mob_drop_template, item_box_drop_template, combine_recipes + tiers
            MOB_DROP_TEMPLATES.addAll(MobRepository.loadMobDropTemplates(commonCon));
            ITEM_BOX_DROP_TEMPLATES.putAll(ItemRepository.loadItemBoxDropTemplates(commonCon));
            ITEM_BUFF_TEMPLATES.putAll(ItemBuffRepository.loadActiveTemplates(commonCon));
            COMBINE_RECIPES.addAll(CombineRepository.loadCombineRecipes(commonCon));
            Logger.success(Logger.PURPLE + "Successfully loaded mob_drop_template (" + MOB_DROP_TEMPLATES.size()
                    + "), item_box_drop_template (" + ITEM_BOX_DROP_TEMPLATES.size()
                    + " boxes), item_buff_template (" + ITEM_BUFF_TEMPLATES.size()
                    + "), combine_recipes (" + COMBINE_RECIPES.size() + ")\n");

            // 30. Load Group D common templates: boss_template & boss_drop_template
            BOSS_TEMPLATES.putAll(BossRepository.loadBossTemplates(commonCon));
            BOSS_DROP_TEMPLATES.putAll(BossRepository.loadBossDropTemplates(commonCon));
            Logger.success(Logger.RED + "Successfully loaded boss_template (" + BOSS_TEMPLATES.size()
                    + "), boss_drop_template (" + BOSS_DROP_TEMPLATES.size() + " bosses)\n");

            // 28. Leaderboard snapshots disabled (legacy columns removed from nrobakhi_sv1.player)
            Topsukien = new ArrayList<>();
            Topsukien1 = new ArrayList<>();
            Topsukien2 = new ArrayList<>();
            Topwhis = new ArrayList<>();
            Topmaydam = new ArrayList<>();
            Manager.timeRealTop = System.currentTimeMillis();

        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Database loading error");
            System.exit(0);
        }

        Logger.log(Logger.PURPLE, "Total database loading time: " + (System.currentTimeMillis() - st) + " (ms)\n");
    }

    public static List<TOP> realTop(String query, Connection con) {
        return new ArrayList<>();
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
        Set<String> linkEntries = new LinkedHashSet<>();
        if ((value = properties.get("server.ip")) != null) {
            ServerManager.IP = String.valueOf(value).trim();
            linkEntries.add(ServerManager.NAME + ":" + ServerManager.IP + ":" + ServerManager.PORT + ":0");
        }
        for (int i = 1; i <= 10; i++) {
            value = properties.get("server.sv" + i);
            if (value != null) {
                String entry = String.valueOf(value).trim();
                if (!entry.isEmpty()) {
                    if (entry.split(":", -1).length == 3) {
                        entry = entry + ":0";
                    }
                    linkEntries.add(entry);
                }
            }
        }
        if (!linkEntries.isEmpty()) {
            DataGame.LINK_IP_PORT = String.join(",", linkEntries);
        }
        if ((value = properties.get("server.waitlogin")) != null) {
            SECOND_WAIT_LOGIN = Byte.parseByte(String.valueOf(value));
        }
        if ((value = properties.get("server.welcome_notice")) != null) {
            WELCOME_NOTICE = String.valueOf(value).replace("\\n", "\n").trim();
        } else {
            WELCOME_NOTICE = "";
        }
        if ((value = properties.get("admin.api.enabled")) != null) {
            ADMIN_API_ENABLED = Boolean.parseBoolean(String.valueOf(value).trim());
        }
        if ((value = properties.get("admin.api.host")) != null) {
            ADMIN_API_HOST = String.valueOf(value).trim();
        }
        if ((value = properties.get("admin.api.port")) != null) {
            ADMIN_API_PORT = Integer.parseInt(String.valueOf(value).trim());
        }
        if ((value = properties.get("admin.api.secret")) != null) {
            ADMIN_API_SECRET = String.valueOf(value).trim();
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


    // ==================== HOT-RELOAD APIS (WebBaKhi GameSyncQueue) ====================

    public static synchronized void reloadItemOptions() {
        try (Connection con = CommonDataSource.getConnection()) {
            Map<Integer, ItemOptionTemplate> freshMap = new HashMap<>();
            List<ItemOptionTemplate> freshList = ItemRepository.loadItemOptionTemplates(con, freshMap);
            ITEM_OPTION_TEMPLATES.clear();
            ITEM_OPTION_TEMPLATES.addAll(freshList);
            ITEM_OPTION_TEMPLATE_MAP.clear();
            ITEM_OPTION_TEMPLATE_MAP.putAll(freshMap);
            int templateOptionCount = ItemRepository.loadItemTemplateOptions(con, ITEM_TEMPLATE_MAP, ITEM_OPTION_TEMPLATE_MAP);
            Map<Integer, ItemBuffTemplate> freshBuffs = ItemBuffRepository.loadActiveTemplates(con);
            ITEM_BUFF_TEMPLATES.clear();
            ITEM_BUFF_TEMPLATES.putAll(freshBuffs);
            Logger.success("Hot-reloaded item_option_template (" + ITEM_OPTION_TEMPLATES.size()
                    + "), item_template_option (" + templateOptionCount
                    + "), item_buff_template (" + ITEM_BUFF_TEMPLATES.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading item_option_template");
        }
    }

    public static synchronized void reloadItems() {
        try (Connection con = CommonDataSource.getConnection()) {
            Map<Integer, ItemTemplate> freshMap = new HashMap<>();
            List<ItemTemplate> freshList = ItemRepository.loadItemTemplates(con, freshMap, ITEM_OPTION_TEMPLATE_MAP);
            ITEM_TEMPLATES.clear();
            ITEM_TEMPLATES.addAll(freshList);
            ITEM_TEMPLATE_MAP.clear();
            ITEM_TEMPLATE_MAP.putAll(freshMap);
            Map<Integer, List<ItemRepository.ItemBoxDropTemplate>> freshBoxes = ItemRepository.loadItemBoxDropTemplates(con);
            ITEM_BOX_DROP_TEMPLATES.clear();
            ITEM_BOX_DROP_TEMPLATES.putAll(freshBoxes);
            ShopService.syncTemplatePricesFromShops(ITEM_TEMPLATES, SHOPS);
            Map<Integer, ItemBuffTemplate> freshBuffs = ItemBuffRepository.loadActiveTemplates(con);
            ITEM_BUFF_TEMPLATES.clear();
            ITEM_BUFF_TEMPLATES.putAll(freshBuffs);
            Logger.success("Hot-reloaded item_template (" + ITEM_TEMPLATES.size()
                    + "), item_box_drop (" + ITEM_BOX_DROP_TEMPLATES.size()
                    + "), item_buff_template (" + ITEM_BUFF_TEMPLATES.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading item_template");
        }
    }

    public static synchronized void reloadShops() {
        try (Connection con = CommonDataSource.getConnection()) {
            SHOPS = ShopRepository.loadShops(con);
            ShopService.syncTemplatePricesFromShops(ITEM_TEMPLATES, SHOPS);
            Logger.success("Hot-reloaded shops (" + SHOPS.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading shops");
        }
    }

    public static synchronized void reloadGiftCodes() {
        try (Connection con = CommonDataSource.getConnection()) {
            List<GiftCode> fresh = GiftCodeRepository.loadAll(con);
            GiftCodeManager.gI().listGiftCode.clear();
            GiftCodeManager.gI().listGiftCode.addAll(fresh);
            Logger.success("Hot-reloaded giftcode (" + fresh.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading giftcode");
        }
    }

    public static synchronized void reloadRecipes() {
        try (Connection con = CommonDataSource.getConnection()) {
            List<CombineRepository.CombineRecipeTemplate> fresh = CombineRepository.loadCombineRecipes(con);
            COMBINE_RECIPES.clear();
            COMBINE_RECIPES.addAll(fresh);
            Logger.success("Hot-reloaded combine_recipes (" + COMBINE_RECIPES.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading combine_recipes");
        }
    }

    public static synchronized void reloadTasks() {
        try (Connection con = CommonDataSource.getConnection()) {
            List<TaskMain> mainTasks = TaskRepository.loadMainTasks(con);
            Map<Byte, Map<String, String>> terms = TaskRepository.loadPlanetTerms(con);
            List<TaskRepository.DailyTaskRewardTemplate> dailyRewards = TaskRepository.loadDailyTaskRewards(con);
            List<TaskRepository.KolTaskTemplate> kolTasks = TaskRepository.loadKolTasks(con);
            Map<Integer, TaskRepository.KolMonthlyBox> kolBoxes = TaskRepository.loadKolMonthlyBoxes(con);
            TASKS.clear();
            TASKS.addAll(mainTasks);
            PLANET_TERMS.clear();
            PLANET_TERMS.putAll(terms);
            DAILY_TASK_REWARDS.clear();
            DAILY_TASK_REWARDS.addAll(dailyRewards);
            KOL_TASKS_TEMPLATE.clear();
            KOL_TASKS_TEMPLATE.addAll(kolTasks);
            KOL_MONTHLY_BOXES.clear();
            KOL_MONTHLY_BOXES.putAll(kolBoxes);
            // Push updated task templates live to all currently online players (no relog required)
            List<Player> online = Client.gI().getPlayers();
            for (int i = online.size() - 1; i >= 0; i--) {
                Player pl = online.get(i);
                if (pl == null || pl.playerTask == null || pl.playerTask.taskMain == null) {
                    continue;
                }
                int curTaskId = pl.playerTask.taskMain.id;
                int curIndex = pl.playerTask.taskMain.index;
                short curCount = (curIndex >= 0 && curIndex < pl.playerTask.taskMain.subTasks.size())
                        ? pl.playerTask.taskMain.subTasks.get(curIndex).count
                        : 0;
                TaskMain refreshed = TaskService.gI().getTaskMainById(pl, curTaskId);
                if (refreshed != null) {
                    refreshed.index = Math.min(curIndex, Math.max(0, refreshed.subTasks.size() - 1));
                    if (!refreshed.subTasks.isEmpty()) {
                        refreshed.subTasks.get(refreshed.index).count = curCount;
                    }
                    pl.playerTask.taskMain = refreshed;
                    TaskService.gI().sendTaskMain(pl);
                }
            }
            Logger.success("Hot-reloaded tasks (" + TASKS.size() + ") and pushed live to " + online.size() + " online players\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading tasks");
        }
    }

    public static synchronized void reloadNotifies() {
        try (Connection con = CommonDataSource.getConnection()) {
            List<String> fresh = EventRepository.loadNotifications(con);
            NOTIFY.clear();
            NOTIFY.addAll(fresh);
            Logger.success("Hot-reloaded notify (" + NOTIFY.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading notify");
        }
    }

    public static synchronized void reloadEvents() {
        try (Connection con = CommonDataSource.getConnection()) {
            List<EventRepository.EventTemplate> fresh = EventRepository.loadEvents(con);
            EventManager.syncFromDb(fresh);
            BossSyncService.gI().syncWorldBossesWithDb();
            for (Player pl : Client.gI().getPlayers()) {
                if (pl == null || !pl.isPl() || pl.zone == null || pl.zone.map == null) {
                    continue;
                }
                String mapEv = pl.zone.map.eventCode;
                if (mapEv != null && !mapEv.isBlank() && !EventManager.isEventActive(mapEv)) {
                    ChangeMapService.gI().changeMapBySpaceShip(pl, pl.gender + 21, -1, 250);
                    Service.gI().sendThongBao(pl, "Sự kiện đã kết thúc, bạn được đưa về làng.");
                }
            }
            Logger.success("Hot-reloaded events (" + fresh.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading events");
        }
    }

    public static synchronized void reloadBosses() {
        try (Connection con = CommonDataSource.getConnection()) {
            Map<Integer, List<BossData>> freshTemplates = BossRepository.loadBossTemplates(con);
            Map<Integer, List<BossRepository.BossDropTemplate>> freshDrops = BossRepository.loadBossDropTemplates(con);
            BOSS_TEMPLATES = new ConcurrentHashMap<>(freshTemplates);
            BOSS_DROP_TEMPLATES = new ConcurrentHashMap<>(freshDrops);
            BossSyncService.gI().syncWorldBossesWithDb();
            Logger.success("Hot-reloaded boss_template (" + BOSS_TEMPLATES.size() + "), boss_drop (" + BOSS_DROP_TEMPLATES.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading bosses");
        }
    }

    public static synchronized void reloadNpcs() {
        try (Connection con = CommonDataSource.getConnection()) {
            List<NpcTemplate> fresh = NpcRepository.loadNpcTemplates(con);
            NPC_TEMPLATES.clear();
            NPC_TEMPLATES.addAll(fresh);
            MagicTree.invalidateIconCache();
            Logger.success("Hot-reloaded npc_template (" + NPC_TEMPLATES.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading npcs");
        }
    }

    public static synchronized void reloadMobDrops() {
        try (Connection con = CommonDataSource.getConnection()) {
            List<MobRepository.MobDropTemplate> fresh = MobRepository.loadMobDropTemplates(con);
            MOB_DROP_TEMPLATES.clear();
            MOB_DROP_TEMPLATES.addAll(fresh);
            Logger.success("Hot-reloaded mob_drop_template (" + MOB_DROP_TEMPLATES.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading mob_drop_template");
        }
    }

    public static synchronized void reloadMapMobs() {
        try (Connection con = CommonDataSource.getConnection()) {
            Map<Integer, List<MapRepository.MobSpawnRow>> mobsByMap = MapRepository.loadActiveMapMobs(con);
            applyMapMobsRows(mobsByMap);
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading map_mobs");
        }
    }

    public static synchronized int applyMapMobsRows(Map<Integer, List<MapRepository.MobSpawnRow>> mobsByMap) {
        if (mobsByMap == null) {
            return 0;
        }
        if (MAP_TEMPLATES != null) {
            for (MapTemplate tpl : MAP_TEMPLATES) {
                if (tpl != null) {
                    MapRepository.applyMobsToTemplate(tpl, mobsByMap.getOrDefault(tpl.id, Collections.emptyList()));
                }
            }
        }

        int updatedMaps = 0;
        int updatedMobs = 0;
        int mismatchMaps = 0;

        for (var map : MAPS) {
            if (map == null || map.zones == null) {
                continue;
            }
            List<MapRepository.MobSpawnRow> rows = mobsByMap.get(map.mapId);
            if (rows == null || rows.isEmpty()) {
                for (Zone zone : map.zones) {
                    if (zone != null && zone.mobs != null && !zone.mobs.isEmpty()) {
                        Logger.warning("Hot-reload map_mobs: map #" + map.mapId + " (" + map.mapName
                                + ") thay đổi số lượng mob (" + zone.mobs.size()
                                + " -> 0); thay đổi số lượng mob cần khởi động lại server.\n");
                        mismatchMaps++;
                        break;
                    }
                }
                continue;
            }

            boolean mapTouched = false;
            boolean mapMismatchWarned = false;

            for (Zone zone : map.zones) {
                if (zone == null || zone.mobs == null) {
                    continue;
                }
                if (zone.mobs.size() != rows.size() && !mapMismatchWarned) {
                    Logger.warning("Hot-reload map_mobs: map #" + map.mapId + " (" + map.mapName
                            + ") thay đổi số lượng mob (" + zone.mobs.size() + " -> " + rows.size()
                            + "); thay đổi số lượng mob cần khởi động lại server.\n");
                    mapMismatchWarned = true;
                    mismatchMaps++;
                }

                int limit = Math.min(zone.mobs.size(), rows.size());
                for (int i = 0; i < limit; i++) {
                    Mob mob = zone.mobs.get(i);
                    MapRepository.MobSpawnRow row = rows.get(i);
                    if (mob == null || row == null) {
                        continue;
                    }
                    if (mob.tempId != row.mobId()) {
                        if (!mapMismatchWarned) {
                            Logger.warning("Hot-reload map_mobs: map #" + map.mapId + " (" + map.mapName
                                    + ") thay đổi mob_id tại vị trí " + i + " (" + mob.tempId + " -> " + row.mobId()
                                    + "); thay đổi danh sách/số lượng mob cần khởi động lại server.\n");
                            mapMismatchWarned = true;
                            mismatchMaps++;
                        }
                        continue;
                    }

                    synchronized (mob) {
                        mob.level = (byte) row.level();
                        long oldMax = mob.point.getHpFull();
                        long newMax = Math.max(1L, row.hp());
                        mob.point.setHpFull(newMax);
                        if (!mob.isDie()) {
                            if (mob.point.hp > newMax || mob.point.hp == oldMax) {
                                mob.point.sethp(newMax);
                            }
                        }
                        mob.point.dame = row.dame() > 0 ? row.dame() : 0L;
                        mob.point.def = Math.max(0, row.def());
                        mob.point.dodge = Math.min(Math.max(0, row.dodge()), 80);
                        mob.damageMode = (row.damageMode() != null && !row.damageMode().isBlank())
                                ? row.damageMode()
                                : "normal";
                        mob.damageCapValue = Math.max(0.0, row.damageCapValue());
                        mob.respawnMs = Math.max(0, row.respawnMs());
                        mob.setTiemNang();
                    }
                    updatedMobs++;
                    mapTouched = true;
                }
            }

            if (mapTouched) {
                updatedMaps++;
            }
        }

        Logger.success("Hot-reloaded map_mobs (" + updatedMaps + " maps, " + updatedMobs + " mobs"
                + (mismatchMaps > 0 ? ", " + mismatchMaps + " maps require restart" : "") + ")\n");
        return updatedMobs;
    }

    public static synchronized void reloadClanFlags() {
        try (Connection con = CommonDataSource.getConnection()) {
            List<FlagBag> freshBags = ClanFlagRepository.loadFlagBags(con);
            List<ClanFlagRepository.ClanFlagTemplate> freshFlags = ClanFlagRepository.loadClanFlags(con, freshBags);
            FLAGS_BAGS.clear();
            FLAGS_BAGS.addAll(freshBags);
            CLAN_FLAGS.clear();
            CLAN_FLAGS.addAll(freshFlags);
            FlagBagService.gI().clearCache();
            Logger.success("Hot-reloaded clan_flag (" + CLAN_FLAGS.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading clan_flag");
        }
    }

    public static synchronized void reloadPowerLimits() {
        try (Connection con = CommonDataSource.getConnection()) {
            List<ItemRepository.PowerLimitTemplate> freshLimits = ItemRepository.loadPowerLimits(con);
            List<ItemRepository.BlackBallRewardTemplate> freshBb = ItemRepository.loadBlackBallRewards(con);
            List<ItemRepository.CaptionTemplate> freshCaptions = ItemRepository.loadCaptions(con);
            POWER_LIMITS.clear();
            POWER_LIMITS.addAll(freshLimits);
            REWARD_BLACK_BALLS.clear();
            REWARD_BLACK_BALLS.addAll(freshBb);
            CAPTIONS.clear();
            CAPTIONS.addAll(freshCaptions);
            Logger.success("Hot-reloaded power_limit (" + POWER_LIMITS.size()
                    + "), reward_black_ball (" + REWARD_BLACK_BALLS.size()
                    + "), caption (" + CAPTIONS.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading power_limit");
        }
    }

    public static synchronized void reloadSettings() {
        try (Connection con = CommonDataSource.getConnection()) {
            SettingsRepository.GameSettings gameSettings = SettingsRepository.load(con);
            MEMBERSHIP_ACTIVATION_COST = gameSettings.membershipActivationCost();
            MEMBERSHIP_FREE_TASK_ID = gameSettings.membershipFreeTaskId();
            Logger.success("Hot-reloaded settings (membership_cost=" + MEMBERSHIP_ACTIVATION_COST
                    + ", membership_free_task_id=" + MEMBERSHIP_FREE_TASK_ID + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Error hot-reloading settings");
        }
    }
}
