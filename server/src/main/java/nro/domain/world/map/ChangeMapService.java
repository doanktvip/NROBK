package nro.domain.world.map;

import nro.app.Manager;
import nro.consts.ConstItem;
import nro.consts.ConstNpc;
import nro.domain.common.Service;
import nro.domain.dungeon.BlackBallWarService;
import nro.domain.dungeon.MajinBuuService;
import nro.domain.dungeon.NgocRongNamecService;
import nro.domain.item.InventoryService;
import nro.domain.item.Item;
import nro.domain.item.ItemService;
import nro.domain.player.Player;
import nro.domain.player.PlayerService;
import nro.domain.pvp.TYPE_LOSE_PVP;
import nro.domain.skill.EffectSkillService;
import nro.domain.task.TaskService;
import nro.domain.trade.TransactionService;
import nro.domain.world.npc.LinhThuEgg;
import nro.domain.world.npc.NpcService;
import nro.network.Message;
import nro.utils.Logger;
import nro.utils.TimeUtil;
import nro.utils.Util;

/**
 * Orchestrator for map/zone transitions, delegating access validation to {@link MapAccessValidator}
 * and UI/effect packets to {@link ChangeMapPacketWriter}.
 */
public class ChangeMapService {

    private static final byte EFFECT_GO_TO_TUONG_LAI = 0;
    private static final byte EFFECT_GO_TO_BDKB = 1;

    public static final byte AUTO_SPACE_SHIP = -1;
    public static final byte NON_SPACE_SHIP = 0;
    public static final byte DEFAULT_SPACE_SHIP = 1;
    public static final byte TELEPORT_YARDRAT = 2;
    public static final byte TENNIS_SPACE_SHIP = 3;

    public static final long MAP_111_POWER_LIMIT = MapAccessValidator.MAP_111_POWER_LIMIT;
    public static final long NORMAL_CHANGE_ZONE_COOLDOWN_MS = MapAccessValidator.NORMAL_CHANGE_ZONE_COOLDOWN_MS;
    public static final long FAST_CHANGE_ZONE_COOLDOWN_MS = MapAccessValidator.FAST_CHANGE_ZONE_COOLDOWN_MS;

    private static ChangeMapService instance;

    private ChangeMapService() {
    }

    public static ChangeMapService gI() {
        if (instance == null) {
            instance = new ChangeMapService();
        }
        return instance;
    }

    public void openChangeMapTab(Player pl) {
        ChangeMapPacketWriter.openChangeMapTab(pl);
    }

    public void openZoneUI(Player pl) {
        ChangeMapPacketWriter.openZoneUI(pl);
    }

    public static boolean isBlockedByMap111PowerLimit(Player pl, int mapId) {
        return MapAccessValidator.isBlockedByMap111PowerLimit(pl, mapId);
    }

    public static long getChangeZoneCooldownMs(Player pl) {
        return MapAccessValidator.getChangeZoneCooldownMs(pl);
    }

    public void changeZone(Player pl, int zoneId) {
        if (pl.zone == null) {
            NpcService.gI().createTutorial(pl, -1, "Không thể đến khu vực này");
            return;
        }
        if (MapAccessValidator.isBlockedByMap111PowerLimit(pl, pl.zone.map.mapId)) {
            Service.gI().sendThongBao(pl, "Sức mạnh phải dưới 150 triệu mới vào được");
            return;
        }
        if (!pl.isAdmin() && !pl.isBoss && !pl.zone.map.mapType.canChangeZone) {
            NpcService.gI().createTutorial(pl, -1, "Không thể đến khu vực này");
            return;
        }
        long cooldownMs = MapAccessValidator.getChangeZoneCooldownMs(pl);
        if (pl.isAdmin() || pl.isBoss || Util.canDoWithTime(pl.idMark.getLastTimeChangeZone(), (int) cooldownMs)) {
            pl.idMark.setLastTimeChangeZone(System.currentTimeMillis());
            Map map = pl.zone.map;
            if (zoneId >= 0 && zoneId <= map.zones.size() - 1) {
                Zone zoneJoin = map.zones.get(zoneId);
                if (zoneJoin != null && zoneJoin.getNumOfPlayers() >= zoneJoin.maxPlayer && !pl.isAdmin() && !pl.isBoss) {
                    NpcService.gI().createTutorial(pl, -1, "Khu vực này đã đầy");
                    return;
                }
                if (zoneJoin != null) {
                    changeMap(pl, zoneJoin, -1, -1, pl.location.x, pl.location.y, NON_SPACE_SHIP);
                }
            } else {
                Service.gI().sendThongBao(pl, "Không thể thực hiện");
            }
        } else {
            NpcService.gI().createTutorial(pl, -1, "Chưa thể chuyển khu vực lúc này vui lòng chờ "
                    + TimeUtil.getTimeLeft(pl.idMark.getLastTimeChangeZone(), (int) (cooldownMs / 1000L)) + " nữa");
        }
    }

    public void changeMapBySpaceShip(Player pl, int mapId, int zone, int x) {
        if (!pl.isBoss) {
            if (MapAccessValidator.isBlockedByMap111PowerLimit(pl, mapId)) {
                Service.gI().sendThongBao(pl, "Sức mạnh phải dưới 150 triệu mới vào được");
                return;
            }
            changeMap(pl, null, mapId, zone, x, 5, AUTO_SPACE_SHIP);
            reviveOrRestoreForSpaceShip(pl);
        }
    }

    public void changeMapBySpaceShip(Player pl, Zone zoneJoin, int x) {
        if (zoneJoin != null && zoneJoin.map != null && MapAccessValidator.isBlockedByMap111PowerLimit(pl, zoneJoin.map.mapId)) {
            Service.gI().sendThongBao(pl, "Sức mạnh phải dưới 150 triệu mới vào được");
            return;
        }
        reviveOrRestoreForSpaceShip(pl);
        changeMap(pl, zoneJoin, -1, -1, x, 5, AUTO_SPACE_SHIP);
    }

    private void reviveOrRestoreForSpaceShip(Player pl) {
        if (pl.isDie()) {
            if (pl.haveTennisSpaceShip) {
                Service.gI().hsChar(pl, pl.nPoint.hpMax, pl.nPoint.mpMax);
            } else {
                Service.gI().hsChar(pl, 1, 1);
            }
        } else if (pl.haveTennisSpaceShip) {
            pl.nPoint.setFullHpMp();
            PlayerService.gI().sendInfoHpMp(pl);
        }
    }

    public void changeMapInYard(Player pl, int mapId, int zoneId, int x) {
        if (MapAccessValidator.isBlockedByMap111PowerLimit(pl, mapId)) {
            Service.gI().sendThongBao(pl, "Sức mạnh phải dưới 150 triệu mới vào được");
            return;
        }
        Zone zoneJoin = MapService.gI().getMapCanJoin(pl, mapId, zoneId);
        if (zoneJoin != null) {
            if (zoneJoin.map.mapWidth - 100 < 100) {
                x = x != -1 ? x : Util.nextInt(100, 700);
            } else {
                x = x != -1 ? x : Util.nextInt(100, zoneJoin.map.mapWidth - 100);
            }
            changeMap(pl, zoneJoin, -1, -1, x, zoneJoin.map.yPhysicInTop(x, 100), NON_SPACE_SHIP);
        }
    }

    public void changeMapInYard(Player pl, Zone zoneJoin, int x) {
        if (zoneJoin != null && zoneJoin.map != null && MapAccessValidator.isBlockedByMap111PowerLimit(pl, zoneJoin.map.mapId)) {
            Service.gI().sendThongBao(pl, "Sức mạnh phải dưới 150 triệu mới vào được");
            return;
        }
        changeMap(pl, zoneJoin, -1, -1, x, zoneJoin.map.yPhysicInTop(x, 100), NON_SPACE_SHIP);
    }

    public void changeMap(Player pl, int mapId, int zone, int x, int y) {
        changeMap(pl, null, mapId, zone, x, y, NON_SPACE_SHIP);
    }

    public void changeMap(Player pl, Zone zoneJoin, int x, int y) {
        changeMap(pl, zoneJoin, -1, -1, x, y, NON_SPACE_SHIP);
    }

    public void changeMapYardrat(Player pl, Zone zoneJoin, int x, int y) {
        changeMap(pl, zoneJoin, -1, -1, x, y, TELEPORT_YARDRAT);
    }

    private void changeMap(Player pl, Zone zoneJoin, int mapId, int zoneId, int x, int y, byte typeSpace) {
        if (pl.idNRNM != -1 && !Util.canDoWithTime(pl.lastTimePickNRNM, 30000)) {
            resetPoint(pl);
            Service.gI().sendThongBao(pl, "Không thể chuyển map quá nhanh khi đeo Ngọc Rồng Namếc");
            return;
        }
        if (pl.idNRNM != -1 && zoneJoin != null) {
            int idNRNM = pl.idNRNM;
            NgocRongNamecService.gI().mapNrNamec[idNRNM - 353] = zoneJoin.map.mapId;
            NgocRongNamecService.gI().nameNrNamec[idNRNM - 353] = zoneJoin.map.mapName;
            NgocRongNamecService.gI().zoneNrNamec[idNRNM - 353] = (byte) zoneJoin.zoneId;
            NgocRongNamecService.gI().pNrNamec[idNRNM - 353] = pl.name;
            NgocRongNamecService.gI().idpNrNamec[idNRNM - 353] = (int) pl.id;
            pl.lastTimePickNRNM = System.currentTimeMillis();
        }
        if (pl.idNRNM != -1 && zoneJoin != null && !NgocRongNamecService.gI().isMapNRNM(zoneJoin.map.mapId)) {
            NgocRongNamecService.gI().dropNamekBall(pl);
        }

        TransactionService.gI().cancelTrade(pl);
        if (zoneJoin == null && mapId != -1) {
            zoneJoin = MapService.gI().getMapCanJoin(pl, mapId, zoneId);
        }
        if (typeSpace == TELEPORT_YARDRAT) {
            zoneJoin = MapAccessValidator.checkMapCanJoinByYardart(pl, zoneJoin);
        }
        zoneJoin = MapAccessValidator.checkMapCanJoin(pl, zoneJoin);

        if (zoneJoin != null && pl.zone != null) {
            boolean currMapIsCold = MapClassifier.isMapCold(pl.zone.map);
            boolean nextMapIsCold = MapClassifier.isMapCold(zoneJoin.map);
            boolean currMapIsTL = MapClassifier.isMapTuongLai(pl.zone.map);
            boolean nextMapIsTL = MapClassifier.isMapTuongLai(zoneJoin.map);
            boolean nextMapIsMabu = MapClassifier.isMapMaBu(zoneJoin.map.mapId);
            boolean sameZone = pl.zone.map.mapId == zoneJoin.map.mapId;
            if (typeSpace == AUTO_SPACE_SHIP) {
                spaceShipArrive(pl, (byte) 0, pl.haveTennisSpaceShip ? TENNIS_SPACE_SHIP : DEFAULT_SPACE_SHIP);
                pl.idMark.setIdSpaceShip(pl.haveTennisSpaceShip ? TENNIS_SPACE_SHIP : DEFAULT_SPACE_SHIP);
            } else {
                pl.idMark.setIdSpaceShip(typeSpace);
            }
            if (pl.effectSkill.isCharging) {
                EffectSkillService.gI().stopCharge(pl);
            }
            if (pl.effectSkill.useTroi) {
                EffectSkillService.gI().removeUseTroi(pl);
            }
            if (x != -1) {
                pl.location.x = x;
            } else if (zoneJoin.map.mapWidth - 100 > 100) {
                pl.location.x = Util.nextInt(100, zoneJoin.map.mapWidth - 100);
            } else {
                pl.location.x = 100;
            }
            if (MapAccessValidator.isBlockedByMap111PowerLimit(pl, zoneJoin.map.mapId)) {
                if (pl.zone != null && pl.zone.map != null) {
                    int plX = pl.location.x;
                    if (pl.location.x >= pl.zone.map.mapWidth - 900) {
                        plX = pl.zone.map.mapWidth - 100;
                    } else if (pl.location.x <= 100) {
                        plX = 100;
                    }
                    Service.gI().resetPoint(pl, plX, pl.location.y);
                }
                Service.gI().sendThongBao(pl, "Sức mạnh phải dưới 150 triệu mới vào được");
                return;
            }

            pl.location.y = y;
            this.goToMap(pl, zoneJoin);
            if (pl.pet != null) {
                pl.pet.joinMapMaster();
            }
            Service.gI().clearMap(pl);
            if (!pl.isPl()) {
                pl.zone.load_Me_To_Another(pl);
            } else {
                zoneJoin.mapInfo(pl);
                pl.timeChangeZone = System.currentTimeMillis();
            }
            pl.idMark.setIdSpaceShip(NON_SPACE_SHIP);
            if (pl.isPl() && nextMapIsMabu) {
                if (zoneJoin.map.mapId == 117) {
                    Service.gI().sendThongBao(pl, "Đây là không gian cao trọng lực, hãy cẩn thận");
                }
                if (!sameZone && zoneJoin.map.mapId != 114) {
                    pl.fightMabu.clear();
                    int param = zoneJoin.map.mapId - 114;
                    param = (zoneJoin.map.mapId > 116) ? param - 1 : param;
                    Item item = ItemService.gI().createNewItem((short) 521);
                    item.itemOptions.add(new Item.ItemOption(1, param * 5));
                    InventoryService.gI().addItemBag(pl, item);
                    InventoryService.gI().sendItemBags(pl);
                    Service.gI().sendThongBao(pl, "Bạn nhận được " + param * 5 + " phút " + item.template.name);
                }
            }
            if (currMapIsCold != nextMapIsCold && !pl.isBoss) {
                if (!currMapIsCold && nextMapIsCold) {
                    Service.gI().sendThongBao(pl, "Bạn đã đến hành tinh Cold");
                    Service.gI().sendThongBao(pl, "Sức tấn công và HP của bạn bị giảm 50% vì quá lạnh");
                } else {
                    Service.gI().sendThongBao(pl, "Bạn đã rời hành tinh Cold");
                    Service.gI().sendThongBao(pl, "Sức tấn công và HP của bạn đã trở lại bình thường");
                }
                Service.gI().point(pl);
                Service.gI().Send_Info_NV(pl);
            }
            if (currMapIsTL != nextMapIsTL && !pl.isBoss) {
                if (!currMapIsTL && nextMapIsTL) {
                    Service.gI().sendThongBao(pl, "Bạn đã đến tương lai, khi chết ở đây bạn sẽ bị giảm sức mạnh và tiềm năng");
                }
                Service.gI().point(pl);
                Service.gI().Send_Info_NV(pl);
            }
            MapAccessValidator.checkJoinSpecialMap(pl);
            MapAccessValidator.checkJoinMapMaBu(pl);
        } else {
            int plX = pl.location.x;
            if (pl.location.x >= pl.zone.map.mapWidth - 60) {
                plX = pl.zone.map.mapWidth - 60;
            } else if (pl.location.x <= 60) {
                plX = 60;
            }
            Service.gI().resetPoint(pl, plX, pl.location.y);
            Service.gI().sendThongBao(pl, "Bạn chưa thể đến khu vực này");
        }
    }

    public void changeMapWaypoint(Player player) {
        Zone zoneJoin = null;
        int xGo = player.location.x;
        int yGo = player.location.y;
        if (player.zone.map.mapId == 45 || player.zone.map.mapId == 46) {
            int x = player.location.x;
            int y = player.location.y;
            if (x >= 35 && x <= 685 && y >= 550 && y <= 560) {
                xGo = player.zone.map.mapId == 45 ? 420 : 636;
                yGo = 150;
                zoneJoin = MapService.gI().getMapCanJoin(player, player.zone.map.mapId + 1, -1);
            }
        }
        if (zoneJoin == null) {
            WayPoint wp = MapService.gI().getWaypointPlayerIn(player);
            if (wp != null) {
                zoneJoin = MapService.gI().getMapCanJoin(player, wp.goMap, -1);
                if (zoneJoin != null) {
                    xGo = wp.goX;
                    yGo = wp.goY;
                }
            }
        }
        if (zoneJoin != null) {
            if (MapClassifier.shouldChangeMap(player.zone.map.mapId, zoneJoin.map.mapId)) {
                player.idMark.setZoneKhiGasHuyDiet(zoneJoin);
                player.idMark.setXMapKhiGasHuyDiet(xGo);
                player.idMark.setYMapKhiGasHuyDiet(yGo);
                player.type = 3;
                player.maxTime = 5;
                ChangeMapPacketWriter.effectChangeMap(player, 5, (byte) 1);
                return;
            }
            if (player.isPl() && player.clan != null && player.clan.ConDuongRanDoc != null
                    && player.joinCDRD && player.clan.ConDuongRanDoc.allMobsDead
                    && player.talkToThanMeo && player.zone.map.mapId == 47
                    && zoneJoin.map.mapId == 1) {
                ChangeMapService.gI().changeMapYardrat(player, player.clan.ConDuongRanDoc.getMapById(144),
                        300 + Util.nextInt(-100, 100), 312);
                player.timeChangeMap144 = System.currentTimeMillis();
                return;
            }
            changeMap(player, zoneJoin, -1, -1, xGo, yGo, NON_SPACE_SHIP);
        } else {
            resetPoint(player);
            if (MapClassifier.isMapPhoBan(player.zone.map.mapId)) {
                Service.gI().sendThongBao(player, "Chưa hạ hết đối thủ");
                return;
            }
            Service.gI().sendThongBao(player, "Bạn chưa thể đến khu vực này");
        }
    }

    public void resetPoint(Player player) {
        int x = player.location.x;
        if (player.location.x >= player.zone.map.mapWidth - 60) {
            x = player.zone.map.mapWidth - 60;
        } else if (player.location.x <= 60) {
            x = 60;
        }
        Service.gI().resetPoint(player, x, player.location.y);
    }

    public void finishLoadMap(Player player) {
        if (player == null || player.zone == null) {
            return;
        }
        try {
            player.zone.load_Me_To_Another(player);
            player.zone.load_Another_To_Me(player);
        } catch (Exception e) {
            Logger.logException(ChangeMapService.class, e, "finishLoadMap zone load error");
        }
        Service.gI().sendEffAllPlayerMapToMe(player);
        Service.gI().sendEffPlayer(player);
        if (player.itemTime != null && player.itemTime.hasBuff(ConstItem.TUI_CHUOT_PHAT_TAI)) {
            Service.gI().sendLuckyMouse(player, true);
        }
        ChangeMapPacketWriter.sendEffectMapToMe(player);
        ChangeMapPacketWriter.sendEffectMeToMap(player);
        Service.gI().sendEffMabuHoldAllPlayerMapToMe(player);
        if (player.zone != null && player.zone.map.mapId != 128 && player.maBuHold != null) {
            EffectSkillService.gI().removeMabuHold(player);
        }
        TaskService.gI().checkDoneTaskGoToMap(player, player.zone);
        if (player.fightMabu.pointMabu >= player.fightMabu.POINT_MAX && MapClassifier.isMapMaBu(player.zone.map.mapId)) {
            MajinBuuService.gI().xuongTangDuoi(player);
        }
        if (player.traning.teleTapTuDong) {
            player.traning.teleTapTuDong = false;
            NpcService.gI().createMenuConMeo(player, ConstNpc.TAP_TU_DONG_CONFIRM, -1, player.traning.thongBaoTapTuDong,
                    "Về chỗ cũ", "Ở lại đây");
        }
        if (player.thongBaoChangeMap) {
            player.thongBaoChangeMap = false;
            Service.gI().sendThongBao(player, player.textThongBaoChangeMap);
            player.textThongBaoChangeMap = null;
        }
        if (player.thongBaoThua && player.zone != null && player.zone.map.mapId == player.gender + 21) {
            player.thongBaoThua = false;
            Service.gI().sendThongBao(player, player.textThongBaoThua);
            player.textThongBaoThua = null;
        }
        if (player.isPl() && player.effectSkill != null && player.effectSkill.isBodyChangeTechnique) {
            EffectSkillService.gI().removeBodyChangeTechnique(player);
        }
        try {
            if (player.zone != null && player.zone.getPlayers() != null) {
                for (int i = player.zone.getPlayers().size() - 1; i >= 0; i--) {
                    Player pl = player.zone.getPlayers().get(i);
                    if (pl != null && pl.isPl() && pl.effectSkill != null && pl.effectSkill.isBodyChangeTechnique) {
                        Service.gI().playerInfoUpdate(pl, player, "!Tiểu đội trưởng", 180, 181, 182);
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(ChangeMapService.class, e, "finishLoadMap bodyChange sync error");
        }
        if (player.zone != null && player.zone.map.mapId == 126) {
            player.zone.sendBigBoss(player);
        }
        if (player.zone != null && player.zone.map.mapId == (21 + player.gender)) {
            if (player.mabuEgg != null) {
                player.mabuEgg.sendMabuEgg();
            }
            if (player.DuaHauEgg != null) {
                player.DuaHauEgg.sendDuaHauEgg();
            }
        }
        if (player.zone != null && player.zone.map.mapId == LinhThuEgg.MAP_ID && player.linhThuEgg != null) {
            player.linhThuEgg.sendLinhThuEgg();
        }
    }

    public void spaceShipArrive(Player player, byte typeSendMSG, byte typeSpace) {
        ChangeMapPacketWriter.spaceShipArrive(player, typeSendMSG, typeSpace);
    }

    public void goToMap(Player player, Zone zoneJoin) {
        Zone oldZone = player.zone;
        if (oldZone != null) {
            this.exitMap(player);
            if (player.mobMe != null) {
                player.mobMe.goToMap(zoneJoin);
            }
        }
        player.zone = zoneJoin;
        player.zone.addPlayer(player);
    }

    public void exitMap(Player player) {
        if (player.zone != null) {
            if (player.pvp != null) {
                player.pvp.lose(player, TYPE_LOSE_PVP.RUNS_AWAY);
            }
            if (player.isPl() && player.zone != null && player.isPKDHVT) {
                player.isPKDHVT = false;
            }
            if (player.isPl() && player.clan != null && player.clan.ConDuongRanDoc != null
                    && player.joinCDRD && player.clan.ConDuongRanDoc.allMobsDead && player.talkToThanMeo) {
                player.timeChangeMap144 = System.currentTimeMillis();
            }
            BlackBallWarService.gI().dropBlackBall(player);
            if (player.effectSkill.useTroi) {
                EffectSkillService.gI().removeUseTroi(player);
            }
            if (player.effectSkin.xHPKI > 1 && !MapClassifier.isMapBlackBallWar(player.zone.map.mapId)) {
                player.effectSkin.xHPKI = 1;
                Service.gI().point(player);
            }
            if (player.effectSkin.xDame > 1 && !MapClassifier.isMapBlackBallWar(player.zone.map.mapId)) {
                player.effectSkin.xDame = 1;
                Service.gI().point(player);
            }
            player.zone.removePlayer(player);
            if (!MapClassifier.isMapOffline(player.zone.map.mapId)) {
                Message msg = null;
                try {
                    msg = new Message(-6);
                    msg.writer().writeInt((int) player.id);
                    Service.gI().sendMessAnotherNotMeInMap(player, msg);
                    player.zone = null;
                } catch (Exception e) {
                    Logger.logException(ChangeMapService.class, e);
                } finally {
                    if (msg != null) {
                        msg.cleanup();
                    }
                }
            }
        }
    }

    public void goToTuongLai(Player player) {
        if (!player.idMark.isGotoFuture()) {
            player.idMark.setLastTimeGoToFuture(System.currentTimeMillis());
            player.idMark.setGotoFuture(true);
            player.type = 0;
            spaceShipArrive(player, (byte) 1, player.haveTennisSpaceShip ? TENNIS_SPACE_SHIP : DEFAULT_SPACE_SHIP);
            ChangeMapPacketWriter.effectChangeMap(player, 60, EFFECT_GO_TO_TUONG_LAI);
        }
    }

    public void goToDBKB(Player player) {
        if (!player.idMark.isGoToBDKB()) {
            if (Util.isAfterMidnight(player.dailyLimit.lastTimeJoinBDKB)) {
                player.dailyLimit.timesPerDayBDKB = 1;
            } else if (player.dailyLimit.lastTimeJoinBDKB != player.clan.lastTimeOpenBanDoKhoBau) {
                player.dailyLimit.lastTimeJoinBDKB = player.clan.lastTimeOpenBanDoKhoBau;
                player.dailyLimit.timesPerDayBDKB++;
                if (player.dailyLimit.timesPerDayBDKB > 3) {
                    Service.gI().sendThongBao(player, "Bạn đã vào hang kho báu 3 lần trong hôm nay, hẹn gặp lại ngày mai");
                    return;
                }
            }
            player.idMark.setLastTimeGoToBDKB(System.currentTimeMillis());
            player.idMark.setGoToBDKB(true);
            player.type = 1;
            player.maxTime = 5;
            ChangeMapPacketWriter.effectChangeMap(player, 5, EFFECT_GO_TO_BDKB);
        }
    }

    public void goToQuaKhu(Player player) {
        this.changeMapBySpaceShip(player, 24, -1, -1);
    }

    public void goToPotaufeu(Player player) {
        this.changeMapBySpaceShip(player, 139, -1, Util.nextInt(60, 200));
    }

    public Zone checkMapCanJoin(Player player, Zone zoneJoin) {
        return MapAccessValidator.checkMapCanJoin(player, zoneJoin);
    }

    public boolean hasRequiredTaskForMap(Player player, int mapId) {
        return MapAccessValidator.hasRequiredTaskForMap(player, mapId);
    }

    public Zone checkMapCanJoinByYardart(Player player, Zone zoneJoin) {
        return MapAccessValidator.checkMapCanJoinByYardart(player, zoneJoin);
    }

    public void changeMapNonSpaceship(Player player, int mapid, int x, int y) {
        Zone zone = getMapCanJoin(player, mapid);
        ChangeMapService.gI().changeMap(player, zone, -1, -1, x, y, NON_SPACE_SHIP);
    }

    public Zone getMapCanJoin(Player player, int mapId) {
        if (MapClassifier.isMapOffline(player.zone.map.mapId)) {
            return getZoneJoinByMapIdAndZoneId(player, mapId, 0);
        }
        Map map = getMapById(mapId);
        if (map == null) {
            return null;
        }
        if (!map.zones.isEmpty()) {
            Zone zone0 = map.zones.get(0);
            if (zone0 != null && zone0.getNumOfPlayers() < Zone.PLAYERS_TIEU_CHUAN_TRONG_MAP) {
                return zone0;
            }
        }
        for (Zone zone : map.zones) {
            if (zone != null && zone.getNumOfPlayers() < Zone.PLAYERS_TIEU_CHUAN_TRONG_MAP) {
                return zone;
            }
        }
        return null;
    }

    public Zone getZoneJoinByMapIdAndZoneId(Player player, int mapId, int zoneId) {
        Map map = getMapById(mapId);
        Zone zoneJoin = null;
        try {
            if (map != null && map.zones != null && zoneId >= 0 && zoneId < map.zones.size()) {
                zoneJoin = map.zones.get(zoneId);
            }
        } catch (Exception e) {
            Logger.logException(ChangeMapService.class, e, "getZoneJoinByMapIdAndZoneId mapId=" + mapId + ", zoneId=" + zoneId);
        }
        return zoneJoin;
    }

    public Map getMapById(int mapId) {
        for (Map map : Manager.MAPS) {
            if (map.mapId == mapId) {
                return map;
            }
        }
        return null;
    }
}
