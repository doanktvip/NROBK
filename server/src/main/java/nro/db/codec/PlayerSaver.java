package nro.db.codec;


import org.slf4j.LoggerFactory;
import nro.db.LocalManager;
import nro.db.codec.JsonCodec.JsonList;
import nro.db.codec.JsonCodec.JsonMap;
import nro.db.repository.server.SuperRankRepository;

import nro.domain.item.Item;
import nro.domain.item.ItemTime;
import nro.domain.player.Friend;
import nro.domain.player.Fusion;
import nro.domain.player.Inventory;
import nro.domain.player.Player;
import nro.domain.skill.Skill;
import nro.domain.world.map.MapService;
import nro.utils.Logger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Date;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import nro.domain.event.giftcode.DailyGiftData;
import nro.domain.player.badges.BadgesData;
import nro.domain.player.system.Template;
import nro.app.Manager;
import nro.domain.world.map.ChangeMapService;
import nro.domain.player.KOLProgressData;
import nro.utils.TimeUtil;
import nro.utils.Util;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

public class PlayerSaver {

    private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    ; 

    public static boolean createNewPlayer(int userId, String name, byte gender, int hair) {
        try {
            JsonList dataArray = new JsonList();
            int greenGem = (Manager.TEST) ? 1000000000 : 10000;
            dataArray.add(2000); //vàng
            dataArray.add(greenGem); //ngọc xanh
            dataArray.add(0); //hồng ngọc
            dataArray.add(0); //point
            dataArray.add(0); //event
            String inventory = dataArray.toJSONString();
            dataArray.clear();
            dataArray.add(39 + gender); //map
            dataArray.add(100); //x
            dataArray.add(384); //y
            String location = dataArray.toJSONString();
            dataArray.clear();

            dataArray.add(0); //giới hạn sức mạnh
            dataArray.add(2000); //sức mạnh
            dataArray.add(2000); //tiềm năng
            dataArray.add(1000); //thể lực
            dataArray.add(1000); //thể lực đầy
            dataArray.add(gender == 0 ? 200 : 100); //hp gốc
            dataArray.add(gender == 1 ? 200 : 100); //ki gốc
            dataArray.add(gender == 2 ? 15 : 10); //sức đánh gốc
            dataArray.add(0); //giáp gốc
            dataArray.add(0); //chí mạng gốc
            dataArray.add(0); //chí mạng dragon
            dataArray.add(0); //năng động
            dataArray.add(gender == 0 ? 200 : 100); //hp hiện tại
            dataArray.add(gender == 1 ? 200 : 100); //ki hiện tại
            String point = dataArray.toJSONString();
            dataArray.clear();

            dataArray.add(1); //level
            dataArray.add(5); //curent pea
            dataArray.add(0); //is upgrade
            dataArray.add(new Date().getTime()); //last time harvest
            dataArray.add(new Date().getTime()); //last time upgrade
            String magicTree = dataArray.toJSONString();
            dataArray.clear();
            /**
             *
             * [
             * {"temp_id":"1","option":[[5,7],[7,3]],"create_time":"49238749283748957""},
             * {"temp_id":"1","option":[[5,7],[7,3]],"create_time":"49238749283748957""},
             * {"temp_id":"-1","option":[],"create_time":"0""}, ... ]
             */

            int idAo = gender == 0 ? 0 : gender == 1 ? 1 : 2;
            int idQuan = gender == 0 ? 6 : gender == 1 ? 7 : 8;
            int def = gender == 2 ? 3 : 2;
            int hp = gender == 0 ? 30 : 20;

            JsonList item = new JsonList();
            JsonList options = new JsonList();
            JsonList opt = new JsonList();
            for (int i = 0; i < 11; i++) {
                switch (i) {
                    case 0:
                        //áo
                        opt.add(47); //id option
                        opt.add(def); //param option
                        item.add(idAo); //id item
                        item.add(1); //số lượng
                        options.add(opt.toJSONString());
                        opt.clear();
                        break;
                    case 1:
                        //quần
                        opt.add(6); //id option
                        opt.add(hp); //param option
                        item.add(idQuan); //id item
                        item.add(1); //số lượng
                        options.add(opt.toJSONString());
                        opt.clear();
                        break;
                    default:
                        item.add(-1); //id item
                        item.add(0); //số lượng
                        break;
                }
                item.add(options.toJSONString()); //full option item
                item.add(System.currentTimeMillis()); //thời gian item được tạo
                dataArray.add(item.toJSONString());
                options.clear();
                item.clear();
            }
            String itemsBody = dataArray.toJSONString();
            dataArray.clear();

            for (int i = 0; i < 30; i++) {
                if (i == 0) { //thỏi vàng
                    opt.add(2); //id option
                    opt.add(8); //param option
                    item.add(63); //id item
                    item.add(10); //số lượng
                    options.add(opt.toJSONString());
                    opt.clear();
                } else {
                    item.add(-1); //id item
                    item.add(0); //số lượng
                }
                item.add(options.toJSONString()); //full option item
                item.add(System.currentTimeMillis()); //thời gian item được tạo
                dataArray.add(item.toJSONString());
                options.clear();
                item.clear();
            }
            String itemsBag = dataArray.toJSONString();
            dataArray.clear();

            for (int i = 0; i < 30; i++) {
                if (i == 0) { //rada
                    opt.add(14); //id option
                    opt.add(1); //param option
                    item.add(12); //id item
                    item.add(1); //số lượng
                    options.add(opt.toJSONString());
                    opt.clear();
                } else {
                    item.add(-1); //id item
                    item.add(0); //số lượng
                }
                item.add(options.toJSONString()); //full option item
                item.add(System.currentTimeMillis()); //thời gian item được tạo
                dataArray.add(item.toJSONString());
                options.clear();
                item.clear();
            }
            String itemsBox = dataArray.toJSONString();
            dataArray.clear();

            for (int i = 0; i < 110; i++) {
                item.add(-1); //id item
                item.add(0); //số lượng
                item.add(options.toJSONString()); //full option item
                item.add(System.currentTimeMillis()); //thời gian item được tạo
                dataArray.add(item.toJSONString());
                options.clear();
                item.clear();
            }
            String itemsBoxLuckyRound = dataArray.toJSONString();
            dataArray.clear();

            for (int i = 0; i < 110; i++) {
                item.add(-1); //id item
                item.add(0); //số lượng
                item.add(options.toJSONString()); //full option item
                item.add(System.currentTimeMillis()); //thời gian item được tạo
                dataArray.add(item.toJSONString());
                options.clear();
                item.clear();
            }
            String itemsDaBan = dataArray.toJSONString();
            dataArray.clear();

            String friends = dataArray.toJSONString();
            String enemies = dataArray.toJSONString();

            dataArray.add(0); //id nội tại
            dataArray.add(0); //chỉ số 1
            dataArray.add(0); //chỉ số 2
            dataArray.add(0); //số lần mở
            dataArray.add(0); //
            dataArray.add(0); //
            dataArray.add(0); //
            dataArray.add(0); //
            String intrinsic = dataArray.toJSONString();
            dataArray.clear();

            dataArray.add(0); //bổ huyết
            dataArray.add(0); //bổ khí
            dataArray.add(0); //giáp xên
            dataArray.add(0); //cuồng nộ
            dataArray.add(0); //ẩn danh
            dataArray.add(0); //bổ huyết
            dataArray.add(0); //bổ khí
            dataArray.add(0); //giáp xên
            dataArray.add(0); //cuồng nộ
            dataArray.add(0); //ẩn danh
            dataArray.add(0); //mở giới hạn sức mạnh
            dataArray.add(0); //máy dò
            dataArray.add(0); //thức ăn cold
            dataArray.add(0); //icon thức ăn cold
            dataArray.add(0); //
            dataArray.add(0); //
            dataArray.add(0); //
            dataArray.add(0); //
            dataArray.add(0); //
            dataArray.add(0); //
            dataArray.add(0); //
            String itemTime = dataArray.toJSONString();
            dataArray.clear();

            String mabuEgg = dataArray.toJSONString();
            String DuaHauEgg = dataArray.toJSONString();

            dataArray.add(System.currentTimeMillis()); //bùa trí tuệ
            dataArray.add(System.currentTimeMillis()); //bùa mạnh mẽ
            dataArray.add(System.currentTimeMillis()); //bùa da trâu
            dataArray.add(System.currentTimeMillis()); //bùa oai hùng
            dataArray.add(System.currentTimeMillis()); //bùa bất tử
            dataArray.add(System.currentTimeMillis()); //bùa dẻo dai
            dataArray.add(System.currentTimeMillis()); //bùa thu hút
            dataArray.add(System.currentTimeMillis()); //bùa đệ tử
            dataArray.add(System.currentTimeMillis()); //bùa trí tuệ x3
            dataArray.add(System.currentTimeMillis()); //bùa trí tuệ x4
            String charms = dataArray.toJSONString();
            dataArray.clear();

            int[] skillsArr = gender == 0 ? new int[]{0, 1, 6, 9, 10, 20, 22, 19}
                    : gender == 1 ? new int[]{2, 3, 7, 11, 12, 17, 18, 19}
                    : new int[]{4, 5, 8, 13, 14, 21, 23, 19};
            //[{"temp_id":"4","point":0,"last_time_use":0},]

            JsonList skill = new JsonList();
            for (int i = 0; i < skillsArr.length; i++) {
                skill.add(skillsArr[i]); //id skill
                if (i == 0) {
                    skill.add(1); //level skill
                } else {
                    skill.add(0); //level skill
                }
                skill.add(0); //thời gian sử dụng trước đó
                dataArray.add(skill.toString());
                skill.clear();
            }
            String skills = dataArray.toJSONString();
            dataArray.clear();

            dataArray.add(gender == 0 ? 0 : gender == 1 ? 2 : 4);
            dataArray.add(-1);
            dataArray.add(-1);
            dataArray.add(-1);
            dataArray.add(-1);
            dataArray.add(-1);
            dataArray.add(-1);
            dataArray.add(-1);
            dataArray.add(-1);
            dataArray.add(-1);
            String skillsShortcut = dataArray.toJSONString();
            dataArray.clear();

            String petData = dataArray.toJSONString();

            JsonList blackBall = new JsonList();
            for (int i = 1; i <= 7; i++) {
                blackBall.add(0);
                blackBall.add(0);
                blackBall.add(0);
                dataArray.add(blackBall.toJSONString());
                blackBall.clear();
            }
            String dataBlackBall = dataArray.toString();
            dataArray.clear();

            dataArray.add(-1); //id side task
            dataArray.add(0); //thời gian nhận
            dataArray.add(0); //số lượng đã làm
            dataArray.add(0); //số lượng cần làm
            dataArray.add(20); //số nhiệm vụ còn lại có thể nhận
            dataArray.add(0); //mức độ nhiệm vụ
            String dataSideTask = dataArray.toJSONString();
            dataArray.clear();
            String dataTaskBadges = "[]";
            String dataBadges = "[]";
            String dataLearnSkill = "{\"learn\":[-1,-1,0],\"bought\":[]}";
            String luyenTapData = "[0,false,-1,0," + System.currentTimeMillis() + ",0,0,0,0,0]";
            String dataDailyLimit = "{\"dailyGiftData\":[],\"lastCheckIn\":null,\"timesPerDayBDKB\":0,\"lastTimeJoinBDKB\":0,\"lastTimeJoinCDRD\":0,\"lastTimeJoinDT\":0,\"timesPerDayCuuSat\":0,\"lastTimeCuuSat\":0,\"thachdauwhis\":0}";
            String achievementData = "[]";
            String giftCode = "[]";
            String itemsBoxCaiTrang = "[]";
            String dataClanTask = "[-1,0,0,0,20,0]";
            String dataCard = "[]";
            String dataVoDaiSinhTu = "[false,0,0,0]";
            String dataRuongGo = "[0,50000000,100," + System.currentTimeMillis() + ",0]";
            String dataBaoVeTaiKhoan = "[0,false," + System.currentTimeMillis() + "]";
            long nowMs = System.currentTimeMillis();

            //data KOL
            Player player = new Player();
            KOLProgressData kolData = player.kolTask.snapshot();

            Gson gson = new Gson();
            String dataKol = gson.toJson(kolData);
            dataArray.clear();

            LocalManager.executeServerUpdate("INSERT INTO player "
                    + "(account_id, name, head, gender, clan_id, power_updated_at, total_power, "
                    + "task_id, sub_task, task_time, data_location, data_point, data_inventory, "
                    + "items_body, items_bag, items_box, items_box_caitrang, items_box_lucky_round, items_daban, "
                    + "skills, skills_shortcut, data_learn_skill, data_intrinsic, data_charm, data_item_time, pet, "
                    + "data_magic_tree, data_mabu_egg, data_duahau_egg, data_linh_thu_egg, data_black_ball, "
                    + "data_side_task, data_clan_task, data_achievement, dataTaskBadges, data_badges, kol_task_data, "
                    + "data_card, data_luyentap, data_daily_limit, vodaisinhtu, ruonggo, friends, enemies, "
                    + "baovetaikhoan, giftcode, notify, have_tennis_space_ship, vip, time_vip) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    userId, name, hair, gender, -1, nowMs, 2000L,
                    0, 0, nowMs, location, point, inventory,
                    itemsBody, itemsBag, itemsBox, itemsBoxCaiTrang, itemsBoxLuckyRound, itemsDaBan,
                    skills, skillsShortcut, dataLearnSkill, intrinsic, charms, itemTime, petData,
                    magicTree, mabuEgg, DuaHauEgg, "[]", dataBlackBall,
                    dataSideTask, dataClanTask, achievementData, dataTaskBadges, dataBadges, dataKol,
                    dataCard, luyenTapData, dataDailyLimit, dataVoDaiSinhTu, dataRuongGo, friends, enemies,
                    dataBaoVeTaiKhoan, giftCode, null, 0, 0, 0L);
            Logger.success(Logger.PURPLE + "Tạo player mới thành công!\n");
            return true;
        } catch (Exception e) {
            Logger.logException(PlayerSaver.class, e, "Lỗi tạo player mới");
            return false;
        }
    }

    public static void updatePlayer(Player player) {
        if (player != null && player.idMark.isLoadedAllDataPlayer()) {
            long st = System.currentTimeMillis();
            try {
                JsonList dataArray = new JsonList();

                //data kim lượng
                long limitGold = player.inventory.getLimitGold();
                dataArray.add(Math.max(0L, Math.min(player.inventory.gold, limitGold)));
                dataArray.add(player.inventory.gem);
                dataArray.add(player.inventory.ruby);
                dataArray.add(player.inventory.coupon);
                dataArray.add(player.inventory.event);
                String inventory = dataArray.toJSONString();
                dataArray.clear();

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
                } else {
                    if (MapService.gI().isMapDoanhTrai(mapId) || MapService.gI().isMapBlackBallWar(mapId) || ChangeMapService.gI().checkMapCanJoin(player, MapService.gI().getMapCanJoin(player, mapId, 0)) == null) {
                        mapId = player.gender + 21;
                        x = 300;
                        y = 336;
                    }
                }

                //data vị trí
                dataArray.add(mapId);
                dataArray.add(x);
                dataArray.add(y);
                String location = dataArray.toJSONString();
                dataArray.clear();
                //data chỉ số
                dataArray.add(player.nPoint.limitPower);
                dataArray.add(player.nPoint.power);
                dataArray.add(player.nPoint.tiemNang);
                dataArray.add(player.nPoint.stamina);
                dataArray.add(player.nPoint.maxStamina);
                dataArray.add(player.nPoint.hpg);
                dataArray.add(player.nPoint.mpg);
                dataArray.add(player.nPoint.dameg);
                dataArray.add(player.nPoint.defg);
                dataArray.add(player.nPoint.critg);
                dataArray.add(player.nPoint.critdragon);
                dataArray.add(0);
                dataArray.add(hp);
                dataArray.add(mp);
                String point = dataArray.toJSONString();
                dataArray.clear();

                //data đậu thần
                dataArray.add(player.magicTree.level);
                dataArray.add(player.magicTree.currPeas);
                dataArray.add(player.magicTree.isUpgrade ? 1 : 0);
                dataArray.add(player.magicTree.lastTimeHarvest);
                dataArray.add(player.magicTree.lastTimeUpgrade);
                String magicTree = dataArray.toJSONString();
                dataArray.clear();

                //data body
                JsonList dataItem = new JsonList();
                for (Item item : player.inventory.itemsBody) {
                    JsonList opt = new JsonList();
                    if (item.isNotNullItem()) {
                        dataItem.add(item.template.id);
                        dataItem.add(item.quantity);
                        JsonList options = new JsonList();
                        for (Item.ItemOption io : item.itemOptions) {
                            opt.add(io.optionTemplate.id);
                            opt.add(io.param);
                            options.add(opt.toJSONString());
                            opt.clear();
                        }
                        dataItem.add(options.toJSONString());
                    } else {
                        dataItem.add(-1);
                        dataItem.add(0);
                        dataItem.add(opt.toJSONString());
                    }
                    dataItem.add(item.createTime);
                    dataArray.add(dataItem.toJSONString());
                    dataItem.clear();
                }
                String itemsBody = dataArray.toJSONString();
                dataArray.clear();

                //data bag
                for (Item item : player.inventory.itemsBag) {
                    JsonList opt = new JsonList();
                    if (item.isNotNullItem()) {
                        dataItem.add(item.template.id);
                        dataItem.add(item.quantity);
                        JsonList options = new JsonList();
                        for (Item.ItemOption io : item.itemOptions) {
                            opt.add(io.optionTemplate.id);
                            opt.add(io.param);
                            options.add(opt.toJSONString());
                            opt.clear();
                        }
                        dataItem.add(options.toJSONString());
                    } else {
                        dataItem.add(-1);
                        dataItem.add(0);
                        dataItem.add(opt.toJSONString());
                    }
                    dataItem.add(item.createTime);
                    dataArray.add(dataItem.toJSONString());
                    dataItem.clear();
                }
                String itemsBag = dataArray.toJSONString();
                dataArray.clear();

                //data box
                for (Item item : player.inventory.itemsBox) {
                    JsonList opt = new JsonList();
                    if (item.isNotNullItem()) {
                        dataItem.add(item.template.id);
                        dataItem.add(item.quantity);
                        JsonList options = new JsonList();
                        for (Item.ItemOption io : item.itemOptions) {
                            opt.add(io.optionTemplate.id);
                            opt.add(io.param);
                            options.add(opt.toJSONString());
                            opt.clear();
                        }
                        dataItem.add(options.toJSONString());
                    } else {
                        dataItem.add(-1);
                        dataItem.add(0);
                        dataItem.add(opt.toJSONString());
                    }
                    dataItem.add(item.createTime);
                    dataArray.add(dataItem.toJSONString());
                    dataItem.clear();
                }
                String itemsBox = dataArray.toJSONString();
                dataArray.clear();

                //data box caitrang (tủ cải trang)
                if (player.inventory.itemsBoxCaiTrang != null) {
                    for (Item item : player.inventory.itemsBoxCaiTrang) {
                        JsonList opt = new JsonList();
                        if (item != null && item.isNotNullItem()) {
                            dataItem.add(item.template.id);
                            dataItem.add(item.quantity);
                            JsonList options = new JsonList();
                            for (Item.ItemOption io : item.itemOptions) {
                                opt.add(io.optionTemplate.id);
                                opt.add(io.param);
                                options.add(opt.toJSONString());
                                opt.clear();
                            }
                            dataItem.add(options.toJSONString());
                        } else {
                            dataItem.add(-1);
                            dataItem.add(0);
                            dataItem.add(opt.toJSONString());
                        }
                        dataItem.add(item != null ? item.createTime : System.currentTimeMillis());
                        dataArray.add(dataItem.toJSONString());
                        dataItem.clear();
                    }
                }
                String itemsBoxCaiTrang = dataArray.toJSONString();
                dataArray.clear();

                //data box crack ball
                for (Item item : player.inventory.itemsBoxCrackBall) {
                    JsonList opt = new JsonList();
                    if (item.isNotNullItem()) {
                        dataItem.add(item.template.id);
                        dataItem.add(item.quantity);
                        JsonList options = new JsonList();
                        for (Item.ItemOption io : item.itemOptions) {
                            opt.add(io.optionTemplate.id);
                            opt.add(io.param);
                            options.add(opt.toJSONString());
                            opt.clear();
                        }
                        dataItem.add(options.toJSONString());
                    } else {
                        dataItem.add(-1);
                        dataItem.add(0);
                        dataItem.add(opt.toJSONString());
                    }
                    dataItem.add(item.createTime);
                    dataArray.add(dataItem.toJSONString());
                    dataItem.clear();
                }
                String itemsBoxLuckyRound = dataArray.toJSONString();
                dataArray.clear();

                //data item da ban
                for (Item item : player.inventory.itemsDaBan) {
                    JsonList opt = new JsonList();
                    if (item.isNotNullItem()) {
                        dataItem.add(item.template.id);
                        dataItem.add(item.quantity);
                        JsonList options = new JsonList();
                        for (Item.ItemOption io : item.itemOptions) {
                            opt.add(io.optionTemplate.id);
                            opt.add(io.param);
                            options.add(opt.toJSONString());
                            opt.clear();
                        }
                        dataItem.add(options.toJSONString());
                    } else {
                        dataItem.add(-1);
                        dataItem.add(0);
                        dataItem.add(opt.toJSONString());
                    }
                    dataItem.add(item.createTime);
                    dataArray.add(dataItem.toJSONString());
                    dataItem.clear();
                }
                String itemsDaBan = dataArray.toJSONString();
                dataArray.clear();

                //data bạn bè
                JsonList dataFE = new JsonList();
                for (Friend f : player.friends) {
                    dataFE.add(f.id);
                    dataFE.add(f.name);
                    dataFE.add(f.head);
                    dataFE.add(f.body);
                    dataFE.add(f.leg);
                    dataFE.add(f.bag);
                    dataFE.add(f.power);
                    dataArray.add(dataFE.toJSONString());
                    dataFE.clear();
                }
                String friend = dataArray.toJSONString();
                dataArray.clear();

                //data kẻ thù
                for (Friend e : player.enemies) {
                    dataFE.add(e.id);
                    dataFE.add(e.name);
                    dataFE.add(e.head);
                    dataFE.add(e.body);
                    dataFE.add(e.leg);
                    dataFE.add(e.bag);
                    dataFE.add(e.power);
                    dataArray.add(dataFE.toJSONString());
                    dataFE.clear();
                }
                String enemy = dataArray.toJSONString();
                dataArray.clear();

                //data nội tại
                dataArray.add(player.playerIntrinsic.intrinsic.id);
                dataArray.add(player.playerIntrinsic.intrinsic.param1);
                dataArray.add(player.playerIntrinsic.intrinsic.param2);
                dataArray.add(player.playerIntrinsic.countOpen);
                dataArray.add(player.effectSkill.isIntrinsic);
                dataArray.add(player.effectSkill.skillID);
                dataArray.add(player.effectSkill.cooldown);
                dataArray.add(player.effectSkill.lastTimeUseSkill);
                String intrinsic = dataArray.toJSONString();
                dataArray.clear();

                //data item time
                dataArray.add((player.itemTime.isUseBoHuyet ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeBoHuyet)) : 0));
                dataArray.add((player.itemTime.isUseBoHuyet2 ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeBoHuyet2)) : 0));
                dataArray.add((player.itemTime.isUseBoKhi ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeBoKhi)) : 0));
                dataArray.add((player.itemTime.isUseBoKhi2 ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeBoKhi2)) : 0));
                dataArray.add((player.itemTime.isUseGiapXen ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeGiapXen)) : 0));
                dataArray.add((player.itemTime.isUseGiapXen2 ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeGiapXen2)) : 0));
                dataArray.add((player.itemTime.isUseCuongNo ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeCuongNo)) : 0));
                dataArray.add((player.itemTime.isUseCuongNo2 ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeCuongNo2)) : 0));
                dataArray.add((player.itemTime.isUseAnDanh ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeAnDanh)) : 0));
                dataArray.add((player.itemTime.isUseAnDanh2 ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeAnDanh2)) : 0));
                dataArray.add((player.itemTime.isOpenPower ? (ItemTime.TIME_OPEN_POWER - (System.currentTimeMillis() - player.itemTime.lastTimeOpenPower)) : 0));
                dataArray.add((player.itemTime.isUseMayDo ? (ItemTime.TIME_MAY_DO - (System.currentTimeMillis() - player.itemTime.lastTimeUseMayDo)) : 0));
                dataArray.add((player.itemTime.isUseCoBonLa ? (ItemTime.TIME_CO_BON_LA - (System.currentTimeMillis() - player.itemTime.lastTimeUseCoBonLa)) : 0));
                dataArray.add((player.itemTime.isUseKhoBauX2 ? (ItemTime.TIME_MAY_DO - (System.currentTimeMillis() - player.itemTime.lastTimeUseKhoBauX2)) : 0));
                dataArray.add((player.itemTime.isUseBuaSanta ? (ItemTime.TIME_BUA_SANTA - (System.currentTimeMillis() - player.itemTime.lastTimeBuaSanta)) : 0));

                dataArray.add((player.itemTime.isEatMeal ? (ItemTime.TIME_EAT_MEAL - (System.currentTimeMillis() - player.itemTime.lastTimeEatMeal)) : 0));
                dataArray.add(player.itemTime.iconMeal);
                dataArray.add((player.itemTime.isUseTDLT ? ((player.itemTime.timeTDLT - (System.currentTimeMillis() - player.itemTime.lastTimeUseTDLT)) / 60 / 1000) : 0));
                dataArray.add((player.itemTime.isUseCMS ? (ItemTime.TIME_CMS - (System.currentTimeMillis() - player.itemTime.lastTimeUseCMS)) : 0));
                dataArray.add((player.itemTime.isUseGTPT ? (ItemTime.TIME_ITEM - (System.currentTimeMillis() - player.itemTime.lastTimeUseGTPT)) : 0));
                dataArray.add((player.itemTime.isUseDK ? (ItemTime.TIME_DK - (System.currentTimeMillis() - player.itemTime.lastTimeUseDK)) : 0));
                dataArray.add((player.itemTime.isUseRX ? ((player.itemTime.timeRX - (System.currentTimeMillis() - player.itemTime.lastTimeUseRX)) / 60 / 1000) : 0));
                dataArray.add((player.itemTime.isEatMeal2 ? (ItemTime.TIME_EAT_MEAL - (System.currentTimeMillis() - player.itemTime.lastTimeEatMeal2)) : 0));
                dataArray.add(player.itemTime.iconMeal2);
                dataArray.add(0);
                dataArray.add((player.itemTime.isUseNCD ? (ItemTime.TIME_NCD - (System.currentTimeMillis() - player.itemTime.lastTimeUseNCD)) : 0));
                dataArray.add((player.itemTime.isUseNuocMia1 ? (ItemTime.TIME_NUOC_MIA1 - (System.currentTimeMillis() - player.itemTime.lastTimeUseNuocMia1)) : 0));
                dataArray.add((player.itemTime.isUseNuocMia2 ? (ItemTime.TIME_NUOC_MIA2 - (System.currentTimeMillis() - player.itemTime.lastTimeUseNuocMia2)) : 0));
                dataArray.add((player.itemTime.isUseNuocMia3 ? (ItemTime.TIME_NUOC_MIA3 - (System.currentTimeMillis() - player.itemTime.lastTimeUseNuocMia3)) : 0));
                dataArray.add((player.itemTime.isUseKilis ? (ItemTime.TIME_KILIS - (System.currentTimeMillis() - player.itemTime.lastTimeUseKilis)) : 0));
                dataArray.add(0);
                dataArray.add(0);
                String itemTime = dataArray.toJSONString();
                dataArray.clear();

                //data nhiệm vụ hàng ngày
                dataArray.add(player.playerTask.sideTask.template != null ? player.playerTask.sideTask.template.id : -1);
                dataArray.add(player.playerTask.sideTask.receivedTime);
                dataArray.add(player.playerTask.sideTask.count);
                dataArray.add(player.playerTask.sideTask.maxCount);
                dataArray.add(player.playerTask.sideTask.leftTask);
                dataArray.add(player.playerTask.sideTask.level);
                String sideTask = dataArray.toJSONString();
                dataArray.clear();

                //data trứng bư
                if (player.mabuEgg != null) {
                    dataArray.add(player.mabuEgg.lastTimeCreate);
                    dataArray.add(player.mabuEgg.timeDone);
                }
                String mabuEgg = dataArray.toJSONString();
                dataArray.clear();

                //data dưa hấu
                if (player.DuaHauEgg != null) {
                    dataArray.add(player.DuaHauEgg.lastTimeCreate);
                    dataArray.add(player.DuaHauEgg.timeDone);
                }
                String DuaHauEgg = dataArray.toJSONString();
                dataArray.clear();

                //data bùa
                dataArray.add(player.charms.tdTriTue);
                dataArray.add(player.charms.tdManhMe);
                dataArray.add(player.charms.tdDaTrau);
                dataArray.add(player.charms.tdOaiHung);
                dataArray.add(player.charms.tdBatTu);
                dataArray.add(player.charms.tdDeoDai);
                dataArray.add(player.charms.tdThuHut);
                dataArray.add(player.charms.tdDeTu);
                dataArray.add(player.charms.tdTriTue3);
                dataArray.add(player.charms.tdTriTue4);
                String charm = dataArray.toJSONString();
                dataArray.clear();

                //data skill
                JsonList dataSkill = new JsonList();
                for (Skill skill : player.playerSkill.skills) {
                    dataSkill.add(skill.template.id);
                    dataSkill.add(skill.point);
                    dataSkill.add(skill.lastTimeUseThisSkill);
                    dataSkill.add(skill.currLevel);
                    dataArray.add(dataSkill.toJSONString());
                    dataSkill.clear();
                }
                String skills = dataArray.toJSONString();
                dataArray.clear();
                dataArray.clear();

                //data skill shortcut
                for (int skillId : player.playerSkill.skillShortCut) {
                    dataArray.add(skillId);
                }
                String skillShortcut = dataArray.toJSONString();
                dataArray.clear();

                String pet = dataArray.toJSONString();
                String petInfo;
                String petPoint;
                String petBody;
                String petSkill;

                //data pet
                if (player.pet != null) {
                    dataArray.add(player.pet.typePet);
                    dataArray.add(player.pet.gender);
                    dataArray.add(player.pet.name);
                    dataArray.add(player.fusion.typeFusion);
                    int timeLeftFusion = (int) (Fusion.TIME_FUSION - (System.currentTimeMillis() - player.fusion.lastTimeFusion));
                    dataArray.add(timeLeftFusion < 0 ? 0 : timeLeftFusion);
                    dataArray.add(player.pet.status);
                    petInfo = dataArray.toJSONString();
                    dataArray.clear();

                    dataArray.add(player.pet.nPoint.limitPower);
                    dataArray.add(player.pet.nPoint.power);
                    dataArray.add(player.pet.nPoint.tiemNang);
                    dataArray.add(player.pet.nPoint.stamina);
                    dataArray.add(player.pet.nPoint.maxStamina);
                    dataArray.add(player.pet.nPoint.hpg);
                    dataArray.add(player.pet.nPoint.mpg);
                    dataArray.add(player.pet.nPoint.dameg);
                    dataArray.add(player.pet.nPoint.defg);
                    dataArray.add(player.pet.nPoint.critg);
                    dataArray.add(player.pet.nPoint.hp);
                    dataArray.add(player.pet.nPoint.mp);
                    petPoint = dataArray.toJSONString();
                    dataArray.clear();

                    JsonList items = new JsonList();
                    JsonList options = new JsonList();
                    JsonList opt = new JsonList();
                    for (Item item : player.pet.inventory.itemsBody) {
                        if (item.isNotNullItem()) {
                            dataItem.add(item.template.id);
                            dataItem.add(item.quantity);
                            for (Item.ItemOption io : item.itemOptions) {
                                opt.add(io.optionTemplate.id);
                                opt.add(io.param);
                                options.add(opt.toJSONString());
                                opt.clear();
                            }
                            dataItem.add(options.toJSONString());
                        } else {
                            dataItem.add(-1);
                            dataItem.add(0);
                            dataItem.add(options.toJSONString());
                        }

                        dataItem.add(item.createTime);

                        items.add(dataItem.toJSONString());
                        dataItem.clear();
                        options.clear();
                    }
                    petBody = items.toJSONString();

                    JsonList petSkills = new JsonList();
                    for (Skill s : player.pet.playerSkill.skills) {
                        JsonList pskill = new JsonList();
                        if (s.skillId != -1) {
                            pskill.add(s.template.id);
                            pskill.add(s.point);
                            pskill.add(s.lastTimeUseThisSkill);
                            pskill.add(s.currLevel);
                        } else {
                            pskill.add(-1);
                            pskill.add(0);
                            pskill.add(0);
                            pskill.add(0);
                        }
                        petSkills.add(pskill.toJSONString());
                    }
                    petSkill = petSkills.toJSONString();

                    dataArray.add(petInfo);
                    dataArray.add(petPoint);
                    dataArray.add(petBody);
                    dataArray.add(petSkill);

                    pet = dataArray.toJSONString();
                }
                dataArray.clear();

                //data thưởng ngọc rồng đen
                for (int i = 0; i < player.rewardBlackBall.timeOutOfDateReward.length; i++) {
                    JsonList dataBlackBall = new JsonList();
                    dataBlackBall.add(player.rewardBlackBall.timeOutOfDateReward[i]);
                    dataBlackBall.add(player.rewardBlackBall.lastTimeGetReward[i]);
                    dataBlackBall.add(player.rewardBlackBall.quantilyBlackBall[i]);
                    dataArray.add(dataBlackBall.toJSONString());
                    dataBlackBall.clear();
                }
                String dataBlackBall = dataArray.toJSONString();
                dataArray.clear();

                //Ma Bao Ve
                dataArray.add(player.security.mbv);
                dataArray.add(player.security.enabled);
                dataArray.add(player.security.mbvtime);
                String dataBVTK = dataArray.toJSONString();
                dataArray.clear();

                //Card
                String dataCard = JsonCodec.toJson(player.Cards);

                //Rương Gỗ
                dataArray.add(player.woodChest.levelWoodChest);
                dataArray.add(player.woodChest.goldChallenge);
                dataArray.add(player.woodChest.rubyChallenge);
                dataArray.add(player.woodChest.lastTimeRewardWoodChest);
                dataArray.add(player.lastTimePKDHVT23);
                String dataRuongGo = dataArray.toJSONString();
                dataArray.clear();

                //Võ đài sinh tử
                dataArray.add(player.deathArena.haveRewardVDST);
                dataArray.add(player.deathArena.thoiVangVoDaiSinhTu);
                dataArray.add(player.deathArena.lastTimePKVoDaiSinhTu);
                dataArray.add(player.deathArena.timePKVDST);
                String dataVoDaiSinhTu = dataArray.toJSONString();
                dataArray.clear();

                //Data Luyện Tập
                dataArray.add(player.traning.levelLuyenTap);
                dataArray.add(player.traning.dangKyTapTuDong);
                dataArray.add(player.traning.mapIdDangTapTuDong);
                dataArray.add(player.traning.tnsmLuyenTap);
                if (player.isOffline) {
                    dataArray.add(player.traning.lastTimeOffline);
                } else {
                    dataArray.add(System.currentTimeMillis());
                }
                dataArray.add(player.traning.getTop());
                dataArray.add(player.traning.getTime());
                dataArray.add(player.traning.getLastTime());
                dataArray.add(player.traning.getLastTop());
                dataArray.add(player.traning.getLastRewardTime());

                String dataLuyenTap = dataArray.toJSONString();
                dataArray.clear();

                //data giới hạn ngày (data_daily_limit)
                JsonObject dailyLimitObj = new JsonObject();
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
                dailyLimitObj.add("dailyGiftData", dailyGiftArr);
                if (player.dailyLimit != null && player.dailyLimit.lastCheckIn != null) {
                    dailyLimitObj.addProperty("lastCheckIn", player.dailyLimit.lastCheckIn.toString());
                } else {
                    dailyLimitObj.add("lastCheckIn", JsonNull.INSTANCE);
                }
                dailyLimitObj.addProperty("timesPerDayBDKB", player.dailyLimit != null ? player.dailyLimit.timesPerDayBDKB : 0);
                dailyLimitObj.addProperty("lastTimeJoinBDKB", player.dailyLimit != null ? player.dailyLimit.lastTimeJoinBDKB : 0L);
                dailyLimitObj.addProperty("lastTimeJoinCDRD", player.dailyLimit != null ? player.dailyLimit.lastTimeJoinCDRD : 0L);
                dailyLimitObj.addProperty("lastTimeJoinDT", player.dailyLimit != null ? player.dailyLimit.lastTimeJoinDT : 0L);
                dailyLimitObj.addProperty("timesPerDayCuuSat", player.dailyLimit != null ? player.dailyLimit.timesPerDayCuuSat : 0);
                dailyLimitObj.addProperty("lastTimeCuuSat", player.dailyLimit != null ? player.dailyLimit.lastTimeCuuSat : 0L);
                dailyLimitObj.addProperty("thachdauwhis", player.dailyLimit != null ? player.dailyLimit.thachdauwhis : 0);
                String dataDailyLimit = dailyLimitObj.toString();

                //data nhiệm vụ bang hàng ngày
                dataArray.add(player.playerTask.clanTask.template != null ? player.playerTask.clanTask.template.id : -1);
                dataArray.add(player.playerTask.clanTask.receivedTime);
                dataArray.add(player.playerTask.clanTask.count);
                dataArray.add(player.playerTask.clanTask.maxCount);
                dataArray.add(player.playerTask.clanTask.leftTask);
                dataArray.add(player.playerTask.clanTask.level);
                String clanTask = dataArray.toJSONString();
                dataArray.clear();

                // Tạo dữ liệu KOL
                KOLProgressData kolData = player.kolTask.snapshot();

                Gson gson = new Gson();
                String dataKol = gson.toJson(kolData);
                dataArray.clear();

                //data học bí kíp & kỹ năng đã mua (data_learn_skill)
                JsonObject learnSkillObj = new JsonObject();
                JsonArray learnArr = new JsonArray();
                learnArr.add(player.LearnSkill != null ? player.LearnSkill.Time : -1L);
                learnArr.add(player.LearnSkill != null ? player.LearnSkill.ItemTemplateSkillId : -1);
                learnArr.add(player.LearnSkill != null ? player.LearnSkill.Potential : 0);
                learnSkillObj.add("learn", learnArr);
                JsonArray boughtArr = new JsonArray();
                if (player.BoughtSkill != null) {
                    for (Integer idSkill : player.BoughtSkill) {
                        if (idSkill != null) {
                            boughtArr.add(idSkill);
                        }
                    }
                }
                learnSkillObj.add("bought", boughtArr);
                String dataLearnSkill = learnSkillObj.toString();

                //data achievement
                if (player.achievement != null) {
                    for (Template.AchievementQuest aq : player.achievement.getAchievementList()) {
                        JsonList a = new JsonList();
                        a.add(aq.completed);
                        a.add(aq.isRecieve);
                        dataArray.add(a.toJSONString());
                        a.clear();
                    }
                }
                String achievement = dataArray.toJSONString();
                dataArray.clear();

                //gift code
                for (String code : player.giftCode.rewards) {
                    dataArray.add(code);
                }
                String giftCode = dataArray.toJSONString();
                dataArray.clear();

                //data danh hiệu (data_badges)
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
                String dataBadges = badgesArr.toString();

                String dataTaskBadges = JsonCodec.toJson(player.dataTaskBadges);
                int taskId = player.playerTask != null && player.playerTask.taskMain != null ? player.playerTask.taskMain.id : 0;
                int subTask = player.playerTask != null && player.playerTask.taskMain != null ? player.playerTask.taskMain.index : 0;
                long taskTime = player.playerTask != null && player.playerTask.taskMain != null ? player.playerTask.taskMain.lastTime : System.currentTimeMillis();
                long totalPower = player.nPoint != null ? player.nPoint.power : 0L;
                long nowMs = System.currentTimeMillis();
                String firstLoginStr = player.firstTimeLogin != null
                        ? Util.toDateString(player.firstTimeLogin)
                        : Util.toDateString(new Date(nowMs));

                String dataLinhThuEgg = (player.dataLinhThuEgg != null && !player.dataLinhThuEgg.isBlank())
                        ? player.dataLinhThuEgg : "[]";

                String query = "UPDATE player SET head = ?, have_tennis_space_ship = ?, vip = ?, time_vip = ?, clan_id = ?, "
                        + "total_power = ?, power_updated_at = ?, task_id = ?, sub_task = ?, task_time = ?, "
                        + "data_inventory = ?, data_location = ?, data_point = ?, data_magic_tree = ?, "
                        + "items_body = ?, items_bag = ?, items_box = ?, items_box_caitrang = ?, items_box_lucky_round = ?, items_daban = ?, "
                        + "friends = ?, enemies = ?, data_intrinsic = ?, data_item_time = ?, "
                        + "data_mabu_egg = ?, data_duahau_egg = ?, data_linh_thu_egg = ?, pet = ?, data_black_ball = ?, "
                        + "data_side_task = ?, data_clan_task = ?, data_charm = ?, skills = ?, skills_shortcut = ?, data_learn_skill = ?, "
                        + "notify = ?, baovetaikhoan = ?, data_card = ?, ruonggo = ?, vodaisinhtu = ?, "
                        + "data_luyentap = ?, data_daily_limit = ?, data_achievement = ?, giftcode = ?, dataTaskBadges = ?, data_badges = ?, "
                        + "kol_task_data = ?, firstTimeLogin = ? WHERE id = ?";
                LocalManager.executeServerUpdate(query,
                        player.head,
                        player.haveTennisSpaceShip,
                        player.vip,
                        player.timevip,
                        (player.clan != null ? player.clan.id : -1),
                        totalPower,
                        nowMs,
                        taskId,
                        subTask,
                        taskTime,
                        inventory,
                        location,
                        point,
                        magicTree,
                        itemsBody,
                        itemsBag,
                        itemsBox,
                        itemsBoxCaiTrang,
                        itemsBoxLuckyRound,
                        itemsDaBan,
                        friend,
                        enemy,
                        intrinsic,
                        itemTime,
                        mabuEgg,
                        DuaHauEgg,
                        dataLinhThuEgg,
                        pet,
                        dataBlackBall,
                        sideTask,
                        clanTask,
                        charm,
                        skills,
                        skillShortcut,
                        dataLearnSkill,
                        player.notify,
                        dataBVTK,
                        dataCard,
                        dataRuongGo,
                        dataVoDaiSinhTu,
                        dataLuyenTap,
                        dataDailyLimit,
                        achievement,
                        giftCode,
                        dataTaskBadges,
                        dataBadges,
                        dataKol,
                        firstLoginStr,
                        player.id);
                SuperRankRepository.updateData(player);
                if (player.isOffline) {
                    Logger.log(Logger.PURPLE, TimeUtil.getCurrHour() + "h" + TimeUtil.getCurrMin() + "m: Player " + player.name + " updated successfully! " + (System.currentTimeMillis() - st) + "ms\n");
                    player.dispose();
                } else {
                    Logger.success(Logger.PURPLE + TimeUtil.getCurrHour() + "h" + TimeUtil.getCurrMin() + "m: Player " + player.name + " save successfully! " + (System.currentTimeMillis() - st) + "ms\n");
                }
            } catch (Exception e) {
                Logger.logException(PlayerSaver.class, e, "Lỗi save player " + player.name);
            }

        }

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
