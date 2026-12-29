-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Máy chủ: 127.0.0.1
-- Thời gian đã tạo: Th12 29, 2026 lúc 08:15 AM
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
  `create_time` timestamp NOT NULL DEFAULT current_timestamp(),
  `firstTimeLogin` timestamp NOT NULL DEFAULT current_timestamp(),
  `power_updated_at` bigint(20) NOT NULL DEFAULT 0,
  `total_power` bigint(20) NOT NULL DEFAULT 0,
  `task_id` int(11) NOT NULL DEFAULT 0,
  `sub_task` int(11) NOT NULL DEFAULT 0,
  `task_time` bigint(20) NOT NULL DEFAULT 0,
  `data_location` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Tọa độ [map_id, x, y]' CHECK (json_valid(`data_location`)),
  `data_point` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Chỉ số 14 phần tử nhân vật' CHECK (json_valid(`data_point`)),
  `data_inventory` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Tiền tệ [gold, gem, ruby, capsule_bang, diem_nap, diem_san_boss]' CHECK (json_valid(`data_inventory`)),
  `items_body` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '15 ô trang bị' CHECK (json_valid(`items_body`)),
  `items_bag` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Hành trang túi đồ' CHECK (json_valid(`items_bag`)),
  `items_box` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Rương chứa đồ chính' CHECK (json_valid(`items_box`)),
  `items_box_caitrang` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Tủ thời trang 7 Tab x 10 ô' CHECK (json_valid(`items_box_caitrang`)),
  `items_box_lucky_round` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Rương quay thượng đế' CHECK (json_valid(`items_box_lucky_round`)),
  `items_daban` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Đồ đã bán (mua lại)' CHECK (json_valid(`items_daban`)),
  `skills` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Danh sách chiêu thức' CHECK (json_valid(`skills`)),
  `skills_shortcut` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Phím tắt chiêu thức' CHECK (json_valid(`skills_shortcut`)),
  `data_learn_skill` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL COMMENT 'Trạng thái học bí kíp và danh sách bí kíp đã mua (JSON)' CHECK (`data_learn_skill` is null or json_valid(`data_learn_skill`)),
  `data_intrinsic` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Nội tại nhân vật' CHECK (json_valid(`data_intrinsic`)),
  `data_charm` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'JSON thời hạn bùa cá nhân (key = item_template.id, value = expireAtMillis)' CHECK (json_valid(`data_charm`)),
  `data_item_time` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '{}' COMMENT 'JSON Object 2 nhánh {"buffs":{"item_id":remainingMs},"sys":{"key":remainingMs}}' CHECK (json_valid(`data_item_time`)),
  `pet` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Dữ liệu đệ tử' CHECK (json_valid(`pet`)),
  `data_magic_tree` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Cây đậu thần' CHECK (json_valid(`data_magic_tree`)),
  `data_mabu_egg` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Trứng Mabu' CHECK (json_valid(`data_mabu_egg`)),
  `data_duahau_egg` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Trứng dưa hấu / Pet đặc biệt' CHECK (json_valid(`data_duahau_egg`)),
  `data_linh_thu_egg` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '[]' COMMENT 'Trứng linh thú' CHECK (json_valid(`data_linh_thu_egg`)),
  `data_black_ball` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '[s1,s2,s3,s4,s5,s6,s7]' CHECK (json_valid(`data_black_ball`)),
  `data_side_task` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Nhiệm vụ phụ Bò Mộng' CHECK (json_valid(`data_side_task`)),
  `data_clan_task` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Nhiệm vụ bang hội' CHECK (json_valid(`data_clan_task`)),
  `data_achievement` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Thành tích nhận ngọc' CHECK (json_valid(`data_achievement`)),
  `dataTaskBadges` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL COMMENT 'Tiến trình nhiệm vụ mở khóa mua Danh hiệu' CHECK (`dataTaskBadges` is null or json_valid(`dataTaskBadges`)),
  `data_badges` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL COMMENT 'Danh sách danh hiệu đã mua và đang đeo (JSON)' CHECK (`data_badges` is null or json_valid(`data_badges`)),
  `kol_task_data` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL COMMENT 'Tiến độ Nhiệm vụ KOL theo tháng (JSON)' CHECK (`kol_task_data` is null or json_valid(`kol_task_data`)),
  `data_card` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Bộ sưu tập thẻ bài Radar' CHECK (json_valid(`data_card`)),
  `data_luyentap` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Dữ liệu ủy thác luyện tập Offline' CHECK (json_valid(`data_luyentap`)),
  `data_daily_limit` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL COMMENT 'Giới hạn ngày: quà ngày, điểm danh, lượt BDKB/CDRD/DT/Cừu sát, tầng Whis (JSON)' CHECK (`data_daily_limit` is null or json_valid(`data_daily_limit`)),
  `vodaisinhtu` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Võ đài sinh tử cá nhân' CHECK (json_valid(`vodaisinhtu`)),
  `ruonggo` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Cấp độ rương gỗ' CHECK (json_valid(`ruonggo`)),
  `friends` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Danh sách bạn bè' CHECK (json_valid(`friends`)),
  `enemies` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Danh sách kẻ thù' CHECK (json_valid(`enemies`)),
  `baovetaikhoan` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Mã PIN / Khóa rương' CHECK (json_valid(`baovetaikhoan`)),
  `giftcode` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT 'Lịch sử các mã giftcode đã nhập' CHECK (json_valid(`giftcode`)),
  `notify` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL COMMENT 'Thông báo riêng gửi tới nhân vật' CHECK (`notify` is null or json_valid(`notify`)),
  `have_tennis_space_ship` tinyint(1) DEFAULT 0 COMMENT 'Tàu Tennis bay tự do liên hành tinh',
  `vip` tinyint(2) NOT NULL DEFAULT 0 COMMENT 'Cấp VIP hiện tại (mua tại ToriBot)',
  `time_vip` bigint(20) NOT NULL DEFAULT 0 COMMENT 'Mốc thời gian hết hạn VIP (epoch ms)'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC;

--
-- Đang đổ dữ liệu cho bảng `player`
--

INSERT INTO `player` (`id`, `account_id`, `name`, `head`, `gender`, `clan_id`, `create_time`, `firstTimeLogin`, `power_updated_at`, `total_power`, `task_id`, `sub_task`, `task_time`, `data_location`, `data_point`, `data_inventory`, `items_body`, `items_bag`, `items_box`, `items_box_caitrang`, `items_box_lucky_round`, `items_daban`, `skills`, `skills_shortcut`, `data_learn_skill`, `data_intrinsic`, `data_charm`, `data_item_time`, `pet`, `data_magic_tree`, `data_mabu_egg`, `data_duahau_egg`, `data_linh_thu_egg`, `data_black_ball`, `data_side_task`, `data_clan_task`, `data_achievement`, `dataTaskBadges`, `data_badges`, `kol_task_data`, `data_card`, `data_luyentap`, `data_daily_limit`, `vodaisinhtu`, `ruonggo`, `friends`, `enemies`, `baovetaikhoan`, `giftcode`, `notify`, `have_tennis_space_ship`, `vip`, `time_vip`) VALUES
(1019, 3, 'dfasdfasdf', 30, 0, -1, '2026-12-27 20:49:40', '2026-12-27 20:49:40', 1798404792235, 4838, 2, 0, 0, '[1,348,384]', '[0,4838,4838,1000,1000,200,100,10,0,0,0,0,460,2]', '[152000,10025,2,0,0]', '[\"[0,1,\\\"[\\\\\\\"[47,2]\\\\\\\"]\\\",1798404580581]\",\"[6,1,\\\"[\\\\\\\"[6,30]\\\\\\\"]\\\",1798404580581]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404670267]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\"]', '[\"[12,1,\\\"[\\\\\\\"[14,1]\\\\\\\"]\\\",1798404580582]\",\"[73,2,\\\"[\\\\\\\"[73,0]\\\\\\\"]\\\",1798404678003]\",\"[-1,0,\\\"[]\\\",1798404721198]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\"]', '[\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580672]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\",\"[-1,0,\\\"[]\\\",1798404580673]\"]', '[]', '[]', '[]', '[\"[0,1,1798404710666,0]\",\"[1,0,0,0]\",\"[6,0,0,0]\",\"[9,0,0,0]\",\"[10,0,0,0]\",\"[20,0,0,0]\",\"[22,0,0,0]\",\"[19,0,0,0]\"]', '[0,-1,-1,-1,-1,-1,-1,-1,-1,-1]', NULL, '[0,0,0,0,false,0,0,0]', '{\"213\": 1798404580587, \"214\": 1798404580587, \"215\": 1798404580587, \"216\": 1798404580587, \"217\": 1798404580587, \"218\": 1798404580587, \"219\": 1798404580587, \"522\": 1798404580587, \"671\": 1798404580587, \"672\": 1798404580587}', '[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]', '[]', '[1,2,0,1798404737539,1798404580581]', '[]', '[]', '[]', '[\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\"]', '[-1,0,0,0,10,0]', '[-1,0,0,0,5,0]', '[\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[5,false]\",\"[344000,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\"]', '[{\"id\":1,\"count\":0,\"countMax\":200,\"idBadgesReward\":673},{\"id\":2,\"count\":0,\"countMax\":5000000,\"idBadgesReward\":1289},{\"id\":3,\"count\":0,\"countMax\":200,\"idBadgesReward\":1290},{\"id\":4,\"count\":0,\"countMax\":500,\"idBadgesReward\":1291},{\"id\":5,\"count\":0,\"countMax\":50,\"idBadgesReward\":1292},{\"id\":6,\"count\":0,\"countMax\":100,\"idBadgesReward\":1294},{\"id\":7,\"count\":0,\"countMax\":10000,\"idBadgesReward\":1295},{\"id\":8,\"count\":0,\"countMax\":300,\"idBadgesReward\":1296},{\"id\":9,\"count\":7,\"countMax\":30,\"idBadgesReward\":1297},{\"id\":10,\"count\":0,\"countMax\":150,\"idBadgesReward\":1344},{\"id\":11,\"count\":0,\"countMax\":50,\"idBadgesReward\":1392},{\"id\":12,\"count\":0,\"countMax\":300,\"idBadgesReward\":1457},{\"id\":13,\"count\":0,\"countMax\":30,\"idBadgesReward\":1514},{\"id\":14,\"count\":0,\"countMax\":1000,\"idBadgesReward\":1673},{\"id\":15,\"count\":0,\"countMax\":7,\"idBadgesReward\":1790}]', NULL, '{\"kolQuestStage\":0,\"kolVIPQuestStage\":0,\"destronGas70CompletionCount\":0,\"martialArtsTournamentWins\":0,\"dailySuperHardQuestCompletionCount\":0,\"bossBabyDefeatParticipationCount\":0,\"monsterKillCountAutoTrain\":2}', '[]', '[0,false,-1,10300,1798404792205,0,0,0,0,0]', NULL, '[false,0,0,0]', '[0,50000000,100,1798404580587,0]', '[]', '[]', '[0,false,1798404580587]', '[]', 'null', 0, 0, 0),
(1020, 1, 'admin', 31, 0, -1, '2026-12-28 04:47:26', '2026-12-28 04:47:26', 1798468163456, 3379, 1, 1, 1798451389384, '[0,749,432]', '[0,3379,3379,1000,1000,200,100,10,0,0,0,0,200,26]', '[52000,10010,1,0,0]', '[\"[0,1,\\\"[\\\\\\\"[47,2]\\\\\\\"]\\\",1798433246001]\",\"[6,1,\\\"[\\\\\\\"[6,30]\\\\\\\"]\\\",1798433246001]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[12,1,\\\"[\\\\\\\"[14,1]\\\\\\\"]\\\",1798433246002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\"]', '[\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102002]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\"]', '[\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\",\"[-1,0,\\\"[]\\\",1798468102003]\"]', '[]', '[]', '[]', '[\"[0,1,1798468163049,0]\",\"[1,0,0,0]\",\"[6,0,0,0]\",\"[9,0,0,0]\",\"[10,0,0,0]\",\"[20,0,0,0]\",\"[22,0,0,0]\",\"[19,0,0,0]\"]', '[0,-1,-1,-1,-1,-1,-1,-1,-1,-1]', '{\"learn\":[-1,-1,0],\"bought\":[]}', '[0,0,0,0,false,0,0,0]', '{\"213\": 1798433246007, \"214\": 1798433246007, \"215\": 1798433246007, \"216\": 1798433246007, \"217\": 1798433246007, \"218\": 1798433246007, \"219\": 1798433246007, \"522\": 1798433246007, \"671\": 1798433246007, \"672\": 1798433246007}', '[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]', '[]', '[1,5,0,1798452089878,1798433246001]', '[]', '[]', '[]', '[\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\"]', '[-1,0,0,0,10,0]', '[-1,0,0,0,5,0]', '[\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[9,false]\",\"[542000,false]\",\"[0,false]\",\"[0,false]\",\"[10000000,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\"]', '[{\"id\":1,\"count\":0,\"countMax\":200,\"idBadgesReward\":673},{\"id\":2,\"count\":0,\"countMax\":5000000,\"idBadgesReward\":1289},{\"id\":3,\"count\":0,\"countMax\":200,\"idBadgesReward\":1290},{\"id\":4,\"count\":0,\"countMax\":500,\"idBadgesReward\":1291},{\"id\":5,\"count\":0,\"countMax\":50,\"idBadgesReward\":1292},{\"id\":6,\"count\":0,\"countMax\":100,\"idBadgesReward\":1294},{\"id\":7,\"count\":0,\"countMax\":10000,\"idBadgesReward\":1295},{\"id\":8,\"count\":0,\"countMax\":300,\"idBadgesReward\":1296},{\"id\":9,\"count\":9,\"countMax\":30,\"idBadgesReward\":1297},{\"id\":10,\"count\":0,\"countMax\":150,\"idBadgesReward\":1344},{\"id\":11,\"count\":0,\"countMax\":50,\"idBadgesReward\":1392},{\"id\":12,\"count\":0,\"countMax\":300,\"idBadgesReward\":1457},{\"id\":13,\"count\":0,\"countMax\":30,\"idBadgesReward\":1514},{\"id\":14,\"count\":0,\"countMax\":1000,\"idBadgesReward\":1673},{\"id\":15,\"count\":0,\"countMax\":7,\"idBadgesReward\":1790}]', '[]', '{\"month\":\"2026-12\",\"progressByTaskId\":{},\"claimedNormalIds\":[],\"claimedVipIds\":[],\"vipUnlocked\":false,\"vipPurchaseCount\":0,\"kolQuestStage\":1,\"kolVIPQuestStage\":1,\"destronGas70CompletionCount\":0,\"martialArtsTournamentWins\":0,\"dailySuperHardQuestCompletionCount\":0,\"bossBabyDefeatParticipationCount\":0,\"monsterKillCountAutoTrain\":0}', '[]', '[0,false,-1,18300,1798468163446,0,0,0,0,0]', '{\"dailyGiftData\":[{\"id\":0,\"daNhan\":false},{\"id\":1,\"daNhan\":false}],\"lastCheckIn\":null,\"timesPerDayBDKB\":0,\"lastTimeJoinBDKB\":0,\"lastTimeJoinCDRD\":0,\"lastTimeJoinDT\":0,\"timesPerDayCuuSat\":0,\"lastTimeCuuSat\":0,\"thachdauwhis\":0}', '[false,0,0,0]', '[0,50000000,100,1798433246008,0]', '[]', '[]', '[0,false,1798433246008]', '[]', 'null', 0, 0, 0),
(1021, 2, 'dfasdf', 28, 2, -1, '2026-12-28 09:56:44', '2026-12-28 09:56:44', 1798452048572, 2506, 1, 0, 0, '[14,604,408]', '[0,2506,2506,1000,1000,100,100,15,0,0,0,0,109,100]', '[52000,10010,1,0,0]', '[\"[2,1,\\\"[\\\\\\\"[47,3]\\\\\\\"]\\\",1798451804659]\",\"[8,1,\\\"[\\\\\\\"[6,20]\\\\\\\"]\\\",1798451804659]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[12,1,\\\"[\\\\\\\"[14,1]\\\\\\\"]\\\",1798451804659]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\"]', '[\"[63,10,\\\"[\\\\\\\"[2,8]\\\\\\\"]\\\",1798451804659]\",\"[13,5,\\\"[\\\\\\\"[48,100]\\\\\\\"]\\\",1798451811540]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\"]', '[\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\",\"[-1,0,\\\"[]\\\",1798451804678]\"]', '[]', '[]', '[]', '[\"[4,1,1798451815373,0]\",\"[5,0,0,0]\",\"[8,0,0,0]\",\"[13,0,0,0]\",\"[14,0,0,0]\",\"[21,0,0,0]\",\"[23,0,0,0]\",\"[19,0,0,0]\"]', '[4,-1,-1,-1,-1,-1,-1,-1,-1,-1]', '{\"learn\":[-1,-1,0],\"bought\":[]}', '[0,0,0,0,false,0,0,0]', '{\"213\": 1798451804660, \"214\": 1798451804660, \"215\": 1798451804660, \"216\": 1798451804660, \"217\": 1798451804660, \"218\": 1798451804660, \"219\": 1798451804660, \"522\": 1798451804660, \"671\": 1798451804660, \"672\": 1798451804660}', '[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]', '[]', '[1,3,0,1798451991540,1798451804659]', '[]', '[]', '[]', '[\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\",\"[0,0,0]\"]', '[-1,0,0,0,10,0]', '[-1,0,0,0,5,0]', '[\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[472000,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\",\"[0,false]\"]', '[{\"id\":1,\"count\":0,\"countMax\":200,\"idBadgesReward\":673},{\"id\":2,\"count\":0,\"countMax\":5000000,\"idBadgesReward\":1289},{\"id\":3,\"count\":0,\"countMax\":200,\"idBadgesReward\":1290},{\"id\":4,\"count\":0,\"countMax\":500,\"idBadgesReward\":1291},{\"id\":5,\"count\":0,\"countMax\":50,\"idBadgesReward\":1292},{\"id\":6,\"count\":0,\"countMax\":100,\"idBadgesReward\":1294},{\"id\":7,\"count\":0,\"countMax\":10000,\"idBadgesReward\":1295},{\"id\":8,\"count\":0,\"countMax\":300,\"idBadgesReward\":1296},{\"id\":9,\"count\":0,\"countMax\":30,\"idBadgesReward\":1297},{\"id\":10,\"count\":0,\"countMax\":150,\"idBadgesReward\":1344},{\"id\":11,\"count\":0,\"countMax\":50,\"idBadgesReward\":1392},{\"id\":12,\"count\":0,\"countMax\":300,\"idBadgesReward\":1457},{\"id\":13,\"count\":0,\"countMax\":30,\"idBadgesReward\":1514},{\"id\":14,\"count\":0,\"countMax\":1000,\"idBadgesReward\":1673},{\"id\":15,\"count\":0,\"countMax\":7,\"idBadgesReward\":1790}]', '[]', '{\"month\":\"2026-12\",\"progressByTaskId\":{},\"claimedNormalIds\":[],\"claimedVipIds\":[],\"vipUnlocked\":false,\"vipPurchaseCount\":0,\"kolQuestStage\":1,\"kolVIPQuestStage\":1,\"destronGas70CompletionCount\":0,\"martialArtsTournamentWins\":0,\"dailySuperHardQuestCompletionCount\":0,\"bossBabyDefeatParticipationCount\":0,\"monsterKillCountAutoTrain\":0}', '[]', '[0,false,-1,200,1798452048569,0,0,0,0,0]', '{\"dailyGiftData\":[{\"id\":0,\"daNhan\":false},{\"id\":1,\"daNhan\":false}],\"lastCheckIn\":null,\"timesPerDayBDKB\":0,\"lastTimeJoinBDKB\":0,\"lastTimeJoinCDRD\":0,\"lastTimeJoinDT\":0,\"timesPerDayCuuSat\":0,\"lastTimeCuuSat\":0,\"thachdauwhis\":0}', '[false,0,0,0]', '[0,50000000,100,1798451804661,0]', '[]', '[]', '[0,false,1798451804661]', '[]', 'null', 0, 0, 0);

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
(1018, 1021, 'dfasdf', 19, 1798451804683, 1798451804740, 3, 0, 0, 0, '[]', '{\"head\":28,\"body\":16,\"leg\":17,\"hp\":120,\"dame\":15,\"def\":3}');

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
  ADD KEY `idx_player_task_rank` (`task_id`,`sub_task`,`task_time`,`id`) USING BTREE;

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
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=1022;

--
-- AUTO_INCREMENT cho bảng `super_rank`
--
ALTER TABLE `super_rank`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=1019;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
