package nro.db.codec;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nro.app.Manager;
import nro.consts.ConstItem;
import nro.domain.event.giftcode.DailyGiftData;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.item.use.MiscItemUseHandler;
import nro.domain.player.Enemy;
import nro.domain.player.Friend;
import nro.domain.player.Inventory;
import nro.domain.player.Pet;
import nro.domain.player.Player;
import nro.domain.player.badges.BadgesData;
import nro.domain.player.radar.Card;
import nro.domain.player.radar.OptionCard;
import nro.domain.player.system.Template;
import nro.domain.skill.NClass;
import nro.domain.skill.Skill;
import nro.domain.task.BadgesTask;
import nro.domain.world.npc.DuaHauEgg;
import nro.domain.world.npc.LinhThuEgg;
import nro.domain.world.npc.MabuEgg;
import nro.domain.world.npc.MagicTree;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerCodecTest {

    private List<Template.ItemTemplate> savedItems;
    private Map<Integer, Template.ItemTemplate> savedItemMap;
    private List<Template.ItemOptionTemplate> savedOptions;
    private Map<Integer, Template.ItemOptionTemplate> savedOptionMap;
    private List<NClass> savedNClass;

    @BeforeEach
    void setUp() {
        savedItems = new ArrayList<>(Manager.ITEM_TEMPLATES);
        savedItemMap = new HashMap<>(Manager.ITEM_TEMPLATE_MAP);
        savedOptions = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        savedOptionMap = new HashMap<>(Manager.ITEM_OPTION_TEMPLATE_MAP);
        savedNClass = new ArrayList<>(Manager.NCLASS);

        if (Manager.NCLASS.size() < 3) {
            Manager.NCLASS.clear();
            for (int c = 0; c < 3; c++) {
                NClass nc = new NClass();
                nc.classId = c;
                nc.name = "Class_" + c;
                if (c == 0) {
                    Template.SkillTemplate dragonTpl = new Template.SkillTemplate();
                    dragonTpl.id = Skill.DRAGON;
                    dragonTpl.name = "Dragon";
                    Skill lv1 = new Skill();
                    lv1.template = dragonTpl;
                    lv1.skillId = 1;
                    lv1.point = 1;
                    lv1.damage = 100;
                    dragonTpl.skillss.add(lv1);
                    nc.skillTemplatess.add(dragonTpl);
                }
                Manager.NCLASS.add(nc);
            }
        }

        Template.ItemTemplate ao = new Template.ItemTemplate();
        ao.id = 0;
        ao.type = 0;
        ao.name = "Áo vải 3 lỗ";
        Manager.ITEM_TEMPLATES.add(ao);
        Manager.ITEM_TEMPLATE_MAP.put(0, ao);

        Template.ItemTemplate quan = new Template.ItemTemplate();
        quan.id = 6;
        quan.type = 1;
        quan.name = "Quần vải đen";
        Manager.ITEM_TEMPLATES.add(quan);
        Manager.ITEM_TEMPLATE_MAP.put(6, quan);

        Template.ItemOptionTemplate opt47 = new Template.ItemOptionTemplate();
        opt47.id = 47;
        opt47.name = "Giáp +#";
        Manager.ITEM_OPTION_TEMPLATES.add(opt47);
        Manager.ITEM_OPTION_TEMPLATE_MAP.put(47, opt47);
    }

    @AfterEach
    void tearDown() {
        Manager.ITEM_TEMPLATES.clear();
        Manager.ITEM_TEMPLATES.addAll(savedItems);
        Manager.ITEM_TEMPLATE_MAP.clear();
        Manager.ITEM_TEMPLATE_MAP.putAll(savedItemMap);
        Manager.ITEM_OPTION_TEMPLATES.clear();
        Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptions);
        Manager.ITEM_OPTION_TEMPLATE_MAP.clear();
        Manager.ITEM_OPTION_TEMPLATE_MAP.putAll(savedOptionMap);
        Manager.NCLASS.clear();
        Manager.NCLASS.addAll(savedNClass);
    }

    private static void assertCleanNativeJson(String json, String label) {
        assertNotNull(json, label + " must not be null");
        assertFalse(json.contains("\\\"["), label + " must not contain double-escaped array: " + json);
        assertFalse(json.contains("\\\"{"), label + " must not contain double-escaped object: " + json);
        assertDoesNotThrow(() -> JsonParser.parseString(json), label + " must be valid Gson JSON");
    }

    private static Item makeAo(long createTime) {
        Item it = ItemService.gI().createNewItem((short) 0, 1);
        it.itemOptions.add(new Item.ItemOption(47, 5));
        it.createTime = createTime;
        return it;
    }

    private static Item makeQuan(long createTime) {
        Item it = ItemService.gI().createNewItem((short) 6, 1);
        it.createTime = createTime;
        return it;
    }

    @Test
    void roundTripInventoryPointLocationAndAllSixItemColumns() {
        long ts = 1798565522119L;
        Player src = new Player();
        src.gender = 0;

        // 1. data_inventory (6 keys)
        src.inventory.gold = 999_000L;
        src.inventory.gem = 123;
        src.inventory.ruby = 456;
        src.inventory.capsuleBang = 7;
        src.inventory.diemNap = 89;
        src.inventory.diemSanBoss = 10;

        JsonObject invObj = PlayerSaver.buildDataInventoryObject(src.inventory);
        assertCleanNativeJson(invObj.toString(), "data_inventory");
        assertEquals(7, invObj.size());
        assertEquals(Inventory.DEFAULT_LIMIT_GOLD, invObj.get("limitGold").getAsLong());

        Player dst = new Player();
        PlayerLoader.applyDataInventory(dst.inventory, invObj);
        assertEquals(999_000L, dst.inventory.gold);
        assertEquals(123, dst.inventory.gem);
        assertEquals(456, dst.inventory.ruby);
        assertEquals(7, dst.inventory.capsuleBang);
        assertEquals(89, dst.inventory.diemNap);
        assertEquals(10, dst.inventory.diemSanBoss);

        // 2. data_point
        src.nPoint.limitPower = 3;
        src.nPoint.power = 15_000_000L;
        src.nPoint.tiemNang = 500_000L;
        src.nPoint.stamina = 800;
        src.nPoint.maxStamina = 1000;
        src.nPoint.hpg = 5000L;
        src.nPoint.mpg = 4000L;
        src.nPoint.dameg = 350L;
        src.nPoint.defg = 120;
        src.nPoint.critg = 5;
        src.nPoint.critdragon = 2;

        JsonObject pointObj = PlayerSaver.serializePoint(src.nPoint, false, 4200L, 3100L);
        assertCleanNativeJson(pointObj.toString(), "data_point");
        long[] hpMp = PlayerLoader.loadPoint(dst, pointObj);
        assertEquals(3, dst.nPoint.limitPower);
        assertEquals(15_000_000L, dst.nPoint.power);
        assertEquals(500_000L, dst.nPoint.tiemNang);
        assertEquals(5000L, dst.nPoint.hpg);
        assertEquals(4000L, dst.nPoint.mpg);
        assertEquals(350L, dst.nPoint.dameg);
        assertEquals(120, dst.nPoint.defg);
        assertEquals(5, dst.nPoint.critg);
        assertEquals(2, dst.nPoint.critdragon);
        assertEquals(4200L, hpMp[0]);
        assertEquals(3100L, hpMp[1]);

        // 3. data_location
        JsonObject locObj = PlayerSaver.serializeLocation(21, 300, 336);
        assertCleanNativeJson(locObj.toString(), "data_location");
        assertEquals(21, locObj.get("map").getAsInt());
        assertEquals(300, locObj.get("x").getAsInt());
        assertEquals(336, locObj.get("y").getAsInt());

        // 4. 6 cột items_* (body 17 slot, bag/box/caitrang giữ đúng vị trí null, lucky/daban không có null)
        List<Item> bodySrc = List.of(makeAo(ts), ItemService.gI().createItemNull(), makeQuan(ts));
        List<Item> bagSrc = List.of(makeAo(ts), ItemService.gI().createItemNull(), makeQuan(ts), ItemService.gI().createItemNull(), ItemService.gI().createItemNull());
        List<Item> boxSrc = List.of(ItemService.gI().createItemNull(), makeQuan(ts));
        List<Item> ctSrc = List.of(makeAo(ts), ItemService.gI().createItemNull());
        List<Item> luckySrc = List.of(ItemService.gI().createItemNull(), makeAo(ts));
        List<Item> dabanSrc = List.of(makeQuan(ts), ItemService.gI().createItemNull());

        String bodyJson = ItemJsonCodec.serializeItemList(bodySrc, true);
        String bagJson = ItemJsonCodec.serializeItemList(bagSrc, true);
        String boxJson = ItemJsonCodec.serializeItemList(boxSrc, true);
        String ctJson = ItemJsonCodec.serializeItemList(ctSrc, true);
        String luckyJson = ItemJsonCodec.serializeItemList(luckySrc, false);
        String dabanJson = ItemJsonCodec.serializeItemList(dabanSrc, false);

        assertCleanNativeJson(bodyJson, "items_body");
        assertCleanNativeJson(bagJson, "items_bag");
        assertCleanNativeJson(boxJson, "items_box");
        assertCleanNativeJson(ctJson, "items_box_caitrang");
        assertCleanNativeJson(luckyJson, "items_box_lucky_round");
        assertCleanNativeJson(dabanJson, "items_daban");
        assertFalse(luckyJson.contains("null"), "items_box_lucky_round must not contain null");
        assertFalse(dabanJson.contains("null"), "items_daban must not contain null");

        PlayerLoader.loadItems(dst, bodyJson, bagJson, boxJson, ctJson, luckyJson, dabanJson);

        // items_body được pad đủ 17 slot và giữ đúng index 0, 1 (null), 2
        assertEquals(Inventory.BODY_SLOT_COUNT, dst.inventory.itemsBody.size());
        assertEquals(0, dst.inventory.itemsBody.get(0).template.id);
        assertFalse(dst.inventory.itemsBody.get(1).isNotNullItem());
        assertEquals(6, dst.inventory.itemsBody.get(2).template.id);
        assertFalse(dst.inventory.itemsBody.get(16).isNotNullItem());

        // items_bag giữ đúng 5 slot & vị trí null
        assertEquals(5, dst.inventory.itemsBag.size());
        assertEquals(0, dst.inventory.itemsBag.get(0).template.id);
        assertFalse(dst.inventory.itemsBag.get(1).isNotNullItem());
        assertEquals(6, dst.inventory.itemsBag.get(2).template.id);
        assertFalse(dst.inventory.itemsBag.get(3).isNotNullItem());
        assertFalse(dst.inventory.itemsBag.get(4).isNotNullItem());

        // items_box & items_box_caitrang giữ đúng độ dài & vị trí null
        assertEquals(2, dst.inventory.itemsBox.size());
        assertFalse(dst.inventory.itemsBox.get(0).isNotNullItem());
        assertEquals(6, dst.inventory.itemsBox.get(1).template.id);

        assertEquals(2, dst.inventory.itemsBoxCaiTrang.size());
        assertEquals(0, dst.inventory.itemsBoxCaiTrang.get(0).template.id);
        assertFalse(dst.inventory.itemsBoxCaiTrang.get(1).isNotNullItem());

        // items_box_lucky_round & items_daban chỉ chứa item thật
        assertEquals(1, dst.inventory.itemsBoxLuckyRound.size());
        assertEquals(0, dst.inventory.itemsBoxLuckyRound.get(0).template.id);
        assertEquals(1, dst.inventory.itemsDaBan.size());
        assertEquals(6, dst.inventory.itemsDaBan.get(0).template.id);
    }

    @Test
    void roundTripSkillsCharacterEggsTasksActivitiesAndPet() {
        long now = System.currentTimeMillis();
        Player src = new Player();
        src.id = 42;
        src.gender = 0;

        // data_skills
        src.playerSkill.skillShortCut[0] = 0;
        src.playerSkill.skillShortCut[1] = 1;
        src.LearnSkill.Time = now + 5000L;
        src.LearnSkill.ItemTemplateSkillId = 66;
        src.LearnSkill.Potential = 1000;
        src.BoughtSkill.add(6);

        JsonObject skillsObj = PlayerSaver.serializeSkills(src);
        assertCleanNativeJson(skillsObj.toString(), "data_skills");

        // data_character
        src.magicTree = new MagicTree(src, (byte) 5, (byte) 9, now - 1000L, true, now - 500L);
        src.haveTennisSpaceShip = true;
        src.dataBadges.add(new BadgesData(3, now + 86400_000L, true));
        src.Cards.add(new Card((short) 10, (byte) 2, (byte) 5, (byte) 1, List.of(new OptionCard(47, 10, (byte) 1)), (byte) 1));

        JsonObject charObj = PlayerSaver.serializeCharacter(src);
        assertCleanNativeJson(charObj.toString(), "data_character");

        // data_eggs (có trứng Ma Bư, Dưa Hấu & Linh Thú)
        src.mabuEgg = new MabuEgg(src, now - 10_000L, 864_000_000L);
        src.DuaHauEgg = new DuaHauEgg(src, now - 5_000L, 3_600_000L);
        src.linhThuEgg = new LinhThuEgg(src, now - 2_000L, LinhThuEgg.DEFAULT_TIME_DONE);
        JsonObject eggsObj = PlayerSaver.serializeEggs(src);
        assertCleanNativeJson(eggsObj.toString(), "data_eggs");
        assertTrue(eggsObj.get("linhthu").isJsonArray());
        assertEquals(2, eggsObj.getAsJsonArray("linhthu").size());

        // data_tasks
        src.playerTask.sideTask.receivedTime = now;
        src.playerTask.sideTask.count = 3;
        src.playerTask.sideTask.maxCount = 10;
        src.playerTask.sideTask.leftTask = 18;
        src.playerTask.sideTask.level = 2;
        src.dataTaskBadges.add(new BadgesTask());
        src.dataTaskBadges.get(0).id = 7;
        src.dataTaskBadges.get(0).count = 4;
        src.dataTaskBadges.get(0).countMax = 10;
        src.dataTaskBadges.get(0).idBadgesReward = 3;

        JsonObject tasksObj = PlayerSaver.serializeTasks(src);
        assertCleanNativeJson(tasksObj.toString(), "data_tasks");

        // data_activities
        src.rewardBlackBall.timeOutOfDateReward[0] = now + 60_000L;
        src.rewardBlackBall.lastTimeGetReward[0] = now;
        src.rewardBlackBall.quantilyBlackBall[0] = 2;
        src.deathArena.haveRewardVDST = true;
        src.deathArena.thoiVangVoDaiSinhTu = 20;
        src.woodChest.levelWoodChest = 4;
        src.lastTimePKDHVT23 = now - 2000L;
        src.traning.levelLuyenTap = 3;
        src.traning.dangKyTapTuDong = true;
        src.traning.mapIdDangTapTuDong = 45;
        src.traning.tnsmLuyenTap = 5000;
        src.dailyLimit.timesPerDayBDKB = 2;
        src.dailyLimit.lastCheckIn = LocalDateTime.of(2026, 12, 30, 8, 30);
        DailyGiftData dg = new DailyGiftData();
        dg.id = 1;
        dg.daNhan = true;
        src.dailyLimit.dailyGiftData.add(dg);
        Friend fr = new Friend();
        fr.id = 99;
        fr.name = "Goku";
        fr.head = 64;
        fr.power = 500_000L;
        src.friends.add(fr);
        Enemy en = new Enemy();
        en.id = 100;
        en.name = "Frieza";
        src.enemies.add(en);
        src.giftCode.add("NEWBIE2026");
        src.notify = "Chào mừng";
        src.security.mbv = 123456;
        src.security.enabled = true;
        src.security.mbvtime = now;

        JsonObject actObj = PlayerSaver.serializeActivities(src);
        assertCleanNativeJson(actObj.toString(), "data_activities");

        // pet = null khi chưa có đệ tử
        assertNull(PlayerSaver.serializePet(src));

        // pet đầy đủ khi có đệ tử
        Pet pet = new Pet(src);
        pet.typePet = 1;
        pet.gender = 2;
        pet.name = "Ma Bư";
        pet.status = 1;
        pet.nPoint.power = 5_000_000L;
        pet.nPoint.hpg = 2000L;
        pet.nPoint.mpg = 1500L;
        pet.nPoint.dameg = 200L;
        pet.nPoint.hp = 1800L;
        pet.nPoint.mp = 1200L;
        pet.inventory.itemsBody.add(makeAo(now));
        pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
        src.pet = pet;

        JsonObject petObj = PlayerSaver.serializePet(src);
        assertNotNull(petObj);
        assertCleanNativeJson(petObj.toString(), "pet");

        // Deserialize toàn bộ sang dst và xác minh
        Player dst = new Player();
        dst.id = 42;
        dst.gender = 0;

        PlayerLoader.loadSkills(dst, skillsObj);
        assertEquals(66, dst.LearnSkill.ItemTemplateSkillId);
        assertEquals(1000, dst.LearnSkill.Potential);
        assertTrue(dst.BoughtSkill.contains(6));
        assertEquals(0, dst.playerSkill.skillShortCut[0]);
        assertEquals(1, dst.playerSkill.skillShortCut[1]);

        PlayerLoader.loadCharacter(dst, charObj);
        assertTrue(dst.haveTennisSpaceShip);
        assertEquals(5, dst.magicTree.level);
        assertEquals(9, dst.magicTree.currPeas);
        assertTrue(dst.magicTree.isUpgrade);
        assertEquals(1, dst.dataBadges.size());
        assertEquals(3, dst.dataBadges.get(0).idBadGes);
        assertEquals(1, dst.Cards.size());
        assertEquals(10, dst.Cards.get(0).Id);
        assertEquals(1, dst.Cards.get(0).Options.size());
        assertEquals(47, dst.Cards.get(0).Options.get(0).id);

        PlayerLoader.loadEggs(dst, eggsObj);
        assertNotNull(dst.mabuEgg);
        assertEquals(864_000_000L, dst.mabuEgg.timeDone);
        assertNotNull(dst.DuaHauEgg);
        assertEquals(3_600_000L, dst.DuaHauEgg.timeDone);
        assertNotNull(dst.linhThuEgg);
        assertEquals(now - 2_000L, dst.linhThuEgg.lastTimeCreate);
        assertEquals(LinhThuEgg.DEFAULT_TIME_DONE, dst.linhThuEgg.timeDone);

        // Verify null linhthu round-trips to null
        Player noEggSrc = new Player();
        JsonObject emptyEggs = PlayerSaver.serializeEggs(noEggSrc);
        assertTrue(emptyEggs.get("linhthu").isJsonNull());
        Player noEggDst = new Player();
        PlayerLoader.loadEggs(noEggDst, emptyEggs);
        assertNull(noEggDst.linhThuEgg);

        PlayerLoader.loadTasks(dst, tasksObj);
        assertEquals(3, dst.playerTask.sideTask.count);
        assertEquals(18, dst.playerTask.sideTask.leftTask);
        assertEquals(1, dst.dataTaskBadges.size());
        assertEquals(7, dst.dataTaskBadges.get(0).id);

        PlayerLoader.loadActivities(dst, actObj);
        assertEquals(2, dst.rewardBlackBall.quantilyBlackBall[0]);
        assertTrue(dst.deathArena.haveRewardVDST);
        assertEquals(20, dst.deathArena.thoiVangVoDaiSinhTu);
        assertEquals(4, dst.woodChest.levelWoodChest);
        assertEquals(3, dst.traning.levelLuyenTap);
        assertTrue(dst.traning.dangKyTapTuDong);
        assertEquals(45, dst.traning.mapIdDangTapTuDong);
        assertEquals(2, dst.dailyLimit.timesPerDayBDKB);
        assertEquals(LocalDateTime.of(2026, 12, 30, 8, 30), dst.dailyLimit.lastCheckIn);
        assertEquals(1, dst.friends.size());
        assertEquals("Goku", dst.friends.get(0).name);
        assertEquals(1, dst.enemies.size());
        assertEquals("Frieza", dst.enemies.get(0).name);
        assertTrue(dst.giftCode.isUsedGiftCode("NEWBIE2026"));
        assertEquals("Chào mừng", dst.notify);
        assertEquals(123456, dst.security.mbv);
        assertTrue(dst.security.enabled);

        PlayerLoader.loadPet(dst, petObj);
        assertNotNull(dst.pet);
        assertEquals("Ma Bư", dst.pet.name);
        assertEquals(1, dst.pet.typePet);
        assertEquals(2, dst.pet.gender);
        assertEquals(5_000_000L, dst.pet.nPoint.power);
        assertEquals(1800L, dst.pet.nPoint.hp);
        assertEquals(7, dst.pet.inventory.itemsBody.size());
        assertEquals(0, dst.pet.inventory.itemsBody.get(0).template.id);
        assertFalse(dst.pet.inventory.itemsBody.get(1).isNotNullItem());
    }

    @Test
    void newPlayerConfigInitializersProduceCleanExpectedDefaults() {
        long ts = 1798565522119L;

        // 1. Tiền tệ môi trường thường = 0 cho cả 6 loại, limitGold mặc định 2 tỷ
        JsonObject normalInv = PlayerSaver.buildInitialInventory(false);
        assertEquals(7, normalInv.size());
        assertEquals(0L, normalInv.get("gold").getAsLong());
        assertEquals(Inventory.DEFAULT_LIMIT_GOLD, normalInv.get("limitGold").getAsLong());
        assertEquals(0, normalInv.get("gem").getAsInt());
        assertEquals(0, normalInv.get("ruby").getAsInt());
        assertEquals(0, normalInv.get("capsuleBang").getAsInt());
        assertEquals(0, normalInv.get("diemNap").getAsInt());
        assertEquals(0, normalInv.get("diemSanBoss").getAsInt());

        // 2. Tiền tệ môi trường test = 2 tỷ cho cả 6 loại
        JsonObject testInv = PlayerSaver.buildInitialInventory(true);
        assertEquals(2_000_000_000L, testInv.get("gold").getAsLong());
        assertEquals(2_000_000_000, testInv.get("gem").getAsInt());
        assertEquals(2_000_000_000, testInv.get("ruby").getAsInt());
        assertEquals(2_000_000_000, testInv.get("capsuleBang").getAsInt());
        assertEquals(2_000_000_000, testInv.get("diemNap").getAsInt());
        assertEquals(2_000_000_000, testInv.get("diemSanBoss").getAsInt());

        // 3. Chỉ số mặc định chung 3 hành tinh
        JsonObject pt = PlayerSaver.buildInitialPoint();
        assertEquals(100L, pt.get("hpg").getAsLong());
        assertEquals(100L, pt.get("hp").getAsLong());
        assertEquals(100L, pt.get("mpg").getAsLong());
        assertEquals(100L, pt.get("mp").getAsLong());
        assertEquals(10L, pt.get("dameg").getAsLong());
        assertEquals(2_000L, pt.get("power").getAsLong());
        assertEquals(2_000L, pt.get("tiemNang").getAsLong());
        assertEquals(1_000, pt.get("stamina").getAsInt());
        assertEquals(1_000, pt.get("maxStamina").getAsInt());

        // 4. Khởi tạo slot rỗng & hộp quà tân thủ #736 ở ô 0 trong rương
        JsonArray body = PlayerSaver.buildEmptySlots(Inventory.BODY_SLOT_COUNT);
        assertEquals(17, body.size());
        for (int i = 0; i < 17; i++) {
            assertTrue(body.get(i).isJsonNull());
        }

        JsonArray bag = PlayerSaver.buildEmptySlots(Inventory.DEFAULT_BAG_SLOTS);
        assertEquals(20, bag.size());
        assertTrue(bag.get(0).isJsonNull());

        JsonArray caitrang = PlayerSaver.buildEmptySlots(Inventory.DEFAULT_BOX_CAITRANG_SLOTS);
        assertEquals(20, caitrang.size());
        assertTrue(caitrang.get(19).isJsonNull());

        JsonArray box = PlayerSaver.buildInitialBox(ts);
        assertEquals(20, box.size());
        JsonArray starterItem = box.get(0).getAsJsonArray();
        assertEquals(ConstItem.HOP_QUA_TAN_THU, starterItem.get(0).getAsInt());
        assertEquals(1, starterItem.get(1).getAsInt());
        assertEquals(0, starterItem.get(2).getAsJsonArray().size());
        assertEquals(ts, starterItem.get(3).getAsLong());
        for (int i = 1; i < 20; i++) {
            assertTrue(box.get(i).isJsonNull());
        }

        // 5. intrinsic[4] là boolean false đồng nhất với serializeCharacter()
        JsonObject ch = PlayerSaver.buildInitialCharacter(ts);
        JsonArray intr = ch.getAsJsonArray("intrinsic");
        assertTrue(intr.get(4).getAsJsonPrimitive().isBoolean());
        assertFalse(intr.get(4).getAsBoolean());
    }

    @Test
    void loadItemsEnforcesMaxCapForLuckyRoundAndDaBan() {
        long ts = System.currentTimeMillis();
        JsonArray overLucky = new JsonArray();
        for (int i = 0; i < 120; i++) {
            overLucky.add(ItemJsonCodec.encodeRawEntry(0, 1, null, ts));
        }
        JsonArray overDaBan = new JsonArray();
        for (int i = 0; i < 15; i++) {
            overDaBan.add(ItemJsonCodec.encodeRawEntry(6, 1, null, ts));
        }

        Player dst = new Player();
        PlayerLoader.loadItems(dst, "[]", "[]", "[]", "[]", overLucky.toString(), overDaBan.toString());

        assertEquals(Inventory.BODY_SLOT_COUNT, dst.inventory.itemsBody.size());
        assertEquals(Inventory.MAX_ITEMS_BOX_LUCKY_ROUND, dst.inventory.itemsBoxLuckyRound.size());
        assertEquals(Inventory.MAX_ITEMS_DA_BAN, dst.inventory.itemsDaBan.size());
    }

    @Test
    void goldLimitItem988ExpandsBy1BUpTo200BAndOtherCurrenciesCapAt2B() {
        Template.ItemTemplate expandTpl = new Template.ItemTemplate();
        expandTpl.id = ConstItem.MO_RONG_TUI_VANG;
        expandTpl.type = 17;
        expandTpl.name = "Mở rộng túi vàng";
        Manager.ITEM_TEMPLATES.add(expandTpl);
        Manager.ITEM_TEMPLATE_MAP.put(ConstItem.MO_RONG_TUI_VANG, expandTpl);

        Player pl = new Player();
        assertEquals(2_000_000_000L, pl.inventory.getLimitGold());

        // Chưa mở rộng: cộng 5 tỷ chỉ kẹp ở 2 tỷ
        pl.inventory.addGoldClamped(5_000_000_000L);
        assertEquals(2_000_000_000L, pl.inventory.gold);

        // Dùng 1 item #988 -> giới hạn tăng lên 3 tỷ, trừ 1 item trong túi
        Item expandItem = ItemService.gI().createNewItem((short) ConstItem.MO_RONG_TUI_VANG, 2);
        pl.inventory.itemsBag.add(expandItem);
        MiscItemUseHandler.gI().expandGoldLimit(pl, expandItem);
        assertEquals(3_000_000_000L, pl.inventory.getLimitGold());
        assertEquals(1, expandItem.quantity);

        // Lưu và đọc lại giữ đúng limitGold = 3 tỷ
        JsonObject saved = PlayerSaver.buildDataInventoryObject(pl.inventory);
        Player reloaded = new Player();
        PlayerLoader.applyDataInventory(reloaded.inventory, saved);
        assertEquals(3_000_000_000L, reloaded.inventory.getLimitGold());

        // Đạt trần 200 tỷ -> dùng thêm không trừ item
        pl.inventory.setLimitGold(Inventory.MAX_LIMIT_GOLD);
        MiscItemUseHandler.gI().expandGoldLimit(pl, expandItem);
        assertEquals(Inventory.MAX_LIMIT_GOLD, pl.inventory.getLimitGold());
        assertEquals(1, expandItem.quantity);

        // 5 loại tiền tệ còn lại đều kẹp trần ở 2 tỷ
        pl.inventory.addGemClamped(Integer.MAX_VALUE);
        pl.inventory.addRubyClamped(Integer.MAX_VALUE);
        pl.inventory.addCapsuleBang(Integer.MAX_VALUE);
        pl.inventory.addDiemNap(Integer.MAX_VALUE);
        pl.inventory.addDiemSanBoss(Integer.MAX_VALUE);
        assertEquals(2_000_000_000, pl.inventory.gem);
        assertEquals(2_000_000_000, pl.inventory.ruby);
        assertEquals(2_000_000_000, pl.inventory.capsuleBang);
        assertEquals(2_000_000_000, pl.inventory.diemNap);
        assertEquals(2_000_000_000, pl.inventory.diemSanBoss);
    }
}
