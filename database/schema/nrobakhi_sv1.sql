-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Máy chủ: 127.0.0.1
-- Thời gian đã tạo: Th1 02, 2027 lúc 02:37 PM
-- Phiên bản máy phục vụ: 10.4.32-MariaDB
-- Phiên bản PHP: 8.0.30

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Cơ sở dữ liệu: `nrobakhi_sv1`
--

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `clan`
--

DROP TABLE IF EXISTS `clan`;
CREATE TABLE `clan` (
  `id` int(11) NOT NULL,
  `NAME` varchar(255) NOT NULL,
  `NAME_2` varchar(4) NOT NULL,
  `slogan` varchar(255) NOT NULL DEFAULT '',
  `img_id` int(11) NOT NULL DEFAULT 0,
  `power_point` bigint(20) NOT NULL DEFAULT 0,
  `LEVEL` int(11) NOT NULL DEFAULT 1,
  `max_member` smallint(6) NOT NULL DEFAULT 10,
  `capsule_clan` int(11) NOT NULL DEFAULT 0 COMMENT 'Tổng Quỹ Capsule Bang',
  `create_time` timestamp NOT NULL DEFAULT current_timestamp(),
  `thongTinLeader` varchar(255) NOT NULL DEFAULT '[0,"admin",102,103,104]',
  `members` text NOT NULL COMMENT 'JSON danh sách thành viên (id, name, head, body, leg, role, capsule_clan_point, join_time, power)',
  `dungeon_data` text NOT NULL DEFAULT '{"doanhtrai":{"last_time_open":0},"bdkb":{"times_today":0,"level_done":0,"time_done":0},"khigas":{"times_today":0,"level_done":0,"time_done":0},"cdrd":{"times_today":0,"level_done":0,"time_done":0}}' COMMENT 'JSON dữ liệu 4 phó bản (Doanh Trại 24h, BDKB, Khí Gas, CDRD)',
  `data_charm` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'JSON thời hạn bùa bang hội (key = item_template.id, value = expireAtMillis)' CHECK (json_valid(`data_charm`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

--
-- Đang đổ dữ liệu cho bảng `clan`
--

INSERT INTO `clan` (`id`, `NAME`, `NAME_2`, `slogan`, `img_id`, `power_point`, `LEVEL`, `max_member`, `capsule_clan`, `create_time`, `thongTinLeader`, `members`, `dungeon_data`, `data_charm`) VALUES
(0, 'a', '', '', 0, 0, 1, 10, 0, '2027-01-02 08:36:29', '[3,\"admin\",189,190,191]', '[{\"id\":3,\"name\":\"admin\",\"head\":189,\"body\":190,\"leg\":191,\"role\":0,\"donate\":0,\"receive_donate\":0,\"member_point\":0,\"clan_point\":0,\"join_time\":1798878989,\"ask_pea_time\":0,\"power\":2416273}]', '{\"doanhtrai\":{\"last_time_open\":0},\"bdkb\":{\"times_today\":0,\"level_done\":0,\"time_done\":0},\"khigas\":{\"times_today\":0,\"level_done\":0,\"time_done\":0},\"cdrd\":{\"times_today\":0,\"level_done\":0,\"time_done\":0}}', '{}');

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `history_transaction`
--

DROP TABLE IF EXISTS `history_transaction`;
CREATE TABLE `history_transaction` (
  `id` int(11) NOT NULL,
  `player_1` varchar(255) NOT NULL,
  `player_2` varchar(255) NOT NULL,
  `item_player_1` text NOT NULL,
  `item_player_2` text NOT NULL,
  `bag_1_before_tran` text NOT NULL,
  `bag_2_before_tran` text NOT NULL,
  `bag_1_after_tran` text NOT NULL,
  `bag_2_after_tran` text NOT NULL,
  `time_tran` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `player`
--

DROP TABLE IF EXISTS `player`;
CREATE TABLE `player` (
  `id` int(11) NOT NULL,
  `account_id` int(11) DEFAULT NULL,
  `name` varchar(20) NOT NULL,
  `head` int(11) NOT NULL DEFAULT 102 COMMENT 'Đầu mặc định khi tạo nhân vật',
  `gender` tinyint(2) NOT NULL DEFAULT 0 COMMENT '0: Trái Đất, 1: Namếc, 2: Xayda',
  `clan_id` int(11) NOT NULL DEFAULT -1 COMMENT 'ID bang hội (-1 nếu chưa vào bang)',
  `total_power` bigint(20) NOT NULL DEFAULT 0 COMMENT 'Tổng sức mạnh (bản thân + đệ tử)',
  `power_updated_at` bigint(20) NOT NULL DEFAULT 0 COMMENT 'Mốc thời gian đạt total_power (epoch ms)',
  `task_id` int(11) NOT NULL DEFAULT 0,
  `sub_task` int(11) NOT NULL DEFAULT 0,
  `task_time` bigint(20) NOT NULL DEFAULT 0,
  `vip` tinyint(2) NOT NULL DEFAULT 0 COMMENT 'Cấp VIP hiện tại',
  `event_point` int(11) NOT NULL DEFAULT 0 COMMENT 'Điểm đua Top sự kiện hiện tại (reset về 0 khi hết sự kiện)',
  `time_vip` bigint(20) NOT NULL DEFAULT 0 COMMENT 'Mốc hết hạn VIP (epoch ms)',
  `create_time` timestamp NOT NULL DEFAULT current_timestamp(),
  `first_time_login` timestamp NOT NULL DEFAULT current_timestamp(),
  `items_body` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '[]' COMMENT '17 ô trang bị mặc trên người [[id,qty,[[optId,param]],ts], null, ...]' CHECK (json_valid(`items_body`)),
  `items_bag` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '[]' COMMENT 'Hành trang túi đồ (độ dài mảng = số ô mở, ô trống = null)' CHECK (json_valid(`items_bag`)),
  `items_box` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '[]' COMMENT 'Rương chứa đồ chính (độ dài mảng = số ô mở, ô trống = null)' CHECK (json_valid(`items_box`)),
  `items_box_caitrang` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '[]' COMMENT 'Rương cải trang (giống items_box, mảng phẳng, ô trống = null)' CHECK (json_valid(`items_box_caitrang`)),
  `items_box_lucky_round` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '[]' COMMENT 'Rương quay thượng đế (mảng gọn, chỉ chứa item thật, không null)' CHECK (json_valid(`items_box_lucky_round`)),
  `items_daban` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '[]' COMMENT 'Đồ đã bán có thể mua lại (mảng gọn, chỉ chứa item thật, không null)' CHECK (json_valid(`items_daban`)),
  `data_inventory` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '\'{}\'' COMMENT '6 loại tiền tệ ví: {gold,limitGold,gem,ruby,capsuleBang,diemNap,diemSanBoss}',
  `data_point` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'Chỉ số nhân vật: {limitPower,power,tiemNang,stamina,maxStamina,hpg,mpg,dameg,defg,critg,critDragon,nangDong,hp,mp}' CHECK (json_valid(`data_point`)),
  `data_location` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'Tọa độ: {map,x,y}' CHECK (json_valid(`data_location`)),
  `data_skills` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'Kỹ năng: {list:[[id,point,lastTime,currLevel]],shortcut:[...],learn:{...}}' CHECK (json_valid(`data_skills`)),
  `data_character` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'Thuộc tính phụ: {magicTree,intrinsic,charm,itemTime,badges,cards,tennis}' CHECK (json_valid(`data_character`)),
  `data_eggs` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'Trứng: {mabu,duahau,linhthu}' CHECK (json_valid(`data_eggs`)),
  `data_tasks` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'Nhiệm vụ phụ & thành tích: {side,clan,achievement,kol,badgeTasks}' CHECK (json_valid(`data_tasks`)),
  `data_activities` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'Hoạt động & xã hội: {blackBall,vodai,ruongGo,luyenTap,daily,friends,enemies,giftcodes,notify,pin}' CHECK (json_valid(`data_activities`)),
  `pet` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL COMMENT 'Đệ tử: NULL hoặc {info:{...},point:{...},body:[...],skills:[...]}' CHECK (`pet` is null or json_valid(`pet`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

--
-- Đang đổ dữ liệu cho bảng `player`
--

INSERT INTO `player` (`id`, `account_id`, `name`, `head`, `gender`, `clan_id`, `total_power`, `power_updated_at`, `task_id`, `sub_task`, `task_time`, `vip`, `event_point`, `time_vip`, `create_time`, `first_time_login`, `items_body`, `items_bag`, `items_box`, `items_box_caitrang`, `items_box_lucky_round`, `items_daban`, `data_inventory`, `data_point`, `data_location`, `data_skills`, `data_character`, `data_eggs`, `data_tasks`, `data_activities`, `pet`) VALUES
(3, 1, 'admin', 64, 0, 0, 2416273, 1798891952924, 20, 0, 1798642716085, 0, 0, 0, '2026-12-30 06:51:48', '2027-01-02 03:19:00', '[null,null,null,null,null,[407,1,[[0,1123]],1798888235922],[688,1,[[0,123]],1798888235922],null,[470,1,[[0,100]],1798888235922],[733,1,[[61,0]],1798888235922],[1393,1,[[2,11]],1798888235922],[582,1,[[0,111]],1798888235921],[1044,1,[[0,11]],1798888235922],[850,1,[[0,11]],1798888235922],[1338,1,[[0,111]],1798888235922],[521,1,[[0,111]],1798888235922],[1843,1,[[0,111]],1798888235922]]', '[[194,1,[[41,0]],1798860752519],[454,1,[[41,0]],1798860752519],[1358,9992,[[102,0]],1798869593214],[1523,1,[[92,536],[41,0]],1798882925276],[757,997,[[102,0]],1798888235922],null,null,null,null,null,null,null,null,null,null,null,null,null,null,null]', '[null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null]', '[null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null]', '[]', '[]', '{\"gold\":1999990002,\"limitGold\":12000000000,\"gem\":1999997410,\"ruby\":2000000000,\"capsuleBang\":2000000000,\"diemNap\":2000000000,\"diemSanBoss\":2000000000}', '{\"limitPower\":0,\"power\":2416273,\"tiemNang\":2416273,\"stamina\":1000,\"maxStamina\":1000,\"hpg\":1000000000,\"mpg\":1000000000,\"dameg\":1000000000,\"defg\":0,\"critg\":0,\"critDragon\":0,\"nangDong\":0,\"hp\":1000000000,\"mp\":1000000000}', '{\"map\":4,\"x\":1495,\"y\":336}', '{\"list\":[[0,1,1798888495128,0],[1,0,1798727526486,0],[6,0,1798727526486,0],[9,0,1798727526486,0],[10,0,1798727526486,0],[20,0,1798727526486,0],[22,0,1798727526486,0],[19,0,1798727526486,0]],\"shortcut\":[0,-1,-1,-1,-1,-1,-1,-1,-1,-1],\"learn\":{\"learn\":[-1,-1,0],\"bought\":[]}}', '{\"magicTree\":[1,5,0,1798727789851,1798613508809],\"intrinsic\":[0,0,0,0,false,0,0,0],\"charm\":{\"213\":1798881985561,\"522\":1798996082209,\"672\":1799059516900},\"itemTime\":{},\"badges\":[],\"cards\":[],\"tennis\":false}', '{\"mabu\":null,\"duahau\":null,\"linhthu\":null}', '{\"side\":{\"templateId\":-1,\"receivedTime\":0,\"count\":0,\"maxCount\":0,\"leftTask\":10,\"level\":0},\"clan\":{\"templateId\":-1,\"receivedTime\":0,\"count\":0,\"maxCount\":0,\"leftTask\":5,\"level\":0},\"achievement\":[[0,false],[0,false],[0,false],[0,false],[0,false],[1986,false],[0,false],[4,false],[26484000,false],[0,false],[0,false],[10000000,false],[0,false],[10,false],[0,false],[0,false],[0,false],[0,false],[0,false],[0,false]],\"kol\":{\"month\":\"2027-01\",\"progressByTaskId\":{\"6\":5,\"2\":1},\"claimedNormalIds\":[],\"claimedVipIds\":[],\"vipUnlocked\":false,\"vipPurchaseCount\":0,\"kolQuestStage\":1,\"kolVIPQuestStage\":1,\"destronGas70CompletionCount\":0,\"martialArtsTournamentWins\":0,\"dailySuperHardQuestCompletionCount\":0,\"bossBabyDefeatParticipationCount\":0,\"monsterKillCountAutoTrain\":1},\"badgeTasks\":[{\"id\":1,\"count\":0,\"countMax\":200,\"idBadgesReward\":673},{\"id\":2,\"count\":0,\"countMax\":5000000,\"idBadgesReward\":1289},{\"id\":3,\"count\":0,\"countMax\":200,\"idBadgesReward\":1290},{\"id\":4,\"count\":0,\"countMax\":500,\"idBadgesReward\":1291},{\"id\":5,\"count\":0,\"countMax\":50,\"idBadgesReward\":1292},{\"id\":6,\"count\":0,\"countMax\":100,\"idBadgesReward\":1294},{\"id\":7,\"count\":0,\"countMax\":10000,\"idBadgesReward\":1295},{\"id\":8,\"count\":0,\"countMax\":300,\"idBadgesReward\":1296},{\"id\":9,\"count\":5,\"countMax\":30,\"idBadgesReward\":1297},{\"id\":10,\"count\":0,\"countMax\":150,\"idBadgesReward\":1344},{\"id\":11,\"count\":0,\"countMax\":50,\"idBadgesReward\":1392},{\"id\":12,\"count\":0,\"countMax\":300,\"idBadgesReward\":1457},{\"id\":13,\"count\":0,\"countMax\":30,\"idBadgesReward\":1514},{\"id\":14,\"count\":0,\"countMax\":1000,\"idBadgesReward\":1673},{\"id\":15,\"count\":0,\"countMax\":7,\"idBadgesReward\":1790}]}', '{\"blackBall\":[[0,0,0],[0,0,0],[0,0,0],[0,0,0],[0,0,0],[0,0,0],[0,0,0]],\"vodai\":{\"haveReward\":false,\"thoiVang\":0,\"lastTimePK\":0,\"timePK\":0},\"ruongGo\":{\"level\":0,\"goldChallenge\":0,\"rubyChallenge\":0,\"lastTimeReward\":0,\"lastTimePKDHVT23\":0},\"luyenTap\":{\"level\":0,\"auto\":false,\"mapId\":0,\"tnsm\":209212,\"lastTimeOffline\":1798891952923,\"top\":0,\"time\":0,\"lastTime\":0,\"lastTop\":0,\"lastRewardTime\":0},\"daily\":{\"dailyGiftData\":[{\"id\":0,\"daNhan\":false},{\"id\":1,\"daNhan\":true}],\"lastCheckIn\":null,\"timesPerDayBDKB\":0,\"lastTimeJoinBDKB\":0,\"lastTimeJoinCDRD\":0,\"lastTimeJoinDT\":0,\"timesPerDayCuuSat\":0,\"lastTimeCuuSat\":0,\"thachdauwhis\":0},\"friends\":[],\"enemies\":[],\"giftcodes\":[\"ghv\",\"doboss\",\"doaaa\"],\"notify\":null,\"pin\":{\"mbv\":0,\"enabled\":false,\"mbvtime\":0}}', NULL),
(4, 2, 'ammdj', 32, 1, -1, 37912, 1798775062377, 6, 0, 0, 0, 0, 0, '2027-01-01 03:40:29', '2027-01-01 03:40:29', '[null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null]', '[[736,1,[[102,0]],1798774829436],[13,2,[[109,2000]],1798774839354],[1799,3,[[102,0]],1798775010822],[225,1,[[74,0]],1798775041236],null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null]', '[null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null]', '[null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null]', '[]', '[]', '{\"gold\":2000000000,\"limitGold\":2000000000,\"gem\":1999989295,\"ruby\":2000000000,\"capsuleBang\":2000000000,\"diemNap\":2000000000,\"diemSanBoss\":2000000000}', '{\"limitPower\":0,\"power\":37912,\"tiemNang\":17112,\"stamina\":1000,\"maxStamina\":1000,\"hpg\":100,\"mpg\":100,\"dameg\":23,\"defg\":0,\"critg\":0,\"critDragon\":0,\"nangDong\":0,\"hp\":100,\"mp\":16}', '{\"map\":22,\"x\":511,\"y\":336}', '{\"list\":[[2,1,1798775041235,0],[3,0,0,0],[7,0,0,0],[11,0,0,0],[12,0,0,0],[17,0,0,0],[18,0,0,0],[19,0,0,0]],\"shortcut\":[2,-1,-1,-1,-1,-1,-1,-1,-1,-1],\"learn\":{\"learn\":[-1,-1,0],\"bought\":[]}}', '{\"magicTree\":[1,3,0,1798775019357,1798774829436],\"intrinsic\":[0,0,0,0,false,0,0,0],\"charm\":{\"213\":1801366985488,\"214\":1801366988490,\"215\":1803958982973,\"216\":1801366978106,\"217\":1801366977238,\"218\":1801366976425,\"219\":1801366975608,\"522\":1801366974741,\"671\":1801366973773,\"672\":1801366972776},\"itemTime\":{},\"badges\":[],\"cards\":[],\"tennis\":false}', '{\"mabu\":null,\"duahau\":null,\"linhthu\":null}', '{\"side\":{\"templateId\":-1,\"receivedTime\":0,\"count\":0,\"maxCount\":0,\"leftTask\":10,\"level\":0},\"clan\":{\"templateId\":-1,\"receivedTime\":0,\"count\":0,\"maxCount\":0,\"leftTask\":5,\"level\":0},\"achievement\":[[0,false],[0,false],[0,false],[0,false],[0,false],[266,false],[1,false],[1,false],[383000,false],[0,false],[0,false],[0,false],[0,false],[1,false],[0,false],[0,false],[0,false],[0,false],[0,false],[0,false]],\"kol\":{\"month\":\"2027-01\",\"progressByTaskId\":{\"2\":6},\"claimedNormalIds\":[],\"claimedVipIds\":[],\"vipUnlocked\":false,\"vipPurchaseCount\":0,\"kolQuestStage\":1,\"kolVIPQuestStage\":1,\"destronGas70CompletionCount\":0,\"martialArtsTournamentWins\":0,\"dailySuperHardQuestCompletionCount\":0,\"bossBabyDefeatParticipationCount\":0,\"monsterKillCountAutoTrain\":6},\"badgeTasks\":[{\"id\":1,\"count\":0,\"countMax\":200,\"idBadgesReward\":673},{\"id\":2,\"count\":0,\"countMax\":5000000,\"idBadgesReward\":1289},{\"id\":3,\"count\":0,\"countMax\":200,\"idBadgesReward\":1290},{\"id\":4,\"count\":0,\"countMax\":500,\"idBadgesReward\":1291},{\"id\":5,\"count\":0,\"countMax\":50,\"idBadgesReward\":1292},{\"id\":6,\"count\":0,\"countMax\":100,\"idBadgesReward\":1294},{\"id\":7,\"count\":0,\"countMax\":10000,\"idBadgesReward\":1295},{\"id\":8,\"count\":0,\"countMax\":300,\"idBadgesReward\":1296},{\"id\":9,\"count\":7,\"countMax\":30,\"idBadgesReward\":1297},{\"id\":10,\"count\":0,\"countMax\":150,\"idBadgesReward\":1344},{\"id\":11,\"count\":0,\"countMax\":50,\"idBadgesReward\":1392},{\"id\":12,\"count\":0,\"countMax\":300,\"idBadgesReward\":1457},{\"id\":13,\"count\":0,\"countMax\":30,\"idBadgesReward\":1514},{\"id\":14,\"count\":0,\"countMax\":1000,\"idBadgesReward\":1673},{\"id\":15,\"count\":0,\"countMax\":7,\"idBadgesReward\":1790}]}', '{\"blackBall\":[[0,0,0],[0,0,0],[0,0,0],[0,0,0],[0,0,0],[0,0,0],[0,0,0]],\"vodai\":{\"haveReward\":false,\"thoiVang\":0,\"lastTimePK\":0,\"timePK\":0},\"ruongGo\":{\"level\":0,\"goldChallenge\":0,\"rubyChallenge\":0,\"lastTimeReward\":0,\"lastTimePKDHVT23\":0},\"luyenTap\":{\"level\":0,\"auto\":false,\"mapId\":0,\"tnsm\":9100,\"lastTimeOffline\":1798775062377,\"top\":0,\"time\":0,\"lastTime\":0,\"lastTop\":0,\"lastRewardTime\":0},\"daily\":{\"dailyGiftData\":[{\"id\":0,\"daNhan\":false},{\"id\":1,\"daNhan\":false}],\"lastCheckIn\":null,\"timesPerDayBDKB\":0,\"lastTimeJoinBDKB\":0,\"lastTimeJoinCDRD\":0,\"lastTimeJoinDT\":0,\"timesPerDayCuuSat\":0,\"lastTimeCuuSat\":0,\"thachdauwhis\":0},\"friends\":[],\"enemies\":[],\"giftcodes\":[],\"notify\":null,\"pin\":{\"mbv\":0,\"enabled\":false,\"mbvtime\":0}}', NULL);

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `shop_ky_gui`
--

DROP TABLE IF EXISTS `shop_ky_gui`;
CREATE TABLE `shop_ky_gui` (
  `id` int(11) NOT NULL,
  `player_id` int(11) NOT NULL,
  `tab` int(11) NOT NULL,
  `item_id` int(11) NOT NULL,
  `thoi_vang` int(11) NOT NULL COMMENT 'Giá bán bằng Thỏi Vàng (Item 457)',
  `quantity` int(11) NOT NULL,
  `itemOption` mediumtext NOT NULL,
  `isUpTop` int(11) NOT NULL,
  `isBuy` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

-- --------------------------------------------------------

--
-- Cấu trúc bảng cho bảng `super_rank`
--

DROP TABLE IF EXISTS `super_rank`;
CREATE TABLE `super_rank` (
  `id` int(11) NOT NULL,
  `player_id` int(11) NOT NULL COMMENT 'ID nhân vật (liên kết player.id)',
  `name` varchar(255) NOT NULL COMMENT 'Tên nhân vật',
  `rank` int(11) NOT NULL COMMENT 'Thứ hạng hiện tại trên BXH Siêu Hạng',
  `last_pk_time` bigint(20) NOT NULL DEFAULT 0 COMMENT 'Lần PK gần nhất (kiểm tra chu kỳ qua 01:00 để cấp vé mới)',
  `last_reward_time` bigint(20) NOT NULL DEFAULT 0 COMMENT 'Lần nhận quà Top kết toán 23:00',
  `ticket` int(11) NOT NULL DEFAULT 1 COMMENT 'Mặc định 1 vé/ngày, thắng hoàn vé, thua mất vé',
  `win_streak` int(11) NOT NULL DEFAULT 0 COMMENT 'Chuỗi thắng liên tiếp trong ngày',
  `win` int(11) NOT NULL DEFAULT 0 COMMENT 'Tổng số trận thắng',
  `lose` int(11) NOT NULL DEFAULT 0 COMMENT 'Tổng số trận thua',
  `history` text NOT NULL COMMENT 'Lịch sử thi đấu (JSON)',
  `info` text NOT NULL COMMENT 'Snapshot chỉ số và ngoại trang làm Bot khi offline (JSON)'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

--
-- Đang đổ dữ liệu cho bảng `super_rank`
--

INSERT INTO `super_rank` (`id`, `player_id`, `name`, `rank`, `last_pk_time`, `last_reward_time`, `ticket`, `win_streak`, `win`, `lose`, `history`, `info`) VALUES
(1000, 1000, 'admin', 1, 1796717967600, 1796717967953, 3, 0, 0, 0, '[]', '{\"head\":64,\"def\":0,\"hp\":100,\"dame\":17,\"body\":1107,\"leg\":58}'),
(1001, 1001, 'doan', 2, 1796129992895, 1796129992944, 3, 0, 0, 0, '[]', '{\"head\":64,\"def\":0,\"hp\":100,\"dame\":10,\"body\":57,\"leg\":58}'),
(1002, 1002, 'cfasdfasdf', 3, 1796296768782, 1796296768799, 3, 0, 0, 0, '[]', '{\"head\":31,\"def\":0,\"hp\":100,\"dame\":10,\"body\":57,\"leg\":58}'),
(1003, 1003, 'sadfasdf', 4, 1796296825711, 1796296825717, 3, 0, 0, 0, '[]', '{\"head\":6,\"def\":0,\"hp\":100,\"dame\":10,\"body\":57,\"leg\":58}'),
(1004, 1004, 'admin', 5, 1797516831276, 1797516831525, 3, 0, 0, 0, '[]', '{\"head\":64,\"def\":0,\"hp\":100,\"dame\":10,\"body\":57,\"leg\":58}'),
(1005, 1005, 'admin123', 6, 1796745507674, 1796745507683, 3, 0, 0, 0, '[]', '{\"head\":29,\"def\":0,\"hp\":100,\"dame\":10,\"body\":59,\"leg\":60}'),
(1006, 1008, 'admin', 7, 1798393377129, 1798393377557, 3, 0, 0, 0, '[]', '{\"head\":31,\"body\":57,\"leg\":58,\"hp\":200,\"dame\":12,\"def\":0}'),
(1007, 1009, 'doan1', 8, 1798385673094, 1798385673107, 3, 0, 0, 0, '[]', '{\"head\":9,\"def\":0,\"hp\":100,\"dame\":12,\"body\":59,\"leg\":60}'),
(1008, 1010, 'doankt', 9, 1798385683431, 1798385683438, 3, 0, 0, 0, '[]', '{\"head\":6,\"def\":0,\"hp\":100,\"dame\":15,\"body\":57,\"leg\":58}'),
(1009, 1012, 'aasasd', 10, 1798395399757, 1798395399860, 3, 0, 0, 0, '[]', '{\"head\":29,\"body\":10,\"leg\":11,\"hp\":240,\"dame\":10,\"def\":2}'),
(1010, 1013, 'namek', 11, 1798400430648, 1798400430736, 3, 0, 0, 0, '[]', '{\"head\":32,\"body\":10,\"leg\":11,\"hp\":120,\"dame\":10,\"def\":2}'),
(1011, 1014, 'admin', 12, 1798400468774, 1798400468847, 3, 0, 0, 0, '[]', '{\"head\":30,\"body\":14,\"leg\":15,\"hp\":230,\"dame\":10,\"def\":2}'),
(1012, 1015, 'admian', 13, 1798402439380, 1798402439495, 3, 0, 0, 0, '[]', '{\"head\":28,\"body\":16,\"leg\":17,\"hp\":120,\"dame\":15,\"def\":3}'),
(1013, 1016, 'dnasdn', 14, 1798402515249, 1798402515341, 3, 0, 0, 0, '[]', '{\"head\":32,\"body\":10,\"leg\":11,\"hp\":120,\"dame\":10,\"def\":2}'),
(1014, 1017, 'mnhjn', 15, 1798403299163, 1798403299256, 3, 0, 0, 0, '[]', '{\"head\":31,\"body\":14,\"leg\":15,\"hp\":230,\"dame\":10,\"def\":2}'),
(1015, 1018, 'dfasdf', 16, 1798403764753, 1798403764857, 3, 0, 0, 0, '[]', '{\"head\":6,\"body\":16,\"leg\":17,\"hp\":120,\"dame\":16,\"def\":3}'),
(1016, 1019, 'dfasdfasdf', 17, 1798404580687, 1798404580798, 3, 0, 0, 0, '[]', '{\"head\":30,\"body\":14,\"leg\":15,\"hp\":460,\"dame\":10,\"def\":2}'),
(1017, 1020, 'admin', 18, 1798433246055, 1798433246171, 3, 0, 0, 0, '[]', '{\"head\":31,\"body\":14,\"leg\":15,\"hp\":200,\"dame\":10,\"def\":0}'),
(1018, 1021, 'dfasdf', 19, 1798451804683, 1798451804740, 3, 0, 0, 0, '[]', '{\"head\":28,\"body\":16,\"leg\":17,\"hp\":120,\"dame\":15,\"def\":3}'),
(1019, 1022, 'admin', 20, 1798530499268, 1798530499344, 3, 0, 0, 0, '[]', '{\"head\":64,\"body\":14,\"leg\":15,\"hp\":200,\"dame\":10,\"def\":0}'),
(1020, 1023, 'admin', 21, 1798530549921, 1798530550006, 3, 0, 0, 0, '[]', '{\"head\":29,\"body\":59,\"leg\":60,\"hp\":100,\"dame\":10,\"def\":0}'),
(1021, 1024, 'admin1', 22, 1798530599711, 1798530599785, 3, 0, 0, 0, '[]', '{\"head\":6,\"body\":57,\"leg\":58,\"hp\":100,\"dame\":15,\"def\":0}'),
(1022, 1025, 'admin11', 23, 1798530619766, 1798530619827, 3, 0, 0, 0, '[]', '{\"head\":30,\"body\":14,\"leg\":15,\"hp\":200,\"dame\":10,\"def\":0}'),
(1023, 1026, 'admin', 24, 1798563686218, 1798563600271, 3, 0, 0, 0, '[]', '{\"head\":31,\"body\":14,\"leg\":15,\"hp\":200,\"dame\":50,\"def\":0}'),
(1024, 1027, 'dfasdfasd', 25, 1798531161598, 1798531161656, 3, 0, 0, 0, '[]', '{\"head\":32,\"body\":10,\"leg\":11,\"hp\":100,\"dame\":10,\"def\":0}'),
(1025, 1028, 'gfgfgf', 26, 1798531177268, 1798531177317, 3, 0, 0, 0, '[]', '{\"head\":27,\"body\":16,\"leg\":17,\"hp\":100,\"dame\":15,\"def\":0}'),
(1026, 1, 'admin', 27, 1798611603648, 1798611603743, 3, 0, 0, 0, '[]', '{\"head\":30,\"body\":57,\"leg\":58,\"hp\":100,\"dame\":10,\"def\":0}'),
(1027, 2, 'admin', 28, 1798611876088, 1798611876169, 3, 0, 0, 0, '[]', '{\"head\":64,\"body\":57,\"leg\":58,\"hp\":100,\"dame\":15,\"def\":0}'),
(1028, 3, 'admin', 29, 1798859940305, 1798859940907, 3, 0, 0, 0, '[]', '{\"head\":189,\"body\":190,\"leg\":191,\"hp\":1000000000,\"dame\":1000001812,\"def\":0}'),
(1029, 4, 'ammdj', 30, 1798774829485, 1798774829583, 3, 0, 0, 0, '[]', '{\"head\":32,\"body\":59,\"leg\":60,\"hp\":100,\"dame\":23,\"def\":0}');

--
-- Chỉ mục cho các bảng đã đổ
--

--
-- Chỉ mục cho bảng `clan`
--
ALTER TABLE `clan`
  ADD PRIMARY KEY (`id`) USING BTREE;

--
-- Chỉ mục cho bảng `history_transaction`
--
ALTER TABLE `history_transaction`
  ADD PRIMARY KEY (`id`) USING BTREE,
  ADD KEY `time_tran` (`time_tran`) USING BTREE;

--
-- Chỉ mục cho bảng `player`
--
ALTER TABLE `player`
  ADD PRIMARY KEY (`id`) USING BTREE,
  ADD UNIQUE KEY `uk_player_name` (`name`) USING BTREE,
  ADD UNIQUE KEY `account_id` (`account_id`) USING BTREE,
  ADD KEY `clan_id` (`clan_id`) USING BTREE,
  ADD KEY `idx_player_power_rank` (`total_power`,`power_updated_at`,`id`) USING BTREE,
  ADD KEY `idx_player_task_rank` (`task_id`,`sub_task`,`task_time`,`id`) USING BTREE,
  ADD KEY `idx_player_event_point` (`event_point`,`id`);

--
-- Chỉ mục cho bảng `shop_ky_gui`
--
ALTER TABLE `shop_ky_gui`
  ADD PRIMARY KEY (`id`) USING BTREE;

--
-- Chỉ mục cho bảng `super_rank`
--
ALTER TABLE `super_rank`
  ADD PRIMARY KEY (`id`) USING BTREE,
  ADD UNIQUE KEY `player_id` (`player_id`) USING BTREE,
  ADD KEY `rank` (`rank`) USING BTREE;

--
-- AUTO_INCREMENT cho các bảng đã đổ
--

--
-- AUTO_INCREMENT cho bảng `history_transaction`
--
ALTER TABLE `history_transaction`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT cho bảng `player`
--
ALTER TABLE `player`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT cho bảng `super_rank`
--
ALTER TABLE `super_rank`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=1030;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
