package nro.db.codec;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.List;
import nro.app.Manager;
import nro.db.LocalManager;
import nro.db.repository.server.SuperRankRepository;
import nro.domain.charm.CharmHolder;
import nro.domain.charm.CharmScope;
import nro.domain.event.giftcode.DailyGiftData;
import nro.domain.item.Item;
import nro.domain.player.Friend;
import nro.domain.player.Fusion;
import nro.domain.player.Inventory;
import nro.domain.player.KOLProgressData;
import nro.domain.player.NPoint;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.Traning;
import nro.domain.player.badges.BadgesData;
import nro.domain.player.radar.Card;
import nro.domain.player.radar.OptionCard;
import nro.domain.player.system.Template;
import nro.domain.skill.Skill;
import nro.domain.task.ClanTask;
import nro.domain.task.SideTask;
import nro.domain.world.map.ChangeMapService;
import nro.domain.world.map.MapService;
import nro.utils.Logger;
import nro.utils.TimeUtil;
import org.slf4j.LoggerFactory;

/**
 * Lưu trữ nhân vật xuống {@code nrobakhi_sv1.player} (schema chuẩn hóa 30 cột, 100% Gson native JSON).
 */
public class PlayerSaver {

    public static final int BODY_SLOT_COUNT = Inventory.BODY_SLOT_COUNT;

    private static final String INSERT_PLAYER_SQL =
            "INSERT INTO player ("
            + "account_id, name, head, gender, clan_id, total_power, power_updated_at, "
            + "task_id, sub_task, task_time, vip, time_vip, "
            + "items_body, items_bag, items_box, items_box_caitrang, items_box_lucky_round, items_daban, "
            + "data_inventory, data_point, data_location, data_skills, data_character, "
            + "data_eggs, data_tasks, data_activities, pet"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_PLAYER_SQL =
            "UPDATE player SET "
            + "head = ?, clan_id = ?, total_power = ?, power_updated_at = ?, "
            + "task_id = ?, sub_task = ?, task_time = ?, vip = ?, time_vip = ?, first_time_login = ?, "
            + "items_body = ?, items_bag = ?, items_box = ?, items_box_caitrang = ?, "
            + "items_box_lucky_round = ?, items_daban = ?, "
            + "data_inventory = ?, data_point = ?, data_location = ?, data_skills = ?, "
            + "data_character = ?, data_eggs = ?, data_tasks = ?, data_activities = ?, pet = ? "
            + "WHERE id = ?";

    public static JsonObject buildDataInventoryObject(Inventory inv) {
        JsonObject obj = new JsonObject();
        long gold = inv != null ? Math.max(0L, Math.min(inv.gold, inv.getLimitGold())) : 0L;
        obj.addProperty("gold", gold);
        obj.addProperty("gem", inv != null ? inv.gem : 0);
        obj.addProperty("ruby", inv != null ? inv.ruby : 0);
        obj.addProperty("capsuleBang", inv != null ? inv.capsuleBang : 0);
        obj.addProperty("diemNap", inv != null ? inv.diemNap : 0);
        obj.addProperty("diemSanBoss", inv != null ? inv.diemSanBoss : 0);
        return obj;
    }

    public static JsonArray serializeItemList(List<Item> items, boolean preserveSlots) {
        return ItemJsonCodec.serializeItemArray(items, preserveSlots);
    }

    public static JsonObject serializePoint(NPoint nPoint, boolean isPet, long hpOverride, long mpOverride) {
        JsonObject obj = new JsonObject();
        obj.addProperty("limitPower", nPoint.limitPower);
        obj.addProperty("power", nPoint.power);
        obj.addProperty("tiemNang", nPoint.tiemNang);
        obj.addProperty("stamina", nPoint.stamina);
        obj.addProperty("maxStamina", nPoint.maxStamina);
        obj.addProperty("hpg", nPoint.hpg);
        obj.addProperty("mpg", nPoint.mpg);
        obj.addProperty("dameg", nPoint.dameg);
        obj.addProperty("defg", nPoint.defg);
        obj.addProperty("critg", nPoint.critg);
        if (!isPet) {
            obj.addProperty("critDragon", nPoint.critdragon);
            obj.addProperty("nangDong", 0);
        }
        obj.addProperty("hp", hpOverride);
        obj.addProperty("mp", mpOverride);
        return obj;
    }

    public static JsonObject serializeLocation(int mapId, int x, int y) {
        JsonObject obj = new JsonObject();
        obj.addProperty("map", mapId);
        obj.addProperty("x", x);
        obj.addProperty("y", y);
        return obj;
    }

    public static JsonObject serializeSkills(Player player) {
        JsonObject obj = new JsonObject();

        JsonArray list = new JsonArray();
        if (player.playerSkill != null && player.playerSkill.skills != null) {
            for (Skill skill : player.playerSkill.skills) {
                if (skill == null || skill.template == null) {
                    continue;
                }
                JsonArray row = new JsonArray();
                row.add(skill.template.id);
                row.add(skill.point);
                row.add(skill.lastTimeUseThisSkill);
                row.add(skill.currLevel);
                list.add(row);
            }
        }
        obj.add("list", list);

        JsonArray shortcut = new JsonArray();
        if (player.playerSkill != null && player.playerSkill.skillShortCut != null) {
            for (byte sc : player.playerSkill.skillShortCut) {
                shortcut.add(sc);
            }
        }
        obj.add("shortcut", shortcut);

        JsonObject learnObj = new JsonObject();
        JsonArray learnArr = new JsonArray();
        learnArr.add(player.LearnSkill != null ? player.LearnSkill.Time : -1L);
        learnArr.add(player.LearnSkill != null ? player.LearnSkill.ItemTemplateSkillId : -1);
        learnArr.add(player.LearnSkill != null ? player.LearnSkill.Potential : 0);
        learnObj.add("learn", learnArr);

        JsonArray boughtArr = new JsonArray();
        if (player.BoughtSkill != null) {
            for (Integer idSkill : player.BoughtSkill) {
                if (idSkill != null) {
                    boughtArr.add(idSkill);
                }
            }
        }
        learnObj.add("bought", boughtArr);
        obj.add("learn", learnObj);

        return obj;
    }

    public static JsonObject serializeCharacter(Player player) {
        JsonObject obj = new JsonObject();

        JsonArray magicTree = new JsonArray();
        if (player.magicTree != null) {
            magicTree.add(player.magicTree.level);
            magicTree.add(player.magicTree.currPeas);
            magicTree.add(player.magicTree.isUpgrade ? 1 : 0);
            magicTree.add(player.magicTree.lastTimeHarvest);
            magicTree.add(player.magicTree.lastTimeUpgrade);
        }
        obj.add("magicTree", magicTree);

        JsonArray intrinsic = new JsonArray();
        if (player.playerIntrinsic != null && player.playerIntrinsic.intrinsic != null) {
            intrinsic.add(player.playerIntrinsic.intrinsic.id);
            intrinsic.add(player.playerIntrinsic.intrinsic.param1);
            intrinsic.add(player.playerIntrinsic.intrinsic.param2);
            intrinsic.add(player.playerIntrinsic.countOpen);
        } else {
            intrinsic.add(0);
            intrinsic.add(0);
            intrinsic.add(0);
            intrinsic.add(0);
        }
        if (player.effectSkill != null) {
            intrinsic.add(player.effectSkill.isIntrinsic);
            intrinsic.add(player.effectSkill.skillID);
            intrinsic.add(player.effectSkill.cooldown);
            intrinsic.add(player.effectSkill.lastTimeUseSkill);
        } else {
            intrinsic.add(false);
            intrinsic.add(0);
            intrinsic.add(0);
            intrinsic.add(0L);
        }
        obj.add("intrinsic", intrinsic);

        JsonObject charmObj = player.charms != null
                ? JsonCodec.parseObject(player.charms.toJson())
                : new JsonObject();
        obj.add("charm", charmObj);

        JsonObject itemTimeObj = player.itemTime != null
                ? JsonCodec.parseObject(player.itemTime.toJson())
                : defaultItemTimeObject();
        obj.add("itemTime", itemTimeObj);

        JsonArray badgesArr = new JsonArray();
        if (player.dataBadges != null) {
            for (BadgesData bd : player.dataBadges) {
                if (bd != null) {
                    JsonObject bdObj = new JsonObject();
                    bdObj.addProperty("id", bd.idBadGes);
                    bdObj.addProperty("timeOfUseBadges", bd.timeofUseBadges);
                    bdObj.addProperty("isUse", bd.isUse);
                    badgesArr.add(bdObj);
                }
            }
        }
        obj.add("badges", badgesArr);

        JsonArray cardsArr = new JsonArray();
        if (player.Cards != null) {
            for (Card card : player.Cards) {
                if (card == null) {
                    continue;
                }
                JsonObject cObj = new JsonObject();
                cObj.addProperty("id", card.Id);
                cObj.addProperty("amount", card.Amount);
                cObj.addProperty("max", card.MaxAmount);
                cObj.addProperty("level", card.Level);
                cObj.addProperty("used", card.Used);
                JsonArray optArr = new JsonArray();
                if (card.Options != null) {
                    for (OptionCard oc : card.Options) {
                        if (oc != null) {
                            JsonObject ocObj = new JsonObject();
                            ocObj.addProperty("id", oc.id);
                            ocObj.addProperty("param", oc.param);
                            ocObj.addProperty("active", oc.active);
                            optArr.add(ocObj);
                        }
                    }
                }
                cObj.add("option", optArr);
                cardsArr.add(cObj);
            }
        }
        obj.add("cards", cardsArr);

        obj.addProperty("tennis", player.haveTennisSpaceShip);
        return obj;
    }

    public static JsonObject serializeEggs(Player player) {
        JsonObject obj = new JsonObject();
        if (player.mabuEgg != null) {
            JsonArray arr = new JsonArray();
            arr.add(player.mabuEgg.lastTimeCreate);
            arr.add(player.mabuEgg.timeDone);
            obj.add("mabu", arr);
        } else {
            obj.add("mabu", JsonNull.INSTANCE);
        }

        if (player.DuaHauEgg != null) {
            JsonArray arr = new JsonArray();
            arr.add(player.DuaHauEgg.lastTimeCreate);
            arr.add(player.DuaHauEgg.timeDone);
            obj.add("duahau", arr);
        } else {
            obj.add("duahau", JsonNull.INSTANCE);
        }

        if (player.dataLinhThuEgg != null && !player.dataLinhThuEgg.isBlank()
                && !"[]".equals(player.dataLinhThuEgg.trim())
                && !"null".equalsIgnoreCase(player.dataLinhThuEgg.trim())) {
            JsonElement parsed = JsonCodec.parse(player.dataLinhThuEgg);
            obj.add("linhthu", parsed != null ? parsed : JsonNull.INSTANCE);
        } else {
            obj.add("linhthu", JsonNull.INSTANCE);
        }
        return obj;
    }

    public static JsonObject serializeTasks(Player player) {
        JsonObject obj = new JsonObject();

        JsonObject sideObj = new JsonObject();
        SideTask st = player.playerTask != null ? player.playerTask.sideTask : null;
        sideObj.addProperty("templateId", st != null && st.template != null ? st.template.id : -1);
        sideObj.addProperty("receivedTime", st != null ? st.receivedTime : 0L);
        sideObj.addProperty("count", st != null ? st.count : 0);
        sideObj.addProperty("maxCount", st != null ? st.maxCount : 0);
        sideObj.addProperty("leftTask", st != null ? st.leftTask : 20);
        sideObj.addProperty("level", st != null ? st.level : 0);
        obj.add("side", sideObj);

        JsonObject clanObj = new JsonObject();
        ClanTask ct = player.playerTask != null ? player.playerTask.clanTask : null;
        clanObj.addProperty("templateId", ct != null && ct.template != null ? ct.template.id : -1);
        clanObj.addProperty("receivedTime", ct != null ? ct.receivedTime : 0L);
        clanObj.addProperty("count", ct != null ? ct.count : 0);
        clanObj.addProperty("maxCount", ct != null ? ct.maxCount : 0);
        clanObj.addProperty("leftTask", ct != null ? ct.leftTask : 20);
        clanObj.addProperty("level", ct != null ? ct.level : 0);
        obj.add("clan", clanObj);

        JsonArray achArr = new JsonArray();
        if (player.achievement != null) {
            for (Template.AchievementQuest aq : player.achievement.getAchievementList()) {
                JsonArray row = new JsonArray();
                row.add(aq.completed);
                row.add(aq.isRecieve);
                achArr.add(row);
            }
        }
        obj.add("achievement", achArr);

        KOLProgressData kolData = player.kolTask != null ? player.kolTask.snapshot() : new KOLProgressData();
        obj.add("kol", JsonCodec.gson().toJsonTree(kolData));

        JsonElement badgeTasksEl = player.dataTaskBadges != null
                ? JsonCodec.gson().toJsonTree(player.dataTaskBadges)
                : new JsonArray();
        obj.add("badgeTasks", badgeTasksEl.isJsonArray() ? badgeTasksEl : new JsonArray());

        return obj;
    }

    public static JsonObject serializeTraining(Traning traning, boolean isOffline) {
        JsonObject obj = new JsonObject();
        obj.addProperty("level", traning != null ? traning.levelLuyenTap : 0);
        obj.addProperty("auto", traning != null && traning.dangKyTapTuDong);
        obj.addProperty("mapId", traning != null ? traning.mapIdDangTapTuDong : -1);
        obj.addProperty("tnsm", traning != null ? traning.tnsmLuyenTap : 0);
        long lastOff = traning != null
                ? (isOffline ? traning.lastTimeOffline : System.currentTimeMillis())
                : System.currentTimeMillis();
        obj.addProperty("lastTimeOffline", lastOff);
        obj.addProperty("top", traning != null ? traning.getTop() : 0);
        obj.addProperty("time", traning != null ? traning.getTime() : 0);
        obj.addProperty("lastTime", traning != null ? traning.getLastTime() : 0L);
        obj.addProperty("lastTop", traning != null ? traning.getLastTop() : 0);
        obj.addProperty("lastRewardTime", traning != null ? traning.getLastRewardTime() : 0L);
        return obj;
    }

    public static JsonObject serializeActivities(Player player) {
        JsonObject obj = new JsonObject();

        JsonArray blackBallArr = new JsonArray();
        if (player.rewardBlackBall != null && player.rewardBlackBall.timeOutOfDateReward != null) {
            for (int i = 0; i < player.rewardBlackBall.timeOutOfDateReward.length; i++) {
                JsonArray row = new JsonArray();
                row.add(player.rewardBlackBall.timeOutOfDateReward[i]);
                row.add(player.rewardBlackBall.lastTimeGetReward[i]);
                row.add(player.rewardBlackBall.quantilyBlackBall[i]);
                blackBallArr.add(row);
            }
        }
        obj.add("blackBall", blackBallArr);

        JsonObject vodaiObj = new JsonObject();
        vodaiObj.addProperty("haveReward", player.deathArena != null && player.deathArena.haveRewardVDST);
        vodaiObj.addProperty("thoiVang", player.deathArena != null ? player.deathArena.thoiVangVoDaiSinhTu : 0);
        vodaiObj.addProperty("lastTimePK", player.deathArena != null ? player.deathArena.lastTimePKVoDaiSinhTu : 0L);
        vodaiObj.addProperty("timePK", player.deathArena != null ? player.deathArena.timePKVDST : 0L);
        obj.add("vodai", vodaiObj);

        JsonObject ruongGoObj = new JsonObject();
        ruongGoObj.addProperty("level", player.woodChest != null ? player.woodChest.levelWoodChest : 0);
        ruongGoObj.addProperty("goldChallenge", player.woodChest != null ? player.woodChest.goldChallenge : 50_000_000L);
        ruongGoObj.addProperty("rubyChallenge", player.woodChest != null ? player.woodChest.rubyChallenge : 100L);
        ruongGoObj.addProperty("lastTimeReward", player.woodChest != null ? player.woodChest.lastTimeRewardWoodChest : 0L);
        ruongGoObj.addProperty("lastTimePKDHVT23", player.lastTimePKDHVT23);
        obj.add("ruongGo", ruongGoObj);

        obj.add("luyenTap", serializeTraining(player.traning, player.isOffline));

        JsonObject dailyObj = new JsonObject();
        JsonArray dailyGiftArr = new JsonArray();
        if (player.dailyLimit != null && player.dailyLimit.dailyGiftData != null) {
            for (DailyGiftData dg : player.dailyLimit.dailyGiftData) {
                if (dg != null) {
                    JsonObject dgObj = new JsonObject();
                    dgObj.addProperty("id", dg.id);
                    dgObj.addProperty("daNhan", dg.daNhan);
                    dailyGiftArr.add(dgObj);
                }
            }
        }
        dailyObj.add("dailyGiftData", dailyGiftArr);
        if (player.dailyLimit != null && player.dailyLimit.lastCheckIn != null) {
            dailyObj.addProperty("lastCheckIn", player.dailyLimit.lastCheckIn.toString());
        } else {
            dailyObj.add("lastCheckIn", JsonNull.INSTANCE);
        }
        dailyObj.addProperty("timesPerDayBDKB", player.dailyLimit != null ? player.dailyLimit.timesPerDayBDKB : 0);
        dailyObj.addProperty("lastTimeJoinBDKB", player.dailyLimit != null ? player.dailyLimit.lastTimeJoinBDKB : 0L);
        dailyObj.addProperty("lastTimeJoinCDRD", player.dailyLimit != null ? player.dailyLimit.lastTimeJoinCDRD : 0L);
        dailyObj.addProperty("lastTimeJoinDT", player.dailyLimit != null ? player.dailyLimit.lastTimeJoinDT : 0L);
        dailyObj.addProperty("timesPerDayCuuSat", player.dailyLimit != null ? player.dailyLimit.timesPerDayCuuSat : 0);
        dailyObj.addProperty("lastTimeCuuSat", player.dailyLimit != null ? player.dailyLimit.lastTimeCuuSat : 0L);
        dailyObj.addProperty("thachdauwhis", player.dailyLimit != null ? player.dailyLimit.thachdauwhis : 0);
        obj.add("daily", dailyObj);

        obj.add("friends", serializeFriendList(player.friends));
        obj.add("enemies", serializeFriendList(player.enemies));

        JsonArray giftCodesArr = new JsonArray();
        if (player.giftCode != null && player.giftCode.rewards != null) {
            for (String code : player.giftCode.rewards) {
                if (code != null && !code.isEmpty()) {
                    giftCodesArr.add(code);
                }
            }
        }
        obj.add("giftcodes", giftCodesArr);

        if (player.notify != null) {
            obj.addProperty("notify", player.notify);
        } else {
            obj.add("notify", JsonNull.INSTANCE);
        }

        JsonObject pinObj = new JsonObject();
        pinObj.addProperty("mbv", player.security != null ? player.security.mbv : 0);
        pinObj.addProperty("enabled", player.security != null && player.security.enabled);
        pinObj.addProperty("mbvtime", player.security != null ? player.security.mbvtime : 0L);
        obj.add("pin", pinObj);

        return obj;
    }

    public static JsonObject serializePet(Player player) {
        if (player == null || player.pet == null) {
            return null;
        }
        Pet pet = player.pet;
        JsonObject root = new JsonObject();

        JsonObject info = new JsonObject();
        info.addProperty("typePet", pet.typePet);
        info.addProperty("gender", pet.gender);
        info.addProperty("name", pet.name != null ? pet.name : "Đệ tử");
        info.addProperty("fusionType", player.fusion != null ? player.fusion.typeFusion : 0);
        int timeLeftFusion = player.fusion != null
                ? (int) (Fusion.TIME_FUSION - (System.currentTimeMillis() - player.fusion.lastTimeFusion))
                : 0;
        info.addProperty("fusionTimeLeft", Math.max(0, timeLeftFusion));
        info.addProperty("status", pet.status);
        root.add("info", info);

        root.add("point", serializePoint(pet.nPoint, true, pet.nPoint.hp, pet.nPoint.mp));
        root.add("body", serializeItemList(pet.inventory.itemsBody, true));

        JsonArray skills = new JsonArray();
        if (pet.playerSkill != null && pet.playerSkill.skills != null) {
            for (Skill s : pet.playerSkill.skills) {
                JsonArray row = new JsonArray();
                if (s != null && s.skillId != -1 && s.template != null) {
                    row.add(s.template.id);
                    row.add(s.point);
                    row.add(s.lastTimeUseThisSkill);
                    row.add(s.currLevel);
                } else {
                    row.add(-1);
                    row.add(0);
                    row.add(0L);
                    row.add(0);
                }
                skills.add(row);
            }
        }
        root.add("skills", skills);

        return root;
    }

    public static JsonObject buildInitialInventory(boolean isTestEnv) {
        JsonObject invObj = new JsonObject();
        long gold = isTestEnv ? NewPlayerConfig.TEST_INITIAL_GOLD : NewPlayerConfig.NORMAL_INITIAL_GOLD;
        int currency = isTestEnv ? NewPlayerConfig.TEST_INITIAL_CURRENCY : NewPlayerConfig.NORMAL_INITIAL_CURRENCY;
        invObj.addProperty("gold", gold);
        invObj.addProperty("gem", currency);
        invObj.addProperty("ruby", currency);
        invObj.addProperty("capsuleBang", currency);
        invObj.addProperty("diemNap", currency);
        invObj.addProperty("diemSanBoss", currency);
        return invObj;
    }

    public static JsonObject buildInitialPoint() {
        JsonObject pointObj = new JsonObject();
        pointObj.addProperty("limitPower", NewPlayerConfig.INITIAL_LIMIT_POWER);
        pointObj.addProperty("power", NewPlayerConfig.INITIAL_POWER);
        pointObj.addProperty("tiemNang", NewPlayerConfig.INITIAL_TIEM_NANG);
        pointObj.addProperty("stamina", NewPlayerConfig.INITIAL_STAMINA);
        pointObj.addProperty("maxStamina", NewPlayerConfig.INITIAL_MAX_STAMINA);
        pointObj.addProperty("hpg", NewPlayerConfig.INITIAL_HP);
        pointObj.addProperty("mpg", NewPlayerConfig.INITIAL_MP);
        pointObj.addProperty("dameg", NewPlayerConfig.INITIAL_DAME);
        pointObj.addProperty("defg", NewPlayerConfig.INITIAL_DEF);
        pointObj.addProperty("critg", NewPlayerConfig.INITIAL_CRIT);
        pointObj.addProperty("critDragon", NewPlayerConfig.INITIAL_CRIT_DRAGON);
        pointObj.addProperty("nangDong", NewPlayerConfig.INITIAL_NANG_DONG);
        pointObj.addProperty("hp", NewPlayerConfig.INITIAL_HP);
        pointObj.addProperty("mp", NewPlayerConfig.INITIAL_MP);
        return pointObj;
    }

    public static JsonArray buildEmptySlots(int slotCount) {
        JsonArray slots = new JsonArray();
        for (int i = 0; i < slotCount; i++) {
            slots.add(JsonNull.INSTANCE);
        }
        return slots;
    }

    public static JsonArray buildInitialBox(long nowMs) {
        JsonArray itemsBox = new JsonArray();
        itemsBox.add(ItemJsonCodec.encodeRawEntry(
                NewPlayerConfig.STARTER_BOX_ITEM_ID,
                NewPlayerConfig.STARTER_BOX_ITEM_QUANTITY,
                null,
                nowMs));
        for (int i = 1; i < Inventory.DEFAULT_BOX_SLOTS; i++) {
            itemsBox.add(JsonNull.INSTANCE);
        }
        return itemsBox;
    }

    public static JsonObject buildInitialSkills(byte gender) {
        int[] skillsArr = NewPlayerConfig.getStarterSkillIds(gender);
        JsonArray skillList = new JsonArray();
        for (int i = 0; i < skillsArr.length; i++) {
            JsonArray row = new JsonArray();
            row.add(skillsArr[i]);
            row.add(i == 0 ? 1 : 0);
            row.add(0L);
            row.add(0);
            skillList.add(row);
        }

        JsonArray shortcut = new JsonArray();
        shortcut.add(NewPlayerConfig.getPrimarySkillId(gender));
        for (int i = 1; i < NewPlayerConfig.SHORTCUT_SLOT_COUNT; i++) {
            shortcut.add(NewPlayerConfig.EMPTY_SHORTCUT_VALUE);
        }

        JsonObject learnObj = new JsonObject();
        JsonArray learnArr = new JsonArray();
        learnArr.add(-1L);
        learnArr.add(-1);
        learnArr.add(0);
        learnObj.add("learn", learnArr);
        learnObj.add("bought", new JsonArray());

        JsonObject skillsObj = new JsonObject();
        skillsObj.add("list", skillList);
        skillsObj.add("shortcut", shortcut);
        skillsObj.add("learn", learnObj);
        return skillsObj;
    }

    public static JsonObject buildInitialCharacter(long nowMs) {
        JsonObject charObj = new JsonObject();

        JsonArray magicTree = new JsonArray();
        magicTree.add(NewPlayerConfig.INITIAL_MAGIC_TREE_LEVEL);
        magicTree.add(NewPlayerConfig.INITIAL_MAGIC_TREE_PEAS);
        magicTree.add(NewPlayerConfig.INITIAL_MAGIC_TREE_UPGRADE_FLAG);
        magicTree.add(nowMs);
        magicTree.add(nowMs);
        charObj.add("magicTree", magicTree);

        JsonArray intrinsic = new JsonArray();
        intrinsic.add(0);
        intrinsic.add(0);
        intrinsic.add(0);
        intrinsic.add(0);
        intrinsic.add(false);
        intrinsic.add(0);
        intrinsic.add(0);
        intrinsic.add(0L);
        charObj.add("intrinsic", intrinsic);

        charObj.add("charm", JsonCodec.parseObject(new CharmHolder(CharmScope.PERSONAL).toJson()));
        charObj.add("itemTime", defaultItemTimeObject());
        charObj.add("badges", new JsonArray());
        charObj.add("cards", new JsonArray());
        charObj.addProperty("tennis", false);
        return charObj;
    }

    public static JsonObject buildInitialEggs() {
        JsonObject eggsObj = new JsonObject();
        eggsObj.add("mabu", JsonNull.INSTANCE);
        eggsObj.add("duahau", JsonNull.INSTANCE);
        eggsObj.add("linhthu", JsonNull.INSTANCE);
        return eggsObj;
    }

    public static boolean createNewPlayer(int userId, String name, byte gender, int hair) {
        try {
            long nowMs = System.currentTimeMillis();

            JsonObject invObj = buildInitialInventory(Manager.TEST);
            JsonObject locObj = serializeLocation(
                    NewPlayerConfig.BASE_START_MAP_ID + gender,
                    NewPlayerConfig.START_X,
                    NewPlayerConfig.START_Y);
            JsonObject pointObj = buildInitialPoint();

            JsonArray itemsBody = buildEmptySlots(Inventory.BODY_SLOT_COUNT);
            JsonArray itemsBag = buildEmptySlots(Inventory.DEFAULT_BAG_SLOTS);
            JsonArray itemsBox = buildInitialBox(nowMs);
            JsonArray itemsBoxCaiTrang = buildEmptySlots(Inventory.DEFAULT_BOX_CAITRANG_SLOTS);

            JsonObject skillsObj = buildInitialSkills(gender);
            JsonObject charObj = buildInitialCharacter(nowMs);
            JsonObject eggsObj = buildInitialEggs();

            Player tempPlayer = new Player();
            JsonObject tasksObj = serializeTasks(tempPlayer);
            JsonObject actObj = serializeActivities(tempPlayer);

            LocalManager.executeServerUpdate(INSERT_PLAYER_SQL,
                    userId, name, hair, gender, -1, NewPlayerConfig.INITIAL_POWER, nowMs,
                    0, 0, nowMs, 0, 0L,
                    itemsBody.toString(), itemsBag.toString(), itemsBox.toString(),
                    itemsBoxCaiTrang.toString(), "[]", "[]",
                    invObj.toString(), pointObj.toString(), locObj.toString(), skillsObj.toString(),
                    charObj.toString(), eggsObj.toString(), tasksObj.toString(), actObj.toString(), null);

            Logger.success(Logger.PURPLE + "Tạo player mới thành công!\n");
            return true;
        } catch (Exception e) {
            Logger.logException(PlayerSaver.class, e, "Lỗi tạo player mới");
            return false;
        }
    }

    public static void updatePlayer(Player player) {
        if (player == null || !player.idMark.isLoadedAllDataPlayer()) {
            return;
        }
        long st = System.currentTimeMillis();
        try {
            String inventory = buildDataInventoryObject(player.inventory).toString();

            int mapId = player.mapIdBeforeLogout;
            int x = player.location.x;
            int y = player.location.y;
            long hp = player.nPoint.hp;
            long mp = player.nPoint.mp;
            if (player.isDie()) {
                mapId = player.gender + 21;
                x = 300;
                y = 336;
                hp = 1;
                mp = 1;
            } else if (MapService.gI().isMapDoanhTrai(mapId)
                    || MapService.gI().isMapBlackBallWar(mapId)
                    || ChangeMapService.gI().checkMapCanJoin(player, MapService.gI().getMapCanJoin(player, mapId, 0)) == null) {
                mapId = player.gender + 21;
                x = 300;
                y = 336;
            }

            String location = serializeLocation(mapId, x, y).toString();
            String point = serializePoint(player.nPoint, false, hp, mp).toString();

            String itemsBody = serializeItemList(player.inventory.itemsBody, true).toString();
            String itemsBag = serializeItemList(player.inventory.itemsBag, true).toString();
            String itemsBox = serializeItemList(player.inventory.itemsBox, true).toString();
            String itemsBoxCaiTrang = serializeItemList(player.inventory.itemsBoxCaiTrang, true).toString();
            String itemsBoxLuckyRound = serializeItemList(player.inventory.itemsBoxLuckyRound, false).toString();
            String itemsDaBan = serializeItemList(player.inventory.itemsDaBan, false).toString();

            String dataSkills = serializeSkills(player).toString();
            String dataCharacter = serializeCharacter(player).toString();
            String dataEggs = serializeEggs(player).toString();
            String dataTasks = serializeTasks(player).toString();
            String dataActivities = serializeActivities(player).toString();

            JsonObject petObj = serializePet(player);
            String pet = petObj != null ? petObj.toString() : null;

            int taskId = player.playerTask != null && player.playerTask.taskMain != null ? player.playerTask.taskMain.id : 0;
            int subTask = player.playerTask != null && player.playerTask.taskMain != null ? player.playerTask.taskMain.index : 0;
            long taskTime = player.playerTask != null && player.playerTask.taskMain != null
                    ? player.playerTask.taskMain.lastTime : System.currentTimeMillis();
            long totalPower = player.nPoint != null ? player.nPoint.power : 0L;
            if (player.pet != null && player.pet.nPoint != null) {
                totalPower += player.pet.nPoint.power;
            }
            long nowMs = System.currentTimeMillis();
            Timestamp firstLoginTs = new Timestamp(
                    player.firstTimeLogin != null ? player.firstTimeLogin.getTime() : nowMs);

            LocalManager.executeServerUpdate(UPDATE_PLAYER_SQL,
                    player.head,
                    player.clan != null ? player.clan.id : -1,
                    totalPower,
                    nowMs,
                    taskId,
                    subTask,
                    taskTime,
                    player.vip,
                    player.timevip,
                    firstLoginTs,
                    itemsBody,
                    itemsBag,
                    itemsBox,
                    itemsBoxCaiTrang,
                    itemsBoxLuckyRound,
                    itemsDaBan,
                    inventory,
                    point,
                    location,
                    dataSkills,
                    dataCharacter,
                    dataEggs,
                    dataTasks,
                    dataActivities,
                    pet,
                    player.id);

            SuperRankRepository.updateData(player);
            if (player.isOffline) {
                Logger.log(Logger.PURPLE, TimeUtil.getCurrHour() + "h" + TimeUtil.getCurrMin()
                        + "m: Player " + player.name + " updated successfully! " + (System.currentTimeMillis() - st) + "ms\n");
                player.dispose();
            } else {
                Logger.success(Logger.PURPLE + TimeUtil.getCurrHour() + "h" + TimeUtil.getCurrMin()
                        + "m: Player " + player.name + " save successfully! " + (System.currentTimeMillis() - st) + "ms\n");
            }
        } catch (Exception e) {
            Logger.logException(PlayerSaver.class, e, "Lỗi save player " + player.name);
        }
    }

    private static JsonArray serializeFriendList(List<? extends Friend> list) {
        JsonArray arr = new JsonArray();
        if (list != null) {
            for (Friend f : list) {
                if (f == null) {
                    continue;
                }
                JsonObject fo = new JsonObject();
                fo.addProperty("id", f.id);
                fo.addProperty("name", f.name != null ? f.name : "");
                fo.addProperty("head", f.head);
                fo.addProperty("body", f.body);
                fo.addProperty("leg", f.leg);
                fo.addProperty("bag", f.bag);
                fo.addProperty("power", f.power);
                arr.add(fo);
            }
        }
        return arr;
    }

    private static JsonObject defaultItemTimeObject() {
        JsonObject obj = new JsonObject();
        obj.add("buffs", new JsonObject());
        obj.add("sys", new JsonObject());
        return obj;
    }

    public static boolean checkLogout(Connection con, Player player) {
        long lastTimeLogout = 0;
        long lastTimeLogin = 0;
        try (Connection commonCon = LocalManager.getCommonConnection();
             PreparedStatement ps = commonCon.prepareStatement("SELECT last_time_logout, last_time_login FROM account WHERE id = ? LIMIT 1")) {
            ps.setInt(1, player.getSession().userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp tsLogout = rs.getTimestamp("last_time_logout");
                    Timestamp tsLogin = rs.getTimestamp("last_time_login");
                    lastTimeLogout = tsLogout != null ? tsLogout.getTime() : 0L;
                    lastTimeLogin = tsLogin != null ? tsLogin.getTime() : 0L;
                }
            }
        } catch (Exception e) {
            Logger.logException(PlayerSaver.class, e);
            return false;
        }
        return lastTimeLogout > lastTimeLogin;
    }

    public static boolean subvnd(Player player, int num) {
        if (player.getSession().vnd < num) {
            return false;
        }
        try (Connection con = LocalManager.getCommonConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE account SET vnd = vnd - ? WHERE id = ?")) {
            ps.setInt(1, num);
            ps.setInt(2, player.getSession().userId);
            ps.executeUpdate();
            player.getSession().vnd -= num;
        } catch (Exception e) {
            Logger.logException(PlayerSaver.class, e, "Lỗi update vnd " + player.name);
            return false;
        }
        return true;
    }

    public static boolean MuaThanhVien(Player player, int num) {
        if (player.getSession().vnd < num) {
            return false;
        }
        try (Connection con = LocalManager.getCommonConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE account SET vnd = (vnd - ?), active = ? WHERE id = ?")) {
            ps.setInt(1, num);
            ps.setInt(2, player.getSession().actived ? 1 : 0);
            ps.setInt(3, player.getSession().userId);
            ps.executeUpdate();
            player.getSession().vnd -= num;
        } catch (Exception e) {
            Logger.logException(PlayerSaver.class, e, "Lỗi update mua thành viên " + player.name);
            return false;
        }
        return true;
    }

    public static void LogAddPoint(String name, int id, int point, String type) {
        LoggerFactory.getLogger(PlayerSaver.class).info("{}", (Object) (name + " - " + id + " - " + point + " - " + type));
    }
}
